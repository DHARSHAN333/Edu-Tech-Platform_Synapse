import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { schedulingService } from '../../services/schedulingService'
import { courseService } from '../../services/courseService'
import { adminService } from '../../services/adminService'
import { PageLoader } from '../../components/common/LoadingSpinner'
import Modal from '../../components/common/Modal'
import Badge from '../../components/common/Badge'
import SearchBar from '../../components/common/SearchBar'
import {
  CalendarDays, DoorOpen, Clock, CalendarCheck, Plus,
  CheckCircle2, XCircle, Ban, PlayCircle, Trash2,
} from 'lucide-react'
import toast from 'react-hot-toast'
import clsx from 'clsx'
import { isEndAfterStart, formatCurrency } from '../../utils/helpers'

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']
const RECURRENCES = ['WEEKLY', 'DAILY', 'NONE']
const TERM_STATUSES = ['PLANNED', 'ACTIVE', 'COMPLETED', 'ARCHIVED']
const ROOM_STATUSES = ['ACTIVE', 'INACTIVE', 'MAINTENANCE']

const TERM_STATUS_BADGE = { PLANNED: 'amber', ACTIVE: 'green', COMPLETED: 'slate', ARCHIVED: 'slate' }
const ROOM_STATUS_BADGE = { ACTIVE: 'green', INACTIVE: 'slate', MAINTENANCE: 'amber' }
const RES_STATUS_BADGE = { PENDING: 'amber', APPROVED: 'green', REJECTED: 'rose', CANCELLED: 'slate' }

const fmtDate = (d) => {
  if (!d) return '—'
  const dt = new Date(d)
  if (isNaN(dt)) return d
  return dt.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' })
}

const fmtTime = (t) => {
  if (!t) return '—'
  // "HH:mm:ss" -> "HH:mm"
  return String(t).slice(0, 5)
}

