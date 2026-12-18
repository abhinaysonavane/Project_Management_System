import {
  ArrowRight as ArrowForward,
  ClipboardCheck as AssignmentTurnedInOutlined,
  CalendarX as EventBusyOutlined,
  Folder as FolderOutlined,
  Hourglass,
  ClipboardClock as PendingActionsOutlined,
  MessageSquareText as RateReviewOutlined,
  ListTodo as TaskAltOutlined,
} from 'lucide-react'
import {
  Alert,
  Box,
  Card,
  CardActionArea,
  CardContent,
  LinearProgress,
  Skeleton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import EmptyState from '../components/EmptyState'
import PageHeader from '../components/PageHeader'
import { StatusChip } from '../components/StatusChip'
import api from '../services/api'

const metrics = [
  { key: 'totalProjects', label: 'Total projects', icon: <FolderOutlined />, color: '#3B82F6', path: '/projects' },
  { key: 'ongoingProjects', label: 'Ongoing projects', icon: <Hourglass size={20} />, color: '#F59E0B', path: '/projects' },
  { key: 'completedProjects', label: 'Completed projects', icon: <TaskAltOutlined />, color: '#16A34A', path: '/projects' },
  { key: 'pendingTasks', label: 'Pending tasks', icon: <PendingActionsOutlined />, color: '#64748B', path: '/tasks' },
  { key: 'inProgressTasks', label: 'In progress', icon: <AssignmentTurnedInOutlined />, color: '#3B82F6', path: '/tasks' },
  { key: 'underReviewTasks', label: 'Under review', icon: <RateReviewOutlined />, color: '#D97706', path: '/tasks' },
  { key: 'overdueTasks', label: 'Overdue tasks', icon: <EventBusyOutlined />, color: '#DC2626', path: '/tasks' },
]

function formatDate(value) {
  if (!value) return '—'
  return new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric' }).format(new Date(value))
}

export default function DashboardPage() {
  const [summary, setSummary] = useState(null)
  const [projects, setProjects] = useState([])
  const [tasks, setTasks] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([
      api.get('/reports/summary'),
      api.get('/projects'),
      api.get('/tasks'),
    ])
      .then(([summaryResponse, projectResponse, taskResponse]) => {
        if (!active) return
        setSummary(summaryResponse.data)
        setProjects(projectResponse.data)
        setTasks(taskResponse.data)
      })
      .catch((requestError) => {
        if (active) setError(requestError.response?.data?.message || 'Dashboard data could not be loaded.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  const recentItems = [
    ...projects.map((project) => ({
      id: `project-${project.id}`,
      name: project.name,
      kind: 'Project',
      status: project.status,
      date: project.updatedAt || project.createdAt,
      to: '/projects',
    })),
    ...tasks.map((task) => ({
      id: `task-${task.id}`,
      name: task.title,
      kind: 'Task',
      status: task.status,
      date: task.updatedAt || task.createdAt,
      to: '/tasks',
    })),
  ]
    .sort((left, right) => new Date(right.date || 0) - new Date(left.date || 0))
    .slice(0, 6)

  return (
    <Stack spacing={3}>
      <PageHeader title="Dashboard" description="A clear view of your projects, tasks, and priorities." />
      {error && <Alert severity="error">{error}</Alert>}

      <Box className="kpi-grid">
        {loading
          ? metrics.map((metric) => (
            <Card key={metric.key} className="kpi-card">
              <CardContent><Skeleton width="45%" /><Skeleton width="60%" height={42} /></CardContent>
            </Card>
          ))
          : metrics.map((metric) => (
            <Card key={metric.key} className="kpi-card">
              <CardActionArea component={Link} to={metric.path} className="kpi-action">
                <CardContent>
                  <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
                    <Typography variant="body2" color="text.secondary">{metric.label}</Typography>
                    <Box className="metric-icon" sx={{ color: metric.color, bgcolor: `${metric.color}14` }}>{metric.icon}</Box>
                  </Stack>
                  <Typography variant="h4" className="metric-value">{summary?.[metric.key] ?? 0}</Typography>
                </CardContent>
              </CardActionArea>
            </Card>
          ))}
      </Box>

      <Card className="content-card">
        <CardContent sx={{ p: { xs: 2, sm: 3 } }}>
          <Stack direction="row" sx={{ mb: 2, alignItems: 'center', justifyContent: 'space-between' }}>
            <Box>
              <Typography variant="h6">Recent activity</Typography>
              <Typography variant="body2" color="text.secondary">Your latest projects and tasks</Typography>
            </Box>
            <ArrowForward size={18} />
          </Stack>
          {loading ? (
            <Box><Skeleton height={46} /><Skeleton height={46} /><Skeleton height={46} /></Box>
          ) : recentItems.length ? (
            <Box className="table-scroll">
              <Table aria-label="Recent projects and tasks">
                <TableHead>
                  <TableRow>
                    <TableCell>Item</TableCell>
                    <TableCell>Type</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>Updated</TableCell>
                    <TableCell align="right" />
                  </TableRow>
                </TableHead>
                <TableBody>
                  {recentItems.map((item) => (
                    <TableRow key={item.id} hover>
                      <TableCell><Typography fontWeight={600}>{item.name}</Typography></TableCell>
                      <TableCell>{item.kind}</TableCell>
                      <TableCell><StatusChip value={item.status} /></TableCell>
                      <TableCell>{formatDate(item.date)}</TableCell>
                      <TableCell align="right">
                        <Typography component={Link} to={item.to} className="text-link">Open</Typography>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Box>
          ) : (
            <EmptyState title="No recent items" description="Projects and tasks will appear here as your team gets started." />
          )}
        </CardContent>
      </Card>

      {!loading && projects.length > 0 && (
        <Card className="content-card">
          <CardContent sx={{ p: { xs: 2, sm: 3 } }}>
            <Typography variant="h6" sx={{ mb: 2 }}>Project progress</Typography>
            <Stack spacing={2.25}>
              {projects.slice(0, 4).map((project) => (
                <Box key={project.id}>
                  <Stack direction="row" sx={{ mb: 0.75, justifyContent: 'space-between' }}>
                    <Typography variant="body2" fontWeight={600}>{project.name}</Typography>
                    <Typography variant="caption" color="text.secondary">{project.completionPercentage ?? 0}%</Typography>
                  </Stack>
                  <LinearProgress variant="determinate" value={project.completionPercentage ?? 0} />
                </Box>
              ))}
            </Stack>
          </CardContent>
        </Card>
      )}
    </Stack>
  )
}
