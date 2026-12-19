import { useEffect, useState } from 'react'
import api from '../api/client'

// Loaded once per page visit: which support options the owner has set up.
let cached = null
const load = () => {
  if (!cached) {
    cached = api.get('/api/public/support').then((r) => r.data).catch(() => ({ enabled: false }))
  }
  return cached
}

/** null while loading, then { enabled, upiId, upiName, stripeUrl, coffeeUrl }. */
export function useSupportOptions() {
  const [options, setOptions] = useState(null)
  useEffect(() => {
    let alive = true
    load().then((o) => { if (alive) setOptions(o) })
    return () => { alive = false }
  }, [])
  return options
}
