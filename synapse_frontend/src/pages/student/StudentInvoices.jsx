import { useQuery } from '@tanstack/react-query'
import { financeService } from '../../services/financeService'
import { useAuth } from '../../context/AuthContext'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import { Receipt, Wallet, AlertCircle, Award } from 'lucide-react'
import { formatDate, formatCurrency } from '../../utils/helpers'

const STATUS_BADGE = { ISSUED: 'blue', PAID: 'green', VOID: 'slate', PARTIALLY_PAID: 'amber' }

const formatMoney = (amount, currency = 'INR') => formatCurrency(amount, currency || 'INR')

// Course name is stored in the line-item description as "Course — Term".
const courseName = (inv) => {
  const desc = inv.lineItems?.[0]?.description || ''
  if (desc.includes(' — ')) return desc.split(' — ')[0].trim()
  return desc || inv.termId || '—'
}

export default function StudentInvoices() {
  const { user } = useAuth()
  const studentId = user?.userId

  const { data, isLoading } = useQuery({
    queryKey: ['student-invoices', studentId],
    queryFn: () => financeService.getStudentInvoices(studentId),
    enabled: !!studentId,
  })

  const { data: balanceData } = useQuery({
    queryKey: ['student-balance', studentId],
    queryFn: () => financeService.getBalance(studentId),
    enabled: !!studentId,
  })

  if (isLoading) return <PageLoader />

  const invoices = data?.data?.data || []
  const balance = balanceData?.data?.data || {}
  const currency = invoices[0]?.currency || 'INR'
  // Scholarships reduce only the outstanding balance, so: scholarship = invoiced − paid − outstanding.
  const scholarship = Math.max(
    0,
    (Number(balance.totalInvoiced) || 0) - (Number(balance.totalPaid) || 0) - (Number(balance.outstandingBalance) || 0),
  )

  return (
    <div className="space-y-6 animate-fade-in">
      <p className="text-sm" style={{ color: 'var(--text-muted)' }}>
        Your tuition invoices and account balance
      </p>

      {/* Balance summary cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="card flex items-center gap-4">
          <div className="w-11 h-11 rounded-xl bg-gradient-to-br from-rose-400 to-pink-500 flex items-center justify-center text-white">
            <AlertCircle size={20} />
          </div>
          <div>
            <p className="text-xs" style={{ color: 'var(--text-muted)' }}>Outstanding</p>
            <p className="text-lg font-bold" style={{ color: 'var(--text-primary)' }}>{formatMoney(balance.outstandingBalance, currency)}</p>
          </div>
        </div>
        <div className="card flex items-center gap-4">
          <div className="w-11 h-11 rounded-xl bg-gradient-to-br from-blue-400 to-indigo-500 flex items-center justify-center text-white">
            <Receipt size={20} />
          </div>
          <div>
            <p className="text-xs" style={{ color: 'var(--text-muted)' }}>Total Invoiced</p>
            <p className="text-lg font-bold" style={{ color: 'var(--text-primary)' }}>{formatMoney(balance.totalInvoiced, currency)}</p>
          </div>
        </div>
        <div className="card flex items-center gap-4">
          <div className="w-11 h-11 rounded-xl bg-gradient-to-br from-green-400 to-emerald-500 flex items-center justify-center text-white">
            <Wallet size={20} />
          </div>
          <div>
            <p className="text-xs" style={{ color: 'var(--text-muted)' }}>Total Paid</p>
            <p className="text-lg font-bold" style={{ color: 'var(--text-primary)' }}>{formatMoney(balance.totalPaid, currency)}</p>
          </div>
        </div>
        <div className="card flex items-center gap-4">
          <div className="w-11 h-11 rounded-xl bg-gradient-to-br from-amber-400 to-orange-500 flex items-center justify-center text-white">
            <Award size={20} />
          </div>
          <div>
            <p className="text-xs" style={{ color: 'var(--text-muted)' }}>Scholarship</p>
            <p className="text-lg font-bold" style={{ color: 'var(--text-primary)' }}>
              {scholarship > 0 ? `− ${formatMoney(scholarship, currency)}` : formatMoney(0, currency)}
            </p>
          </div>
        </div>
      </div>

      {/* Invoices table */}
      <div className="card overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Invoice</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Course</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Total</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Paid</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Due Date</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Status</th>
              </tr>
            </thead>
            <tbody>
              {invoices.map((inv) => (
                <tr key={inv.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
                  <td className="py-3 px-4 font-mono text-xs" style={{ color: 'var(--text-primary)' }}>#{inv.id}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{courseName(inv)}</td>
                  <td className="py-3 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>{formatMoney(inv.totalAmount, inv.currency)}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{formatMoney(inv.amountPaid, inv.currency)}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{inv.dueDate ? formatDate(inv.dueDate) : '—'}</td>
                  <td className="py-3 px-4"><Badge variant={STATUS_BADGE[inv.status] || 'slate'}>{inv.status}</Badge></td>
                </tr>
              ))}
              {invoices.length === 0 && (
                <tr>
                  <td colSpan={6} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>
                    <Receipt size={40} className="mx-auto mb-3 opacity-20" />
                    No invoices yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}
