import { useQuery } from '@tanstack/react-query'
import { examService } from '../../services/examService'
import StatCard from '../../components/dashboard/StatCard'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import { useNavigate } from 'react-router-dom'
import { FileText, CheckCircle2, FilePen, MessageSquareWarning, ArrowRight, ClipboardList } from 'lucide-react'

export default function ExamDashboard() {
  const navigate = useNavigate()

  const { data: examData, isLoading } = useQuery({
    queryKey: ['exam-list'],
    queryFn: () => examService.getExams(),
  })

  const { data: appealData } = useQuery({
    queryKey: ['exam-appeals'],
    queryFn: () => examService.getAppeals(),
  })

  if (isLoading) return <PageLoader />

  const exams = examData?.data?.data || []
  const appeals = appealData?.data?.data || []

  const published = exams.filter((e) => e.status === 'PUBLISHED')
  const drafts = exams.filter((e) => e.status === 'DRAFT')
  const recent = [...exams].sort((a, b) => (b.id || 0) - (a.id || 0)).slice(0, 6)

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-indigo-500 via-violet-500 to-purple-500 p-6 text-white shadow-glow">
        <div className="absolute right-0 top-0 w-64 h-full opacity-10">
          <div className="absolute right-[-30px] top-[-30px] w-48 h-48 rounded-full bg-white" />
          <div className="absolute right-24 bottom-[-20px] w-32 h-32 rounded-full bg-white" />
        </div>
        <div className="relative z-10 flex items-start justify-between gap-4">
          <div>
            <p className="text-white/70 text-sm font-medium">Exam Coordination</p>
            <h2 className="text-3xl font-bold mt-0.5">Examination Overview</h2>
            <p className="text-white/70 text-sm mt-2">Author exams, schedule windows, and manage appeals.</p>
          </div>
          <div className="w-14 h-14 rounded-2xl bg-white/20 backdrop-blur flex items-center justify-center flex-shrink-0">
            <ClipboardList size={26} className="text-white" />
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <StatCard label="Total Exams" value={exams.length} icon={FileText} colorIndex={0} />
        <StatCard label="Published" value={published.length} icon={CheckCircle2} colorIndex={1} />
        <StatCard label="Drafts" value={drafts.length} icon={FilePen} colorIndex={3} />
        <StatCard label="Appeals" value={appeals.length} icon={MessageSquareWarning} colorIndex={2} />
      </div>

      <div className="card">
        <div className="flex items-center justify-between mb-4">
          <h3 className="section-title">Recent Exams</h3>
          <button
            onClick={() => navigate('/exam/exams')}
            className="text-sm text-primary-600 hover:underline font-medium flex items-center gap-1"
          >
            View all <ArrowRight size={14} />
          </button>
        </div>
        <div className="space-y-3">
          {recent.map((e) => (
            <div
              key={e.id}
              onClick={() => navigate(`/exam/exams/${e.id}`)}
              className="flex items-center gap-3 p-3 rounded-xl cursor-pointer hover:bg-primary-50 dark:hover:bg-primary-900/20 transition-colors"
            >
              <div className="w-8 h-8 rounded-lg bg-indigo-100 dark:bg-indigo-900/30 flex items-center justify-center flex-shrink-0">
                <FileText size={14} className="text-indigo-600 dark:text-indigo-400" />
              </div>
              <div className="flex-1 min-w-0">
                <p className="text-sm font-semibold truncate" style={{ color: 'var(--text-primary)' }}>{e.title}</p>
                <p className="text-xs" style={{ color: 'var(--text-muted)' }}>
                  {e.courseId ? `Course ${e.courseId}` : '—'} · {e.totalMarks ?? 0} marks
                </p>
              </div>
              <Badge variant={e.status === 'PUBLISHED' ? 'green' : 'amber'}>{e.status}</Badge>
            </div>
          ))}
          {recent.length === 0 && (
            <p className="text-sm text-center py-8" style={{ color: 'var(--text-muted)' }}>No exams yet.</p>
          )}
        </div>
      </div>
    </div>
  )
}
