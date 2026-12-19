import { Award, Bot, Compass, Droplets, Dumbbell, LayoutDashboard, Utensils } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { Button, IconTile, Modal } from './ui'

const STEPS = [
  { icon: LayoutDashboard, tone: 'brand', title: 'Your day at a glance', text: 'The green panel fills up as you log. Calories, protein and water are counted against targets made from your profile.' },
  { icon: Utensils, tone: 'energy', title: 'Log what you eat', text: 'In Nutrition, search Indian and everyday foods, or add your own. Meal ideas can suggest what to eat next.', to: '/nutrition', link: 'Open Nutrition' },
  { icon: Droplets, tone: 'water', title: 'Drink enough water', text: 'Add water in one tap on Hydration. You can turn on reminders there too.', to: '/hydration', link: 'Open Hydration' },
  { icon: Dumbbell, tone: 'train', title: 'Train with a plan', text: 'Pick a plan in Plans and press Done after each session, or log any workout in Workouts. There’s a rest timer too.', to: '/plans', link: 'Open Plans' },
  { icon: Award, tone: 'weight', title: 'Earn XP and badges', text: 'Every log earns XP. Level up, keep a daily streak, and collect badges on the Achievements page.', to: '/achievements', link: 'Open Achievements' },
  { icon: Bot, tone: 'brand', title: 'Ask the AI coach', text: 'The coach reads your own logs, so you can ask things like “How am I doing this week?”', to: '/coach', link: 'Open AI Coach' },
  { icon: Compass, tone: 'water', title: 'Lost? Ask the guide', text: 'The round button in the bottom corner tells you where anything is, any time.' },
]

const key = (userId) => `liftr.tour.${userId}`

/** A short walkthrough, shown once on the dashboard for new accounts (the first week). */
export default function WelcomeTour() {
  const { user } = useAuth()
  const [step, setStep] = useState(0)
  const [open, setOpen] = useState(() => {
    if (!user?.id || localStorage.getItem(key(user.id))) return false
    const ageDays = user.createdAt ? (Date.now() - new Date(user.createdAt).getTime()) / 86_400_000 : 0
    return ageDays < 7
  })

  const close = () => {
    localStorage.setItem(key(user.id), 'done')
    setOpen(false)
  }

  if (!open) return null
  const s = STEPS[step]
  const last = step === STEPS.length - 1
  return (
    <Modal open title={`Quick tour · ${step + 1} of ${STEPS.length}`} onClose={close}>
      <div className="flex flex-col items-center text-center">
        <IconTile icon={s.icon} tone={s.tone} size="lg" />
        <h3 className="mt-4 font-display text-xl font-semibold">{s.title}</h3>
        <p className="mt-2 text-sm leading-relaxed text-ink-300">{s.text}</p>
        {s.to && <Link to={s.to} onClick={close} className="mt-3 text-sm font-medium text-brand-400 hover:underline">{s.link}</Link>}
        <div className="mt-5 flex gap-1.5" aria-hidden>
          {STEPS.map((_, i) => <span key={i} className={`h-1.5 rounded-full transition-all ${i === step ? 'w-5 bg-brand-400' : 'w-1.5 bg-ink-600'}`} />)}
        </div>
      </div>
      <div className="mt-6 flex items-center justify-between gap-2">
        <Button variant="ghost" size="sm" onClick={close}>Skip tour</Button>
        <div className="flex gap-2">
          {step > 0 && <Button variant="secondary" size="sm" onClick={() => setStep(step - 1)}>Back</Button>}
          <Button size="sm" onClick={() => (last ? close() : setStep(step + 1))}>{last ? 'Let’s go' : 'Next'}</Button>
        </div>
      </div>
    </Modal>
  )
}
