import { useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import api from '../api/client'

/**
 * Counts a page view on each page change, for the Admin page's visitor stats.
 * No cookies and nothing stored in the browser: the server only keeps the first
 * part of the address (like /dashboard) and a daily count.
 */
export default function VisitTracker() {
  const { pathname } = useLocation()
  useEffect(() => {
    fetch(`${api.defaults.baseURL ?? ''}/api/public/visit`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ path: pathname }),
      keepalive: true,
    }).catch(() => {})
  }, [pathname])
  return null
}
