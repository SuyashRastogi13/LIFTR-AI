import { Apple, Droplets, Dumbbell, Pencil, Plus, ShieldCheck, Trash2, UserPlus, Users, Utensils } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { errorMessage, fieldErrors } from '../api/client'
import { adminApi } from '../api/endpoints'
import DashboardCard from '../components/DashboardCard'
import { Button, Card, ConfirmationDialog, EmptyState, ErrorMessage, Field, Input, LoadingSpinner, Modal, PageHeader, Tabs } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { isoDate, num, shortDate } from '../utils/format'

const EMPTY_FOOD = { name: '', servingDesc: '', calories: '', proteinG: '', carbsG: '', fatG: '' }

function FoodForm({ food, onSaved }) {
  const [form, setForm] = useState(() => (food ? { ...food } : EMPTY_FOOD))
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  const set = (k) => (e) => { const v = e.target.value; setForm((f) => ({ ...f, [k]: v })) }

  const submit = async (e) => {
    e.preventDefault()
    setErrors({})
    setError('')
    const body = {
      name: form.name.trim(), servingDesc: form.servingDesc.trim(),
      calories: Number(form.calories), proteinG: Number(form.proteinG), carbsG: Number(form.carbsG), fatG: Number(form.fatG),
    }
    setSaving(true)
    try {
      onSaved(food ? await adminApi.updateFood(food.id, body) : await adminApi.createFood(body))
    } catch (err) {
      setErrors(fieldErrors(err))
      setError(errorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} className="space-y-4" noValidate>
      <ErrorMessage message={error} />
      <Field label="Name" error={errors.name}><Input value={form.name} maxLength={120} onChange={set('name')} /></Field>
      <Field label="Serving" error={errors.servingDesc} hint="e.g. 1 bowl (200 g)"><Input value={form.servingDesc} maxLength={60} onChange={set('servingDesc')} /></Field>
      <div className="grid grid-cols-2 gap-3">
        {[['calories', 'Calories (kcal)'], ['proteinG', 'Protein (g)'], ['carbsG', 'Carbs (g)'], ['fatG', 'Fat (g)']].map(([k, label]) => (
          <Field key={k} label={label} error={errors[k]}>
            <Input type="number" inputMode="decimal" step="0.1" min="0" value={form[k]} onChange={set(k)} />
          </Field>
        ))}
      </div>
      <p className="text-xs text-ink-400">Values are per serving. Changing a food doesn’t change meals people already logged.</p>
      <Button type="submit" className="w-full" loading={saving}>{food ? 'Save changes' : 'Add food'}</Button>
    </form>
  )
}

function FoodsTab() {
  const [query, setQuery] = useState('')
  const [foods, setFoods] = useState(null)
  const [error, setError] = useState('')
  const [editing, setEditing] = useState(undefined)
  const [toDelete, setToDelete] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const load = useCallback((q) => {
    setError('')
    adminApi.foods(q).then(setFoods).catch((e) => setError(errorMessage(e)))
  }, [])

  // Search as the admin types, but wait 300 ms so we don't send a request per key.
  useEffect(() => {
    const t = setTimeout(() => load(query), 300)
    return () => clearTimeout(t)
  }, [query, load])

  const confirmDelete = async () => {
    setDeleting(true)
    try {
      await adminApi.deleteFood(toDelete.id)
      setToDelete(null)
      load(query)
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setDeleting(false)
    }
  }

  return (
    <Card accent="energy" className="p-0">
      <div className="flex flex-wrap items-center justify-between gap-3 p-5 pb-3">
        <Input className="max-w-xs" placeholder="Search foods" aria-label="Search foods" value={query} onChange={(e) => setQuery(e.target.value)} />
        <Button onClick={() => setEditing(null)}><Plus className="h-4 w-4" />Add food</Button>
      </div>
      <div className="px-5"><ErrorMessage message={error} onRetry={() => load(query)} /></div>
      {!foods ? <LoadingSpinner /> : foods.length === 0 ? (
        <div className="p-5"><EmptyState icon={Apple} title="No foods match" text="Try another name, or add it." /></div>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="text-left text-xs text-ink-400">
              <tr className="border-b border-ink-700">
                <th className="px-5 py-3 font-medium">Food</th><th className="px-3 py-3 font-medium">Serving</th>
                <th className="px-3 py-3 text-right font-medium">kcal</th><th className="px-3 py-3 text-right font-medium">P</th>
                <th className="px-3 py-3 text-right font-medium">C</th><th className="px-3 py-3 text-right font-medium">F</th><th className="px-5 py-3" />
              </tr>
            </thead>
            <tbody>
              {foods.map((f) => (
                <tr key={f.id} className="border-b border-ink-800 last:border-0">
                  <td className="px-5 py-2.5 font-medium">{f.name}</td>
                  <td className="px-3 py-2.5 text-ink-300">{f.servingDesc}</td>
                  <td className="px-3 py-2.5 text-right">{num(f.calories)}</td>
                  <td className="px-3 py-2.5 text-right text-ink-300">{num(f.proteinG)}</td>
                  <td className="px-3 py-2.5 text-right text-ink-300">{num(f.carbsG)}</td>
                  <td className="px-3 py-2.5 text-right text-ink-300">{num(f.fatG)}</td>
                  <td className="whitespace-nowrap px-5 py-2.5 text-right">
                    <button onClick={() => setEditing(f)} className="rounded-lg p-1.5 text-ink-300 hover:bg-ink-700" aria-label={`Edit ${f.name}`}><Pencil className="h-4 w-4" /></button>
                    <button onClick={() => setToDelete(f)} className="rounded-lg p-1.5 text-ink-300 hover:bg-red-500/15 hover:text-red-300" aria-label={`Delete ${f.name}`}><Trash2 className="h-4 w-4" /></button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {foods.length === 100 && <p className="px-5 py-3 text-xs text-ink-400">Showing the first 100. Search to find others.</p>}
        </div>
      )}
      <Modal open={editing !== undefined} title={editing ? 'Edit food' : 'Add food'} onClose={() => setEditing(undefined)}>
        {editing !== undefined && <FoodForm key={editing?.id ?? 'new'} food={editing} onSaved={() => { setEditing(undefined); load(query) }} />}
      </Modal>
      <ConfirmationDialog open={Boolean(toDelete)} title="Delete this food?" loading={deleting}
        message={toDelete ? `${toDelete.name} will be removed from the food list. Meals already logged keep their values.` : ''}
        onConfirm={confirmDelete} onCancel={() => setToDelete(null)} />
    </Card>
  )
}

function UsersTab() {
  const { user: me } = useAuth()
  const [users, setUsers] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(null)

  const load = useCallback(() => {
    setError('')
    adminApi.users().then(setUsers).catch((e) => setError(errorMessage(e)))
  }, [])
  useEffect(load, [load])

  const changeRole = async (u) => {
    setBusy(u.id)
    try {
      const updated = await adminApi.setRole(u.id, u.role === 'ADMIN' ? 'USER' : 'ADMIN')
      setUsers((list) => list.map((x) => (x.id === updated.id ? updated : x)))
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(null)
    }
  }

  return (
    <Card accent="train" className="p-0">
      <div className="px-5 pt-5"><ErrorMessage message={error} onRetry={load} /></div>
      {!users ? <LoadingSpinner /> : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="text-left text-xs text-ink-400">
              <tr className="border-b border-ink-700">
                <th className="px-5 py-3 font-medium">Name</th><th className="px-3 py-3 font-medium">Email</th>
                <th className="px-3 py-3 font-medium">Joined</th><th className="px-3 py-3 font-medium">Profile</th>
                <th className="px-3 py-3 font-medium">Role</th><th className="px-5 py-3" />
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id} className="border-b border-ink-800 last:border-0">
                  <td className="px-5 py-2.5 font-medium">{u.fullName}</td>
                  <td className="px-3 py-2.5 text-ink-300">{u.email}</td>
                  <td className="px-3 py-2.5 text-ink-300">{shortDate(isoDate(new Date(u.createdAt)))}</td>
                  <td className="px-3 py-2.5 text-ink-300">{u.profileCompleted ? 'Done' : 'Not yet'}</td>
                  <td className="px-3 py-2.5">
                    <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${u.role === 'ADMIN' ? 'bg-train/12 text-train' : 'bg-ink-700 text-ink-300'}`}>
                      {u.role === 'ADMIN' ? 'Admin' : 'User'}
                    </span>
                  </td>
                  <td className="whitespace-nowrap px-5 py-2.5 text-right">
                    {u.id === me?.id ? <span className="text-xs text-ink-400">You</span> : (
                      <Button size="sm" variant="secondary" loading={busy === u.id} onClick={() => changeRole(u)}>
                        {u.role === 'ADMIN' ? 'Remove admin' : <><UserPlus className="h-4 w-4" />Make admin</>}
                      </Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="px-5 py-3 text-xs text-ink-400">A new admin gets access the next time they log in. Removing admin takes effect at once.</p>
        </div>
      )}
    </Card>
  )
}

export default function Admin() {
  const { user } = useAuth()
  const [tab, setTab] = useState('foods')
  const [stats, setStats] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    if (user?.role !== 'ADMIN') return
    adminApi.stats().then(setStats).catch((e) => setError(errorMessage(e)))
  }, [user])

  if (user?.role !== 'ADMIN') {
    return <EmptyState icon={ShieldCheck} title="Admins only" text="This page is for people who run this LIFTR server." />
  }

  return (
    <div className="space-y-6">
      <PageHeader icon={ShieldCheck} tone="train" title="Admin" subtitle="Manage the shared food list and who can run this app." />
      <ErrorMessage message={error} />
      {stats && (
        <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
          <DashboardCard icon={Users} tone="train" label="Users" value={num(stats.users)} sub={`${stats.newUsersLast7Days} new this week · ${stats.admins} admin${stats.admins === 1 ? '' : 's'}`} />
          <DashboardCard icon={Utensils} tone="energy" label="Meals logged" value={num(stats.foodEntries)} sub={`${num(stats.foods)} foods in the list`} />
          <DashboardCard icon={Dumbbell} tone="weight" label="Workouts logged" value={num(stats.workouts)} sub="all users" />
          <DashboardCard icon={Droplets} tone="water" label="Water entries" value={num(stats.waterEntries)} sub="all users" />
        </div>
      )}
      <Tabs value={tab} onChange={setTab} options={[{ value: 'foods', label: 'Food list' }, { value: 'users', label: 'Users' }]} />
      {tab === 'foods' ? <FoodsTab /> : <UsersTab />}
    </div>
  )
}
