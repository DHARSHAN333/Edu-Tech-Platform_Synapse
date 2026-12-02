import { Search } from 'lucide-react'

/**
 * Reusable search input matching the app's list-page style.
 * Usage: <SearchBar value={search} onChange={setSearch} placeholder="Search invoices…" />
 */
export default function SearchBar({ value, onChange, placeholder = 'Search…', className = '' }) {
  return (
    <div className={`relative w-full sm:max-w-xs ${className}`}>
      <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2" style={{ color: 'var(--text-muted)' }} />
      <input
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="input pl-9 w-full"
      />
    </div>
  )
}
