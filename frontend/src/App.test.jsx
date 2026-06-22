import React from 'react'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import App from './App'

function jsonResponse(payload, ok = true) {
  return Promise.resolve({
    ok,
    status: ok ? 200 : 500,
    json: () => Promise.resolve(payload),
  })
}

function searchPostCalls() {
  return global.fetch.mock.calls.filter(
    ([url, options = {}]) => String(url).includes('/search') && options.method === 'POST',
  )
}

describe('App', () => {
  beforeEach(() => {
    global.fetch = vi.fn((url, options = {}) => {
      const requestUrl = String(url)
      if (requestUrl.includes('/trending')) {
        return jsonResponse({
          suggestions: [
            {
              query: 'iphone',
              totalCount: 100,
              recentCount: 5,
              score: 8.5,
            },
          ],
          source: 'database',
        })
      }
      if (requestUrl.includes('/suggest')) {
        return jsonResponse({
          prefix: 'iph',
          ranking: 'overall',
          suggestions: [{ query: 'iphone', count: 100 }],
          source: 'database',
        })
      }
      if (requestUrl.includes('/search') && options.method === 'POST') {
        return jsonResponse({ message: 'Searched' })
      }
      return jsonResponse({}, false)
    })
  })

  afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('renders the final search interface', async () => {
    render(<App />)

    expect(screen.getByRole('heading', { name: 'Search Typeahead' })).toBeInTheDocument()
    expect(screen.getByRole('combobox')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Overall' })).toHaveAttribute(
      'aria-pressed',
      'true',
    )
    expect(await screen.findByText('iphone')).toBeInTheDocument()
  })

  it('debounces suggestion requests', async () => {
    vi.useFakeTimers()
    render(<App />)

    fireEvent.change(screen.getByRole('combobox'), { target: { value: 'iph' } })

    expect(global.fetch).not.toHaveBeenCalledWith(expect.stringContaining('/suggest'), expect.anything())

    await act(async () => {
      vi.advanceTimersByTime(300)
      await Promise.resolve()
      await Promise.resolve()
    })

    expect(screen.getByRole('option', { name: /iphone/i })).toBeInTheDocument()
    expect(global.fetch).toHaveBeenCalledWith(
      expect.stringContaining('/suggest?q=iph&ranking=overall'),
      expect.objectContaining({ signal: expect.any(AbortSignal) }),
    )
  })

  it('does not submit a search while the user is only typing', async () => {
    vi.useFakeTimers()
    render(<App />)

    fireEvent.change(screen.getByRole('combobox'), { target: { value: 'iph' } })

    await act(async () => {
      vi.advanceTimersByTime(300)
      await Promise.resolve()
      await Promise.resolve()
    })

    expect(screen.getByRole('option', { name: /iphone/i })).toBeInTheDocument()
    expect(screen.queryByText(/Searched for/i)).not.toBeInTheDocument()
    expect(searchPostCalls()).toHaveLength(0)
  })

  it('submits the current query when Enter is pressed', async () => {
    render(<App />)

    fireEvent.change(screen.getByRole('combobox'), { target: { value: 'iphone' } })
    fireEvent.keyDown(screen.getByRole('combobox'), { key: 'Enter', code: 'Enter' })

    await waitFor(() => {
      expect(screen.getByText("Searched for 'iphone'")).toBeInTheDocument()
    })
    expect(searchPostCalls()).toHaveLength(1)
  })

  it('submits the selected suggestion when the user clicks it', async () => {
    vi.useFakeTimers()
    render(<App />)

    fireEvent.change(screen.getByRole('combobox'), { target: { value: 'iph' } })

    await act(async () => {
      vi.advanceTimersByTime(300)
      await Promise.resolve()
      await Promise.resolve()
    })

    fireEvent.mouseDown(screen.getByRole('option', { name: /iphone/i }))

    await act(async () => {
      await Promise.resolve()
      await Promise.resolve()
    })

    expect(screen.getByText("Searched for 'iphone'")).toBeInTheDocument()
    expect(searchPostCalls()).toHaveLength(1)
  })

  it('submits searches and shows success feedback', async () => {
    render(<App />)

    fireEvent.change(screen.getByRole('combobox'), { target: { value: 'iphone' } })
    fireEvent.click(screen.getByRole('button', { name: 'Search' }))

    await waitFor(() => {
      expect(screen.getByText("Searched for 'iphone'")).toBeInTheDocument()
    })
    expect(global.fetch).toHaveBeenCalledWith(
      expect.stringContaining('/search'),
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ query: 'iphone' }),
      }),
    )
  })

  it('keeps suggestions closed when Search is clicked before debounce completes', async () => {
    vi.useFakeTimers()
    render(<App />)

    fireEvent.change(screen.getByRole('combobox'), { target: { value: 'java' } })
    fireEvent.click(screen.getByRole('button', { name: 'Search' }))

    await act(async () => {
      await Promise.resolve()
      await Promise.resolve()
    })

    expect(screen.getByText("Searched for 'java'")).toBeInTheDocument()

    await act(async () => {
      vi.advanceTimersByTime(300)
      await Promise.resolve()
      await Promise.resolve()
    })

    expect(screen.queryByRole('option')).not.toBeInTheDocument()
    expect(searchPostCalls()).toHaveLength(1)
  })
})
