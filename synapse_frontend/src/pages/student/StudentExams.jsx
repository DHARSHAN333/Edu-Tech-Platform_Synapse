import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { examService } from '../../services/examService'
import { courseService } from '../../services/courseService'
import { enrollmentService } from '../../services/enrollmentService'
import { useAuth } from '../../context/AuthContext'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import SearchBar from '../../components/common/SearchBar'
import { FileText, Clock, ArrowRight } from 'lucide-react'

function fmt(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 16)
}

// A window is attemptable when the current time falls inside it (backend gates on time).
function windowState(windows) {
  const now = new Date()
  let open = null
  let upcoming = null
  for (const w of windows) {
    const start = new Date(w.startTime)
    const end = new Date(w.endTime)
    if (now >= start && now <= end) { open = w; break }
    if (now < start && (!upcoming || start < new Date(upcoming.startTime))) upcoming = w
  }
  return { open, upcoming }
}

function ExamCard({ exam, course, onStart }) {
  const { data: windowsResp } = useQuery({
    queryKey: ['exam-windows', exam.id],
    queryFn: () => examService.getWindows(exam.id),
  })
  const windows = windowsResp?.data?.data || []
  const { open, upcoming } = windowState(windows)

  return (
    <div className="card flex flex-col">
      <div className="flex items-start gap-3">
        <div className="w-10 h-10 rounded-xl bg-indigo-100 dark:bg-indigo-900/30 flex items-center justify-center flex-shrink-0">
          <FileText size={18} className="text-indigo-600 dark:text-indigo-400" />
        </div>
        <div className="flex-1 min-w-0">
          <p className="font-semibold" style={{ color: 'var(--text-primary)' }}>{exam.title}</p>
          <p className="text-xs mt-0.5" style={{ color: 'var(--text-muted)' }}>
            {course ? `${course.courseName} (${course.courseCode})` : exam.courseId}
          </p>
        </div>
        {open ? <Badge variant="green">Open now</Badge> : upcoming ? <Badge variant="amber">Scheduled</Badge> : <Badge variant="slate">Closed</Badge>}
      </div>

      <div className="flex flex-wrap gap-x-4 gap-y-1 mt-3 text-xs" style={{ color: 'var(--text-muted)' }}>
        <span>Total marks: {exam.totalMarks ?? '—'}</span>
        <span>Passing: {exam.passingMarks ?? '—'}</span>
        <span>Duration: {exam.durationMinutes ? `${exam.durationMinutes} min` : '—'}</span>
      </div>

      <div className="mt-3 text-xs flex items-center gap-1.5" style={{ color: 'var(--text-muted)' }}>
        <Clock size={13} />
        {open
          ? <span>Closes {fmt(open.endTime)}</span>
          : upcoming
            ? <span>Opens {fmt(upcoming.startTime)}</span>
            : <span>No upcoming window</span>}
      </div>

      <button
        onClick={() => onStart(exam.id)}
        disabled={!open}
        className="btn-primary w-full mt-4 disabled:opacity-50 disabled:cursor-not-allowed"
      >
        {open ? <>Start exam <ArrowRight size={16} /></> : 'Not available'}
      </button>
    </div>
  )
}

export default function StudentExams() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [search, setSearch] = useState('')

  const { data: examsResp, isLoading } = useQuery({
    queryKey: ['exam-list'],
    queryFn: () => examService.getExams(),
  })

  const { data: enrollResp } = useQuery({
    queryKey: ['student-enrollments', user.userId],
    queryFn: () => enrollmentService.getStudentEnrollments(user.userId),
  })

  const { data: coursesResp } = useQuery({
    queryKey: ['courses'],
    queryFn: () => courseService.getAll(),
  })

  if (isLoading) return <PageLoader />

  const enrolledCourseIds = new Set((enrollResp?.data?.data || []).map((e) => String(e.courseId)))
  const courseMap = Object.fromEntries((coursesResp?.data?.data || []).map((c) => [String(c.courseId), c]))
  const exams = (examsResp?.data?.data || [])
    .filter((e) => e.status === 'PUBLISHED' && enrolledCourseIds.has(String(e.courseId)))
    .filter((e) => {
      const c = courseMap[String(e.courseId)]
      return `${e.title || ''} ${c?.courseName || ''} ${c?.courseCode || ''}`.toLowerCase().includes(search.toLowerCase())
    })

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <SearchBar value={search} onChange={setSearch} placeholder="Search exams…" />
        <p className="text-sm" style={{ color: 'var(--text-muted)' }}>
          {exams.length} exam{exams.length === 1 ? '' : 's'} for your courses
        </p>
      </div>

      {exams.length === 0 ? (
        <div className="card py-12 text-center" style={{ color: 'var(--text-muted)' }}>
          No exams are available for your enrolled courses right now.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {exams.map((e) => (
            <ExamCard
              key={e.id}
              exam={e}
              course={courseMap[String(e.courseId)]}
              onStart={(id) => navigate(`/student/exams/${id}`)}
            />
          ))}
        </div>
      )}
    </div>
  )
}
