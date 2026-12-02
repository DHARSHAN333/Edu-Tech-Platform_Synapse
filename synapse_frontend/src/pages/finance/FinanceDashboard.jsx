import { useQuery } from '@tanstack/react-query'
import { useAuth } from '../../context/AuthContext'
import { financeService } from '../../services/financeService'
import { adminService } from '../../services/adminService'
import StatCard from '../../components/dashboard/StatCard'
import { PageLoader } from '../../components/common/LoadingSpinner'
import { FileText, IndianRupee, AlertCircle, Award, Wallet, Sun, Moon, Cloud, Download } from 'lucide-react'
import { getGreeting, formatCurrency } from '../../utils/helpers'
import toast from 'react-hot-toast'

const formatMoney = (amount, currency = 'INR') => formatCurrency(amount, currency || 'INR')

// Course name is stored in the line-item description as "Course — Term".
const courseName = (inv) => {
  const desc = inv.lineItems?.[0]?.description || ''
  if (desc.includes(' — ')) return desc.split(' — ')[0].trim()
  return desc || inv.termId || '—'
}

export default function FinanceDashboard() {
  const { user } = useAuth()

  const { data: invoiceData, isLoading } = useQuery({
    queryKey: ['finance-invoices'],
    queryFn: () => financeService.getInvoices(),
  })

  const { data: paymentData } = useQuery({
    queryKey: ['finance-payments'],
    queryFn: () => financeService.getPayments(),
  })

  const { data: scholarshipData } = useQuery({
    queryKey: ['finance-scholarships'],
    queryFn: () => financeService.getScholarships(),
  })

  const { data: usersData } = useQuery({ queryKey: ['admin-users'], queryFn: () => adminService.getUsersSilent() })
  const studentMap = Object.fromEntries((usersData?.data?.data || []).map((u) => [String(u.userId), u]))
  const studentName = (id) => {
    const u = studentMap[String(id)]
    return u ? `${u.firstName} ${u.lastName}` : id
  }

  const handleDownloadSheet = async () => {
    try {
      const res = await financeService.downloadInvoiceTemplate()
      const url = URL.createObjectURL(res.data)
      const a = document.createElement('a')
      a.href = url
      a.download = 'invoice-import-data.xlsx'
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(url)
    } catch {
      toast.error('Failed to download invoice data sheet')
    }
  }

  if (isLoading) return <PageLoader />

  const invoices = invoiceData?.data?.data || []
  const payments = paymentData?.data?.data || []
  const scholarships = scholarshipData?.data?.data || []

  const totalInvoiced = invoices.reduce((sum, i) => sum + (Number(i.totalAmount) || 0), 0)
  const totalCollected = payments.reduce((sum, p) => sum + (Number(p.amount) || 0), 0)
  // Applied scholarships reduce what students owe (mirrors the backend balance credit).
  const totalScholarships = scholarships
    .filter((s) => s.status !== 'REVOKED' && s.status !== 'EXPIRED')
    .reduce((sum, s) => sum + (Number(s.amount) || 0), 0)
  const outstanding = Math.max(0, totalInvoiced - totalCollected - totalScholarships)
  const currency = invoices[0]?.currency || 'INR'

  // Merge invoices per student: combined courses, total, paid, scholarship, and net due.
  const scholarshipByStudent = {}
  scholarships
    .filter((s) => s.status !== 'REVOKED' && s.status !== 'EXPIRED')
    .forEach((s) => {
      const sid = String(s.studentId)
      scholarshipByStudent[sid] = (scholarshipByStudent[sid] || 0) + (Number(s.amount) || 0)
    })

  const byStudent = {}
  invoices.forEach((inv) => {
    const sid = String(inv.studentId)
    if (!byStudent[sid]) byStudent[sid] = { studentId: sid, total: 0, paid: 0, courses: new Set() }
    const g = byStudent[sid]
    g.total += Number(inv.totalAmount) || 0
    g.paid += Number(inv.amountPaid) || 0
    g.courses.add(courseName(inv))
  })
  const studentRows = Object.values(byStudent).map((g) => {
    const scholarship = scholarshipByStudent[g.studentId] || 0
    return {
      ...g,
      courses: [...g.courses].filter(Boolean).join(', '),
      scholarship,
      due: Math.max(0, g.total - g.paid - scholarship),
    }
  }).sort((a, b) => b.total - a.total)

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Welcome banner */}
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-emerald-500 via-teal-500 to-cyan-500 p-6 text-white shadow-glow">
        <div className="absolute right-0 top-0 w-64 h-full opacity-10">
          <div className="absolute right-[-30px] top-[-30px] w-48 h-48 rounded-full bg-white" />
          <div className="absolute right-24 bottom-[-20px] w-32 h-32 rounded-full bg-white" />
        </div>
        <div className="relative z-10 flex items-start justify-between gap-4">
          <div>
            <p className="text-white/70 text-sm font-medium flex items-center gap-1.5">
              {(() => { const h = new Date().getHours(); return h < 12 ? <Sun size={14} /> : h < 17 ? <Cloud size={14} /> : <Moon size={14} /> })()} {getGreeting()}
            </p>
            <h2 className="text-3xl font-bold mt-0.5">{user?.firstName} {user?.lastName}</h2>
            <p className="text-white/70 text-sm mt-2">Track invoices, payments, and scholarships across the institution.</p>
          </div>
          <div className="w-14 h-14 rounded-2xl bg-white/20 backdrop-blur flex items-center justify-center flex-shrink-0">
            <Wallet size={26} className="text-white" />
          </div>
        </div>
      </div>

      {/* Stat cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <StatCard label="Total Invoiced"  value={formatMoney(totalInvoiced, currency)}  icon={FileText}    colorIndex={0} />
        <StatCard label="Total Collected" value={formatMoney(totalCollected, currency)} icon={IndianRupee} colorIndex={1} />
        <StatCard label="Outstanding"     value={formatMoney(outstanding, currency)}    icon={AlertCircle} colorIndex={3} />
        <StatCard label="Scholarships"    value={scholarships.length}                   icon={Award}       colorIndex={2} />
      </div>

      {/* Invoices grouped by student (scholarship deducted) */}
      <div className="card overflow-hidden">
        <div className="flex items-center justify-between gap-2 mb-4">
          <div className="flex items-center gap-2">
            <FileText size={18} className="text-primary-500" />
            <h3 className="section-title">Invoices by Student</h3>
          </div>
          <button onClick={handleDownloadSheet} className="btn-secondary flex items-center gap-2">
            <Download size={15} /> Download invoice data sheet
          </button>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Student</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Courses</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Total</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Scholarship</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Amount Due</th>
              </tr>
            </thead>
            <tbody>
              {studentRows.map((r) => (
                <tr key={r.studentId} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
                  <td className="py-3 px-4 text-sm" style={{ color: 'var(--text-primary)' }}>{studentName(r.studentId)}</td>
                  <td className="py-3 px-4 text-sm" style={{ color: 'var(--text-muted)' }}>{r.courses || '—'}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-primary)' }}>{formatMoney(r.total, currency)}</td>
                  <td className="py-3 px-4" style={{ color: r.scholarship > 0 ? 'var(--text-primary)' : 'var(--text-muted)' }}>
                    {r.scholarship > 0 ? `− ${formatMoney(r.scholarship, currency)}` : '—'}
                  </td>
                  <td className="py-3 px-4 font-semibold" style={{ color: 'var(--text-primary)' }}>{formatMoney(r.due, currency)}</td>
                </tr>
              ))}
              {studentRows.length === 0 && (
                <tr>
                  <td colSpan={5} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>No invoices yet.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}