const fmtDateTime = (d) => {
  if (!d) return '—'
  const dt = new Date(d)
  if (isNaN(dt)) return d
  return dt.toLocaleString(undefined, { year: 'numeric', month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

const errMsg = (err, fallback) => err?.response?.data?.message || fallback

const TH = ({ children }) => (
  <th className="text-left py-3 px-4 font-medium" style={{ color: 'var(--text-muted)' }}>{children}</th>
)

const TableShell = ({ headers, children }) => (
  <div className="card overflow-hidden p-0">
    <div className="overflow-x-auto">
      <table className="w-full text-sm">
        <thead>
          <tr className="border-b" style={{ borderColor: 'var(--border)', backgroundColor: 'var(--bg-base)' }}>
            {headers.map((h) => <TH key={h}>{h}</TH>)}
          </tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  </div>
)

const Field = ({ label, children }) => (
  <div>
    <label className="block text-xs font-medium mb-1" style={{ color: 'var(--text-secondary)' }}>{label}</label>
    {children}
  </div>
)

// ---------------- Terms ----------------
function TermsTab() {
  const qc = useQueryClient()
  const [modal, setModal] = useState(false)
  const [form, setForm] = useState({ name: '', startDate: '', endDate: '', status: 'PLANNED', amount: '' })
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [deleteTarget, setDeleteTarget] = useState(null)

  const { data, isLoading } = useQuery({
    queryKey: ['sched-terms'],
    queryFn: () => schedulingService.getTerms(),
  })

  const createMut = useMutation({
    mutationFn: (payload) => schedulingService.createTerm(payload),
    onSuccess: () => {
      toast.success('Term created')
      setModal(false)
      setForm({ name: '', startDate: '', endDate: '', status: 'PLANNED', amount: '' })
      qc.invalidateQueries({ queryKey: ['sched-terms'] })
    },
    onError: (err) => toast.error(errMsg(err, 'Failed to create term')),
  })

  const statusMut = useMutation({
    mutationFn: ({ id, status }) => schedulingService.updateTerm(id, { status }),
    onSuccess: () => {
      toast.success('Term activated')
      qc.invalidateQueries({ queryKey: ['sched-terms'] })
    },
    onError: (err) => toast.error(errMsg(err, 'Failed to update term')),
  })

  const completeMut = useMutation({
    mutationFn: (id) => schedulingService.updateTerm(id, { status: 'COMPLETED' }),
    onSuccess: () => {
      toast.success('Term marked completed')
      qc.invalidateQueries({ queryKey: ['sched-terms'] })
    },
    onError: (err) => toast.error(errMsg(err, 'Failed to update term')),
  })

  const deleteMut = useMutation({
    mutationFn: (id) => schedulingService.deleteTerm(id),
    onSuccess: () => {
      toast.success('Term deleted')
      setDeleteTarget(null)
      qc.invalidateQueries({ queryKey: ['sched-terms'] })
    },
    onError: (err) => toast.error(errMsg(err, 'Failed to delete term')),
  })

  const allTerms = data?.data?.data || []
  const terms = allTerms.filter((t) => {
    const matchSearch = String(t.name).toLowerCase().includes(search.toLowerCase())
    const matchStatus = statusFilter === 'ALL' || t.status === statusFilter
    return matchSearch && matchStatus
  })
  const datesOk = isEndAfterStart(form.startDate, form.endDate)
  const valid = form.name.trim() && form.startDate && form.endDate && form.status && Number(form.amount) > 0 && datesOk

  const submit = () => {
    if (!valid) return
    createMut.mutate({
      name: form.name.trim(),
      startDate: form.startDate,
      endDate: form.endDate,
      status: form.status,
      amount: Number(form.amount),
    })
  }

  return (
    <>
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex flex-col sm:flex-row gap-3 flex-1">
          <SearchBar value={search} onChange={setSearch} placeholder="Search terms…" />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input sm:w-44">
            <option value="ALL">All statuses</option>
            {TERM_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
        </div>
        <button onClick={() => setModal(true)} className="btn-primary flex items-center gap-2">
          <Plus size={16} /> New term
        </button>
      </div>

      {isLoading ? <PageLoader /> : (
        <TableShell headers={['Name', 'Start date', 'End date', 'Amount', 'Status', '']}>
          {terms.map((t) => (
            <tr key={t.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
              <td className="py-3 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>{t.name}</td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{fmtDate(t.startDate)}</td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{fmtDate(t.endDate)}</td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{t.amount != null ? formatCurrency(t.amount, 'INR') : '—'}</td>
              <td className="py-3 px-4"><Badge variant={TERM_STATUS_BADGE[t.status] || 'slate'}>{t.status}</Badge></td>
              <td className="py-3 px-4">
                <div className="flex items-center justify-end gap-2">
                  {t.status === 'PLANNED' && (
                    <button
                      onClick={() => statusMut.mutate({ id: t.id, status: 'ACTIVE' })}
                      disabled={statusMut.isPending}
                      className="inline-flex items-center gap-1 text-xs px-2.5 py-1.5 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 dark:bg-emerald-900/20 dark:text-emerald-300 rounded-lg font-medium transition-colors disabled:opacity-50"
                      title="Activate term"
                    >
                      <PlayCircle size={13} /> Set Active
                    </button>
                  )}
                  {t.status === 'ACTIVE' && (
                    <button
                      onClick={() => completeMut.mutate(t.id)}
                      disabled={completeMut.isPending}
                      className="inline-flex items-center gap-1 text-xs px-2.5 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-600 dark:bg-slate-700 dark:text-slate-200 rounded-lg font-medium transition-colors disabled:opacity-50"
                      title="End term"
                    >
                      <CheckCircle2 size={13} /> End term
                    </button>
                  )}
                  <button
                    onClick={() => setDeleteTarget(t)}
                    className="p-1.5 text-slate-400 hover:text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-900/20 rounded-lg transition-colors"
                    title="Delete term"
                  >
                    <Trash2 size={15} />
                  </button>
                </div>
              </td>
            </tr>
          ))}
          {terms.length === 0 && (
            <tr><td colSpan={6} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>No terms found</td></tr>
          )}
        </TableShell>
      )}

      <Modal open={modal} onClose={() => setModal(false)} title="New term">
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); if (valid && !createMut.isPending) submit() }}>
          <Field label="Term name">
            <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="input w-full" placeholder="Fall 2026" />
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Field label="Start date">
              <input type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} className="input w-full" />
            </Field>
            <Field label="End date">
              <input type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} className="input w-full" />
            </Field>
          </div>
          {!datesOk && <p className="text-xs text-rose-500">End date must be after start date.</p>}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Field label="Term fee amount (₹)">
              <input type="number" min="0" step="0.01" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} className="input w-full" placeholder="5000" />
            </Field>
            <Field label="Status">
              <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })} className="input w-full">
                {TERM_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </Field>
          </div>
          <p className="text-xs" style={{ color: 'var(--text-muted)' }}>
            This fee is used to pre-fill the invoice sheet for all courses in this term. Only one term can be active at a time.
          </p>
          <div className="flex gap-3">
            <button type="button" onClick={() => setModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!valid || createMut.isPending} className="btn-primary flex-1">
              {createMut.isPending ? 'Creating…' : 'Create term'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Delete confirm */}
      <Modal open={!!deleteTarget} onClose={() => setDeleteTarget(null)} title="Delete term" size="sm">
        <div className="space-y-4">
          <div className="flex items-start gap-3 p-3 rounded-xl bg-rose-50 dark:bg-rose-900/20 border border-rose-100 dark:border-rose-800">
            <Trash2 size={18} className="text-rose-500 flex-shrink-0 mt-0.5" />
            <p className="text-sm font-semibold text-rose-700 dark:text-rose-300">
              Delete term “{deleteTarget?.name}”? This cannot be undone.
            </p>
          </div>
          <div className="flex gap-3">
            <button onClick={() => setDeleteTarget(null)} className="btn-secondary flex-1">Cancel</button>
            <button onClick={() => deleteMut.mutate(deleteTarget?.id)} disabled={deleteMut.isPending} className="btn-danger flex-1">
              {deleteMut.isPending ? 'Deleting…' : 'Delete'}
            </button>
          </div>
        </div>
      </Modal>
    </>
  )
}

