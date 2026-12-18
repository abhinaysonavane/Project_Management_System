import { Alert, Box, Button, FormControl, InputLabel, MenuItem, Select, Stack, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography } from '@mui/material'
import { useCallback, useEffect, useMemo, useState } from 'react'
import EmptyState from '../components/EmptyState'
import PageHeader from '../components/PageHeader'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import api, { createDailyWorkUpdate, getDailyWorkUpdates } from '../services/api'

function today() {
  const date = new Date()
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function getErrorMessage(error) {
  return error.response?.data?.message || 'The request could not be completed.'
}

export default function DailyUpdatesPage() {
  const { user } = useAuth()
  const showToast = useFeedback()
  const isEmployee = user?.role === 'EMPLOYEE'
  const canFilterTeam = ['SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER'].includes(user?.role)
  const [updates, setUpdates] = useState([])
  const [tasks, setTasks] = useState([])
  const [projects, setProjects] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [filters, setFilters] = useState({ userId: '', taskId: '', projectId: '', fromDate: '', toDate: '' })
  const [form, setForm] = useState({
    taskProjectId: '',
    taskId: '',
    workDate: today(),
    hoursWorked: '',
    description: '',
    progressPercent: '',
  })

  const query = useMemo(() => Object.fromEntries(
    Object.entries(filters).filter(([, value]) => value !== ''),
  ), [filters])

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const [updatesResponse, tasksResponse, projectsResponse] = await Promise.all([
        getDailyWorkUpdates(query),
        api.get('/tasks'),
        api.get('/projects'),
      ])
      setUpdates(updatesResponse.data)
      setTasks(tasksResponse.data)
      setProjects(projectsResponse.data)
      setError('')
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }, [query])

  useEffect(() => {
    let active = true
    const fetchData = async () => {
      try {
        const [updatesResponse, tasksResponse, projectsResponse] = await Promise.all([
          getDailyWorkUpdates(query),
          api.get('/tasks'),
          api.get('/projects'),
        ])
        if (!active) return
        setUpdates(updatesResponse.data)
        setTasks(tasksResponse.data)
        setProjects(projectsResponse.data)
        setError('')
      } catch (requestError) {
        if (active) setError(getErrorMessage(requestError))
      } finally {
        if (active) setLoading(false)
      }
    }
    fetchData()
    return () => { active = false }
  }, [query])

  const formTasks = useMemo(() => (
    form.taskProjectId
      ? tasks.filter((task) => String(task.projectId) === String(form.taskProjectId))
      : tasks
  ), [tasks, form.taskProjectId])

  const filterTasks = useMemo(() => (
    filters.projectId
      ? tasks.filter((task) => String(task.projectId) === String(filters.projectId))
      : tasks
  ), [tasks, filters.projectId])

  const submitUpdate = async (event) => {
    event.preventDefault()
    if (!form.taskId || !form.workDate || !form.description.trim()) return
    const hours = form.hoursWorked === '' ? null : Number(form.hoursWorked)
    const progress = form.progressPercent === '' ? null : Number(form.progressPercent)
    if ((hours !== null && (!Number.isFinite(hours) || hours < 0 || hours > 24))
      || (progress !== null && (!Number.isInteger(progress) || progress < 0 || progress > 100))) {
      showToast('Hours must be between 0 and 24 and progress between 0 and 100.', 'error')
      return
    }
    setSaving(true)
    try {
      await createDailyWorkUpdate({
        taskId: Number(form.taskId),
        workDate: form.workDate,
        hoursWorked: hours,
        description: form.description.trim(),
        progressPercent: progress,
      })
      showToast('Daily work update submitted')
      setForm({ taskProjectId: '', taskId: '', workDate: today(), hoursWorked: '', description: '', progressPercent: '' })
      await loadData()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Stack spacing={3}>
      <PageHeader title="Daily work updates" description="Log daily effort and review submitted work." />
      {error && <Alert severity="error">{error}</Alert>}
      {isEmployee && (
        <Box component="form" className="content-card" onSubmit={submitUpdate} sx={{ p: 2.5 }}>
          <Typography variant="h6" sx={{ mb: 2 }}>Log today’s work</Typography>
          <Stack spacing={2}>
            <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
              <FormControl fullWidth required>
                <InputLabel>Project</InputLabel>
                <Select
                  label="Project"
                  value={form.taskProjectId || ''}
                  onChange={(event) => setForm((current) => ({ ...current, taskProjectId: event.target.value, taskId: '' }))}
                >
                  {projects.map((project) => <MenuItem key={project.id} value={project.id}>{project.name}</MenuItem>)}
                </Select>
              </FormControl>
              <FormControl fullWidth required>
                <InputLabel>Task</InputLabel>
                <Select
                  label="Task"
                  value={form.taskId}
                  onChange={(event) => setForm((current) => ({ ...current, taskId: event.target.value }))}
                >
                  {formTasks.map((task) => <MenuItem key={task.id} value={task.id}>{task.title}</MenuItem>)}
                </Select>
              </FormControl>
              <TextField
                label="Work date"
                type="date"
                required
                slotProps={{ inputLabel: { shrink: true } }}
                value={form.workDate}
                onChange={(event) => setForm((current) => ({ ...current, workDate: event.target.value }))}
              />
            </Stack>
            <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
              <TextField
                label="Hours worked"
                type="number"
                slotProps={{ htmlInput: { min: 0, max: 24, step: 0.25 } }}
                value={form.hoursWorked}
                onChange={(event) => setForm((current) => ({ ...current, hoursWorked: event.target.value }))}
              />
              <TextField
                label="Progress (%)"
                type="number"
                slotProps={{ htmlInput: { min: 0, max: 100, step: 1 } }}
                value={form.progressPercent}
                onChange={(event) => setForm((current) => ({ ...current, progressPercent: event.target.value }))}
              />
              <TextField
                label="Work summary / notes"
                required
                fullWidth
                multiline
                minRows={2}
                slotProps={{ htmlInput: { maxLength: 10000 } }}
                value={form.description}
                onChange={(event) => setForm((current) => ({ ...current, description: event.target.value }))}
              />
            </Stack>
            <Box><Button type="submit" variant="contained" disabled={saving || !form.taskId || !form.description.trim()}>
              {saving ? 'Submitting…' : 'Submit update'}
            </Button></Box>
          </Stack>
        </Box>
      )}

      <Box className="content-card" sx={{ p: 2 }}>
        <Typography variant="h6" sx={{ mb: 2 }}>Submitted updates</Typography>
        <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} className="filter-toolbar">
          {canFilterTeam && (
            <TextField
              label="User ID"
              size="small"
              type="number"
              value={filters.userId}
              onChange={(event) => setFilters((current) => ({ ...current, userId: event.target.value }))}
            />
          )}
          <FormControl size="small" sx={{ minWidth: 180 }}>
            <InputLabel>Project</InputLabel>
            <Select
              label="Project"
              value={filters.projectId}
              onChange={(event) => setFilters((current) => ({ ...current, projectId: event.target.value, taskId: '' }))}
            >
              <MenuItem value="">All projects</MenuItem>
              {projects.map((project) => <MenuItem key={project.id} value={project.id}>{project.name}</MenuItem>)}
            </Select>
          </FormControl>
          <FormControl size="small" sx={{ minWidth: 190 }}>
            <InputLabel>Task</InputLabel>
            <Select
              label="Task"
              value={filters.taskId}
              onChange={(event) => setFilters((current) => ({ ...current, taskId: event.target.value }))}
            >
              <MenuItem value="">All tasks</MenuItem>
              {filterTasks.map((task) => <MenuItem key={task.id} value={task.id}>{task.title}</MenuItem>)}
            </Select>
          </FormControl>
          <TextField
            label="From"
            type="date"
            size="small"
            slotProps={{ inputLabel: { shrink: true } }}
            value={filters.fromDate}
            onChange={(event) => setFilters((current) => ({ ...current, fromDate: event.target.value }))}
          />
          <TextField
            label="To"
            type="date"
            size="small"
            slotProps={{ inputLabel: { shrink: true } }}
            value={filters.toDate}
            onChange={(event) => setFilters((current) => ({ ...current, toDate: event.target.value }))}
          />
        </Stack>
        {loading ? (
          <Typography sx={{ py: 3 }} color="text.secondary">Loading updates…</Typography>
        ) : updates.length ? (
          <Box className="table-scroll" sx={{ mt: 2 }}>
            <Table aria-label="Daily work updates">
              <TableHead>
                <TableRow>
                  <TableCell>Date</TableCell><TableCell>Team member</TableCell><TableCell>Project / task</TableCell>
                  <TableCell>Hours</TableCell><TableCell>Progress</TableCell><TableCell>Work summary</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {updates.map((update) => (
                  <TableRow key={update.id}>
                    <TableCell>{update.workDate}</TableCell>
                    <TableCell>{update.userName}<Typography variant="caption" display="block" color="text.secondary">{update.userRole.replaceAll('_', ' ')}</Typography></TableCell>
                    <TableCell>{update.projectName}<Typography variant="caption" display="block" color="text.secondary">{update.taskTitle}</Typography></TableCell>
                    <TableCell>{update.hoursWorked ?? '—'}</TableCell>
                    <TableCell>{update.progressPercent == null ? '—' : `${update.progressPercent}%`}</TableCell>
                    <TableCell sx={{ minWidth: 220, whiteSpace: 'pre-wrap' }}>{update.description}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </Box>
        ) : <EmptyState title="No daily updates found" description="Submitted work updates will appear here." />}
      </Box>
    </Stack>
  )
}
