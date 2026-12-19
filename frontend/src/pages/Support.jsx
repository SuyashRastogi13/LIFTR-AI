import { Check, Coffee, Copy, CreditCard, Heart, Smartphone } from 'lucide-react'
import QRCode from 'qrcode'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Logo from '../components/Logo'
import ThemeToggle from '../components/ThemeToggle'
import { Card, CardTitle, IconTile, LoadingSpinner } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { useSupportOptions } from '../hooks/supportOptions'

const AMOUNTS = [49, 99, 199, 499]

/** upi://pay link that every Indian UPI app understands. No amount = the payer types one. */
function upiLink(id, name, amount) {
  // The UPI ID goes in as it is (the server only allows letters, digits, . _ - and one @):
  // some UPI apps don't accept an encoded "@".
  let link = `upi://pay?pa=${id}`
  if (name) link += `&pn=${encodeURIComponent(name)}`
  if (amount) link += `&am=${amount.toFixed(2)}`
  return `${link}&cu=INR&tn=${encodeURIComponent('Support LIFTR AI')}`
}

function UpiCard({ id, name }) {
  const [amount, setAmount] = useState(99)
  const [qr, setQr] = useState('')
  const [copied, setCopied] = useState(false)
  const link = upiLink(id, name, amount)

  useEffect(() => {
    let alive = true
    QRCode.toDataURL(link, { width: 480, margin: 1, errorCorrectionLevel: 'M' })
      .then((url) => { if (alive) setQr(url) })
      .catch(() => { if (alive) setQr('') })
    return () => { alive = false }
  }, [link])

  const copy = async () => {
    try { await navigator.clipboard.writeText(id); setCopied(true); setTimeout(() => setCopied(false), 2000) } catch { /* the ID is shown, so it can be copied by hand */ }
  }

  return (
    <Card accent="brand">
      <CardTitle icon={Smartphone} tone="brand" title="UPI (India)" subtitle="Google Pay, PhonePe, Paytm, BHIM or any bank app. Goes straight to the bank account." />
      <div className="flex flex-wrap gap-2" role="radiogroup" aria-label="Amount">
        {AMOUNTS.map((a) => (
          <button key={a} type="button" role="radio" aria-checked={amount === a} onClick={() => setAmount(a)}
            className={`rounded-full border px-3.5 py-1.5 text-sm font-medium ${amount === a ? 'border-brand-400 bg-brand-400/10 text-brand-400' : 'border-ink-600 text-ink-300 hover:border-ink-400'}`}>₹{a}</button>
        ))}
        <button type="button" role="radio" aria-checked={amount === null} onClick={() => setAmount(null)}
          className={`rounded-full border px-3.5 py-1.5 text-sm font-medium ${amount === null ? 'border-brand-400 bg-brand-400/10 text-brand-400' : 'border-ink-600 text-ink-300 hover:border-ink-400'}`}>Any amount</button>
      </div>
      <div className="mt-5 flex flex-col items-center gap-5 sm:flex-row sm:items-start">
        {qr ? <img src={qr} alt={`UPI QR code to pay ${amount ? `₹${amount}` : 'any amount'} to ${id}`} className="h-48 w-48 rounded-xl border border-ink-700 bg-white p-2" />
          : <div className="grid h-48 w-48 place-items-center"><LoadingSpinner label="" /></div>}
        <div className="flex-1 space-y-3 text-sm">
          <p className="text-ink-300">On a computer, scan the code with your phone’s UPI app. On a phone, tap the button.</p>
          <a href={link} className="inline-flex h-10 items-center gap-2 rounded-xl bg-brand-400 px-4 font-medium text-white hover:bg-brand-300 dark:text-ink-950">
            <Smartphone className="h-4 w-4" />Pay {amount ? `₹${amount}` : ''} with a UPI app
          </a>
          <div className="flex items-center gap-2">
            <span className="text-ink-400">UPI ID</span>
            <code className="rounded-lg bg-ink-800 px-2 py-1 text-ink-100">{id}</code>
            <button type="button" onClick={copy} className="rounded-lg p-1.5 text-ink-300 hover:bg-ink-700 hover:text-ink-100" aria-label="Copy UPI ID">
              {copied ? <Check className="h-4 w-4 text-brand-400" /> : <Copy className="h-4 w-4" />}
            </button>
          </div>
          {name && <p className="text-xs text-ink-400">Your app should show the name “{name}” before you pay.</p>}
        </div>
      </div>
    </Card>
  )
}

/** "Support LIFTR AI": links out to UPI, Stripe and Buy Me a Coffee. Only the options the owner set up are shown. */
export default function Support() {
  const options = useSupportOptions()
  const { user } = useAuth()

  return (
    <div className="min-h-screen">
      <header className="mx-auto flex max-w-3xl items-center justify-between px-6 py-6">
        <Link to={user ? '/dashboard' : '/'} aria-label="LIFTR AI home"><Logo /></Link>
        <ThemeToggle />
      </header>
      <main className="mx-auto max-w-3xl px-6 pb-16">
        <div className="flex items-center gap-4">
          <IconTile icon={Heart} tone="energy" size="lg" />
          <div>
            <h1 className="font-display text-3xl font-bold tracking-tight">Support LIFTR AI</h1>
            <p className="mt-1 text-ink-300">LIFTR AI is free and built by a student. If it helps you, a small tip keeps the server and the AI coach running.</p>
          </div>
        </div>

        {!options ? <LoadingSpinner className="mt-10" /> : !options.enabled ? (
          <Card className="mt-8 p-6 text-sm text-ink-300">Support options aren’t set up yet. Thanks for wanting to help!</Card>
        ) : (
          <div className="mt-8 space-y-5">
            {options.upiId && <UpiCard id={options.upiId} name={options.upiName} />}
            {(options.stripeUrl || options.coffeeUrl) && (
              <div className="grid gap-5 sm:grid-cols-2">
                {options.stripeUrl && (
                  <Card accent="train">
                    <CardTitle icon={CreditCard} tone="train" title="Card, from any country" subtitle="Visa, Mastercard, Apple Pay or Google Pay, on Stripe’s secure page." />
                    <a href={options.stripeUrl} target="_blank" rel="noopener noreferrer"
                      className="inline-flex h-10 items-center gap-2 rounded-xl border border-ink-600 px-4 text-sm font-medium hover:border-train hover:text-train">
                      <CreditCard className="h-4 w-4" />Pay by card
                    </a>
                  </Card>
                )}
                {options.coffeeUrl && (
                  <Card accent="energy">
                    <CardTitle icon={Coffee} tone="energy" title="Buy me a coffee" subtitle="A one-off coffee, with an optional message." />
                    <a href={options.coffeeUrl} target="_blank" rel="noopener noreferrer"
                      className="inline-flex h-10 items-center gap-2 rounded-xl border border-ink-600 px-4 text-sm font-medium hover:border-energy hover:text-energy">
                      <Coffee className="h-4 w-4" />Buy a coffee
                    </a>
                  </Card>
                )}
              </div>
            )}
            <p className="text-xs text-ink-400">
              Payments happen in your UPI app, on Stripe or on Buy Me a Coffee. LIFTR AI never sees your card or bank details. Tips are voluntary and don’t unlock anything: every feature is free for everyone.
            </p>
          </div>
        )}
      </main>
    </div>
  )
}
