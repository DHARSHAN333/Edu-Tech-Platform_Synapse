import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { examService } from '../../services/examService'
import { adminService } from '../../services/adminService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import Modal from '../../components/common/Modal'
import SearchBar from '../../components/common/SearchBar'
import { Plus, MessageSquareWarning, CheckCircle2 } from 'lucide-react'
import toast from 'react-hot-toast'

const EMPTY_FORM = { examId: '', resultId: '', studentId: '', reason: '' }

export default function Appeals() {
  const qc = useQueryClient()
  const [createModal, setCreateModal] = useState(false)
  const [form, setForm] = useState(EMPTY_FORM)
  const [resolveTarget, setResolveTarget] = useState(null)
  const [resolution, setResolution] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  const { data, isLoading } = useQuery({
    queryKey: ['exam-appeals'],
    queryFn: () => examService.getAppeals(),
  })

  // Dropdown sources
  const { data: examsData } = useQuery({ queryKey: ['exam-list'], queryFn: () => examService.getExams() })
  const { data: usersData } = useQuery({ queryKey: ['admin-users'], queryFn: () => adminService.getUsersSilent() })
  const { data: resultsData } = useQuery({
    queryKey: ['exam-results', form.examId],
    queryFn: () => examService.getResults(form.examId),
    enabled: !!form.examId,
  })

  const exams = examsData?.data?.data || []
  const students = (usersData?.data?.data || []).filter((u) => u.role === 'STUDENT' && u.active && !u.deleted)
  const results = resultsData?.data?.data || []
  const examMap = Object.fromEntries(exams.map((e) => [String(e.id), e]))
  const studentMap = Object.fromEntries(students.map((u) => [String(u.userId), u]))

  const createMutation = useMutation({
    mutationFn: (payload) => examService.createAppeal(payload),
    onSuccess: () => {
      toast.success('Appeal submitted successfully')
      setCreateModal(false)
      setForm(EMPTY_FORM)
      qc.invalidateQueries({ queryKey: ['exam-appeals'] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to submit appeal'),
  })

  const resolveMutation = useMutation({
    mutationFn: ({ appealId, payload }) => examService.resolveAppeal(appealId, payload),
    onSuccess: () => {
      toast.success('Appeal resolved')
      setResolveTarget(null)
      setResolution('')
      qc.invalidateQueries({ queryKey: ['exam-appeals'] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to resolve appeal'),
  })

  const handleCreate = () => {
    createMutation.mutate({
      examId: Number(form.examId),
      resultId: Number(form.resultId),
      studentId: form.studentId.trim(),
      reason: form.reason.trim(),
    })
  }

  const createValid =
    form.examId !== '' && form.resultId !== '' && form.studentId.trim() && form.reason.trim()

  if (isLoading) return <PageLoader />

  const appeals = (data?.data?.data || []).filter((a) => {
    const examId = a.examId ?? a.exam?.id
    const examTitle = examId != null && examMap[String(examId)] ? examMap[String(examId)].title : ''
    const stu = studentMap[String(a.studentId)]
    const name = stu ? `${stu.firstName} ${stu.lastName}` : String(a.studentId || '')
    const matchSearch = `${examTitle} ${name} ${a.reason || ''}`.toLowerCase().includes(search.toLowerCase())
    const matchStatus = statusFilter === 'ALL' || a.status === statusFilter
    return matchSearch && matchStatus
  })

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex flex-col sm:flex-row gap-3 flex-1">
          <SearchBar value={search} onChange={setSearch} placeholder="Search appeals…" />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input sm:w-40">
            <option value="ALL">All statuses</option>
            <option value="OPEN">OPEN</option>
            <option value="RESOLVED">RESOLVED</option>
          </select>
        </div>
        <button onClick={() => { setForm(EMPTY_FORM); setCreateModal(true) }} className="btn-primary">
          <Plus size={16} /> New appeal
        </button>
      </div>

      <div className="card overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Exam</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Result ID</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Student</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Reason</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Status</th>
                <th className="py-3 px-4" />
              </tr>
            </thead>
            <tbody>
              {appeals.map((a) => {
                const examId = a.examId ?? a.exam?.id
                const examLabel = examId != null && examMap[String(examId)] ? examMap[String(examId)].title : (examId ?? '—')
                const studentLabel = a.studentId != null && studentMap[String(a.studentId)]
                  ? `${studentMap[String(a.studentId)].firstName} ${studentMap[String(a.studentId)].lastName}`
                  : (a.studentId || '—')
                return (
                  <tr key={a.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
                    <td className="py-3 px-4 text-xs" style={{ color: 'var(--text-muted)' }}>{examLabel}</td>
                    <td className="py-3 px-4 font-mono text-xs" style={{ color: 'var(--text-muted)' }}>{a.resultId ?? '—'}</td>
                    <td className="py-3 px-4 text-xs" style={{ color: 'var(--text-muted)' }}>{studentLabel}</td>
                    <td className="py-3 px-4 max-w-xs truncate" style={{ color: 'var(--text-primary)' }} title={a.reason}>{a.reason || '—'}</td>
                    <td className="py-3 px-4">
                      <Badge variant={a.status === 'RESOLVED' ? 'green' : 'amber'}>{a.status}</Badge>
                    </td>
                    <td className="py-3 px-4">
                      <div className="flex justify-end">
                        {a.status === 'OPEN' && (
                          <button
                            onClick={() => { setResolveTarget(a); setResolution('') }}
                            className="flex items-center gap-1 text-xs px-3 py-1.5 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 dark:bg-emerald-900/20 dark:hover:bg-emerald-900/30 dark:text-emerald-300 rounded-lg font-medium transition-colors"
                          >
                            <CheckCircle2 size={13} /> Resolve
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                )
              })}
              {appeals.length === 0 && (
                <tr>
                  <td colSpan={6} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>
                    <MessageSquareWarning size={40} className="mx-auto mb-3 opacity-20" />
                    No appeals found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* New appeal modal */}
      <Modal open={createModal} onClose={() => setCreateModal(false)} title="New appeal">
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); if (createValid && !createMutation.isPending) handleCreate() }}>
          <div>
            <label className="label">Exam</label>
            <select
              value={form.examId}
              onChange={(e) => setForm({ ...form, examId: e.target.value, resultId: '', studentId: '' })}
              className="input w-full"
            >
              <option value="">— Select exam —</option>
              {exams.map((e) => <option key={e.id} value={String(e.id)}>{e.title}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="label">Result</label>
              <select
                value={form.resultId}
                onChange={(e) => {
                  const r = results.find((x) => String(x.id) === e.target.value)
                  setForm({ ...form, resultId: e.target.value, studentId: r?.studentId != null ? String(r.studentId) : form.studentId })
                }}
                disabled={!form.examId}
                className="input w-full disabled:opacity-50"
              >
                <option value="">{form.examId ? (results.length ? '— Select result —' : 'No results for this exam') : 'Select an exam first'}</option>
                {results.map((r) => (
                  <option key={r.id} value={String(r.id)}>
                    #{r.id} · {studentMap[String(r.studentId)] ? `${studentMap[String(r.studentId)].firstName} ${studentMap[String(r.studentId)].lastName}` : r.studentId} · score {r.score ?? '—'}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Student</label>
              <select value={form.studentId} onChange={(e) => setForm({ ...form, studentId: e.target.value })} className="input w-full">
                <option value="">— Select student —</option>
                {students.map((u) => <option key={u.userId} value={String(u.userId)}>{u.firstName} {u.lastName}</option>)}
              </select>
            </div>
          </div>
          <div>
            <label className="label">Reason</label>
            <textarea value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} className="input w-full" rows={3} placeholder="Explain the reason for the appeal…" />
          </div>
          <div className="flex gap-3">
            <button type="button" onClick={() => setCreateModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!createValid || createMutation.isPending} className="btn-primary flex-1">
              {createMutation.isPending ? 'Submitting…' : 'Submit appeal'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Resolve modal */}
      <Modal open={!!resolveTarget} onClose={() => setResolveTarget(null)} title="Resolve appeal" size="sm">
        <form
          className="space-y-4"
          onSubmit={(e) => { e.preventDefault(); if (resolution.trim() && !resolveMutation.isPending) resolveMutation.mutate({ appealId: resolveTarget.id, payload: { resolution: resolution.trim() } }) }}
        >
          <div>
            <label className="label">Resolution</label>
            <textarea value={resolution} onChange={(e) => setResolution(e.target.value)} className="input w-full" rows={3} placeholder="Describe the resolution…" />
          </div>
          <div className="flex gap-3">
            <button type="button" onClick={() => setResolveTarget(null)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!resolution.trim() || resolveMutation.isPending} className="btn-primary flex-1">
              {resolveMutation.isPending ? 'Resolving…' : 'Resolve'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
