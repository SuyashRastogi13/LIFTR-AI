import { Menu, X } from 'lucide-react'
import { useState } from 'react'
import Logo from './Logo'
import ThemeToggle from './ThemeToggle'
import { NavList, UserBox } from './Sidebar'

/** Mobile top bar with a slide-out menu. */
export default function Navbar() {
  const [open, setOpen] = useState(false)
  return (
    <>
      <header className="sticky top-0 z-40 flex items-center justify-between border-b border-ink-800 bg-ink-950/90 px-4 py-3 backdrop-blur lg:hidden">
        <Logo />
        <div className="flex items-center gap-1">
        <ThemeToggle />
        <button onClick={() => setOpen(true)} className="rounded-lg p-2 text-ink-300 hover:bg-ink-800" aria-label="Open menu">
          <Menu className="h-5 w-5" />
        </button>
        </div>
      </header>
      {open && (
        <div className="fixed inset-0 z-50 bg-black/40 lg:hidden" onClick={() => setOpen(false)}>
          <div className="flex h-full w-72 flex-col bg-ink-950 p-4" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center justify-between px-2 pb-6 pt-2">
              <Logo />
              <button onClick={() => setOpen(false)} className="rounded-lg p-2 text-ink-300 hover:bg-ink-800" aria-label="Close menu"><X className="h-5 w-5" /></button>
            </div>
            <div className="flex-1 overflow-y-auto"><NavList onNavigate={() => setOpen(false)} /></div>
            <UserBox />
          </div>
        </div>
      )}
    </>
  )
}
