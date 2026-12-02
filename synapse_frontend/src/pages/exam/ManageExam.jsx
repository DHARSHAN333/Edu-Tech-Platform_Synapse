import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { examService } from '../../services/examService'
import { adminService } from '../../services/adminService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import Modal from '../../components/common/Modal'
import { useParams, useNavigate } from 'react-router-dom'
import { ArrowLeft, Plus, CalendarClock, CheckCircle2, HelpCircle, Clock, UserPlus } from 'lucide-react'
import toast from 'react-hot-toast'
import { isEndAfterStart } from '../../utils/helpers'

const OPTION_LABELS = ['A', 'B', 'C', 'D']

function emptyQuestionForm() {
  return {
    questionText: '',
    questionType: 'MCQ',
    marks: '1',
    options: OPTION_LABELS.map((l) => ({ optionLabel: l, optionText: '' })),
    correctIndex: 0,
  }
}

function emptyWindowForm() {
  return { startTime: '', endTime: '', timezone: 'Asia/Kolkata' }
}

// datetime-local gives "YYYY-MM-DDTHH:mm" — ensure seconds for ISO LocalDateTime
function toIso(v) {
  if (!v) return v
  return v.length === 16 ? `${v}:00` : v
}

function fmt(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 16)
}

export default function ManageExam() {
  const { examId } = useParams()
  const navigate = useNavigate()
  const qc = useQueryClient()
  const [questionModal, setQuestionModal] = useState(false)
  const [windowModal, setWindowModal] = useState(false)
  const [assignModal, setAssignModal] = useState(false)
  const [instructorSel, setInstructorSel] = useState('')
  const [qForm, setQForm] = useState(emptyQuestionForm)
  const [wForm, setWForm] = useState(emptyWindowForm)

  const { data: examResp, isLoading } = useQuery({
    queryKey: ['exam-detail', examId],
    queryFn: () => examService.getExam(examId),
  })

  const { data: windowsResp } = useQuery({
    queryKey: ['exam-windows', examId],
    queryFn: () => examService.getWindows(examId),
  })

  const { data: usersResp } = useQuery({
    queryKey: ['admin-users'],
    queryFn: () => adminService.getUsersSilent(),
  })

  const questionMutation = useMutation({
    mutationFn: (payload) => examService.addQuestion(examId, payload),
    onSuccess: () => {
      toast.success('Question added')
      setQuestionModal(false)
      setQForm(emptyQuestionForm())
      qc.invalidateQueries({ queryKey: ['exam-detail', examId] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to add question'),
  })

  const windowMutation = useMutation({
    mutationFn: (payload) => examService.createWindow(examId, payload),
    onSuccess: () => {
      toast.success('Exam window created')
      setWindowModal(false)
      setWForm(emptyWindowForm())
      qc.invalidateQueries({ queryKey: ['exam-windows', examId] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to create window'),
  })

  const publishMutation = useMutation({
    mutationFn: () => examService.publishExam(examId),
    onSuccess: () => {
      toast.success('Exam published')
      qc.invalidateQueries({ queryKey: ['exam-detail', examId] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to publish exam'),
  })

  const assignMutation = useMutation({
    mutationFn: (instructorId) => examService.assignInstructor(examId, { instructorId }),
    onSuccess: () => {
      toast.success('Instructor assigned')
      setAssignModal(false)
      qc.invalidateQueries({ queryKey: ['exam-detail', examId] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to assign instructor'),
  })

  if (isLoading) return <PageLoader />

  const exam = examResp?.data?.data || {}
  const windows = windowsResp?.data?.data || []
  const questions = exam.questions || []
  const instructors = (usersResp?.data?.data || []).filter(
    (u) => u.role === 'INSTRUCTOR' && u.active && !u.deleted,
  )
  const assignedInstructor = instructors.find((u) => u.userId === exam.instructorId)
  const instructorName = assignedInstructor
    ? `${assignedInstructor.firstName} ${assignedInstructor.lastName}`
    : exam.instructorId || '—'

  const handleAddQuestion = () => {
    const payload = {
      questionText: qForm.questionText.trim(),
      marks: Number(qForm.marks) || 0,
      sequenceNumber: questions.length + 1,
      questionType: qForm.questionType,
      options: qForm.options.map((o, i) => ({
        optionLabel: o.optionLabel,
        optionText: o.optionText.trim(),
        correct: i === qForm.correctIndex,
      })),
    }
    questionMutation.mutate(payload)
  }

  const handleCreateWindow = () => {
    windowMutation.mutate({
      startTime: toIso(wForm.startTime),
      endTime: toIso(wForm.endTime),
      timezone: wForm.timezone.trim() || 'Asia/Kolkata',
    })
  }

  const questionValid =
    qForm.questionText.trim() && qForm.options.every((o) => o.optionText.trim())
  const windowTimeOk = isEndAfterStart(wForm.startTime, wForm.endTime)
  const windowValid = wForm.startTime && wForm.endTime && wForm.timezone.trim() && windowTimeOk

  return (
    <div className="space-y-6 animate-fade-in">
      <button
        onClick={() => navigate('/exam/exams')}
        className="text-sm flex items-center gap-1 hover:underline"
        style={{ color: 'var(--text-muted)' }}
      >
        <ArrowLeft size={14} /> Back to exams
      </button>

      {/* Header */}
      <div className="card">
        <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
          <div className="min-w-0">
            <div className="flex items-center gap-2 flex-wrap">
              <h3 className="text-lg font-bold" style={{ color: 'var(--text-primary)' }}>{exam.title || 'Exam'}</h3>
              <Badge variant={exam.status === 'PUBLISHED' ? 'green' : 'amber'}>{exam.status}</Badge>
            </div>
            {exam.description && (
              <p className="text-sm mt-1" style={{ color: 'var(--text-muted)' }}>{exam.description}</p>
            )}
            <div className="flex flex-wrap gap-x-5 gap-y-1 mt-3 text-xs" style={{ color: 'var(--text-muted)' }}>
              <span>Course: <span className="font-mono">{exam.courseId || '—'}</span></span>
              <span>Total marks: {exam.totalMarks ?? '—'}</span>
              <span>Passing: {exam.passingMarks ?? '—'}</span>
              <span>Duration: {exam.durationMinutes ? `${exam.durationMinutes} min` : '—'}</span>
              <span>Attempts: {exam.allowedAttempts ?? '—'}</span>
              <span>Instructor: <span style={{ color: 'var(--text-primary)' }}>{instructorName}</span></span>
            </div>
          </div>
          <div className="flex flex-wrap gap-2">
            <button onClick={() => { setInstructorSel(exam.instructorId || ''); setAssignModal(true) }} className="btn-secondary">
              <UserPlus size={15} /> Assign instructor
            </button>
            <button onClick={() => { setQForm(emptyQuestionForm()); setQuestionModal(true) }} className="btn-secondary">
              <Plus size={15} /> Add question
            </button>
            <button onClick={() => { setWForm(emptyWindowForm()); setWindowModal(true) }} className="btn-secondary">
              <CalendarClock size={15} /> Create window
            </button>
            {exam.status === 'DRAFT' && (
              <button onClick={() => publishMutation.mutate()} disabled={publishMutation.isPending} className="btn-primary">
                <CheckCircle2 size={15} /> {publishMutation.isPending ? 'Publishing…' : 'Publish exam'}
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Questions */}
      {questions.length > 0 && (
        <div className="card">
          <h3 className="section-title mb-4 flex items-center gap-2">
            <HelpCircle size={18} className="text-primary-500" /> Questions ({questions.length})
          </h3>
          <div className="space-y-2">
            {questions.map((q, i) => (
              <div key={q.id ?? i} className="flex items-start gap-3 p-3 rounded-xl" style={{ backgroundColor: 'var(--bg-base)' }}>
                <span className="text-xs font-mono mt-0.5" style={{ color: 'var(--text-muted)' }}>{q.sequenceNumber ?? i + 1}.</span>
                <div className="flex-1 min-w-0">
                  <p className="text-sm" style={{ color: 'var(--text-primary)' }}>{q.questionText}</p>
                  <p className="text-xs mt-0.5" style={{ color: 'var(--text-muted)' }}>{q.questionType} · {q.marks} mark{q.marks === 1 ? '' : 's'}</p>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Windows */}
      <div className="card overflow-hidden">
        <h3 className="section-title mb-4 flex items-center gap-2">
          <Clock size={18} className="text-primary-500" /> Exam Windows ({windows.length})
        </h3>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Start</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>End</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Timezone</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Status</th>
              </tr>
            </thead>
            <tbody>
              {windows.map((w, i) => (
                <tr key={w.id ?? i} className="border-b" style={{ borderColor: 'var(--border)' }}>
                  <td className="py-3 px-4" style={{ color: 'var(--text-primary)' }}>{fmt(w.startTime)}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-primary)' }}>{fmt(w.endTime)}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{w.timezone || '—'}</td>
                  <td className="py-3 px-4">{w.status ? <Badge variant={w.status === 'OPEN' ? 'green' : 'slate'}>{w.status}</Badge> : '—'}</td>
                </tr>
              ))}
              {windows.length === 0 && (
                <tr>
                  <td colSpan={4} className="py-10 text-center" style={{ color: 'var(--text-muted)' }}>No windows scheduled yet.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add question modal */}
      <Modal open={questionModal} onClose={() => setQuestionModal(false)} title="Add question" size="lg">
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); if (questionValid && !questionMutation.isPending) handleAddQuestion() }}>
          <div>
            <label className="label">Question text</label>
            <textarea value={qForm.questionText} onChange={(e) => setQForm({ ...qForm, questionText: e.target.value })} className="input w-full" rows={2} placeholder="Enter the question…" />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="label">Type</label>
              <input value="MCQ" disabled className="input w-full" />
            </div>
            <div>
              <label className="label">Marks</label>
              <input type="number" min="0" value={qForm.marks} onChange={(e) => setQForm({ ...qForm, marks: e.target.value })} className="input w-full" />
            </div>
          </div>
          <div>
            <label className="label">Options (select the correct one)</label>
            <div className="space-y-2">
              {qForm.options.map((o, i) => (
                <div key={o.optionLabel} className="flex items-center gap-2">
                  <input
                    type="radio"
                    name="correctOption"
                    checked={qForm.correctIndex === i}
                    onChange={() => setQForm({ ...qForm, correctIndex: i })}
                    title="Mark as correct"
                  />
                  <span className="w-6 text-sm font-semibold" style={{ color: 'var(--text-muted)' }}>{o.optionLabel}</span>
                  <input
                    value={o.optionText}
                    onChange={(e) => {
                      const options = qForm.options.map((opt, idx) => idx === i ? { ...opt, optionText: e.target.value } : opt)
                      setQForm({ ...qForm, options })
                    }}
                    className="input flex-1"
                    placeholder={`Option ${o.optionLabel}`}
                  />
                </div>
              ))}
            </div>
          </div>
          <div className="flex gap-3">
            <button type="button" onClick={() => setQuestionModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!questionValid || questionMutation.isPending} className="btn-primary flex-1">
              {questionMutation.isPending ? 'Adding…' : 'Add question'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Create window modal */}
      <Modal open={windowModal} onClose={() => setWindowModal(false)} title="Create window">
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); if (windowValid && !windowMutation.isPending) handleCreateWindow() }}>
          <div>
            <label className="label">Start</label>
            <input type="datetime-local" value={wForm.startTime} onChange={(e) => setWForm({ ...wForm, startTime: e.target.value })} className="input w-full" />
          </div>
          <div>
            <label className="label">End</label>
            <input type="datetime-local" value={wForm.endTime} onChange={(e) => setWForm({ ...wForm, endTime: e.target.value })} className="input w-full" />
          </div>
          <div>
            <label className="label">Timezone</label>
            <input value={wForm.timezone} onChange={(e) => setWForm({ ...wForm, timezone: e.target.value })} className="input w-full" placeholder="Asia/Kolkata" />
          </div>
          {!windowTimeOk && <p className="text-xs text-rose-500">End must be after start.</p>}
          <div className="flex gap-3">
            <button type="button" onClick={() => setWindowModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!windowValid || windowMutation.isPending} className="btn-primary flex-1">
              {windowMutation.isPending ? 'Creating…' : 'Create window'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Assign instructor modal */}
      <Modal open={assignModal} onClose={() => setAssignModal(false)} title="Assign instructor">
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); if (instructorSel && !assignMutation.isPending) assignMutation.mutate(instructorSel) }}>
          <div>
            <label className="label">Instructor</label>
            <select value={instructorSel} onChange={(e) => setInstructorSel(e.target.value)} className="input w-full">
              <option value="">— Select instructor —</option>
              {instructors.map((u) => (
                <option key={u.userId} value={u.userId}>{u.firstName} {u.lastName} ({u.email})</option>
              ))}
            </select>
            {instructors.length === 0 && (
              <p className="text-xs mt-1.5" style={{ color: 'var(--text-muted)' }}>No instructors available.</p>
            )}
          </div>
          <div className="flex gap-3">
            <button type="button" onClick={() => setAssignModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!instructorSel || assignMutation.isPending} className="btn-primary flex-1">
              {assignMutation.isPending ? 'Assigning…' : 'Assign'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
