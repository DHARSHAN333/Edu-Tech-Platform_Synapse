import { useRef, useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { financeService } from '../../services/financeService'
import { adminService } from '../../services/adminService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import Modal from '../../components/common/Modal'
import SearchBar from '../../components/common/SearchBar'
import { Upload, Download, Ban, FileText, CheckCircle2, AlertTriangle } from 'lucide-react'
import { formatDate, formatCurrency, sortItems } from '../../utils/helpers'
import { parseInvoiceRows } from '../../utils/invoiceImport'
import toast from 'react-hot-toast'

const STATUS_BADGE = {
  ISSUED: 'blue',
  PAID: 'green',
  VOID: 'slate',
  PARTIALLY_PAID: 'amber',
}
const STATUSES = ['ALL', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'VOID']
const SORTS = [
  { key: 'issuedAt', dir: 'desc', label: 'Newest' },
  { key: 'issuedAt', dir: 'asc', label: 'Oldest' },
  { key: 'totalAmount', dir: 'desc', label: 'Amount high→low' },
  { key: 'totalAmount', dir: 'asc', label: 'Amount low→high' },
  { key: 'dueDate', dir: 'asc', label: 'Due date' },
]

export default function Invoices() {
  const qc = useQueryClient()
  const fileRef = useRef(null)
  const [voidConfirm, setVoidConfirm] = useState(null)
  const [importResult, setImportResult] = useState(null)
  const [importing, setImporting] = useState(false)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [sortIdx, setSortIdx] = useState(0)

  const { data, isLoading } = useQuery({
    queryKey: ['finance-invoices'],
    queryFn: () => financeService.getInvoices(),
  })
  const { data: usersData } = useQuery({ queryKey: ['admin-users'], queryFn: () => adminService.getUsersSilent() })

  const students = (usersData?.data?.data || []).filter((u) => u.role === 'STUDENT' && u.active && !u.deleted)
  const studentMap = Object.fromEntries(students.map((u) => [String(u.userId), u]))

  const voidMutation = useMutation({
    mutationFn: (id) => financeService.voidInvoice(id),
    onSuccess: () => {
      toast.success('Invoice voided')
      setVoidConfirm(null)
      qc.invalidateQueries({ queryKey: ['finance-invoices'] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to void invoice'),
  })

  const handleFile = async (e) => {
    const file = e.target.files?.[0]
    if (fileRef.current) fileRef.current.value = ''
    if (!file) return
    setImporting(true)
    try {
      // Parse only — the finance service resolves courses, terms and enrolled students from the DB.
      const parsed = await parseInvoiceRows(file)
      const rows = parsed.filter((r) => String(r.amount ?? '').trim() !== '')
      if (rows.length === 0) {
        toast.error('No rows with an amount to import')
        return
      }
      const res = await financeService.importInvoices(rows)
      const result = res?.data?.data || {}
      setImportResult({ created: result.created || 0, errors: result.errors || [] })
      if ((result.created || 0) > 0) qc.invalidateQueries({ queryKey: ['finance-invoices'] })
    } catch (err) {
      toast.error(err?.response?.data?.message || 'Failed to import invoices')
    } finally {
      setImporting(false)
    }
  }

  const handleDownloadTemplate = async () => {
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
      toast.error('Failed to download template')
    }
  }

  if (isLoading) return <PageLoader />

  const allInvoices = data?.data?.data || []
  const sort = SORTS[sortIdx]
  const invoices = sortItems(
    allInvoices.filter((inv) => {
      const s = studentMap[String(inv.studentId)]
      const name = s ? `${s.firstName} ${s.lastName} ${s.studentOrEmployeeId || ''}` : String(inv.studentId)
      const matchSearch = name.toLowerCase().includes(search.toLowerCase())
      const matchStatus = statusFilter === 'ALL' || inv.status === statusFilter
      return matchSearch && matchStatus
    }),
    sort.key,
    sort.dir,
  )

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <p className="text-sm" style={{ color: 'var(--text-muted)' }}>
          {invoices.length} invoice{invoices.length !== 1 ? 's' : ''}
        </p>
        <div className="flex flex-wrap gap-2">
          <button onClick={handleDownloadTemplate} className="btn-secondary flex items-center gap-2">
            <Download size={16} /> Data sheet
          </button>
          <button onClick={() => fileRef.current?.click()} disabled={importing} className="btn-primary flex items-center gap-2">
            <Upload size={16} /> {importing ? 'Importing…' : 'Import invoices'}
          </button>
          <input ref={fileRef} type="file" accept=".xlsx,.csv" className="hidden" onChange={handleFile} />
        </div>
      </div>

      {/* Controls */}
      <div className="flex flex-col sm:flex-row sm:items-center gap-3">
        <SearchBar value={search} onChange={setSearch} placeholder="Search by student…" />
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input sm:w-44">
          {STATUSES.map((s) => <option key={s} value={s}>{s === 'ALL' ? 'All statuses' : s}</option>)}
        </select>
        <select value={sortIdx} onChange={(e) => setSortIdx(Number(e.target.value))} className="input sm:w-48">
          {SORTS.map((s, i) => <option key={i} value={i}>Sort: {s.label}</option>)}
        </select>
      </div>

      <div className="card overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Student</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Status</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Total Amount</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Due Date</th>
                <th className="py-3 px-4" />
              </tr>
            </thead>
            <tbody>
              {invoices.map((inv) => (
                <tr key={inv.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
                  <td className="py-3 px-4 text-xs" style={{ color: 'var(--text-primary)' }}>{studentMap[String(inv.studentId)] ? `${studentMap[String(inv.studentId)].firstName} ${studentMap[String(inv.studentId)].lastName}` : inv.studentId}</td>
                  <td className="py-3 px-4"><Badge variant={STATUS_BADGE[inv.status] || 'slate'}>{inv.status}</Badge></td>
                  <td className="py-3 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>{formatCurrency(inv.totalAmount, inv.currency)}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{inv.dueDate ? formatDate(inv.dueDate) : '—'}</td>
                  <td className="py-3 px-4 text-right">
                    {inv.status !== 'VOID' && (
                      <button
                        onClick={() => setVoidConfirm(inv)}
                        className="p-1.5 text-slate-400 hover:text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-900/20 rounded-lg transition-colors"
                        title="Void invoice"
                      >
                        <Ban size={15} />
                      </button>
                    )}
                  </td>
                </tr>
              ))}
              {invoices.length === 0 && (
                <tr>
                  <td colSpan={5} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>
                    <FileText size={40} className="mx-auto mb-3 opacity-20" />
                    No invoices found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Import result modal */}
      <Modal open={!!importResult} onClose={() => setImportResult(null)} title="Import summary">
        <div className="space-y-4">
          <div className="flex items-center gap-2 text-sm" style={{ color: 'var(--text-primary)' }}>
            <CheckCircle2 size={18} className="text-emerald-500" />
            <span><strong>{importResult?.created || 0}</strong> invoice(s) created</span>
          </div>
          {importResult?.errors?.length > 0 && (
            <div>
              <div className="flex items-center gap-2 text-sm mb-2 text-amber-600">
                <AlertTriangle size={16} /> {importResult.errors.length} row(s) skipped
              </div>
              <div className="max-h-56 overflow-y-auto rounded-xl border" style={{ borderColor: 'var(--border)' }}>
                <table className="w-full text-xs">
                  <tbody>
                    {importResult.errors.map((e, i) => (
                      <tr key={i} className="border-b" style={{ borderColor: 'var(--border)' }}>
                        <td className="py-2 px-3 font-mono" style={{ color: 'var(--text-muted)' }}>Row {e.row}</td>
                        <td className="py-2 px-3" style={{ color: 'var(--text-primary)' }}>{e.reason}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
          <button onClick={() => setImportResult(null)} className="btn-primary w-full">Done</button>
        </div>
      </Modal>

      {/* Void confirm modal */}
      <Modal open={!!voidConfirm} onClose={() => setVoidConfirm(null)} title="Void Invoice" size="sm">
        <div className="space-y-4">
          <div className="flex items-start gap-3 p-3 rounded-xl bg-rose-50 dark:bg-rose-900/20 border border-rose-100 dark:border-rose-800">
            <Ban size={18} className="text-rose-500 flex-shrink-0 mt-0.5" />
            <div>
              <p className="text-sm font-semibold text-rose-700 dark:text-rose-300">
                Void invoice for {studentMap[String(voidConfirm?.studentId)]
                  ? `${studentMap[String(voidConfirm?.studentId)].firstName} ${studentMap[String(voidConfirm?.studentId)].lastName}`
                  : voidConfirm?.studentId}?
              </p>
              <p className="text-xs text-rose-600 dark:text-rose-400 mt-1">
                This marks the invoice as VOID. This action cannot be undone.
              </p>
            </div>
          </div>
          <div className="flex gap-3">
            <button onClick={() => setVoidConfirm(null)} className="btn-secondary flex-1">Cancel</button>
            <button
              onClick={() => voidMutation.mutate(voidConfirm?.id)}
              disabled={voidMutation.isPending}
              className="btn-danger flex-1"
            >
              {voidMutation.isPending ? 'Voiding…' : 'Void'}
            </button>
          </div>
        </div>
      </Modal>
    </div>
  )
}
