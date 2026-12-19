import { Save, Settings as SettingsIcon } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { errorMessage, fieldErrors, tokenStore } from '../api/client'
import { fitnessApi, userApi } from '../api/endpoints'
import { ExtensionCard, InstallCard } from '../components/InstallCard'
import ExportCard from '../components/ExportCard'
import ProfileForm from '../components/ProfileForm'
import RemindersCard from '../components/RemindersCard'
import DeleteAccountCard from '../components/DeleteAccountCard'
import WorkoutReminderCard from '../components/WorkoutReminderCard'
import { Button, Card, CardTitle, ErrorMessage, Field, Input, LoadingSpinner, PageHeader, Tabs } from '../components/ui'
import { useSearchParams } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { num } from '../utils/format'
import { SaveGuestForm } from '../components/Guest'

function Saved({ show }) {
  return show ? <span className="text-sm text-brand-400" role="status">Saved</span> : null
}

function Calculations({ calc }) {
  if (!calc) return null
  const items = [
    ['BMI', num(calc.bmi, 1), calc.bmiCategory],
    ['BMR', `${num(calc.bmr)} kcal`, 'Energy at complete rest'],
    ['TDEE', `${num(calc.tdee)} kcal`, `BMR × ${calc.activityFactor} activity factor`],
  ]
  return (
    <Card>
      <h2 className="font-display font-semibold">Your numbers</h2>
      <div className="mt-4 grid gap-3 sm:grid-cols-3">
        {items.map(([label, value, sub]) => (
          <div key={label} className="rounded-xl bg-ink-800 p-4">
            <p className="text-xs text-ink-400">{label}</p>
            <p className="mt-1 font-display text-2xl font-semibold">{value}</p>
            <p className="text-xs text-ink-300">{sub}</p>
          </div>
        ))}
      </div>
      <ul className="mt-4 list-disc space-y-1 pl-5 text-xs text-ink-400">
        {calc.notes.map((n) => <li key={n}>{n}</li>)}
      </ul>
    </Card>
  )
}

function TargetsForm({ targets, onSaved }) {
  const [form, setForm] = useState({
    calories: targets.calories, proteinG: targets.proteinG, carbsG: targets.carbsG, fatG: targets.fatG, waterMl: targets.waterMl,
  })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  const [saved, setSaved] = useState(false)

  const reset = () => setForm({ ...form, calories: targets.suggestedCalories, proteinG: targets.suggestedProteinG,
    carbsG: targets.suggestedCarbsG, fatG: targets.suggestedFatG })

  const submit = async (e) => {
    e.preventDefault()
    setErrors({}); setError(''); setSaved(false); setSaving(true)
    try {
      const body = Object.fromEntries(Object.entries(form).map(([k, v]) => [k, Number(v)]))
      onSaved(await fitnessApi.updateTargets(body))
      setSaved(true)
    } catch (err) {
      setErrors(fieldErrors(err)); setError(errorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const fields = [['calories', 'Calories (kcal)', '1200–5000'], ['proteinG', 'Protein (g)', '30–300'], ['carbsG', 'Carbs (g)', '0–800'],
    ['fatG', 'Fat (g)', '20–250'], ['waterMl', 'Water (ml)', '500–8000']]
  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <h2 className="font-display font-semibold">Daily targets</h2>
          <p className="mt-1 text-sm text-ink-300">Suggested: {num(targets.suggestedCalories)} kcal · {num(targets.suggestedProteinG)} g protein. Adjust if your weight trend says so.</p>
        </div>
        <Button variant="ghost" size="sm" onClick={reset}>Reset to suggested</Button>
      </div>
      <form onSubmit={submit} className="mt-4 space-y-4" noValidate>
        <ErrorMessage message={Object.keys(errors).length ? '' : error} />
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-5">
          {fields.map(([k, label, hint]) => (
            <Field key={k} label={label} hint={hint} error={errors[k]}>
              <Input type="number" value={form[k]} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, [k]: v })) }} />
            </Field>
          ))}
        </div>
        <div className="flex items-center gap-3"><Button type="submit" loading={saving}>Save targets</Button><Saved show={saved} /></div>
      </form>
    </Card>
  )
}

