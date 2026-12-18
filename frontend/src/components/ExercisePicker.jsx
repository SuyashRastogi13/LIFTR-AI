import { useEffect, useState } from 'react'
import { workoutApi } from '../api/endpoints'
import { titleCase } from '../utils/format'

let cache = null    // the library rarely changes, so load it once per page visit
let pending = null  // shared request, so 20 pickers on one plan make 1 API call, not 20

const loadExercises = () => {
  pending ??= workoutApi.exercises()
    .then((list) => { cache = list; return list })
    .catch((err) => { pending = null; throw err })
  return pending
}

/** A <select> of all library exercises, grouped by muscle group. */
export default function ExercisePicker({ value, onChange, className = '' }) {
  const [exercises, setExercises] = useState(cache ?? [])

  useEffect(() => {
    if (cache) return
    loadExercises().then(setExercises).catch(() => {})
  }, [])

  const groups = [...new Set(exercises.map((e) => e.muscleGroup))]
  return (
    <select value={value ?? ''} onChange={(e) => onChange(Number(e.target.value), exercises.find((x) => x.id === Number(e.target.value)))}
      className={`h-10 w-full rounded-xl border border-ink-600 bg-ink-800 px-3 text-sm focus:border-brand-400 focus:outline-none ${className}`}>
      <option value="" disabled>Choose exercise…</option>
      {groups.map((g) => (
        <optgroup key={g} label={titleCase(g)}>
          {exercises.filter((e) => e.muscleGroup === g).map((e) => <option key={e.id} value={e.id}>{e.name}</option>)}
        </optgroup>
      ))}
    </select>
  )
}
