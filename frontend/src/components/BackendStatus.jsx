import React from 'react'
import { useEffect, useState } from 'react'

import { checkBackendHealth } from '../api/client'

function getSafeErrorMessage(error) {
  if (error instanceof Error && error.message) {
    return error.message
  }

  return 'Unable to check backend health.'
}

function BackendStatus() {
  const [state, setState] = useState({
    status: 'checking',
    service: '',
    error: '',
  })

  useEffect(() => {
    let isMounted = true

    checkBackendHealth()
      .then((health) => {
        if (!isMounted) {
          return
        }

        setState({
          status: 'online',
          service: health.service,
          error: '',
        })
      })
      .catch((error) => {
        if (!isMounted) {
          return
        }

        setState({
          status: 'offline',
          service: '',
          error: getSafeErrorMessage(error),
        })
      })

    return () => {
      isMounted = false
    }
  }, [])

  if (state.status === 'checking') {
    return (
      <section className="status-card status-card--checking" aria-live="polite">
        <h2>Checking backend...</h2>
      </section>
    )
  }

  if (state.status === 'online') {
    return (
      <section className="status-card status-card--online" aria-live="polite">
        <h2>Backend online</h2>
        <p>{state.service}</p>
      </section>
    )
  }

  return (
    <section className="status-card status-card--offline" aria-live="polite">
      <h2>Backend unavailable</h2>
      <p>{state.error}</p>
    </section>
  )
}

export default BackendStatus