function PasswordForm() {
  const [form, setForm] = useState({ currentPassword: '', newPassword: '' })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  const [saved, setSaved] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    setErrors({}); setError(''); setSaved(false); setSaving(true)
    try {
      // Other devices are signed out; this one gets a new token so it stays signed in.
      const res = await userApi.changePassword(form)
      if (res?.token) tokenStore.set(res.token)
      setForm({ currentPassword: '', newPassword: '' })
      setSaved(true)
    } catch (err) {
      setErrors(fieldErrors(err)); setError(errorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card className="max-w-lg">
      <h2 className="font-display font-semibold">Change password</h2>
      <form onSubmit={submit} className="mt-4 space-y-4" noValidate>
        <ErrorMessage message={Object.keys(errors).length ? '' : error} />
        <Field label="Current password" error={errors.currentPassword}>
          <Input type="password" autoComplete="current-password" value={form.currentPassword} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, currentPassword: v })) }} />
        </Field>
        <Field label="New password" hint="At least 8 characters, with a letter and a number." error={errors.newPassword}>
          <Input type="password" autoComplete="new-password" value={form.newPassword} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, newPassword: v })) }} />
        </Field>
        <div className="flex items-center gap-3"><Button type="submit" loading={saving}>Update password</Button><Saved show={saved} /></div>
      </form>
    </Card>
  )
}

export default function Settings() {
  const { user, refreshUser } = useAuth()
  // The tab lives in the URL (?tab=account), so links can open a tab directly.
  const [params, setParams] = useSearchParams()
  const TABS = ['profile', 'targets', 'app', 'account']
  const tab = TABS.includes(params.get('tab')) ? params.get('tab') : 'profile'
  const setTab = (t) => setParams(t === 'profile' ? {} : { tab: t }, { replace: true })
  const [profile, setProfile] = useState(null)
  const [calc, setCalc] = useState(null)
  const [targets, setTargets] = useState(null)
  const [savedProfile, setSavedProfile] = useState(false)
  const [error, setError] = useState('')

  const load = useCallback(() => {
    setError('')
    userApi.getProfile().then(setProfile).catch((e) => setError(errorMessage(e)))
    fitnessApi.calculations().then(setCalc).catch(() => {})
    fitnessApi.targets().then(setTargets).catch(() => {})
  }, [])

  useEffect(load, [load])

  const saveProfile = async (values) => {
    setSavedProfile(false)
    const p = await userApi.saveProfile(values)
    setProfile(p)
    setSavedProfile(true)
    await refreshUser()
    fitnessApi.calculations().then(setCalc)
    fitnessApi.targets().then(setTargets)
  }

  return (
    <div className="space-y-6">
      <PageHeader icon={SettingsIcon} tone="brand" title="Settings" subtitle="Your profile, targets, app and account." />
      <Tabs value={tab} onChange={setTab} options={[{ value: 'profile', label: 'Profile' }, { value: 'targets', label: 'Targets' }, { value: 'app', label: 'App & reminders' }, { value: 'account', label: 'Account' }]} />
      <ErrorMessage message={error} onRetry={load} />

      {tab === 'profile' && (!profile ? <LoadingSpinner /> : (
        <Card className="max-w-2xl">
          <p className="mb-5 text-sm text-ink-300">Saving recalculates your calorie and macro targets from these details. <Saved show={savedProfile} /></p>
          <ProfileForm key={profile.weightKg + profile.goal} initial={profile} onSave={saveProfile} submitLabel="Save profile" />
        </Card>
      ))}

      {tab === 'targets' && (
        <div className="space-y-6">
          <Calculations calc={calc} />
          {targets ? <TargetsForm key={targets.calories + '-' + targets.waterMl} targets={targets} onSaved={setTargets} /> : <LoadingSpinner />}
        </div>
      )}

      {tab === 'app' && (
        <div className="grid max-w-4xl gap-6 md:grid-cols-2">
          <InstallCard />
          <RemindersCard />
          <WorkoutReminderCard />
          <ExtensionCard />
        </div>
      )}

      {tab === 'account' && (
        <div className="space-y-6">
          {user?.guest ? (
            <Card accent="energy">
              <CardTitle icon={Save} tone="energy" title="Save your account" subtitle="You’re in guest mode. Save it to keep your data, set a password and get emails." />
              <SaveGuestForm />
            </Card>
          ) : <PasswordForm />}
          <ExportCard />
          {!user?.guest && <DeleteAccountCard />}
        </div>
      )}
    </div>
  )
}
