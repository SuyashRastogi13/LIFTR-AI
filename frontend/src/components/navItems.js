import { Award, Bot, Heart, Lightbulb, CalendarRange, ChefHat, Droplets, Dumbbell, LayoutDashboard, Settings, ShieldCheck, TrendingUp, Utensils } from 'lucide-react'

export const navItems = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/nutrition', label: 'Nutrition', icon: Utensils },
  { to: '/meals', label: 'Meal ideas', icon: ChefHat },
  { to: '/workouts', label: 'Workouts', icon: Dumbbell },
  { to: '/plans', label: 'Plans', icon: CalendarRange },
  { to: '/hydration', label: 'Hydration', icon: Droplets },
  { to: '/progress', label: 'Progress', icon: TrendingUp },
  { to: '/achievements', label: 'Achievements', icon: Award },
  { to: '/coach', label: 'AI Coach', icon: Bot },
  { to: '/suggestions', label: 'Suggestions', icon: Lightbulb },
  { to: '/support', label: 'Support LIFTR', icon: Heart, supportOnly: true },
  { to: '/settings', label: 'Settings', icon: Settings },
  // Only shown to admins (see Sidebar); the backend checks the role as well.
  { to: '/admin', label: 'Admin', icon: ShieldCheck, adminOnly: true },
]
