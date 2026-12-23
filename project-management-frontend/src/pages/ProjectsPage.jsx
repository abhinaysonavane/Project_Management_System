import {
  Plus as Add,
  Trash2 as DeleteOutline,
  UsersRound as GroupsOutlined,
  Pencil as EditOutlined,
  MessageSquareText as CommentsOutlined,
  UserPlus as PersonAddAlt1,
  CircleMinus as RemoveCircleOutline,
  ListChecks as MilestonesOutlined,
  FileText as DocumentsOutlined,
  Download as DownloadOutlined,
} from 'lucide-react'
import {
  Alert,
  Box,
  Button,
  Chip,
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
import api, {
  createProjectComment,
  createProjectMilestone,
  deleteProjectDocument,
  deleteProjectMilestone,
  downloadProjectDocument,
  getProjectComments,
  getProjectDocuments,
  getProjectMilestones,
  setProjectMilestoneCompletion,
  updateProjectMilestone,
  uploadProjectDocument,
} from '../services/api'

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

const emptyMilestone = { name: '', description: '', dueDate: '' }
const projectDocumentTypes = {
  pdf: 'application/pdf',
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png',
  docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
}

function getErrorMessage(error) {
  return error.response?.data?.message || 'The request could not be completed.'
}

export default function ProjectsPage() {
  const { user } = useAuth()
  const showToast = useFeedback()
  const isAdmin = user?.role === 'SUPER_ADMIN' || user?.role === 'ADMIN'
  const canManageTeam = isAdmin || user?.role === 'PROJECT_MANAGER'
  const canManageProjectResources = canManageTeam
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
  const [milestonesProject, setMilestonesProject] = useState(null)
  const [milestones, setMilestones] = useState([])
  const [milestonesLoading, setMilestonesLoading] = useState(false)
  const [milestoneFormOpen, setMilestoneFormOpen] = useState(false)
  const [editingMilestone, setEditingMilestone] = useState(null)
  const [milestoneForm, setMilestoneForm] = useState(emptyMilestone)
  const [milestoneSaving, setMilestoneSaving] = useState(false)
  const [milestoneBusyId, setMilestoneBusyId] = useState(null)
  const [milestoneToDelete, setMilestoneToDelete] = useState(null)
  const [documentsProject, setDocumentsProject] = useState(null)
  const [documents, setDocuments] = useState([])
  const [documentsLoading, setDocumentsLoading] = useState(false)
  const [documentFile, setDocumentFile] = useState(null)
  const [documentBusy, setDocumentBusy] = useState(false)
  const [documentDownloadId, setDocumentDownloadId] = useState(null)
  const [documentToDelete, setDocumentToDelete] = useState(null)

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

  const refreshMilestones = async (projectId) => {
    const { data } = await getProjectMilestones(projectId)
    setMilestones(data)
  }

  const openMilestones = async (project) => {
    setMilestonesProject(project)
    setMilestones([])
    setMilestonesLoading(true)
    try {
      await refreshMilestones(project.id)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setMilestonesLoading(false)
    }
  }

  const startMilestoneForm = (milestone = null) => {
    setEditingMilestone(milestone)
    setMilestoneForm(milestone ? {
      name: milestone.name,
      description: milestone.description || '',
      dueDate: milestone.dueDate || '',
    } : { ...emptyMilestone })
    setMilestoneFormOpen(true)
  }

  const saveMilestone = async (event) => {
    event.preventDefault()
    if (!milestonesProject || !milestoneForm.name.trim()) return
    setMilestoneSaving(true)
    const request = {
      name: milestoneForm.name.trim(),
      description: milestoneForm.description.trim() || null,
      dueDate: milestoneForm.dueDate || null,
    }
    try {
      if (editingMilestone) {
        await updateProjectMilestone(milestonesProject.id, editingMilestone.id, request)
      } else {
        await createProjectMilestone(milestonesProject.id, request)
      }
      showToast(editingMilestone ? 'Milestone updated' : 'Milestone created')
      setMilestoneFormOpen(false)
      await refreshMilestones(milestonesProject.id)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setMilestoneSaving(false)
    }
  }

  const toggleMilestoneCompletion = async (milestone) => {
    if (!milestonesProject) return
    setMilestoneBusyId(milestone.id)
    try {
      await setProjectMilestoneCompletion(milestonesProject.id, milestone.id, !milestone.completed)
      showToast(milestone.completed ? 'Milestone reopened' : 'Milestone completed')
      await refreshMilestones(milestonesProject.id)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setMilestoneBusyId(null)
    }
  }

  const removeMilestone = async () => {
    if (!milestonesProject || !milestoneToDelete) return
    setMilestoneBusyId(milestoneToDelete.id)
    try {
      await deleteProjectMilestone(milestonesProject.id, milestoneToDelete.id)
      showToast('Milestone deleted')
      setMilestoneToDelete(null)
      await refreshMilestones(milestonesProject.id)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setMilestoneBusyId(null)
    }
  }

  const refreshDocuments = async (projectId) => {
    const { data } = await getProjectDocuments(projectId)
    setDocuments(data)
  }

  const openDocuments = async (project) => {
    setDocumentsProject(project)
    setDocuments([])
    setDocumentFile(null)
    setDocumentsLoading(true)
    try {
      await refreshDocuments(project.id)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setDocumentsLoading(false)
    }
  }

  const selectProjectDocument = (file) => {
    if (!file) return
    if (file.size > 10 * 1024 * 1024) {
      setDocumentFile(null)
      showToast('Project documents must be 10 MB or smaller.', 'error')
      return
    }
    const extension = file.name.toLowerCase().split('.').pop()
    const expectedContentType = projectDocumentTypes[extension]
    if (!expectedContentType || file.type.toLowerCase() !== expectedContentType) {
      setDocumentFile(null)
      showToast('Choose a PDF, JPEG, PNG, or DOCX file.', 'error')
      return
    }
    setDocumentFile(file)
  }

  const uploadDocument = async () => {
    if (!documentsProject || !documentFile) return
    setDocumentBusy(true)
    try {
      await uploadProjectDocument(documentsProject.id, documentFile)
      setDocumentFile(null)
      showToast('Project document uploaded')
      await refreshDocuments(documentsProject.id)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setDocumentBusy(false)
    }
  }

  const downloadDocument = async (document) => {
    if (!documentsProject) return
    setDocumentDownloadId(document.id)
    try {
      const { data } = await downloadProjectDocument(documentsProject.id, document.id)
      const objectUrl = window.URL.createObjectURL(data)
      const link = window.document.createElement('a')
      link.href = objectUrl
      link.download = document.fileName
      window.document.body.appendChild(link)
      link.click()
      link.remove()
      window.URL.revokeObjectURL(objectUrl)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setDocumentDownloadId(null)
    }
  }

  const removeDocument = async () => {
    if (!documentsProject || !documentToDelete) return
    setDocumentBusy(true)
    try {
      await deleteProjectDocument(documentsProject.id, documentToDelete.id)
      showToast('Project document deleted')
      setDocumentToDelete(null)
      await refreshDocuments(documentsProject.id)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setDocumentBusy(false)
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
                    <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                      <LinearProgress variant="determinate" value={project.completionPercentage || 0} sx={{ flex: 1 }} />
                      <Typography variant="caption" color="text.secondary">{project.completionPercentage || 0}%</Typography>
                    </Stack>
                  </TableCell>
                  <TableCell>{project.endDate || '—'}</TableCell>
                  <TableCell align="right">
                    <Tooltip title="Milestones">
                      <IconButton aria-label={`Milestones for ${project.name}`} onClick={() => openMilestones(project)}>
                        <MilestonesOutlined />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Documents">
                      <IconButton aria-label={`Documents for ${project.name}`} onClick={() => openDocuments(project)}>
                        <DocumentsOutlined />
                      </IconButton>
                    </Tooltip>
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
              <TextField label="Project name" required slotProps={{ htmlInput: { maxLength: 200 } }} value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} />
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
                <TextField label="Start date" type="date" fullWidth slotProps={{ inputLabel: { shrink: true } }} value={form.startDate} onChange={(event) => setForm({ ...form, startDate: event.target.value })} />
                <TextField label="End date" type="date" fullWidth slotProps={{ inputLabel: { shrink: true } }} value={form.endDate} onChange={(event) => setForm({ ...form, endDate: event.target.value })} />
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
                  slotProps={{ htmlInput: { maxLength: 10000 } }}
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

      <Dialog
        open={Boolean(milestonesProject)}
        onClose={() => !milestoneSaving && !milestoneBusyId && setMilestonesProject(null)}
        fullWidth
        maxWidth="md"
      >
        <DialogTitle>Milestones · {milestonesProject?.name}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {canManageProjectResources && (
              <Box>
                <Button variant="contained" onClick={() => startMilestoneForm()}>Add milestone</Button>
              </Box>
            )}
            {milestonesLoading ? (
              <LinearProgress aria-label="Loading milestones" />
            ) : milestones.length ? (
              <Stack spacing={1.5}>
                {milestones.map((milestone) => (
                  <Box key={milestone.id} sx={{ p: 1.5, border: 1, borderColor: 'divider', borderRadius: 2 }}>
                    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ alignItems: { sm: 'center' } }}>
                      <Box sx={{ flex: 1 }}>
                        <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                          <Typography fontWeight={700}>{milestone.name}</Typography>
                          <Chip size="small" label={milestone.completed ? 'Completed' : 'Open'} color={milestone.completed ? 'success' : 'default'} />
                        </Stack>
                        {milestone.description && <Typography variant="body2" color="text.secondary">{milestone.description}</Typography>}
                        <Typography variant="caption" color="text.secondary">Due {milestone.dueDate || 'date not set'}</Typography>
                      </Box>
                      {canManageProjectResources && (
                        <>
                          <Button
                            size="small"
                            disabled={milestoneBusyId === milestone.id}
                            onClick={() => toggleMilestoneCompletion(milestone)}
                          >
                            {milestone.completed ? 'Reopen' : 'Complete'}
                          </Button>
                          <Tooltip title="Edit milestone">
                            <IconButton aria-label={`Edit milestone ${milestone.name}`} onClick={() => startMilestoneForm(milestone)}>
                              <EditOutlined />
                            </IconButton>
                          </Tooltip>
                          <Tooltip title="Delete milestone">
                            <IconButton
                              aria-label={`Delete milestone ${milestone.name}`}
                              color="error"
                              disabled={milestoneBusyId === milestone.id}
                              onClick={() => setMilestoneToDelete(milestone)}
                            >
                              <DeleteOutline />
                            </IconButton>
                          </Tooltip>
                        </>
                      )}
                    </Stack>
                  </Box>
                ))}
              </Stack>
            ) : (
              !milestonesLoading && <EmptyState title="No milestones" description="Add project milestones to track key dates." />
            )}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setMilestonesProject(null)} disabled={milestoneSaving || Boolean(milestoneBusyId)}>Close</Button>
        </DialogActions>
      </Dialog>

      <Dialog
        open={milestoneFormOpen}
        onClose={() => !milestoneSaving && setMilestoneFormOpen(false)}
        fullWidth
        maxWidth="sm"
      >
        <Box component="form" onSubmit={saveMilestone}>
          <DialogTitle>{editingMilestone ? 'Edit milestone' : 'Create milestone'}</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              <TextField
                label="Milestone name"
                required
                fullWidth
                slotProps={{ htmlInput: { maxLength: 200 } }}
                value={milestoneForm.name}
                onChange={(event) => setMilestoneForm((current) => ({ ...current, name: event.target.value }))}
              />
              <TextField
                label="Description"
                multiline
                minRows={2}
                fullWidth
                value={milestoneForm.description}
                onChange={(event) => setMilestoneForm((current) => ({ ...current, description: event.target.value }))}
              />
              <TextField
                label="Due date"
                type="date"
                fullWidth
                slotProps={{ inputLabel: { shrink: true } }}
                value={milestoneForm.dueDate}
                onChange={(event) => setMilestoneForm((current) => ({ ...current, dueDate: event.target.value }))}
              />
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button onClick={() => setMilestoneFormOpen(false)} disabled={milestoneSaving}>Cancel</Button>
            <Button type="submit" variant="contained" disabled={milestoneSaving || !milestoneForm.name.trim()}>
              {milestoneSaving ? 'Saving…' : editingMilestone ? 'Save changes' : 'Create milestone'}
            </Button>
          </DialogActions>
        </Box>
      </Dialog>

      <Dialog
        open={Boolean(documentsProject)}
        onClose={() => !documentBusy && !documentDownloadId && setDocumentsProject(null)}
        fullWidth
        maxWidth="md"
      >
        <DialogTitle>Project documents · {documentsProject?.name}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {canManageProjectResources && (
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} sx={{ alignItems: { sm: 'center' } }}>
                <Button component="label" variant="outlined" disabled={documentBusy}>
                  Choose document
                  <input
                    aria-label="Upload project document"
                    hidden
                    type="file"
                    accept=".pdf,.jpg,.jpeg,.png,.docx"
                    onChange={(event) => {
                      selectProjectDocument(event.target.files?.[0])
                      event.target.value = ''
                    }}
                  />
                </Button>
                <Typography variant="body2" color="text.secondary">
                  {documentFile ? `Selected: ${documentFile.name}` : 'PDF, JPEG, PNG, or DOCX'}
                </Typography>
                <Button variant="contained" disabled={!documentFile || documentBusy} onClick={uploadDocument}>
                  {documentBusy ? 'Uploading…' : 'Upload'}
                </Button>
              </Stack>
            )}
            {documentsLoading ? (
              <LinearProgress aria-label="Loading project documents" />
            ) : documents.length ? (
              <Stack spacing={1.5}>
                {documents.map((document) => (
                  <Box key={document.id} sx={{ p: 1.5, border: 1, borderColor: 'divider', borderRadius: 2 }}>
                    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ alignItems: { sm: 'center' } }}>
                      <Box sx={{ flex: 1 }}>
                        <Typography fontWeight={700}>{document.fileName}</Typography>
                        <Typography variant="caption" color="text.secondary">
                          {document.uploadedBy} · {new Date(document.createdAt).toLocaleString()} · {document.fileSize} bytes
                        </Typography>
                      </Box>
                      <Button
                        size="small"
                        startIcon={<DownloadOutlined />}
                        disabled={documentDownloadId === document.id}
                        onClick={() => downloadDocument(document)}
                      >
                        {documentDownloadId === document.id ? 'Downloading…' : 'Download'}
                      </Button>
                      {canManageProjectResources && (
                        <Tooltip title="Delete document">
                          <IconButton
                            aria-label={`Delete document ${document.fileName}`}
                            color="error"
                            disabled={documentBusy}
                            onClick={() => setDocumentToDelete(document)}
                          >
                            <DeleteOutline />
                          </IconButton>
                        </Tooltip>
                      )}
                    </Stack>
                  </Box>
                ))}
              </Stack>
            ) : (
              !documentsLoading && <EmptyState title="No project documents" description="Uploaded project files will appear here." />
            )}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setDocumentsProject(null)} disabled={documentBusy || Boolean(documentDownloadId)}>Close</Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={Boolean(milestoneToDelete)}
        title="Delete milestone?"
        message={`Delete “${milestoneToDelete?.name}”?`}
        confirmLabel="Delete milestone"
        loading={Boolean(milestoneBusyId)}
        onCancel={() => setMilestoneToDelete(null)}
        onConfirm={removeMilestone}
      />
      <ConfirmDialog
        open={Boolean(documentToDelete)}
        title="Delete project document?"
        message={`Delete “${documentToDelete?.fileName}”?`}
        confirmLabel="Delete document"
        loading={documentBusy}
        onCancel={() => setDocumentToDelete(null)}
        onConfirm={removeDocument}
      />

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
