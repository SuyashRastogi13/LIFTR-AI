// Error tracking with Sentry. The backend tells us the DSN (public by design:
// it only lets a browser send reports). With no DSN, nothing loads at all, and
// the Sentry code is a separate file that is only downloaded when it's needed.
export function startErrorTracking() {
  if (!import.meta.env.PROD) return
  fetch('/api/public/config')
    .then((res) => (res.ok ? res.json() : null))
    .then(async (config) => {
      if (!config?.sentryDsn) return
      const Sentry = await import('@sentry/browser')
      Sentry.init({
        dsn: config.sentryDsn,
        environment: config.environment || 'prod',
        sendDefaultPii: false, // no IP addresses or cookies
        tracesSampleRate: 0, // errors only, so the free quota lasts
        // Strip the reset token from links like /reset-password?token=...
        beforeSend(event) {
          if (event.request?.url) event.request.url = event.request.url.split('?')[0]
          return event
        },
      })
    })
    .catch(() => {})
}
