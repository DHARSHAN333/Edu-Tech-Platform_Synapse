import { useState } from 'react'
import { useQuery, useMutation } from '@tanstack/react-query'
import { useParams, useNavigate } from 'react-router-dom'
import { examService } from '../../services/examService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import { ArrowLeft, ArrowRight, CheckCircle2, Award } from 'lucide-react'
import toast from 'react-hot-toast'

export default function TakeExam() {
  const { examId } = useParams()
  const navigate = useNavigate()
  const [attempt, setAttempt] = useState(null)
  const [answers, setAnswers] = useState({}) // questionId -> optionId
  const [result, setResult] = useState(null) // submitted attempt

  const { data: examResp, isLoading } = useQuery({
    queryKey: ['exam-detail', examId],
    queryFn: () => examService.getExam(examId),
  })

  // Questions are only fetched once an attempt has started (within the window).
  const { data: questionsResp } = useQuery({
    queryKey: ['exam-questions', examId],
    queryFn: () => examService.getQuestions(examId),
    enabled: !!attempt,
  })

  const startMutation = useMutation({
    mutationFn: () => examService.startAttempt(examId),
    onSuccess: (res) => setAttempt(res?.data?.data),
    onError: (err) => toast.error(err?.response?.data?.message || 'Unable to start exam'),
  })

  const submitMutation = useMutation({
    mutationFn: () => examService.submitAttempt(examId, attempt.id, {
      answers: Object.entries(answers).map(([questionId, selectedOptionId]) => ({
        questionId: Number(questionId),
        selectedOptionId,
      })),
    }),
    onSuccess: (res) => {
      setResult(res?.data?.data)
      toast.success('Exam submitted')
    },
    onError: (err) => toast.error(err?.response?.data?.message || 'Failed to submit exam'),
  })

  if (isLoading) return <PageLoader />

  const exam = examResp?.data?.data || {}
  const questions = questionsResp?.data?.data || []

  // ── Result screen ──────────────────────────────────────────
  if (result) {
    return (
      <div className="max-w-lg mx-auto animate-fade-in">
        <div className="card text-center py-10">
          <div className="w-16 h-16 rounded-2xl bg-emerald-100 dark:bg-emerald-900/30 flex items-center justify-center mx-auto">
            <Award size={32} className="text-emerald-600 dark:text-emerald-400" />
          </div>
          <h2 className="text-xl font-bold mt-4" style={{ color: 'var(--text-primary)' }}>Exam submitted</h2>
          <p className="text-sm mt-1" style={{ color: 'var(--text-muted)' }}>{exam.title}</p>
          <p className="text-4xl font-bold mt-6" style={{ color: 'var(--text-primary)' }}>
            {result.score ?? 0}
            <span className="text-lg font-normal" style={{ color: 'var(--text-muted)' }}> / {exam.totalMarks ?? '—'}</span>
          </p>
          <p className="text-xs mt-2" style={{ color: 'var(--text-muted)' }}>
            Your final grade will appear on your dashboard once results are published.
          </p>
          <button onClick={() => navigate('/student/exams')} className="btn-primary mt-6">Back to exams</button>
        </div>
      </div>
    )
  }

  // ── Start screen ───────────────────────────────────────────
  if (!attempt) {
    return (
      <div className="max-w-lg mx-auto animate-fade-in space-y-4">
        <button onClick={() => navigate('/student/exams')} className="text-sm flex items-center gap-1 hover:underline" style={{ color: 'var(--text-muted)' }}>
          <ArrowLeft size={14} /> Back to exams
        </button>
        <div className="card">
          <h2 className="text-xl font-bold" style={{ color: 'var(--text-primary)' }}>{exam.title}</h2>
          {exam.description && <p className="text-sm mt-1" style={{ color: 'var(--text-muted)' }}>{exam.description}</p>}
          <div className="flex flex-wrap gap-x-5 gap-y-1 mt-4 text-sm" style={{ color: 'var(--text-muted)' }}>
            <span>Total marks: {exam.totalMarks ?? '—'}</span>
            <span>Passing: {exam.passingMarks ?? '—'}</span>
            <span>Duration: {exam.durationMinutes ? `${exam.durationMinutes} min` : '—'}</span>
          </div>
          <p className="text-xs mt-4" style={{ color: 'var(--text-muted)' }}>
            Once you start, answer all questions and submit before the window closes.
          </p>
          <button onClick={() => startMutation.mutate()} disabled={startMutation.isPending} className="btn-primary w-full mt-5">
            {startMutation.isPending ? 'Starting…' : <>Start exam <ArrowRight size={16} /></>}
          </button>
        </div>
      </div>
    )
  }

  // ── Exam paper ─────────────────────────────────────────────
  const answeredCount = Object.keys(answers).length

  return (
    <div className="max-w-2xl mx-auto animate-fade-in space-y-4">
      <div className="card flex items-center justify-between sticky top-0 z-10">
        <div>
          <h2 className="font-bold" style={{ color: 'var(--text-primary)' }}>{exam.title}</h2>
          <p className="text-xs" style={{ color: 'var(--text-muted)' }}>{answeredCount} / {questions.length} answered</p>
        </div>
        <Badge variant="green">In progress</Badge>
      </div>

      {questions.map((q, i) => (
        <div key={q.id} className="card">
          <p className="text-sm font-medium" style={{ color: 'var(--text-primary)' }}>
            <span style={{ color: 'var(--text-muted)' }}>{i + 1}. </span>{q.questionText}
            <span className="text-xs font-normal ml-2" style={{ color: 'var(--text-muted)' }}>({q.marks} mark{q.marks === 1 ? '' : 's'})</span>
          </p>
          <div className="mt-3 space-y-2">
            {(q.options || []).map((o) => {
              const selected = answers[q.id] === o.id
              return (
                <label
                  key={o.id}
                  className="flex items-center gap-3 p-2.5 rounded-xl cursor-pointer transition-colors"
                  style={{ backgroundColor: selected ? 'var(--bg-base)' : 'transparent', border: `1px solid ${selected ? 'var(--border)' : 'transparent'}` }}
                >
                  <input
                    type="radio"
                    name={`q-${q.id}`}
                    checked={selected}
                    onChange={() => setAnswers({ ...answers, [q.id]: o.id })}
                  />
                  <span className="text-sm" style={{ color: 'var(--text-primary)' }}>
                    <span className="font-semibold mr-1">{o.optionLabel}.</span>{o.optionText}
                  </span>
                </label>
              )
            })}
          </div>
        </div>
      ))}

      {questions.length === 0 && (
        <div className="card py-8 text-center" style={{ color: 'var(--text-muted)' }}>This exam has no questions.</div>
      )}

      <button
        onClick={() => submitMutation.mutate()}
        disabled={submitMutation.isPending}
        className="btn-primary w-full"
      >
        <CheckCircle2 size={16} /> {submitMutation.isPending ? 'Submitting…' : 'Submit exam'}
      </button>
    </div>
  )
}
