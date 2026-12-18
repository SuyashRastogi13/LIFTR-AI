import { useMemo } from 'react'
import { useTheme } from '../context/ThemeContext'

// Recharts draws SVG and takes colours as props, so it can't read the CSS
// variables directly. This hook hands each chart the palette for the current theme.
const palettes = {
  light: {
    brand: '#10a372', sky: '#0ea5e9', amber: '#f59e0b', rose: '#f43f5e',
    energy: '#f97316', carbs: '#0ea5e9', water: '#06b6d4', weight: '#8b5cf6', train: '#6366f1',
    grid: '#e8edf1', axis: '#8a94a0',
    tooltipBg: '#ffffff', tooltipBorder: '#e3e8ec', tooltipText: '#141b24', tooltipLabel: '#6b7684',
    cursor: 'rgba(15,23,42,0.04)',
  },
  dark: {
    brand: '#34d399', sky: '#38bdf8', amber: '#fbbf24', rose: '#fb7185',
    energy: '#fb923c', carbs: '#38bdf8', water: '#22d3ee', weight: '#a78bfa', train: '#818cf8',
    grid: '#262d33', axis: '#7d8792',
    tooltipBg: '#1b2126', tooltipBorder: '#343c43', tooltipText: '#e7ebee', tooltipLabel: '#a4adb6',
    cursor: 'rgba(255,255,255,0.04)',
  },
}

// useMemo returns the same object until the theme changes, so charts don't
// see "new" props on every render and replay their animation.
export function useChart() {
  const { theme } = useTheme()
  return useMemo(() => build(palettes[theme] ?? palettes.light), [theme])
}

function build(p) {
  return {
    ...p,
    tooltip: {
      contentStyle: { background: p.tooltipBg, border: `1px solid ${p.tooltipBorder}`, borderRadius: 12, fontSize: 12, color: p.tooltipText, boxShadow: '0 4px 16px rgba(0,0,0,0.08)' },
      labelStyle: { color: p.tooltipLabel },
      itemStyle: { color: p.tooltipText },
      cursor: { fill: p.cursor },
    },
    tick: { fill: p.axis, fontSize: 12 },
  }
}