// ---------------- Rooms ----------------
function RoomsTab() {
  const qc = useQueryClient()
  const [modal, setModal] = useState(false)
  const EMPTY = { name: '', code: '', building: '', capacity: '', type: '', status: 'ACTIVE' }
  const [form, setForm] = useState(EMPTY)

  const { data, isLoading } = useQuery({
    queryKey: ['sched-rooms'],
    queryFn: () => schedulingService.getRooms(),
  })

  const createMut = useMutation({
    mutationFn: (payload) => schedulingService.createRoom(payload),
    onSuccess: () => {
      toast.success('Room added')
      setModal(false)
      setForm(EMPTY)
      qc.invalidateQueries({ queryKey: ['sched-rooms'] })
    },
    onError: (err) => toast.error(errMsg(err, 'Failed to add room')),
  })

  const rooms = data?.data?.data || []
  const valid = form.name.trim() && form.code.trim() && form.building.trim() && form.capacity !== '' && Number(form.capacity) > 0

  const submit = () => {
    if (!valid) return
    createMut.mutate({
      name: form.name.trim(),
      code: form.code.trim(),
      building: form.building.trim(),
      capacity: Number(form.capacity),
      resourcesAvailable: form.type.trim(),
      status: form.status,
    })
  }

  return (
    <>
      <div className="flex justify-end">
        <button onClick={() => setModal(true)} className="btn-primary flex items-center gap-2">
          <Plus size={16} /> Add room
        </button>
      </div>

      {isLoading ? <PageLoader /> : (
        <TableShell headers={['Name', 'Code', 'Building', 'Capacity', 'Status']}>
          {rooms.map((r) => (
            <tr key={r.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
              <td className="py-3 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>{r.name}</td>
              <td className="py-3 px-4 font-mono text-xs" style={{ color: 'var(--text-muted)' }}>{r.code}</td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{r.building}</td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{r.capacity}</td>
              <td className="py-3 px-4"><Badge variant={ROOM_STATUS_BADGE[r.status] || 'slate'}>{r.status}</Badge></td>
            </tr>
          ))}
          {rooms.length === 0 && (
            <tr><td colSpan={5} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>No rooms yet</td></tr>
          )}
        </TableShell>
      )}

      <Modal open={modal} onClose={() => setModal(false)} title="Add room">
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); if (valid && !createMut.isPending) submit() }}>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Field label="Room name">
              <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="input w-full" placeholder="Lecture Hall A" />
            </Field>
            <Field label="Room code">
              <input value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} className="input w-full" placeholder="LH-A" />
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Field label="Building">
              <input value={form.building} onChange={(e) => setForm({ ...form, building: e.target.value })} className="input w-full" placeholder="Main Building" />
            </Field>
            <Field label="Capacity">
              <input type="number" min="1" value={form.capacity} onChange={(e) => setForm({ ...form, capacity: e.target.value })} className="input w-full" placeholder="120" />
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Field label="Type">
              <input value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })} className="input w-full" placeholder="Projector, Whiteboard" />
            </Field>
            <Field label="Status">
              <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })} className="input w-full">
                {ROOM_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </Field>
          </div>
          <div className="flex gap-3">
            <button type="button" onClick={() => setModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!valid || createMut.isPending} className="btn-primary flex-1">
              {createMut.isPending ? 'Adding…' : 'Add room'}
            </button>
          </div>
        </form>
      </Modal>
    </>
  )
}

