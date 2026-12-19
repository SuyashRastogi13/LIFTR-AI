import { Award, Dumbbell, Flame, Trophy } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import api, { errorMessage } from '../api/client'
import { shareApi } from '../api/endpoints'
import Logo from '../components/Logo'
import ThemeToggle from '../components/ThemeToggle'
import { Card, IconTile, LoadingSpinner } from '../components/ui'
import { num } from '../utils/format'

/** The public page behind a "Share my progress" link. */
export default function SharedProgress() {
  const { slug } = useParams()
  const [card, setCard] = useState(null)
  const [error, setError] = useState('')
  const loaded = useRef('')

  useEffect(() => {
    if (loaded.current === slug) return // count one view, even in React's dev double-run
    loaded.current = slug
    shareApi.view(slug).then(setCard).catch((e) => setError(errorMessage(e)))
  }, [slug])

  const stats = card && [
    { icon: Flame, tone: 'energy', value: `${card.dayStreak} ${card.dayStreak === 1 ? 'day' : 'days'}`, label: `streak (best ${card.bestStreak})` },
    { icon: Dumbbell, tone: 'train', value: num(card.workouts), label: card.workouts === 1 ? 'workout logged' : 'workouts logged' },
    { icon: Trophy, tone: 'water', value: num(card.records), label: 'personal records' },
    { icon: Award, tone: 'weight', value: `${card.badgesEarned}/${card.badgesTotal}`, label: 'badges earned' },
  ]

  return (
    <div className="min-h-screen">
      <header className="mx-auto flex max-w-4xl items-center justify-between px-6 py-6">
        <Link to="/"><Logo /></Link>
        <ThemeToggle />
      </header>
      <main className="mx-auto max-w-4xl px-6 pb-16">
        {error ? (
          <Card className="p-8 text-center">
            <h1 className="font-display text-2xl font-bold">This card isn’t here</h1>
            <p className="mt-2 text-sm text-ink-300">{error}</p>
            <Link to="/" className="mt-6 inline-block font-medium text-brand-400 hover:underline">See what LIFTR AI does</Link>
          </Card>
        ) : !card ? <LoadingSpinner /> : (
          <>
            <h1 className="font-display text-3xl font-bold tracking-tight">{card.heading}</h1>
            <p className="mt-1 text-ink-300">
              Level {card.level}, {card.levelTitle}, with {num(card.xp)} XP · shared {new Date(card.createdAt).toLocaleDateString(undefined, { day: 'numeric', month: 'long', year: 'numeric' })}
            </p>
            <img src={`${api.defaults.baseURL ?? ''}${card.imageUrl}`} alt={`Level ${card.level} progress card`}
              className="stack mt-6 aspect-[1200/630] w-full rounded-2xl border border-ink-700" />
            <div className="mt-6 grid grid-cols-2 gap-3 md:grid-cols-4">
              {stats.map((s) => (
                <Card key={s.label} className="flex items-center gap-3 p-4">
                  <IconTile icon={s.icon} tone={s.tone} size="md" />
                  <div>
                    <p className="font-display text-lg font-semibold leading-tight">{s.value}</p>
                    <p className="text-xs text-ink-400">{s.label}</p>
                  </div>
                </Card>
              ))}
            </div>
            <Card accent="brand" className="mt-8 flex flex-col items-start gap-4 p-6 sm:flex-row sm:items-center sm:justify-between">
              <div>
                <p className="font-display text-lg font-semibold">Track your own training</p>
                <p className="text-sm text-ink-300">Food, workouts, water and weight in one place, with XP, badges and an AI coach. Free.</p>
              </div>
              <Link to="/register" className="inline-flex h-10 shrink-0 items-center rounded-xl bg-brand-400 px-4 text-sm font-medium text-white hover:bg-brand-300 dark:text-ink-950">Create a free account</Link>
            </Card>
          </>
        )}
      </main>
    </div>
  )
}
