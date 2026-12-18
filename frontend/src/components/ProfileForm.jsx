import { useState } from 'react'
import { errorMessage, fieldErrors } from '../api/client'
import { Button, ErrorMessage, Field, Input, Select, Textarea } from './ui'

export const GOALS = [
  { value: 'WEIGHT_LOSS', label: 'Weight loss' },
  { value: 'WEIGHT_GAIN', label: 'Weight gain' },
  { value: 'MUSCLE_BUILDING', label: 'Muscle building' },
  { value: 'RECOMPOSITION', label: 'Body recomposition' },
  { value: 'GENERAL_FITNESS', label: 'General fitness' },
]
export const ACTIVITY = [
  { value: 'SEDENTARY', label: 'Sedentary (desk job, little exercise)' },
  { value: 'LIGHTLY_ACTIVE', label: 'Lightly active (1–3 days a week)' },
  { value: 'MODERATELY_ACTIVE', label: 'Moderately active (3–5 days a week)' },
  { value: 'VERY_ACTIVE', label: 'Very active (6–7 days a week)' },
  { value: 'EXTREMELY_ACTIVE', label: 'Extremely active (physical job + training)' },
]
const EXPERIENCE = [
  { value: 'BEGINNER', label: 'Beginner (under 6 months)' },
  { value: 'INTERMEDIATE', label: 'Intermediate (6 months – 2 years)' },
  { value: 'ADVANCED', label: 'Advanced (2+ years)' },
]
const DIET = [
  { value: 'NONE', label: 'No preference' },
  { value: 'VEGETARIAN', label: 'Vegetarian' },
  { value: 'EGGETARIAN', label: 'Eggetarian' },
  { value: 'VEGAN', label: 'Vegan' },
  { value: 'PESCATARIAN', label: 'Pescatarian' },
]

const EMPTY = {
  fullName: '', age: '', heightCm: '', weightKg: '', sex: 'MALE', goal: 'GENERAL_FITNESS',
  activityLevel: 'MODERATELY_ACTIVE', experience: 'BEGINNER', workoutDays: 3, dietaryPreference: 'NONE', dietaryRestrictions: '',
}

/** Shared by onboarding and settings. `onSave` gets the form values and must return a promise. */
export default function ProfileForm({ initial, onSave, submitLabel = 'Save' }) {
  const [form, setForm] = useState({ ...EMPTY, ...initial, dietaryRestrictions: initial?.dietaryRestrictions ?? '' })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const set = (key) => (e) => { const v = e.target.value; setForm((f) => ({ ...f, [key]: v })) }

  const onSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    setError('')
    try {
      await onSave({
        ...form,
        age: Number(form.age), heightCm: Number(form.heightCm), weightKg: Number(form.weightKg),
        workoutDays: Number(form.workoutDays),
      })
    } catch (err) {
      setErrors(fieldErrors(err))
      setError(errorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={onSubmit} className="space-y-5" noValidate>
      <ErrorMessage message={error} />
      <Field label="Full name" error={errors.fullName}><Input value={form.fullName} onChange={set('fullName')} /></Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Age" error={errors.age}><Input type="number" inputMode="numeric" min="13" max="100" value={form.age} onChange={set('age')} /></Field>
        <Field label="Sex" hint="Used by the BMR equation." error={errors.sex}>
          <Select value={form.sex} onChange={set('sex')} options={[{ value: 'MALE', label: 'Male' }, { value: 'FEMALE', label: 'Female' }]} />
        </Field>
        <Field label="Height (cm)" error={errors.heightCm}><Input type="number" inputMode="decimal" step="0.1" value={form.heightCm} onChange={set('heightCm')} /></Field>
        <Field label="Current weight (kg)" error={errors.weightKg}><Input type="number" inputMode="decimal" step="0.1" value={form.weightKg} onChange={set('weightKg')} /></Field>
      </div>
      <Field label="Main goal" error={errors.goal}><Select value={form.goal} onChange={set('goal')} options={GOALS} /></Field>
      <Field label="Activity level" error={errors.activityLevel}><Select value={form.activityLevel} onChange={set('activityLevel')} options={ACTIVITY} /></Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Training experience" error={errors.experience}><Select value={form.experience} onChange={set('experience')} options={EXPERIENCE} /></Field>
        <Field label="Workout days per week" error={errors.workoutDays}>
          <Select value={form.workoutDays} onChange={set('workoutDays')} options={[1, 2, 3, 4, 5, 6, 7].map((n) => ({ value: n, label: `${n} day${n > 1 ? 's' : ''}` }))} />
        </Field>
      </div>
      <Field label="Dietary preference" error={errors.dietaryPreference}><Select value={form.dietaryPreference} onChange={set('dietaryPreference')} options={DIET} /></Field>
      <Field label="Dietary restrictions (optional)" hint="Allergies or foods you avoid, e.g. lactose, peanuts." error={errors.dietaryRestrictions}>
        <Textarea rows={2} maxLength={500} value={form.dietaryRestrictions} onChange={set('dietaryRestrictions')} />
      </Field>
      <Button type="submit" size="lg" className="w-full sm:w-auto" loading={saving}>{submitLabel}</Button>
    </form>
  )
}
