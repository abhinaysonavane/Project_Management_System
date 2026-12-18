import {
  Plus as Add,
  Trash2 as DeleteOutline,
  UsersRound as GroupsOutlined,
  Pencil as EditOutlined,
  MessageSquareText as CommentsOutlined,
  UserPlus as PersonAddAlt1,
  CircleMinus as RemoveCircleOutline,
} from 'lucide-react'
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Drawer,
  FormControl,
  IconButton,
  InputLabel,
  LinearProgress,
  MenuItem,
  Select,
  Skeleton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material'
import { useCallback, useEffect, useMemo, useState } from 'react'
import ConfirmDialog from '../components/ConfirmDialog'
import EmptyState from '../components/EmptyState'
import PageHeader from '../components/PageHeader'
import { StatusChip } from '../components/StatusChip'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import api, { createProjectComment, getProjectComments } from '../services/api'

const emptyProject = {
  name: '',
  description: '',
  status: 'NOT_STARTED',
  priority: 'MEDIUM',
  departmentId: '',
  projectManagerId: '',
  startDate: '',
  endDate: '',
}

function getErrorMessage(error) {
  return error.response?.data?.message || 'The request could not be completed.'
}

export default function ProjectsPage() {
  const { user } = useAuth()
  const showToast = useFeedback()
  const isAdmin = user?.role === 'SUPER_ADMIN' || user?.role === 'ADMIN'
  const canManageTeam = isAdmin || user?.role === 'PROJECT_MANAGER'
  const [projects, setProjects] = useState([])
  const [departments, setDepartments] = useState([])
  const [projectManagers, setProjectManagers] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [dialogOpen, setDialogOpen] = useState(false)
  const [selected, setSelected] = useState(null)
  const [form, setForm] = useState(emptyProject)
  const [saving, setSaving] = useState(false)
  const [confirming, setConfirming] = useState(null)
  const [deleting, setDeleting] = useState(false)
  const [teamProject, setTeamProject] = useState(null)
  const [teamMembers, setTeamMembers] = useState([])
  const [availableMembers, setAvailableMembers] = useState([])
  const [teamLoading, setTeamLoading] = useState(false)
  const [newMemberId, setNewMemberId] = useState('')
  const [memberBusy, setMemberBusy] = useState(false)
  const [removingMember, setRemovingMember] = useState(null)
  const [commentsProject, setCommentsProject] = useState(null)
  const [comments, setComments] = useState([])
  const [commentsLoading, setCommentsLoading] = useState(false)
  const [commentText, setCommentText] = useState('')
  const [commentSaving, setCommentSaving] = useState(false)

  const loadProjects = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await api.get('/projects')
      setProjects(data)
      setError('')
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    const load = async () => {
      try {
        const [projectResponse, departmentsResponse, usersResponse] = await Promise.all([
          api.get('/projects'),
          isAdmin ? api.get('/departments') : Promise.resolve({ data: [] }),
          isAdmin ? api.get('/users') : Promise.resolve({ data: [] }),
        ])
        if (!active) return
        setProjects(projectResponse.data)
        setDepartments(departmentsResponse.data)
        setProjectManagers(usersResponse.data.filter((item) => item.role === 'PROJECT_MANAGER' && item.active))
        setError('')
      } catch (requestError) {
        if (active) setError(getErrorMessage(requestError))
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [isAdmin])

  const filteredProjects = useMemo(() => projects.filter((project) => {
    const matchesText = !search.trim() || project.name.toLowerCase().includes(search.trim().toLowerCase())
    return matchesText && (statusFilter === 'ALL' || project.status === statusFilter)
  }), [projects, search, statusFilter])

  const openDialog = (project = null) => {
    setSelected(project)
    setForm(project ? {
      name: project.name,
      description: project.description || '',
      status: project.status,
      priority: project.priority,
      departmentId: project.departmentId || '',
      projectManagerId: project.projectManagerId || '',
      startDate: project.startDate || '',
      endDate: project.endDate || '',
    } : { ...emptyProject })
    setDialogOpen(true)
  }

  const saveProject = async (event) => {
    event.preventDefault()
    if (form.startDate && form.endDate && form.endDate < form.startDate) {
      showToast('End date cannot be before start date', 'error')
      return
    }
    setSaving(true)
    const request = {
      ...form,
      name: form.name.trim(),
      departmentId: isAdmin && form.departmentId ? Number(form.departmentId) : null,
      projectManagerId: isAdmin && form.projectManagerId ? Number(form.projectManagerId) : null,
      startDate: form.startDate || null,
      endDate: form.endDate || null,
    }
    try {
      if (selected) await api.put(`/projects/${selected.id}`, request)
      else await api.post('/projects', request)
      showToast(selected ? 'Project updated' : 'Project created')
      setDialogOpen(false)
      await loadProjects()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setSaving(false)
    }
  }

  const deleteProject = async () => {
    if (!confirming) return
    setDeleting(true)
    try {
      await api.delete(`/projects/${confirming.id}`)
      showToast('Project deleted')
      setConfirming(null)
      await loadProjects()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setDeleting(false)
    }
  }

  const loadTeam = useCallback(async (project) => {
    setTeamLoading(true)
    try {
      const [membersResponse, availableResponse] = await Promise.all([
        api.get(`/projects/${project.id}/members`),
        api.get(`/projects/${project.id}/available-members`),
      ])
      setTeamMembers(membersResponse.data)
      setAvailableMembers(availableResponse.data)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setTeamLoading(false)
    }
  }, [showToast])

  const openTeam = (project) => {
    setTeamProject(project)
    setTeamMembers([])
    setAvailableMembers([])
    setNewMemberId('')
    loadTeam(project)
  }

  const addTeamMember = async () => {
    if (!teamProject || !newMemberId) return
    setMemberBusy(true)
    try {
      await api.post(`/projects/${teamProject.id}/members/${newMemberId}`)
      showToast('Team member added')
      setNewMemberId('')
      await Promise.all([loadTeam(teamProject), loadProjects()])
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setMemberBusy(false)
    }
  }

  const removeTeamMember = async () => {
    if (!teamProject || !removingMember) return
    setMemberBusy(true)
    try {
      await api.delete(`/projects/${teamProject.id}/members/${removingMember.id}`)
      showToast('Team member removed')
      setRemovingMember(null)
      await Promise.all([loadTeam(teamProject), loadProjects()])
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setMemberBusy(false)
    }
  }

  const openComments = async (project) => {
    setCommentsProject(project)
    setComments([])
    setCommentText('')
    setCommentsLoading(true)
    try {
      const { data } = await getProjectComments(project.id)
      setComments(data)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setCommentsLoading(false)
    }
  }

  const postComment = async (event) => {
    event.preventDefault()
    if (!commentsProject || !commentText.trim()) return
    setCommentSaving(true)
    try {
      await createProjectComment(commentsProject.id, commentText.trim())
      setCommentText('')
      const { data } = await getProjectComments(commentsProject.id)
      setComments(data)
      showToast('Comment posted')
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setCommentSaving(false)
    }
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Projects"
        description="Track delivery, owners, and progress across your portfolio."
        actionLabel={isAdmin ? 'Create project' : undefined}
        actionIcon={<Add />}
        onAction={() => openDialog()}
      />
      {error && <Alert severity="error">{error}</Alert>}
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} className="filter-toolbar">
        <TextField label="Search projects" size="small" value={search} onChange={(event) => setSearch(event.target.value)} />
        <FormControl size="small" sx={{ minWidth: 180 }}>
          <InputLabel>Status</InputLabel>
          <Select label="Status" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
            <MenuItem value="ALL">All statuses</MenuItem>
            {['NOT_STARTED', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED'].map((status) => (
              <MenuItem key={status} value={status}>{status.replaceAll('_', ' ')}</MenuItem>
            ))}
          </Select>
        </FormControl>
      </Stack>

      <Box className="content-card table-scroll">
        {loading ? (
          <Box sx={{ p: 2 }}><Skeleton height={52} /><Skeleton height={52} /><Skeleton height={52} /></Box>
        ) : filteredProjects.length ? (
          <Table aria-label="Projects">
            <TableHead>
              <TableRow>
                <TableCell>Project</TableCell><TableCell>Manager</TableCell><TableCell>Status</TableCell>
                <TableCell>Progress</TableCell><TableCell>End date</TableCell><TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {filteredProjects.map((project) => (
                <TableRow key={project.id} hover>
                  <TableCell>
                    <Typography fontWeight={700}>{project.name}</Typography>
                    <Typography variant="caption" color="text.secondary">{project.departmentName || 'No department'}</Typography>
                  </TableCell>
                  <TableCell>{project.projectManagerName || 'Unassigned'}</TableCell>
                  <TableCell><StatusChip value={project.status} /></TableCell>
                  <TableCell sx={{ minWidth: 150 }}>
                    <Stack direction="row" spacing={1} alignItems="center">
                      <LinearProgress variant="determinate" value={project.completionPercentage || 0} sx={{ flex: 1 }} />
                      <Typography variant="caption" color="text.secondary">{project.completionPercentage || 0}%</Typography>
                    </Stack>
                  </TableCell>
                  <TableCell>{project.endDate || '—'}</TableCell>
                  <TableCell align="right">
                    {user?.role !== 'EMPLOYEE' && (
                      <Tooltip title="Project comments">
                        <IconButton aria-label={`Comments for ${project.name}`} onClick={() => openComments(project)}>
                          <CommentsOutlined />
                        </IconButton>
                      </Tooltip>
                    )}
                    {canManageTeam && (
                      <Tooltip title="Manage team">
                        <IconButton aria-label={`Manage team for ${project.name}`} onClick={() => openTeam(project)}>
                          <GroupsOutlined />
                        </IconButton>
                      </Tooltip>
                    )}
                    <Tooltip title="Edit project">
                      <span>
                        <IconButton
                          aria-label={`Edit ${project.name}`}
                          onClick={() => openDialog(project)}
                          disabled={!isAdmin && user?.role !== 'PROJECT_MANAGER'}
                        >
                          <EditOutlined />
                        </IconButton>
                      </span>
                    </Tooltip>
                    {isAdmin && (
                      <Tooltip title="Delete project">
                        <IconButton aria-label={`Delete ${project.name}`} color="error" onClick={() => setConfirming(project)}>
                          <DeleteOutline />
                        </IconButton>
                      </Tooltip>
                    )}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        ) : <EmptyState title="No projects found" description="Create a project or change your filters to see results." />}
      </Box>

      <Dialog open={dialogOpen} onClose={() => !saving && setDialogOpen(false)} fullWidth maxWidth="sm">
        <Box component="form" onSubmit={saveProject}>
          <DialogTitle>{selected ? 'Edit project' : 'Create project'}</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              <TextField label="Project name" required inputProps={{ maxLength: 200 }} value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} />
              <TextField label="Description" multiline minRows={2} value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} />
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <FormControl fullWidth required>
                  <InputLabel>Status</InputLabel>
                  <Select label="Status" value={form.status} onChange={(event) => setForm({ ...form, status: event.target.value })}>
                    {['NOT_STARTED', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED'].map((status) => <MenuItem key={status} value={status}>{status.replaceAll('_', ' ')}</MenuItem>)}
                  </Select>
                </FormControl>
                <FormControl fullWidth required>
                  <InputLabel>Priority</InputLabel>
                  <Select label="Priority" value={form.priority} onChange={(event) => setForm({ ...form, priority: event.target.value })}>
                    {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((priority) => <MenuItem key={priority} value={priority}>{priority}</MenuItem>)}
                  </Select>
                </FormControl>
              </Stack>
              {isAdmin && (
                <>
                  <FormControl fullWidth>
                    <InputLabel>Department</InputLabel>
                    <Select label="Department" value={form.departmentId} onChange={(event) => setForm({ ...form, departmentId: event.target.value })}>
                      <MenuItem value="">No department</MenuItem>
                      {departments.map((department) => <MenuItem key={department.id} value={department.id}>{department.name}</MenuItem>)}
                    </Select>
                  </FormControl>
                  <FormControl fullWidth>
                    <InputLabel>Project manager</InputLabel>
                    <Select label="Project manager" value={form.projectManagerId} onChange={(event) => setForm({ ...form, projectManagerId: event.target.value })}>
                      <MenuItem value="">Unassigned</MenuItem>
                      {projectManagers.map((manager) => (
                        <MenuItem key={manager.id} value={manager.id}>{manager.firstName} {manager.lastName}</MenuItem>
                      ))}
                    </Select>
                  </FormControl>
                </>
              )}
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <TextField label="Start date" type="date" fullWidth InputLabelProps={{ shrink: true }} value={form.startDate} onChange={(event) => setForm({ ...form, startDate: event.target.value })} />
                <TextField label="End date" type="date" fullWidth InputLabelProps={{ shrink: true }} value={form.endDate} onChange={(event) => setForm({ ...form, endDate: event.target.value })} />
              </Stack>
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button onClick={() => setDialogOpen(false)} disabled={saving}>Cancel</Button>
            <Button type="submit" variant="contained" disabled={saving || !form.name.trim()}>
              {saving ? 'Saving…' : selected ? 'Save changes' : 'Create project'}
            </Button>
          </DialogActions>
        </Box>
      </Dialog>

      <Drawer anchor="right" open={Boolean(teamProject)} onClose={() => setTeamProject(null)}>
        <Box className="team-drawer">
          <Stack spacing={0.5} sx={{ mb: 3 }}>
            <Typography variant="h6">Project team</Typography>
            <Typography variant="body2" color="text.secondary">{teamProject?.name}</Typography>
          </Stack>
          <Stack direction="row" spacing={1} sx={{ mb: 2 }}>
            <FormControl size="small" fullWidth>
              <InputLabel>Add employee</InputLabel>
              <Select label="Add employee" value={newMemberId} onChange={(event) => setNewMemberId(event.target.value)}>
                {availableMembers.map((member) => (
                  <MenuItem key={member.id} value={member.id}>{member.firstName} {member.lastName}</MenuItem>
                ))}
              </Select>
            </FormControl>
            <Button aria-label="Add selected employee" variant="contained" onClick={addTeamMember} disabled={!newMemberId || memberBusy}>
              <PersonAddAlt1 />
            </Button>
          </Stack>
          {teamLoading ? <Skeleton height={48} /> : teamMembers.length ? (
            <Stack spacing={1}>
              {teamMembers.map((member) => (
                <Box key={member.id} className="team-member">
                  <Box>
                    <Typography variant="body2" fontWeight={700}>{member.firstName} {member.lastName}</Typography>
                    <Typography variant="caption" color="text.secondary">{member.email}</Typography>
                  </Box>
                  <Tooltip title="Remove from project">
                    <IconButton
                      aria-label={`Remove ${member.firstName} ${member.lastName}`}
                      color="error"
                      size="small"
                      disabled={memberBusy}
                      onClick={() => setRemovingMember(member)}
                    >
                      <RemoveCircleOutline />
                    </IconButton>
                  </Tooltip>
                </Box>
              ))}
            </Stack>
          ) : !teamLoading && <EmptyState title="No team members" description="Add employees to this project to get started." />}
        </Box>
      </Drawer>

      <Dialog
        open={Boolean(commentsProject)}
        onClose={() => !commentSaving && setCommentsProject(null)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Project comments</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <Typography fontWeight={700}>{commentsProject?.name}</Typography>
            {commentsLoading ? (
              <LinearProgress aria-label="Loading comments" />
            ) : comments.length ? (
              <Stack spacing={1.5}>
                {comments.map((comment) => (
                  <Box key={comment.id} sx={{ p: 1.5, border: 1, borderColor: 'divider', borderRadius: 2 }}>
                    <Typography variant="body2">{comment.content}</Typography>
                    <Typography variant="caption" color="text.secondary">
                      {comment.authorName} · {comment.authorRole.replaceAll('_', ' ')} · {new Date(comment.createdAt).toLocaleString()}
                    </Typography>
                  </Box>
                ))}
              </Stack>
            ) : (
              !commentsLoading && <Typography color="text.secondary">No comments yet.</Typography>
            )}
            <Box component="form" onSubmit={postComment}>
              <Stack spacing={1.5}>
                <TextField
                  label="Add a comment"
                  multiline
                  minRows={2}
                  required
                  inputProps={{ maxLength: 10000 }}
                  value={commentText}
                  onChange={(event) => setCommentText(event.target.value)}
                />
                <Button type="submit" variant="contained" disabled={commentSaving || !commentText.trim()}>
                  {commentSaving ? 'Posting…' : 'Post comment'}
                </Button>
              </Stack>
            </Box>
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setCommentsProject(null)} disabled={commentSaving}>Close</Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={Boolean(confirming)}
        title="Delete project?"
        message={`Delete “${confirming?.name}” and its tasks? This action cannot be undone.`}
        confirmLabel="Delete project"
        loading={deleting}
        onCancel={() => setConfirming(null)}
        onConfirm={deleteProject}
      />
      <ConfirmDialog
        open={Boolean(removingMember)}
        title="Remove team member?"
        message={`Remove ${removingMember?.firstName} ${removingMember?.lastName} from this project?`}
        confirmLabel="Remove member"
        loading={memberBusy}
        onCancel={() => setRemovingMember(null)}
        onConfirm={removeTeamMember}
      />
    </Stack>
  )
}
