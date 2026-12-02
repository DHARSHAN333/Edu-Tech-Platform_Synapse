import { format, formatDistanceToNow, isPast, parseISO } from 'date-fns'

export const formatDate = (date) => {
  if (!date) return '—'
  try { return format(typeof date === 'string' ? parseISO(date) : date, 'MMM d, yyyy') }
  catch { return '—' }
}

export const formatDateTime = (date) => {
  if (!date) return '—'
  try { return format(typeof date === 'string' ? parseISO(date) : date, 'MMM d, yyyy h:mm a') }
  catch { return '—' }
}

export const timeAgo = (date) => {
  if (!date) return '—'
  try { return formatDistanceToNow(typeof date === 'string' ? parseISO(date) : date, { addSuffix: true }) }
  catch { return '—' }
}

export const isDeadlinePassed = (date) => {
  if (!date) return false
  try { return isPast(typeof date === 'string' ? parseISO(date) : date) }
  catch { return false }
}

export const formatSeconds = (seconds) => {
  if (!seconds) return '0:00'
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return `${m}:${String(s).padStart(2, '0')}`
}

export const getInitials = (firstName, lastName) => {
  return `${(firstName?.[0] || '').toUpperCase()}${(lastName?.[0] || '').toUpperCase()}`
}

export const truncate = (str, n = 80) =>
  str && str.length > n ? str.slice(0, n) + '…' : str

export const scoreColor = (score) => {
  if (score >= 80) return 'text-emerald-600'
  if (score >= 60) return 'text-amber-600'
  return 'text-rose-600'
}

export const scoreBg = (score) => {
  if (score >= 80) return 'bg-emerald-100 text-emerald-700'
  if (score >= 60) return 'bg-amber-100 text-amber-700'
  return 'bg-rose-100 text-rose-700'
}

export const getGreeting = () => {
  const hour = new Date().getHours()
  if (hour < 12) return 'Good Morning'
  if (hour < 17) return 'Good Afternoon'
  return 'Good Evening'
}

// Currency formatting — defaults to Indian Rupee.
export const formatCurrency = (amount, currency = 'INR') => {
  const value = Number(amount ?? 0)
  try {
    return new Intl.NumberFormat('en-IN', { style: 'currency', currency }).format(value)
  } catch {
    return `₹${value.toFixed(2)}`
  }
}

// Generic sort for list pages. dir is 'asc' | 'desc'. Handles numbers, dates, and strings.
export const sortItems = (arr, key, dir = 'asc') => {
  if (!key || !Array.isArray(arr)) return arr
  const sign = dir === 'desc' ? -1 : 1
  return [...arr].sort((a, b) => {
    const av = a?.[key]
    const bv = b?.[key]
    if (av == null && bv == null) return 0
    if (av == null) return 1
    if (bv == null) return -1
    if (typeof av === 'number' && typeof bv === 'number') return (av - bv) * sign
    const ad = Date.parse(av)
    const bd = Date.parse(bv)
    if (!Number.isNaN(ad) && !Number.isNaN(bd)) return (ad - bd) * sign
    return String(av).localeCompare(String(bv)) * sign
  })
}

// True when `end` is strictly after `start`. Accepts Date-parsable strings or "HH:mm" times.
export const isEndAfterStart = (start, end) => {
  if (!start || !end) return true // let "required" checks handle emptiness
  const isTime = /^\d{1,2}:\d{2}/.test(start) && /^\d{1,2}:\d{2}/.test(end)
  if (isTime) return end > start
  const s = Date.parse(start)
  const e = Date.parse(end)
  if (Number.isNaN(s) || Number.isNaN(e)) return true
  return e > s
}