// ---------------- Schedules ----------------
function SchedulesTab() {
  const qc = useQueryClient()
  const [modal, setModal] = useState(false)
  const EMPTY = {
    termId: '', courseId: '', instructorId: '', roomId: '', title: '',
    dayOfWeek: 'MONDAY', startTime: '', endTime: '', recurrenceRule: 'WEEKLY',
    startDate: '', endDate: '',
  }
  const [form, setForm] = useState(EMPTY)
  const [search, setSearch] = useState('')

  const { data, isLoading } = useQuery({
    queryKey: ['sched-schedules'],
    queryFn: () => schedulingService.getSchedules(),
  })

  // Lookups for dropdowns (rooms/terms from scheduling, courses from course-service, instructors from IAM)
  const { data: roomsData } = useQuery({ queryKey: ['sched-rooms'], queryFn: () => schedulingService.getRooms() })
  const { data: termsData } = useQuery({ queryKey: ['sched-terms'], queryFn: () => schedulingService.getTerms() })
  const { data: coursesData } = useQuery({ queryKey: ['courses'], queryFn: () => courseService.getAll() })
  const { data: usersData } = useQuery({ queryKey: ['admin-users'], queryFn: () => adminService.getUsersSilent() })

  const createMut = useMutation({
    mutationFn: (payload) => schedulingService.createSchedule(payload),
    onSuccess: () => {
      toast.success('Schedule created')
      setModal(false)
      setForm(EMPTY)
      qc.invalidateQueries({ queryKey: ['sched-schedules'] })
    },
    // 404 (bad roomId) and 409 (conflict) backend messages surface here
    onError: (err) => toast.error(errMsg(err, 'Failed to create schedule')),
  })

  const allSchedules = data?.data?.data || []
  const rooms = roomsData?.data?.data || []
  const terms = termsData?.data?.data || []
  const courses = coursesData?.data?.data || []
  const instructors = (usersData?.data?.data || []).filter((u) => u.role === 'INSTRUCTOR' && u.active && !u.deleted)

  const roomMap = Object.fromEntries(rooms.map((r) => [String(r.id), r]))
  const courseMap = Object.fromEntries(courses.map((c) => [String(c.courseId), c]))
  const instructorMap = Object.fromEntries(instructors.map((u) => [String(u.userId), u]))
  const schedules = allSchedules.filter((s) =>
    `${s.title || ''} ${courseMap[String(s.courseId)]?.courseName || ''}`.toLowerCase().includes(search.toLowerCase()),
  )

  const timeOk = isEndAfterStart(form.startTime, form.endTime)
  const datesOk = isEndAfterStart(form.startDate, form.endDate)
  const valid =
    form.termId.trim() && form.courseId.trim() && form.instructorId.trim() &&
    form.roomId !== '' && Number(form.roomId) > 0 && form.title.trim() &&
    form.dayOfWeek && form.startTime && form.endTime && form.recurrenceRule &&
    form.startDate && form.endDate && timeOk && datesOk

  const withSeconds = (t) => (t && t.length === 5 ? `${t}:00` : t)

  const submit = () => {
    if (!valid) return
    createMut.mutate({
      termId: form.termId.trim(),
      courseId: form.courseId.trim(),
      instructorId: form.instructorId.trim(),
      roomId: Number(form.roomId),
      title: form.title.trim(),
      dayOfWeek: form.dayOfWeek,
      startTime: withSeconds(form.startTime),
      endTime: withSeconds(form.endTime),
      recurrenceRule: form.recurrenceRule,
      startDate: form.startDate,
      endDate: form.endDate,
    })
  }

  return (
    <>
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <SearchBar value={search} onChange={setSearch} placeholder="Search schedules…" />
        <button onClick={() => setModal(true)} className="btn-primary flex items-center gap-2">
          <Plus size={16} /> New schedule
        </button>
      </div>

      {isLoading ? <PageLoader /> : (
        <TableShell headers={['Title', 'Course', 'Instructor', 'Room', 'Day', 'Time']}>
          {schedules.map((s) => (
            <tr key={s.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
              <td className="py-3 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>{s.title}</td>
              <td className="py-3 px-4 text-xs" style={{ color: 'var(--text-muted)' }}>{courseMap[String(s.courseId)] ? `${courseMap[String(s.courseId)].courseName} (${courseMap[String(s.courseId)].courseCode})` : s.courseId}</td>
              <td className="py-3 px-4 text-xs" style={{ color: 'var(--text-muted)' }}>{instructorMap[String(s.instructorId)] ? `${instructorMap[String(s.instructorId)].firstName} ${instructorMap[String(s.instructorId)].lastName}` : s.instructorId}</td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{roomMap[String(s.roomId)] ? roomMap[String(s.roomId)].name : s.roomId}</td>
              <td className="py-3 px-4"><Badge variant="purple">{s.dayOfWeek}</Badge></td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{fmtTime(s.startTime)} – {fmtTime(s.endTime)}</td>
            </tr>
          ))}
          {schedules.length === 0 && (
            <tr><td colSpan={6} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>No schedules yet</td></tr>
          )}
        </TableShell>
      )}

      <Modal open={modal} onClose={() => setModal(false)} title="New schedule" size="lg">
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); if (valid && !createMut.isPending) submit() }}>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Field label="Term">
              <select value={form.termId} onChange={(e) => setForm({ ...form, termId: e.target.value })} className="input w-full">
                <option value="">— Select term —</option>
                {terms.map((t) => <option key={t.id} value={String(t.id)}>{t.name}</option>)}
              </select>
            </Field>
            <Field label="Course">
              <select value={form.courseId} onChange={(e) => setForm({ ...form, courseId: e.target.value })} className="input w-full">
                <option value="">— Select course —</option>
                {courses.map((c) => <option key={c.courseId} value={String(c.courseId)}>{c.courseName} ({c.courseCode})</option>)}
              </select>
            </Field>
            <Field label="Instructor">
              <select value={form.instructorId} onChange={(e) => setForm({ ...form, instructorId: e.target.value })} className="input w-full">
                <option value="">— Select instructor —</option>
                {instructors.map((u) => <option key={u.userId} value={String(u.userId)}>{u.firstName} {u.lastName}</option>)}
              </select>
            </Field>
            <Field label="Room">
              <select value={form.roomId} onChange={(e) => setForm({ ...form, roomId: e.target.value })} className="input w-full">
                <option value="">— Select room —</option>
                {rooms.map((r) => <option key={r.id} value={String(r.id)}>{r.name} ({r.code})</option>)}
              </select>
            </Field>
          </div>
          <Field label="Title">
            <input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="input w-full" placeholder="Intro to CS — Lecture" />
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Field label="Day of week">
              <select value={form.dayOfWeek} onChange={(e) => setForm({ ...form, dayOfWeek: e.target.value })} className="input w-full">
                {DAYS.map((d) => <option key={d} value={d}>{d}</option>)}
              </select>
            </Field>
            <Field label="Start time">
              <input type="time" value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} className="input w-full" />
            </Field>
            <Field label="End time">
              <input type="time" value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} className="input w-full" />
            </Field>
          </div>
          {!timeOk && <p className="text-xs text-rose-500">End time must be after start time.</p>}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Field label="Recurrence">
              <select value={form.recurrenceRule} onChange={(e) => setForm({ ...form, recurrenceRule: e.target.value })} className="input w-full">
                {RECURRENCES.map((r) => <option key={r} value={r}>{r}</option>)}
              </select>
            </Field>
            <Field label="Start date">
              <input type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} className="input w-full" />
            </Field>
            <Field label="End date">
              <input type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} className="input w-full" />
            </Field>
          </div>
          {!datesOk && <p className="text-xs text-rose-500">End date must not be before start date.</p>}
          <div className="flex gap-3">
            <button type="button" onClick={() => setModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!valid || createMut.isPending} className="btn-primary flex-1">
              {createMut.isPending ? 'Creating…' : 'Create schedule'}
            </button>
          </div>
        </form>
      </Modal>
    </>
  )
}

