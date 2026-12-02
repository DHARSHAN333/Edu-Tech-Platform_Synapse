import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { financeService } from '../../services/financeService'
import { adminService } from '../../services/adminService'
import { schedulingService } from '../../services/schedulingService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import Modal from '../../components/common/Modal'
import SearchBar from '../../components/common/SearchBar'
import { Award, Plus } from 'lucide-react'
import { formatCurrency } from '../../utils/helpers'
import toast from 'react-hot-toast'

const formatMoney = (amount) => formatCurrency(amount, 'INR')

const STATUS_BADGE = {
  ACTIVE: 'green',
  APPLIED: 'green',
  PENDING: 'amber',
  REVOKED: 'slate',
  EXPIRED: 'slate',
}

const EMPTY_FORM = {
  studentId: '',
  type: '',
  amount: '',
  termId: '',
  description: '',
}

export default function Scholarships() {
  const qc = useQueryClient()
  const [applyModal, setApplyModal] = useState(false)
  const [form, setForm] = useState(EMPTY_FORM)
  const [search, setSearch] = useState('')

  const { data, isLoading } = useQuery({
    queryKey: ['finance-scholarships'],
    queryFn: () => financeService.getScholarships(),
  })

  const { data: usersData } = useQuery({ queryKey: ['admin-users'], queryFn: () => adminService.getUsersSilent() })
  const { data: termsData } = useQuery({ queryKey: ['sched-terms'], queryFn: () => schedulingService.getTerms() })
  const students = (usersData?.data?.data || []).filter((u) => u.role === 'STUDENT' && u.active && !u.deleted)
  const terms = termsData?.data?.data || []
  const studentMap = Object.fromEntries(students.map((u) => [String(u.userId), u]))

  const applyMutation = useMutation({
    mutationFn: (payload) => financeService.applyScholarship(payload),
    onSuccess: () => {
      toast.success('Scholarship applied')
      setApplyModal(false)
      setForm(EMPTY_FORM)
      qc.invalidateQueries({ queryKey: ['finance-scholarships'] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to apply scholarship'),
  })

  const formValid =
    form.studentId.trim() &&
    form.type.trim() &&
    Number(form.amount) > 0 &&
    form.termId.trim() &&
    form.description.trim()

  const handleApply = () => {
    applyMutation.mutate({
      studentId: form.studentId.trim(),
      termId: form.termId.trim(),
      type: form.type.trim(),
      amount: Number(form.amount),
      description: form.description.trim(),
    })
  }

  if (isLoading) return <PageLoader />

  const scholarships = (data?.data?.data || []).filter((s) => {
    const stu = studentMap[String(s.studentId)]
    const name = stu ? `${stu.firstName} ${stu.lastName}` : String(s.studentId)
    return `${name} ${s.type || ''} ${s.termId || ''}`.toLowerCase().includes(search.toLowerCase())
  })

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <SearchBar value={search} onChange={setSearch} placeholder="Search scholarships…" />
        <button onClick={() => { setForm(EMPTY_FORM); setApplyModal(true) }} className="btn-primary flex items-center gap-2">
          <Plus size={16} /> Apply scholarship
        </button>
      </div>

      <div className="card overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Student</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Name</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Amount</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Academic Year</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Criteria</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Status</th>
              </tr>
            </thead>
            <tbody>
              {scholarships.map((s) => (
                <tr key={s.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
                  <td className="py-3 px-4 text-xs" style={{ color: 'var(--text-primary)' }}>{studentMap[String(s.studentId)] ? `${studentMap[String(s.studentId)].firstName} ${studentMap[String(s.studentId)].lastName}` : s.studentId}</td>
                  <td className="py-3 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>{s.type}</td>
                  <td className="py-3 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>{formatMoney(s.amount)}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{s.termId}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{s.description || '—'}</td>
                  <td className="py-3 px-4"><Badge variant={STATUS_BADGE[s.status] || 'slate'}>{s.status}</Badge></td>
                </tr>
              ))}
              {scholarships.length === 0 && (
                <tr>
                  <td colSpan={6} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>
                    <Award size={40} className="mx-auto mb-3 opacity-20" />
                    No scholarships yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Apply scholarship modal */}
      <Modal open={applyModal} onClose={() => setApplyModal(false)} title="Apply Scholarship">
        <form
          className="space-y-4"
          onSubmit={(e) => { e.preventDefault(); if (formValid && !applyMutation.isPending) handleApply() }}
        >
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="label">Student</label>
              <select value={form.studentId} onChange={(e) => setForm({ ...form, studentId: e.target.value })} className="input">
                <option value="">— Select student —</option>
                {students.map((u) => (
                  <option key={u.userId} value={String(u.userId)}>
                    {u.firstName} {u.lastName}{u.studentOrEmployeeId ? ` (${u.studentOrEmployeeId})` : ''}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Name</label>
              <input value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })} className="input" placeholder="e.g. Merit Scholarship" />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="label">Amount</label>
              <input type="number" min="0" step="0.01" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} className="input" placeholder="1000" />
            </div>
            <div>
              <label className="label">Academic year / term</label>
              <select value={form.termId} onChange={(e) => setForm({ ...form, termId: e.target.value })} className="input">
                <option value="">{terms.length ? '— Select term —' : 'No terms — create one in Scheduling'}</option>
                {terms.map((t) => <option key={t.id} value={t.name}>{t.name}</option>)}
              </select>
            </div>
          </div>

          <div>
            <label className="label">Criteria</label>
            <textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} rows={3} className="input resize-none" placeholder="Eligibility criteria or notes…" />
          </div>

          <div className="flex gap-3">
            <button type="button" onClick={() => setApplyModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!formValid || applyMutation.isPending} className="btn-primary flex-1">
              {applyMutation.isPending ? 'Applying…' : 'Apply scholarship'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
