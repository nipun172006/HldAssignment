const DEFAULT_API_BASE_URL = 'http://127.0.0.1:8000'

function getApiBaseUrl() {
  const configuredUrl = import.meta.env.VITE_API_BASE_URL
  return (configuredUrl || DEFAULT_API_BASE_URL).replace(/\/+$/, '')
}

function validateHealthPayload(payload) {
  if (
    !payload ||
    payload.ok !== true ||
    typeof payload.service !== 'string' ||
    typeof payload.environment !== 'string'
  ) {
    throw new Error('Backend health response had an unexpected shape.')
  }

  return payload
}

export async function checkBackendHealth() {
  let response

  try {
    response = await fetch(`${getApiBaseUrl()}/health`, {
      headers: {
        Accept: 'application/json',
      },
    })
  } catch {
    throw new Error('Network error while checking backend health.')
  }

  if (!response.ok) {
    throw new Error(`Backend health check failed with status ${response.status}.`)
  }

  let payload

  try {
    payload = await response.json()
  } catch {
    throw new Error('Backend health response was not valid JSON.')
  }

  return validateHealthPayload(payload)
}

async function readJson(response, fallbackMessage) {
  let payload
  try {
    payload = await response.json()
  } catch {
    throw new Error(fallbackMessage)
  }

  if (!response.ok) {
    throw new Error(payload?.message || fallbackMessage)
  }

  return payload
}

export async function getSuggestions(prefix, ranking = 'overall', signal) {
  const params = new URLSearchParams({ q: prefix, ranking })
  let response
  try {
    response = await fetch(`${getApiBaseUrl()}/suggest?${params}`, {
      headers: { Accept: 'application/json' },
      signal,
    })
  } catch (error) {
    if (error?.name === 'AbortError') {
      throw error
    }
    throw new Error('Unable to load suggestions.')
  }

  return readJson(response, 'Suggestion response was not valid JSON.')
}

export async function submitSearch(query) {
  let response
  try {
    response = await fetch(`${getApiBaseUrl()}/search`, {
      method: 'POST',
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ query }),
    })
  } catch {
    throw new Error('Unable to submit search.')
  }

  return readJson(response, 'Search response was not valid JSON.')
}

export async function getTrending(limit = 10, signal) {
  const params = new URLSearchParams({ limit: String(limit) })
  let response
  try {
    response = await fetch(`${getApiBaseUrl()}/trending?${params}`, {
      headers: { Accept: 'application/json' },
      signal,
    })
  } catch (error) {
    if (error?.name === 'AbortError') {
      throw error
    }
    throw new Error('Unable to load trending queries.')
  }

  return readJson(response, 'Trending response was not valid JSON.')
}

export async function getMetrics(signal) {
  let response
  try {
    response = await fetch(`${getApiBaseUrl()}/metrics`, {
      headers: { Accept: 'application/json' },
      signal,
    })
  } catch (error) {
    if (error?.name === 'AbortError') {
      throw error
    }
    throw new Error('Unable to load metrics.')
  }

  return readJson(response, 'Metrics response was not valid JSON.')
}
