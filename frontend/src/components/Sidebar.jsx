import { LogOut } from 'lucide-react'
import { NavLink } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import Logo from './Logo'
import ThemeToggle from './ThemeToggle'
import { navItems } from './navItems'
import { useSupportOptions } from '../hooks/supportOptions'

export function NavList({ onNavigate }) {
  const { user } = useAuth()
  // Hiding the Admin link is only for tidiness; the backend is what actually blocks non-admins.
  const support = useSupportOptions()
  const items = navItems.filter((i) => (!i.adminOnly || user?.role === 'ADMIN') && (!i.supportOnly || support?.enabled))
  return (
    <nav className="flex flex-col gap-1" aria-label="Main">
      {items.map(({ to, label, icon: Icon }) => (
        <NavLink key={to} to={to} onClick={onNavigate}
          className={({ isActive }) => `flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm transition-colors ${
            isActive ? 'bg-brand-400 font-medium text-white shadow-sm shadow-brand-500/20 dark:text-ink-950' : 'text-ink-300 hover:bg-ink-800 hover:text-ink-100'}`}>
          <Icon className="h-[18px] w-[18px]" aria-hidden />
          {label}
        </NavLink>
      ))}
    </nav>
  )
}

export function UserBox() {
  const { user, logout } = useAuth()
  const initials = user?.fullName?.split(' ').map((w) => w[0]).slice(0, 2).join('').toUpperCase()
  return (
    <div className="flex items-center gap-3 rounded-xl border border-ink-700 bg-ink-800 p-3">
      <div className="grid h-9 w-9 shrink-0 place-items-center rounded-lg bg-brand-400 text-sm font-bold text-ink-950">{initials}</div>
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-medium">{user?.fullName}</p>
        <p className="truncate text-xs text-ink-400">{user?.guest ? "Guest mode, not saved" : user?.email}</p>
      </div>
      <button onClick={logout} className="rounded-lg p-1.5 text-ink-300 hover:bg-ink-700 hover:text-ink-100" aria-label="Log out" title="Log out">
        <LogOut className="h-4 w-4" />
      </button>
    </div>
  )
}

/** Desktop sidebar (hidden below the lg breakpoint, where Navbar takes over). */
export default function Sidebar() {
  return (
    <aside className="sticky top-0 hidden h-screen w-64 shrink-0 flex-col border-r border-ink-700 bg-ink-900 p-4 lg:flex">
      <div className="flex items-center justify-between pb-6 pl-2 pt-2"><Logo /><ThemeToggle /></div>
      <div className="flex-1 overflow-y-auto"><NavList /></div>
      <UserBox />
    </aside>
  )
}
