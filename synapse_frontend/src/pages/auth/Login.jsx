import { useState } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { GraduationCap, Mail, Lock, Eye, EyeOff, ArrowRight } from 'lucide-react'

const ROLE_HOME = {
  STUDENT: '/student/dashboard',
  INSTRUCTOR: '/instructor/dashboard',
  COORDINATOR: '/coordinator/dashboard',
  ADMIN: '/admin/dashboard',
}

export default function Login() {
  const { login, loading } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ email: '', password: '' })
  const [showPw, setShowPw] = useState(false)
  const [error, setError] = useState('')

  const handle = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    try {
      const user = await login(form.email, form.password)
      navigate(ROLE_HOME[user.role] || '/')
    } catch (err) {
      setError(err?.response?.data?.message || 'Invalid email or password')
    }
  }

  return (
    <div className="min-h-screen flex bg-white">
      {/* Left panel — form */}
      <div className="flex-1 flex items-center justify-center p-6 sm:p-12">
        <div className="w-full max-w-sm">
          {/* Brand */}
          <div className="flex items-center gap-2.5 mb-12">
            <div className="w-9 h-9 bg-gradient-to-br from-pink-500 to-rose-500 rounded-xl flex items-center justify-center">
              <GraduationCap size={20} className="text-white" />
            </div>
            <span className="text-lg font-bold text-pink-600">Synapse</span>
          </div>

          <p className="text-sm text-slate-500">Welcome back !!!</p>
          <h1 className="text-4xl font-bold text-slate-900 mt-1 mb-8">Log In</h1>

          {error && (
            <div className="flex items-center gap-2 bg-rose-50 border border-rose-200 text-rose-700 text-sm px-4 py-3 rounded-xl mb-5">
              <span className="w-5 h-5 bg-rose-500 text-white rounded-full flex items-center justify-center text-xs font-bold flex-shrink-0">!</span>
              {error}
            </div>
          )}

          <form onSubmit={submit} className="space-y-5">
            {/* Email */}
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1.5">Email</label>
              <div className="relative">
                <Mail size={18} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  name="email"
                  type="email"
                  required
                  value={form.email}
                  onChange={handle}
                  placeholder="login@gmail.com"
                  className="w-full pl-11 pr-4 py-3 rounded-xl bg-sky-50 border border-transparent text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:bg-white focus:border-pink-400 focus:ring-2 focus:ring-pink-100 transition-all"
                />
              </div>
            </div>

            {/* Password */}
            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="block text-sm font-medium text-slate-700">Password</label>
                <Link to="/forgot-password" className="text-xs text-slate-400 hover:text-pink-600 font-medium">
                  Forgot Password ?
                </Link>
              </div>
              <div className="relative">
                <Lock size={18} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  name="password"
                  type={showPw ? 'text' : 'password'}
                  required
                  value={form.password}
                  onChange={handle}
                  placeholder="••••••••••••"
                  className="w-full pl-11 pr-11 py-3 rounded-xl bg-sky-50 border border-transparent text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:bg-white focus:border-pink-400 focus:ring-2 focus:ring-pink-100 transition-all"
                />
                <button
                  type="button"
                  onClick={() => setShowPw(!showPw)}
                  className="absolute right-3.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-pink-600"
                >
                  {showPw ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            </div>

            {/* Submit */}
            <div className="pt-2 flex justify-center">
              <button
                type="submit"
                disabled={loading}
                className="inline-flex items-center justify-center gap-2 px-10 py-3 rounded-full bg-gradient-to-r from-pink-500 to-rose-500 text-white font-semibold text-sm shadow-lg shadow-pink-500/30 hover:shadow-pink-500/40 hover:-translate-y-0.5 transition-all disabled:opacity-60 disabled:cursor-not-allowed disabled:translate-y-0"
              >
                {loading ? (
                  <>
                    <span className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                    Signing in…
                  </>
                ) : (
                  <>
                    LOGIN <ArrowRight size={16} />
                  </>
                )}
              </button>
            </div>
          </form>
        </div>
      </div>

      {/* Right panel — illustration */}
      <div className="hidden lg:flex lg:w-1/2 relative bg-sky-100 items-center justify-center overflow-hidden">
        {/* soft backdrop shape */}
        <div className="absolute right-0 top-0 h-full w-3/4 bg-sky-50 rounded-l-[80px]" />
        <div className="absolute top-16 left-16 w-24 h-24 rounded-full bg-white/40" />
        <div className="absolute bottom-24 right-24 w-16 h-16 rounded-full bg-white/40" />

        <div className="relative z-10 flex flex-col items-center text-center px-12">
          <Illustration />
          <h2 className="mt-10 text-2xl font-bold text-slate-800">Learn. Track. Grow.</h2>
          <p className="mt-2 text-sm text-slate-500 max-w-xs leading-relaxed">
            Your courses, assignments, and progress — all in one modern dashboard.
          </p>
        </div>
      </div>
    </div>
  )
}

/* Friendly flat illustration — person at a desk with a plant */
function Illustration() {
  return (
    <svg width="320" height="280" viewBox="0 0 320 280" fill="none" xmlns="http://www.w3.org/2000/svg">
      {/* floor */}
      <ellipse cx="160" cy="248" rx="120" ry="14" fill="#bae0f3" />

      {/* plant pot */}
      <path d="M232 248l6-44h34l6 44z" fill="#e8835a" />
      <path d="M255 204c-2-26 8-40 22-48-6 16-6 32-2 48z" fill="#34a853" />
      <path d="M255 206c-12-20-28-24-44-22 14 8 24 22 30 40z" fill="#1e8e3e" />
      <path d="M255 208c10-22 26-28 42-28-14 10-22 26-26 46z" fill="#34a853" />

      {/* chair */}
      <rect x="78" y="150" width="86" height="60" rx="18" fill="#f4a3b8" />
      <rect x="120" y="210" width="10" height="40" rx="4" fill="#7a5c4f" />

      {/* body */}
      <path d="M104 150c-6-34 8-58 32-58s36 24 30 58z" fill="#f6c9a0" />
      <rect x="100" y="142" width="72" height="56" rx="22" fill="#ffd24d" />
      {/* legs */}
      <path d="M112 196l-6 48h16l8-44z" fill="#4f6bed" />
      <path d="M150 196l10 30 20 8-4-14-12-26z" fill="#3f55c9" />
      <ellipse cx="116" cy="248" rx="12" ry="6" fill="#2f3b66" />
      <ellipse cx="184" cy="246" rx="12" ry="6" fill="#2f3b66" />

      {/* head + hair */}
      <circle cx="138" cy="78" r="24" fill="#f6c9a0" />
      <path d="M114 76c-2-26 14-40 26-40 16 0 28 12 26 34-8-12-16-16-26-16-6 8-14 14-26 22z" fill="#e8835a" />
      <path d="M114 76c-6 14-8 30-2 44 4-14 4-26 2-44z" fill="#e8835a" />

      {/* arm to laptop */}
      <path d="M150 150c20 2 34 12 40 26l-12 8c-8-12-18-18-34-20z" fill="#ffd24d" />

      {/* laptop */}
      <rect x="176" y="178" width="62" height="40" rx="5" fill="#5f6368" />
      <rect x="182" y="184" width="50" height="28" rx="3" fill="#aecbfa" />
      <rect x="170" y="216" width="74" height="8" rx="4" fill="#3c4043" />
    </svg>
  )
}
