import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { examService } from '../../services/examService'
import { courseService } from '../../services/courseService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import Modal from '../../components/common/Modal'
import SearchBar from '../../components/common/SearchBar'
import { useNavigate } from 'react-router-dom'
import { Plus, FileText, CheckCircle2, Settings2 } from 'lucide-react'
import toast from 'react-hot-toast'

const EMPTY_FORM = {
  title: '',
  description: '',
  courseId: '',
  totalMarks: '',
  passingMarks: '',
  durationMinutes: '',
  allowedAttempts: '1',
  randomizeQuestions: false,
}

export default function Exams() {
  const qc = useQueryClient()
  const navigate = useNavigate()
  const [createModal, setCreateModal] = useState(false)
  const [form, setForm] = useState(EMPTY_FORM)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  const { data, isLoading } = useQuery({
    queryKey: ['exam-list'],
    queryFn: () => examService.getExams(),
  })

  const { data: coursesData } = useQuery({
    queryKey: ['courses'],
    queryFn: () => courseService.getAll(),
  })
  const courses = coursesData?.data?.data || []
  const courseMap = Object.fromEntries(courses.map((c) => [String(c.courseId), c]))

  const createMutation = useMutation({
    mutationFn: (payload) => examService.createExam(payload),
    onSuccess: () => {
      toast.success('Exam created')
      setCreateModal(false)
      setForm(EMPTY_FORM)
      qc.invalidateQueries({ queryKey: ['exam-list'] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to create exam'),
  })

  const publishMutation = useMutation({
    mutationFn: (examId) => examService.publishExam(examId),
    onSuccess: () => {
      toast.success('Exam published')
      qc.invalidateQueries({ queryKey: ['exam-list'] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to publish exam'),
  })

  const handleCreate = () => {
    const payload = {
      title: form.title.trim(),
      description: form.description.trim(),
      courseId: form.courseId.trim(),
      totalMarks: Number(form.totalMarks),
      passingMarks: Number(form.passingMarks),
      durationMinutes: Number(form.durationMinutes),
      allowedAttempts: Number(form.allowedAttempts) || 1,
      randomizeQuestions: !!form.randomizeQuestions,
    }
    createMutation.mutate(payload)
  }

  const createValid =
    form.title.trim() &&
    form.courseId.trim() &&
    form.totalMarks !== '' &&
    form.passingMarks !== '' &&
    form.durationMinutes !== ''

  if (isLoading) return <PageLoader />

  const exams = (data?.data?.data || []).filter((e) => {
    const matchSearch = `${e.title || ''}`.toLowerCase().includes(search.toLowerCase())
    const matchStatus = statusFilter === 'ALL' || e.status === statusFilter
    return matchSearch && matchStatus
  })

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex flex-col sm:flex-row gap-3 flex-1">
          <SearchBar value={search} onChange={setSearch} placeholder="Search exams…" />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input sm:w-40">
            <option value="ALL">All statuses</option>
            <option value="DRAFT">DRAFT</option>
            <option value="PUBLISHED">PUBLISHED</option>
          </select>
        </div>
        <button onClick={() => { setForm(EMPTY_FORM); setCreateModal(true) }} className="btn-primary">
          <Plus size={16} /> Create exam
        </button>
      </div>

      <div className="card overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Title</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Course</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Status</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Marks</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Duration</th>
                <th className="py-3 px-4" />
              </tr>
            </thead>
            <tbody>
              {exams.map((e) => (
                <tr key={e.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
                  <td className="py-3 px-4">
                    <div className="flex items-center gap-3">
                      <div className="w-8 h-8 rounded-lg bg-indigo-100 dark:bg-indigo-900/30 flex items-center justify-center flex-shrink-0">
                        <FileText size={14} className="text-indigo-600 dark:text-indigo-400" />
                      </div>
                      <span className="font-medium" style={{ color: 'var(--text-primary)' }}>{e.title}</span>
                    </div>
                  </td>
                  <td className="py-3 px-4 text-xs" style={{ color: 'var(--text-muted)' }}>{courseMap[String(e.courseId)] ? `${courseMap[String(e.courseId)].courseName} (${courseMap[String(e.courseId)].courseCode})` : (e.courseId || '—')}</td>
                  <td className="py-3 px-4">
                    <Badge variant={e.status === 'PUBLISHED' ? 'green' : 'amber'}>{e.status}</Badge>
                  </td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{e.totalMarks ?? '—'}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{e.durationMinutes ? `${e.durationMinutes} min` : '—'}</td>
                  <td className="py-3 px-4">
                    <div className="flex items-center justify-end gap-2">
                      {e.status === 'DRAFT' && (
                        <button
                          onClick={() => publishMutation.mutate(e.id)}
                          disabled={publishMutation.isPending}
                          className="flex items-center gap-1 text-xs px-3 py-1.5 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 dark:bg-emerald-900/20 dark:hover:bg-emerald-900/30 dark:text-emerald-300 rounded-lg font-medium transition-colors"
                          title="Publish exam"
                        >
                          <CheckCircle2 size={13} /> Publish
                        </button>
                      )}
                      <button
                        onClick={() => navigate(`/exam/exams/${e.id}`)}
                        className="flex items-center gap-1 text-xs px-3 py-1.5 rounded-lg font-medium transition-colors"
                        style={{ backgroundColor: 'var(--bg-base)', color: 'var(--text-secondary)' }}
                        title="Manage exam"
                      >
                        <Settings2 size={13} /> Manage
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
              {exams.length === 0 && (
                <tr>
                  <td colSpan={6} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>No exams found.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <Modal open={createModal} onClose={() => setCreateModal(false)} title="Create exam">
        <form
          className="space-y-4"
          onSubmit={(e) => { e.preventDefault(); if (createValid && !createMutation.isPending) handleCreate() }}
        >
          <div>
            <label className="label">Title</label>
            <input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="input w-full" placeholder="Midterm Examination" />
          </div>
          <div>
            <label className="label">Course</label>
            <select value={form.courseId} onChange={(e) => setForm({ ...form, courseId: e.target.value })} className="input w-full">
              <option value="">— Select course —</option>
              {courses.map((c) => (
                <option key={c.courseId} value={String(c.courseId)}>{c.courseName} ({c.courseCode})</option>
              ))}
            </select>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="label">Marks</label>
              <input type="number" min="0" value={form.totalMarks} onChange={(e) => setForm({ ...form, totalMarks: e.target.value })} className="input w-full" placeholder="100" />
            </div>
            <div>
              <label className="label">Passing marks</label>
              <input type="number" min="0" value={form.passingMarks} onChange={(e) => setForm({ ...form, passingMarks: e.target.value })} className="input w-full" placeholder="40" />
            </div>
            <div>
              <label className="label">Duration (min)</label>
              <input type="number" min="1" value={form.durationMinutes} onChange={(e) => setForm({ ...form, durationMinutes: e.target.value })} className="input w-full" placeholder="60" />
            </div>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 items-end">
            <div>
              <label className="label">Allowed attempts</label>
              <input type="number" min="1" value={form.allowedAttempts} onChange={(e) => setForm({ ...form, allowedAttempts: e.target.value })} className="input w-full" />
            </div>
            <label className="flex items-center gap-2 text-sm pb-2.5" style={{ color: 'var(--text-secondary)' }}>
              <input type="checkbox" checked={form.randomizeQuestions} onChange={(e) => setForm({ ...form, randomizeQuestions: e.target.checked })} className="rounded" />
              Randomize questions
            </label>
          </div>
          <div>
            <label className="label">Description</label>
            <textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="input w-full" rows={3} placeholder="Optional description" />
          </div>
          <div className="flex gap-3">
            <button type="button" onClick={() => setCreateModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!createValid || createMutation.isPending} className="btn-primary flex-1">
              {createMutation.isPending ? 'Creating…' : 'Create exam'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
