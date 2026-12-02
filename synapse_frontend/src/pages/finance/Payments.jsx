import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { financeService } from '../../services/financeService'
import { adminService } from '../../services/adminService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import Modal from '../../components/common/Modal'
import SearchBar from '../../components/common/SearchBar'
import { CreditCard, Plus } from 'lucide-react'
import { formatDateTime, formatCurrency } from '../../utils/helpers'
import toast from 'react-hot-toast'

const formatMoney = (amount) => formatCurrency(amount, 'INR')

const STATUS_BADGE = {
  COMPLETED: 'green',
  SUCCEEDED: 'green',
  PENDING: 'amber',
  FAILED: 'rose',
  REFUNDED: 'slate',
}

const METHOD_OPTIONS = [
  { label: 'Bank Transfer', value: 'BANK_TRANSFER' },
  { label: 'Card', value: 'CARD' },
  { label: 'Cash', value: 'CASH' },
]

const METHOD_LABEL = {
  BANK_TRANSFER: 'Bank Transfer',
  CARD: 'Card',
  CASH: 'Cash',
}

const EMPTY_FORM = {
  invoiceId: '',
  amount: '',
  method: 'BANK_TRANSFER',
  externalReference: '',
}

export default function Payments() {
  const qc = useQueryClient()
  const [recordModal, setRecordModal] = useState(false)
  const [form, setForm] = useState(EMPTY_FORM)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  const { data, isLoading } = useQuery({
    queryKey: ['finance-payments'],
    queryFn: () => financeService.getPayments(),
  })

  const { data: invoicesData } = useQuery({ queryKey: ['finance-invoices'], queryFn: () => financeService.getInvoices() })
  const { data: usersData } = useQuery({ queryKey: ['admin-users'], queryFn: () => adminService.getUsersSilent() })
  const allInvoices = invoicesData?.data?.data || []
  const studentMap = Object.fromEntries((usersData?.data?.data || []).map((u) => [String(u.userId), u]))
  const payableInvoices = allInvoices.filter((inv) => inv.status === 'ISSUED' || inv.status === 'PARTIALLY_PAID')
  const studentName = (id) => (studentMap[String(id)] ? `${studentMap[String(id)].firstName} ${studentMap[String(id)].lastName}` : id)

  const recordMutation = useMutation({
    mutationFn: (payload) => financeService.recordPayment(payload),
    onSuccess: () => {
      toast.success('Payment recorded')
      setRecordModal(false)
      setForm(EMPTY_FORM)
      qc.invalidateQueries({ queryKey: ['finance-payments'] })
      qc.invalidateQueries({ queryKey: ['finance-invoices'] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to record payment'),
  })

  const formValid =
    String(form.invoiceId).trim() &&
    Number(form.amount) > 0 &&
    form.method &&
    form.externalReference.trim()

  const handleRecord = () => {
    recordMutation.mutate({
      invoiceId: Number(form.invoiceId),
      amount: Number(form.amount),
      method: form.method,
      externalReference: form.externalReference.trim(),
    })
  }

  if (isLoading) return <PageLoader />

  const payments = (data?.data?.data || []).filter((p) => {
    const matchSearch = `#${p.invoiceId} ${studentName(allInvoices.find((i) => i.id === p.invoiceId)?.studentId)} ${p.externalReference || ''}`
      .toLowerCase().includes(search.toLowerCase())
    const matchStatus = statusFilter === 'ALL' || p.status === statusFilter
    return matchSearch && matchStatus
  })

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex flex-col sm:flex-row gap-3 flex-1">
          <SearchBar value={search} onChange={setSearch} placeholder="Search by invoice / reference…" />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input sm:w-40">
            <option value="ALL">All statuses</option>
            {['COMPLETED', 'PENDING', 'FAILED', 'REFUNDED'].map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
        </div>
        <button onClick={() => { setForm(EMPTY_FORM); setRecordModal(true) }} className="btn-primary flex items-center gap-2">
          <Plus size={16} /> Record payment
        </button>
      </div>

      <div className="card overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Invoice</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Amount</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Method</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Reference</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Status</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Date</th>
              </tr>
            </thead>
            <tbody>
              {payments.map((p) => (
                <tr key={p.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
                  <td className="py-3 px-4 font-mono text-xs" style={{ color: 'var(--text-primary)' }}>#{p.invoiceId}</td>
                  <td className="py-3 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>{formatMoney(p.amount)}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{METHOD_LABEL[p.method] || p.method || '—'}</td>
                  <td className="py-3 px-4 font-mono text-xs" style={{ color: 'var(--text-muted)' }}>{p.externalReference || '—'}</td>
                  <td className="py-3 px-4"><Badge variant={STATUS_BADGE[p.status] || 'slate'}>{p.status}</Badge></td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{p.paidAt ? formatDateTime(p.paidAt) : '—'}</td>
                </tr>
              ))}
              {payments.length === 0 && (
                <tr>
                  <td colSpan={6} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>
                    <CreditCard size={40} className="mx-auto mb-3 opacity-20" />
                    No payments recorded yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Record payment modal */}
      <Modal open={recordModal} onClose={() => setRecordModal(false)} title="Record Payment">
        <form
          className="space-y-4"
          onSubmit={(e) => { e.preventDefault(); if (formValid && !recordMutation.isPending) handleRecord() }}
        >
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="label">Invoice</label>
              <select
                value={form.invoiceId}
                onChange={(e) => {
                  const inv = payableInvoices.find((i) => String(i.id) === e.target.value)
                  const remaining = inv ? Number(inv.totalAmount || 0) - Number(inv.amountPaid || 0) : ''
                  setForm({ ...form, invoiceId: e.target.value, amount: remaining !== '' && remaining > 0 ? String(remaining) : form.amount })
                }}
                className="input"
              >
                <option value="">{payableInvoices.length ? '— Select invoice —' : 'No payable invoices'}</option>
                {payableInvoices.map((inv) => (
                  <option key={inv.id} value={String(inv.id)}>
                    #{inv.id} · {studentName(inv.studentId)} · {formatMoney(inv.totalAmount)} · {inv.status}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Amount</label>
              <input type="number" min="0" step="0.01" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} className="input" placeholder="2500" />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="label">Method</label>
              <select value={form.method} onChange={(e) => setForm({ ...form, method: e.target.value })} className="input">
                {METHOD_OPTIONS.map((m) => (
                  <option key={m.value} value={m.value}>{m.label}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Reference #</label>
              <input value={form.externalReference} onChange={(e) => setForm({ ...form, externalReference: e.target.value })} className="input" placeholder="e.g. TXN-12345" />
            </div>
          </div>

          <div className="flex gap-3">
            <button type="button" onClick={() => setRecordModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!formValid || recordMutation.isPending} className="btn-primary flex-1">
              {recordMutation.isPending ? 'Recording…' : 'Record payment'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
