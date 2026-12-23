import { useEffect, useMemo, useState } from 'react'
import {
  Alert,
  Box,
  FormControl,
  InputLabel,
  LinearProgress,
  MenuItem,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material'
import EmptyState from '../components/EmptyState'
import PageHeader from '../components/PageHeader'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import { getActivityLogs } from '../services/api'
import api from '../services/api'

function getErrorMessage(error) {
  return error.response?.data?.message || 'The request could not be completed.'
}

export default function ActivityLogPage() {
  const { user } = useAuth()
  const showToast = useFeedback()
  const isAdmin = ['SUPER_ADMIN', 'ADMIN'].includes(user?.role)
  const [projects, setProjects] = useState([])
  const [tasks, setTasks] = useState([])
  const [users, setUsers] = useState([])
  const [filters, setFilters] = useState({ projectId: '', taskId: '', userId: '' })
  const [logs, setLogs] = useState([])
  const [loading, setLoading] = useState(true)
  const [logsLoading, setLogsLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([
      api.get('/projects'),
      api.get('/tasks'),
      isAdmin ? api.get('/users') : Promise.resolve({ data: [] }),
    ]).then(([projectResponse, taskResponse, userResponse]) => {
      if (!active) return
      setProjects(projectResponse.data)
      setTasks(taskResponse.data)
      setUsers(userResponse.data)
    }).catch((requestError) => {
      if (active) showToast(getErrorMessage(requestError), 'error')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [isAdmin, showToast])

  useEffect(() => {
    let active = true
    const params = Object.fromEntries(
      Object.entries(filters).filter(([, value]) => value !== ''),
    )
    getActivityLogs(params)
      .then(({ data }) => {
        if (active) setLogs(data)
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (active) setLogsLoading(false)
      })
    return () => { active = false }
  }, [filters])

  const availableTasks = useMemo(
    () => tasks.filter((task) => !filters.projectId || String(task.projectId) === filters.projectId),
    [filters.projectId, tasks],
  )

  const updateFilter = (name, value) => {
    setLogsLoading(true)
    setError('')
    setFilters((current) => ({
      ...current,
      [name]: value,
      ...(name === 'projectId' ? { taskId: '' } : {}),
    }))
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Activity log"
        description="Review project and task activity available to your role."
      />
      <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} className="filter-toolbar">
        <FormControl size="small" sx={{ minWidth: 210 }}>
          <InputLabel id="activity-project-filter-label">Project</InputLabel>
          <Select labelId="activity-project-filter-label" label="Project" value={filters.projectId} onChange={(event) => updateFilter('projectId', event.target.value)}>
            <MenuItem value="">All projects</MenuItem>
            {projects.map((project) => <MenuItem key={project.id} value={String(project.id)}>{project.name}</MenuItem>)}
          </Select>
        </FormControl>
        <FormControl size="small" sx={{ minWidth: 210 }}>
          <InputLabel id="activity-task-filter-label">Task</InputLabel>
          <Select labelId="activity-task-filter-label" label="Task" value={filters.taskId} onChange={(event) => updateFilter('taskId', event.target.value)}>
            <MenuItem value="">All tasks</MenuItem>
            {availableTasks.map((task) => <MenuItem key={task.id} value={String(task.id)}>{task.title}</MenuItem>)}
          </Select>
        </FormControl>
        {isAdmin && (
          <FormControl size="small" sx={{ minWidth: 210 }}>
            <InputLabel id="activity-user-filter-label">User</InputLabel>
            <Select labelId="activity-user-filter-label" label="User" value={filters.userId} onChange={(event) => updateFilter('userId', event.target.value)}>
              <MenuItem value="">All users</MenuItem>
              {users.map((item) => (
                <MenuItem key={item.id} value={String(item.id)}>{item.firstName} {item.lastName}</MenuItem>
              ))}
            </Select>
          </FormControl>
        )}
      </Stack>
      {error && <Alert severity="error">{error}</Alert>}
      <Box className="content-card table-scroll">
        {loading || logsLoading ? (
          <LinearProgress aria-label="Loading activity logs" />
        ) : logs.length ? (
          <Table aria-label="Activity logs">
            <TableHead>
              <TableRow>
                <TableCell>Activity</TableCell>
                <TableCell>User</TableCell>
                <TableCell>Project</TableCell>
                <TableCell>Date</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {logs.map((log) => (
                <TableRow key={log.id}>
                  <TableCell>
                    <Typography fontWeight={700}>{log.action.replaceAll('_', ' ')}</Typography>
                    {log.details && <Typography variant="body2" color="text.secondary">{log.details}</Typography>}
                    <Typography variant="caption" color="text.secondary">
                      {log.entityType.replaceAll('_', ' ')}{log.entityId ? ` #${log.entityId}` : ''}
                    </Typography>
                  </TableCell>
                  <TableCell>{log.userName || 'Former user'}</TableCell>
                  <TableCell>{projects.find((project) => project.id === log.projectId)?.name || '—'}</TableCell>
                  <TableCell>{new Date(log.createdAt).toLocaleString()}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        ) : (
          !error && <EmptyState title="No activity found" description="Try a different project, task, or user filter." />
        )}
      </Box>
    </Stack>
  )
}
