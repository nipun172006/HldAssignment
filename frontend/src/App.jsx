import React, { useEffect, useId, useMemo, useRef, useState } from 'react'

import { getSuggestions, getTrending, submitSearch } from './api/client'

const DEBOUNCE_MS = 300

function safeMessage(error, fallback) {
  if (error instanceof Error && error.message) {
    return error.message
  }
  return fallback
}

function App() {
  const inputId = useId()
  const listboxId = useId()
  const [query, setQuery] = useState('')
  const [ranking, setRanking] = useState('overall')
  const [suggestions, setSuggestions] = useState([])
  const [suggestionState, setSuggestionState] = useState('idle')
  const [suggestionError, setSuggestionError] = useState('')
  const [highlightedIndex, setHighlightedIndex] = useState(-1)
  const [dropdownOpen, setDropdownOpen] = useState(false)
  const [searchMessage, setSearchMessage] = useState('')
  const [searchError, setSearchError] = useState('')
  const [trending, setTrending] = useState([])
  const [trendingState, setTrendingState] = useState('loading')
  const [trendingError, setTrendingError] = useState('')
  const inputRef = useRef(null)
  const suggestionTimerRef = useRef(null)
  const suppressNextSuggestionFetchRef = useRef(false)

  const trimmedQuery = query.trim()
  const activeOptionId =
    highlightedIndex >= 0 ? `${listboxId}-option-${highlightedIndex}` : undefined

  const hasSuggestions = suggestions.length > 0
  const showPanel =
    dropdownOpen &&
    (suggestionState === 'loading' ||
      suggestionState === 'error' ||
      suggestionState === 'loaded' ||
      hasSuggestions)

  useEffect(() => {
    refreshTrending()
  }, [])

  useEffect(() => {
    if (!trimmedQuery) {
      setSuggestions([])
      setSuggestionState('idle')
      setSuggestionError('')
      setHighlightedIndex(-1)
      setDropdownOpen(false)
      return undefined
    }

    if (suppressNextSuggestionFetchRef.current) {
      suppressNextSuggestionFetchRef.current = false
      return undefined
    }

    const controller = new AbortController()
    const timer = window.setTimeout(() => {
      suggestionTimerRef.current = null
      setSuggestionState('loading')
      setSuggestionError('')
      setDropdownOpen(true)
      getSuggestions(trimmedQuery, ranking, controller.signal)
        .then((payload) => {
          setSuggestions(payload.suggestions.slice(0, 10))
          setSuggestionState('loaded')
          setHighlightedIndex(-1)
        })
        .catch((error) => {
          if (error?.name === 'AbortError') {
            return
          }
          setSuggestions([])
          setSuggestionState('error')
          setSuggestionError(safeMessage(error, 'Unable to load suggestions.'))
          setHighlightedIndex(-1)
        })
    }, DEBOUNCE_MS)
    suggestionTimerRef.current = timer

    return () => {
      window.clearTimeout(timer)
      if (suggestionTimerRef.current === timer) {
        suggestionTimerRef.current = null
      }
      controller.abort()
    }
  }, [trimmedQuery, ranking])

  const rankingLabel = useMemo(
    () => (ranking === 'trending' ? 'Trending' : 'Overall'),
    [ranking],
  )

  function refreshTrending() {
    const controller = new AbortController()
    setTrendingState('loading')
    setTrendingError('')
    getTrending(10, controller.signal)
      .then((payload) => {
        setTrending(payload.suggestions.slice(0, 10))
        setTrendingState('loaded')
      })
      .catch((error) => {
        if (error?.name === 'AbortError') {
          return
        }
        setTrending([])
        setTrendingState('error')
        setTrendingError(safeMessage(error, 'Unable to load trending queries.'))
      })
    return controller
  }

  function clearPendingSuggestionFetch() {
    if (suggestionTimerRef.current !== null) {
      window.clearTimeout(suggestionTimerRef.current)
      suggestionTimerRef.current = null
    }
  }

  async function submitQuery(queryToSubmit) {
    const value = (queryToSubmit || trimmedQuery).trim()
    if (!value) {
      return
    }

    clearPendingSuggestionFetch()

    if (value !== query) {
      suppressNextSuggestionFetchRef.current = true
      setQuery(value)
    }

    setDropdownOpen(false)
    setHighlightedIndex(-1)
    setSearchMessage('')
    setSearchError('')

    try {
      const payload = await submitSearch(value)
      const msg = payload.message === 'Searched' ? `Searched for '${value}'` : payload.message
      setSearchMessage(msg)
      refreshTrending()
    } catch (error) {
      setSearchError(safeMessage(error, 'Unable to submit search.'))
    }
  }

  function chooseSuggestion(suggestion) {
    submitQuery(suggestion.query)
    inputRef.current?.focus()
  }

  function handleKeyDown(event) {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      setDropdownOpen(true)
      if (!hasSuggestions) {
        return
      }
      setHighlightedIndex((current) => (current + 1) % suggestions.length)
      return
    }

    if (event.key === 'ArrowUp') {
      event.preventDefault()
      setDropdownOpen(true)
      if (!hasSuggestions) {
        return
      }
      setHighlightedIndex((current) =>
        current <= 0 ? suggestions.length - 1 : current - 1,
      )
      return
    }

    if (event.key === 'Enter') {
      event.preventDefault()
      if (highlightedIndex >= 0 && suggestions[highlightedIndex]) {
        chooseSuggestion(suggestions[highlightedIndex])
        return
      }
      submitQuery()
      return
    }

    if (event.key === 'Escape') {
      setDropdownOpen(false)
      setHighlightedIndex(-1)
    }
  }

  return (
    <main className="app-shell">
      <section className="hero">
        <p className="eyebrow">HLD Course Assignment</p>
        <h1>Search Typeahead</h1>
        <p className="subtitle">
          Try cached prefix suggestions, compare overall and trending ranking,
          and submit searches into the batched write path.
        </p>
      </section>

      <section className="search-panel" aria-labelledby="search-heading">
        <div className="panel-header">
          <div>
            <h2 id="search-heading">Search</h2>
            <p>{rankingLabel} ranking, up to 10 suggestions.</p>
          </div>
          <div className="ranking-toggle" aria-label="Ranking mode">
            <button
              type="button"
              className={ranking === 'overall' ? 'is-active' : ''}
              aria-pressed={ranking === 'overall'}
              onClick={() => setRanking('overall')}
            >
              Overall
            </button>
            <button
              type="button"
              className={ranking === 'trending' ? 'is-active' : ''}
              aria-pressed={ranking === 'trending'}
              onClick={() => setRanking('trending')}
            >
              Trending
            </button>
          </div>
        </div>

        <div className="search-row">
          <div className="combobox-wrap">
            <input
              ref={inputRef}
              id={inputId}
              value={query}
              type="search"
              placeholder="Search for iphone, java, weather..."
              role="combobox"
              aria-autocomplete="list"
              aria-expanded={showPanel}
              aria-controls={listboxId}
              aria-activedescendant={activeOptionId}
              onChange={(event) => {
                setQuery(event.target.value)
                setSearchMessage('')
                setSearchError('')
              }}
              onFocus={() => {
                if (trimmedQuery && !suppressNextSuggestionFetchRef.current) {
                  setDropdownOpen(true)
                }
              }}
              onKeyDown={handleKeyDown}
            />

            {showPanel && (
              <div className="suggestions-popover">
                {suggestionState === 'loading' && (
                  <div className="state-message" role="status">
                    Loading suggestions...
                  </div>
                )}
                {suggestionState === 'error' && (
                  <div className="state-message state-message--error" role="alert">
                    {suggestionError}
                  </div>
                )}
                {suggestionState === 'loaded' && !hasSuggestions && (
                  <div className="state-message">No results found.</div>
                )}
                {hasSuggestions && (
                  <ul id={listboxId} role="listbox">
                    {suggestions.map((suggestion, index) => (
                      <li
                        id={`${listboxId}-option-${index}`}
                        key={`${suggestion.query}-${index}`}
                        role="option"
                        aria-selected={highlightedIndex === index}
                        className={highlightedIndex === index ? 'is-highlighted' : ''}
                        onMouseDown={(event) => {
                          event.preventDefault()
                          chooseSuggestion(suggestion)
                        }}
                      >
                        <span>{suggestion.query}</span>
                        <span>{suggestion.count.toLocaleString()}</span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            )}
          </div>

          <button type="button" className="search-button" onClick={() => submitQuery()}>
            Search
          </button>
        </div>

        <div className="feedback" aria-live="polite">
          {searchMessage && <p className="success-message">{searchMessage}</p>}
          {searchError && <p className="error-message">{searchError}</p>}
        </div>
      </section>

      <section className="trending-section" aria-labelledby="global-trending-heading">
        <div className="panel-header">
          <div>
            <h2 id="global-trending-heading">Global trending</h2>
            <p>Current hot queries across all prefixes.</p>
          </div>
          <button type="button" className="secondary-button" onClick={refreshTrending}>
            Refresh
          </button>
        </div>

        {trendingState === 'loading' && <p role="status">Loading trending queries...</p>}
        {trendingState === 'error' && <p className="error-message">{trendingError}</p>}
        {trendingState === 'loaded' && trending.length === 0 && <p>No trending queries yet.</p>}
        {trending.length > 0 && (
          <ol className="trending-list">
            {trending.map((item) => (
              <li key={item.query}>
                <button type="button" onClick={() => chooseSuggestion(item)}>
                  <span>{item.query}</span>
                  <small>
                    total {item.totalCount.toLocaleString()} · recent{' '}
                    {item.recentCount.toLocaleString()}
                  </small>
                </button>
              </li>
            ))}
          </ol>
        )}
      </section>
    </main>
  )
}

export default App
