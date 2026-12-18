import { useEffect, useState } from 'react'
import api from './api/client'

// Temporary start screen: proves the frontend can reach the backend.
// Replaced by the router and real pages in the frontend phase.
export default function App() {
  const [status, setStatus] = useState('checking')

  useEffect(() => {
    api.get('/actuator/health')
      .then((res) => setStatus(res.data.status === 'UP' ? 'up' : 'down'))
      .catch(() => setStatus('down'))
  }, [])

  const label = { checking: 'Checking backend…', up: 'Backend is running', down: 'Backend not reachable' }[status]
  const dot = { checking: 'bg-ink-400', up: 'bg-lime-400', down: 'bg-red-500' }[status]

  return (
    <main className="min-h-screen grid place-items-center px-6">
      <div className="text-center">
        <h1 className="font-display text-5xl font-bold tracking-tight">
          LIFTR <span className="text-lime-400">AI</span>
        </h1>
        <p className="mt-3 text-ink-300">Your AI fitness and lifestyle coach.</p>
        <div className="mt-8 inline-flex items-center gap-2 rounded-full border border-ink-600 bg-ink-800 px-4 py-2 text-sm">
          <span className={`h-2 w-2 rounded-full ${dot}`} />
          {label}
        </div>
      </div>
    </main>
  )
}
