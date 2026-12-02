import { useRef, useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useParams, useNavigate } from 'react-router-dom'
import { examService } from '../../services/examService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import Modal from '../../components/common/Modal'
import { ArrowLeft, Plus, HelpCircle, Trash2, Upload, Download, CheckCircle2, Award } from 'lucide-react'
import toast from 'react-hot-toast'

const OPTION_LABELS = ['A', 'B', 'C', 'D']

function emptyQuestionForm() {
  return {
    questionText: '',
    marks: '1',
    options: OPTION_LABELS.map((l) => ({ optionLabel: l, optionText: '' })),
    correctIndex: 0,
  }
}

export default function InstructorManageExam() {
  const { examId } = useParams()
  const navigate = useNavigate()
  const qc = useQueryClient()
  const fileRef = useRef(null)
  const [questionModal, setQuestionModal] = useState(false)
  const [qForm, setQForm] = useState(emptyQuestionForm)

  const { data: examResp, isLoading } = useQuery({
    queryKey: ['exam-detail', examId],
    queryFn: () => examService.getExam(examId),
  })

  const { data: questionsResp } = useQuery({
    queryKey: ['exam-questions', examId],
    queryFn: () => examService.getQuestions(examId),
  })

  const { data: resultsResp } = useQuery({
    queryKey: ['exam-results', examId],
    queryFn: () => examService.getResults(examId),
  })

  const invalidateQuestions = () => qc.invalidateQueries({ queryKey: ['exam-questions', examId] })

  const questionMutation = useMutation({
    mutationFn: (payload) => examService.addQuestion(examId, payload),
    onSuccess: () => {
      toast.success('Question added')
      setQuestionModal(false)
      setQForm(emptyQuestionForm())
      invalidateQuestions()
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to add question'),
  })

  const deleteMutation = useMutation({
    mutationFn: (questionId) => examService.deleteQuestion(examId, questionId),
    onSuccess: () => { toast.success('Question deleted'); invalidateQuestions() },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to delete question'),
  })

  const importMutation = useMutation({
    mutationFn: (file) => examService.importQuestions(examId, file),
    onSuccess: (res) => {
      toast.success(res?.data?.message || 'Questions imported')
      invalidateQuestions()
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to import questions'),
    onSettled: () => { if (fileRef.current) fileRef.current.value = '' },
  })

  const publishMutation = useMutation({
    mutationFn: () => examService.publishResults(examId),
    onSuccess: () => {
      toast.success('Results published')
      qc.invalidateQueries({ queryKey: ['exam-results', examId] })
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to publish results'),
  })

  const handleAddQuestion = () => {
    questionMutation.mutate({
      questionText: qForm.questionText.trim(),
      marks: Number(qForm.marks) || 0,
      questionType: 'MCQ',
      options: qForm.options.map((o, i) => ({
        optionLabel: o.optionLabel,
        optionText: o.optionText.trim(),
        correct: i === qForm.correctIndex,
      })),
    })
  }

  const handleDownloadTemplate = async () => {
    try {
      const res = await examService.downloadTemplate()
      const url = URL.createObjectURL(res.data)
      const a = document.createElement('a')
      a.href = url
      a.download = 'mcq-import-template.xlsx'
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(url)
    } catch {
      toast.error('Failed to download template')
    }
  }

  const handleFile = (e) => {
    const file = e.target.files?.[0]
    if (file) importMutation.mutate(file)
  }

  const questionValid = qForm.questionText.trim() && qForm.options.every((o) => o.optionText.trim())

  if (isLoading) return <PageLoader />

  const exam = examResp?.data?.data || {}
  const questions = questionsResp?.data?.data || []
  const results = resultsResp?.data?.data || []

  return (
    <div className="space-y-6 animate-fade-in">
      <button
        onClick={() => navigate('/instructor/exams')}
        className="text-sm flex items-center gap-1 hover:underline"
        style={{ color: 'var(--text-muted)' }}
      >
        <ArrowLeft size={14} /> Back to exams
      </button>

      {/* Header */}
      <div className="card">
        <div className="flex items-center gap-2 flex-wrap">
          <h3 className="text-lg font-bold" style={{ color: 'var(--text-primary)' }}>{exam.title || 'Exam'}</h3>
          <Badge variant={exam.status === 'PUBLISHED' ? 'green' : 'amber'}>{exam.status}</Badge>
        </div>
        {exam.description && <p className="text-sm mt-1" style={{ color: 'var(--text-muted)' }}>{exam.description}</p>}
        <div className="flex flex-wrap gap-x-5 gap-y-1 mt-3 text-xs" style={{ color: 'var(--text-muted)' }}>
          <span>Total marks: {exam.totalMarks ?? '—'}</span>
          <span>Passing: {exam.passingMarks ?? '—'}</span>
          <span>Duration: {exam.durationMinutes ? `${exam.durationMinutes} min` : '—'}</span>
        </div>
      </div>

      {/* Import card */}
      <div className="card">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h3 className="section-title">Bulk import questions</h3>
            <p className="text-sm mt-1" style={{ color: 'var(--text-muted)' }}>
              Upload an Excel (.xlsx) or CSV (.csv) file with columns: QuestionText, Marks, OptionA–D, CorrectOption (A/B/C/D).
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <button onClick={handleDownloadTemplate} className="btn-secondary">
              <Download size={15} /> Template
            </button>
            <button onClick={() => fileRef.current?.click()} disabled={importMutation.isPending} className="btn-primary">
              <Upload size={15} /> {importMutation.isPending ? 'Importing…' : 'Import Excel'}
            </button>
            <input ref={fileRef} type="file" accept=".xlsx,.csv" className="hidden" onChange={handleFile} />
          </div>
        </div>
      </div>

      {/* Questions */}
      <div className="card">
        <div className="flex items-center justify-between mb-4">
          <h3 className="section-title flex items-center gap-2">
            <HelpCircle size={18} className="text-primary-500" /> Questions ({questions.length})
          </h3>
          <button onClick={() => { setQForm(emptyQuestionForm()); setQuestionModal(true) }} className="btn-secondary">
            <Plus size={15} /> Add question
          </button>
        </div>
        <div className="space-y-2">
          {questions.map((q, i) => (
            <div key={q.id} className="p-3 rounded-xl" style={{ backgroundColor: 'var(--bg-base)' }}>
              <div className="flex items-start gap-3">
                <span className="text-xs font-mono mt-0.5" style={{ color: 'var(--text-muted)' }}>{q.sequenceNumber ?? i + 1}.</span>
                <div className="flex-1 min-w-0">
                  <p className="text-sm" style={{ color: 'var(--text-primary)' }}>{q.questionText}</p>
                  <div className="mt-1.5 grid grid-cols-1 sm:grid-cols-2 gap-1">
                    {(q.options || []).map((o) => (
                      <span key={o.id} className="text-xs flex items-center gap-1" style={{ color: o.correct ? 'var(--text-primary)' : 'var(--text-muted)' }}>
                        {o.correct && <CheckCircle2 size={12} className="text-emerald-500" />}
                        <span className="font-semibold">{o.optionLabel}.</span> {o.optionText}
                      </span>
                    ))}
                  </div>
                  <p className="text-xs mt-1" style={{ color: 'var(--text-muted)' }}>{q.marks} mark{q.marks === 1 ? '' : 's'}</p>
                </div>
                <button
                  onClick={() => deleteMutation.mutate(q.id)}
                  disabled={deleteMutation.isPending}
                  className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-900/20 transition-colors flex-shrink-0"
                  title="Delete question"
                >
                  <Trash2 size={15} />
                </button>
              </div>
            </div>
          ))}
          {questions.length === 0 && (
            <p className="py-8 text-center text-sm" style={{ color: 'var(--text-muted)' }}>No questions yet. Add one or import from Excel.</p>
          )}
        </div>
      </div>

      {/* Results */}
      <div className="card overflow-hidden">
        <div className="flex items-center justify-between mb-4">
          <h3 className="section-title flex items-center gap-2">
            <Award size={18} className="text-primary-500" /> Results ({results.length})
          </h3>
          <button onClick={() => publishMutation.mutate()} disabled={publishMutation.isPending} className="btn-secondary">
            <CheckCircle2 size={15} /> {publishMutation.isPending ? 'Publishing…' : 'Publish results'}
          </button>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Student</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Score</th>
                <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>Grade</th>
              </tr>
            </thead>
            <tbody>
              {results.map((r) => (
                <tr key={r.id} className="border-b" style={{ borderColor: 'var(--border)' }}>
                  <td className="py-3 px-4 font-mono text-xs" style={{ color: 'var(--text-primary)' }}>{r.studentId}</td>
                  <td className="py-3 px-4" style={{ color: 'var(--text-primary)' }}>{r.score ?? '—'}</td>
                  <td className="py-3 px-4"><Badge variant={r.grade === 'PASS' ? 'green' : r.grade === 'FAIL' ? 'rose' : 'slate'}>{r.grade}</Badge></td>
                </tr>
              ))}
              {results.length === 0 && (
                <tr><td colSpan={3} className="py-8 text-center" style={{ color: 'var(--text-muted)' }}>No results published yet. Click "Publish results" after students submit.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add question modal */}
      <Modal open={questionModal} onClose={() => setQuestionModal(false)} title="Add MCQ question" size="lg">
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
    </div>
  )
}
