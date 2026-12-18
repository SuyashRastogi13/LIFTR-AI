import { Bot, CalendarRange, Droplets, Dumbbell, LayoutDashboard, Settings, TrendingUp, Utensils } from 'lucide-react'

export const navItems = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/nutrition', label: 'Nutrition', icon: Utensils },
  { to: '/workouts', label: 'Workouts', icon: Dumbbell },
  { to: '/plans', label: 'Plans', icon: CalendarRange },
  { to: '/hydration', label: 'Hydration', icon: Droplets },
  { to: '/progress', label: 'Progress', icon: TrendingUp },
  { to: '/coach', label: 'AI Coach', icon: Bot },
  { to: '/settings', label: 'Settings', icon: Settings },
]