// ---------------- Reservations ----------------
function ReservationsTab() {
  const qc = useQueryClient()
  const [modal, setModal] = useState(false)
  const EMPTY = { roomId: '', startTime: '', endTime: '', purpose: '' }
  const [form, setForm] = useState(EMPTY)
  const [statusFilter, setStatusFilter] = useState('ALL')

  const { data, isLoading } = useQuery({
    queryKey: ['sched-reservations'],
    queryFn: () => schedulingService.getReservations(),
  })
  const { data: roomsData } = useQuery({ queryKey: ['sched-rooms'], queryFn: () => schedulingService.getRooms() })
  const rooms = roomsData?.data?.data || []
  const roomMap = Object.fromEntries(rooms.map((r) => [String(r.id), r]))

  const invalidate = () => qc.invalidateQueries({ queryKey: ['sched-reservations'] })

  const createMut = useMutation({
    mutationFn: (payload) => schedulingService.createReservation(payload),
    onSuccess: () => {
      toast.success('Reservation requested')
      setModal(false)
      setForm(EMPTY)
      invalidate()
    },
    onError: (err) => toast.error(errMsg(err, 'Failed to create reservation')),
  })

  const approveMut = useMutation({
    mutationFn: (id) => schedulingService.approveReservation(id),
    onSuccess: () => { toast.success('Reservation approved'); invalidate() },
    onError: (err) => toast.error(errMsg(err, 'Failed to approve')),
  })
  const rejectMut = useMutation({
    mutationFn: (id) => schedulingService.rejectReservation(id),
    onSuccess: () => { toast.success('Reservation rejected'); invalidate() },
    onError: (err) => toast.error(errMsg(err, 'Failed to reject')),
  })
  const cancelMut = useMutation({
    mutationFn: (id) => schedulingService.cancelReservation(id),
    onSuccess: () => { toast.success('Reservation cancelled'); invalidate() },
    onError: (err) => toast.error(errMsg(err, 'Failed to cancel')),
  })

  const allReservations = data?.data?.data || []
  const reservations = statusFilter === 'ALL'
    ? allReservations
    : allReservations.filter((r) => r.status === statusFilter)
  const timeOk = isEndAfterStart(form.startTime, form.endTime)
  const valid =
    form.roomId !== '' && Number(form.roomId) > 0 &&
    form.startTime && form.endTime && form.purpose.trim() && timeOk

  // datetime-local "YYYY-MM-DDTHH:mm" -> append seconds
  const withSeconds = (dt) => (dt && dt.length === 16 ? `${dt}:00` : dt)

  const submit = () => {
    if (!valid) return
    createMut.mutate({
      resourceType: 'ROOM',
      roomId: Number(form.roomId),
      resourceId: null,
      startTime: withSeconds(form.startTime),
      endTime: withSeconds(form.endTime),
      purpose: form.purpose.trim(),
    })
  }

  const anyActing = approveMut.isPending || rejectMut.isPending || cancelMut.isPending

  return (
    <>
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input sm:w-44">
          <option value="ALL">All statuses</option>
          {['PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'].map((s) => <option key={s} value={s}>{s}</option>)}
        </select>
        <button onClick={() => setModal(true)} className="btn-primary flex items-center gap-2">
          <Plus size={16} /> New reservation
        </button>
      </div>

      {isLoading ? <PageLoader /> : (
        <TableShell headers={['Room', 'Start', 'End', 'Status', 'Actions']}>
          {reservations.map((r) => (
            <tr key={r.id} className="border-b transition-colors hover:bg-primary-50/30 dark:hover:bg-primary-900/10" style={{ borderColor: 'var(--border)' }}>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{r.roomId != null ? (roomMap[String(r.roomId)] ? roomMap[String(r.roomId)].name : r.roomId) : '—'}</td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{fmtDateTime(r.startTime)}</td>
              <td className="py-3 px-4" style={{ color: 'var(--text-muted)' }}>{fmtDateTime(r.endTime)}</td>
              <td className="py-3 px-4"><Badge variant={RES_STATUS_BADGE[r.status] || 'slate'}>{r.status}</Badge></td>
              <td className="py-3 px-4">
                <div className="flex items-center gap-2">
                  {r.status === 'PENDING' && (
                    <>
                      <button
                        onClick={() => approveMut.mutate(r.id)}
                        disabled={anyActing}
                        className="flex items-center gap-1 text-xs px-2.5 py-1.5 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 rounded-lg font-medium transition-colors disabled:opacity-50"
                        title="Approve"
                      >
                        <CheckCircle2 size={13} /> Approve
                      </button>
                      <button
                        onClick={() => rejectMut.mutate(r.id)}
                        disabled={anyActing}
                        className="flex items-center gap-1 text-xs px-2.5 py-1.5 bg-rose-50 hover:bg-rose-100 text-rose-700 rounded-lg font-medium transition-colors disabled:opacity-50"
                        title="Reject"
                      >
                        <XCircle size={13} /> Reject
                      </button>
                    </>
                  )}
                  {r.status !== 'CANCELLED' && r.status !== 'REJECTED' && (
                    <button
                      onClick={() => cancelMut.mutate(r.id)}
                      disabled={anyActing}
                      className="flex items-center gap-1 text-xs px-2.5 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-600 rounded-lg font-medium transition-colors disabled:opacity-50"
                      title="Cancel"
                    >
                      <Ban size={13} /> Cancel
                    </button>
                  )}
                </div>
              </td>
            </tr>
          ))}
          {reservations.length === 0 && (
            <tr><td colSpan={5} className="py-12 text-center" style={{ color: 'var(--text-muted)' }}>No reservations found</td></tr>
          )}
        </TableShell>
      )}

      <Modal open={modal} onClose={() => setModal(false)} title="New reservation">
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); if (valid && !createMut.isPending) submit() }}>
          <Field label="Room">
            <select
              value={form.roomId}
              onChange={(e) => setForm({ ...form, roomId: e.target.value })}
              className="input w-full"
            >
              <option value="">— Select room —</option>
              {rooms.map((r) => <option key={r.id} value={String(r.id)}>{r.name} ({r.code})</option>)}
            </select>
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Field label="Start">
              <input type="datetime-local" value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} className="input w-full" />
            </Field>
            <Field label="End">
              <input type="datetime-local" value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} className="input w-full" />
            </Field>
          </div>
          {!timeOk && <p className="text-xs text-rose-500">End must be after start.</p>}
          <Field label="Purpose">
            <input value={form.purpose} onChange={(e) => setForm({ ...form, purpose: e.target.value })} className="input w-full" placeholder="Exam" />
          </Field>
          <div className="flex gap-3">
            <button type="button" onClick={() => setModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button type="submit" disabled={!valid || createMut.isPending} className="btn-primary flex-1">
              {createMut.isPending ? 'Requesting…' : 'Request reservation'}
            </button>
          </div>
        </form>
      </Modal>
    </>
  )
}

// ---------------- Page ----------------
const TABS = [
  { key: 'terms', label: 'Terms', icon: CalendarDays },
  { key: 'rooms', label: 'Rooms', icon: DoorOpen },
  { key: 'schedules', label: 'Schedules', icon: Clock },
  { key: 'reservations', label: 'Reservations', icon: CalendarCheck },
]

export default function Scheduling() {
  const [tab, setTab] = useState('terms')

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <p className="text-sm" style={{ color: 'var(--text-muted)' }}>
          Manage academic terms, rooms, class schedules, and resource reservations
        </p>
      </div>

      <div className="tab-bar">
        {TABS.map((t) => (
          <button
            key={t.key}
            onClick={() => setTab(t.key)}
            className={clsx('tab-btn', tab === t.key && 'active')}
          >
            <t.icon size={14} />
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'terms' && <TermsTab />}
      {tab === 'rooms' && <RoomsTab />}
      {tab === 'schedules' && <SchedulesTab />}
      {tab === 'reservations' && <ReservationsTab />}
    </div>
  )
}
