import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { examService } from '../../services/examService'
import { courseService } from '../../services/courseService'
import { useAuth } from '../../context/AuthContext'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Badge from '../../components/common/Badge'
import SearchBar from '../../components/common/SearchBar'
import { FileText, Settings2 } from 'lucide-react'

export default function InstructorExams() {
  const { user } = useAuth()
  const navigate = useNavigate()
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

  if (isLoading) return <PageLoader />

  const exams = (data?.data?.data || [])
    .filter((e) => e.instructorId === user.userId)
    .filter((e) => `${e.title || ''}`.toLowerCase().includes(search.toLowerCase()))
    .filter((e) => statusFilter === 'ALL' || e.status === statusFilter)

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center gap-3">
        <SearchBar value={search} onChange={setSearch} placeholder="Search exams…" />
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input sm:w-40">
          <option value="ALL">All statuses</option>
          <option value="DRAFT">DRAFT</option>
          <option value="PUBLISHED">PUBLISHED</option>
        </select>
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
                <th className="py-3 px-4" />
              </tr>
            </thead>
            <tbody>
              {exams.map((e) => {
                const c = courseMap[String(e.courseId)]
                return (
                  <tr key={e.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
                    <td className="py-3 px-4">
                      <div className="flex items-center gap-3">
                        <div className="w-8 h-8 rounded-lg bg-emerald-100 dark:bg-emerald-900/30 flex items-center justify-center flex-shrink-0">
                          <FileText size={14} className="text-emerald-600 dark:text-emerald-400" />
                        </div>
                        <span className="font-medium" style={{ color: 'var(--text-primary)' }}>{e.title}</span>
                      </div>
                    </td>
                    <td className="py-3 px-4 text-xs" style={{ color: 'var(--text-muted)' }}>{c ? `${c.courseName} (${c.courseCode})` : (e.courseId || '—')}</td>
                    <td className="py-3 px-4"><Badge variant={e.status === 'PUBLISHED' ? 'green' : 'amber'}>{e.status}</Badge></td>
                    <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{e.totalMarks ?? '—'}</td>
                    <td className="py-3 px-4">
                      <div className="flex items-center justify-end">
                        <button
                          onClick={() => navigate(`/instructor/exams/${e.id}`)}
                          className="flex items-center gap-1 text-xs px-3 py-1.5 rounded-lg font-medium transition-colors"
                          style={{ backgroundColor: 'var(--bg-base)', color: 'var(--text-secondary)' }}
                        >
                          <Settings2 size={13} /> Manage questions
                        </button>
                      </div>
                    </td>
                  </tr>
                )
              })}
              {exams.length === 0 && (
                <tr>
                  <td colSpan={5} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>
                    No exams assigned to you yet. The exam coordinator assigns exams to instructors.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}
