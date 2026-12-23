import {
  Plus as Add,
  CircleCheck as CheckCircleOutline,
  Download as DownloadOutlined,
  Pencil as EditOutlined,
  FileText as FileTextOutlined,
  MessageSquareText as RateReviewOutlined,
  Send as SendOutlined,
  ListTodo as TaskAltOutlined,
  Upload as UploadOutlined,
} from 'lucide-react'
import {
  Alert,
  Box,
  Button,
  Checkbox,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  FormControl,
  FormControlLabel,
  InputLabel,
  LinearProgress,
  MenuItem,
  Select,
  Slider,
  Skeleton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material'
import { useCallback, useEffect, useMemo, useState } from 'react'
import EmptyState from '../components/EmptyState'
import PageHeader from '../components/PageHeader'
import { StatusChip } from '../components/StatusChip'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import api, { createTaskComment, getTaskComments, getTaskStatusHistory } from '../services/api'

const emptyTask = { projectId: '', title: '', description: '', priority: 'MEDIUM', dueDate: '', assigneeIds: [] }
const attachmentContentTypes = {
  pdf: 'application/pdf',
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png',
  docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
}
const attachmentAccept = '.pdf,.jpg,.jpeg,.png,.docx,application/pdf,image/jpeg,image/png,application/vnd.openxmlformats-officedocument.wordprocessingml.document'
const attachmentFormatMessage = 'Choose a PDF, JPEG, PNG, or DOCX file (.pdf, .jpg, .jpeg, .png, .docx).'

function getErrorMessage(error) {
  return error.response?.data?.message || 'The request could not be completed.'
}

export default function TasksPage() {
  const { user } = useAuth()
  const showToast = useFeedback()
  const canCreate = ['SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER'].includes(user?.role)
  const isEmployee = user?.role === 'EMPLOYEE'
  const isManager = user?.role === 'PROJECT_MANAGER'
  const [tasks, setTasks] = useState([])
  const [projects, setProjects] = useState([])
  const [projectMembers, setProjectMembers] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [priorityFilter, setPriorityFilter] = useState('ALL')
  const [overdueOnly, setOverdueOnly] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [taskForm, setTaskForm] = useState(emptyTask)
  const [saving, setSaving] = useState(false)
  const [progressTask, setProgressTask] = useState(null)
  const [progressValue, setProgressValue] = useState(0)
  const [reviewTask, setReviewTask] = useState(null)
  const [reviewRemarks, setReviewRemarks] = useState('')
  const [reviewBusy, setReviewBusy] = useState(false)
  const [operationTaskId, setOperationTaskId] = useState(null)
  const [attachmentsTask, setAttachmentsTask] = useState(null)
  const [attachments, setAttachments] = useState([])
  const [attachmentsLoading, setAttachmentsLoading] = useState(false)
  const [attachmentsError, setAttachmentsError] = useState('')
  const [selectedAttachment, setSelectedAttachment] = useState(null)
  const [attachmentUploadBusy, setAttachmentUploadBusy] = useState(false)
  const [attachmentDownloadId, setAttachmentDownloadId] = useState(null)
  const [commentsTask, setCommentsTask] = useState(null)
  const [comments, setComments] = useState([])
  const [commentsLoading, setCommentsLoading] = useState(false)
  const [commentText, setCommentText] = useState('')
  const [commentSaving, setCommentSaving] = useState(false)
  const [historyTask, setHistoryTask] = useState(null)
  const [statusHistory, setStatusHistory] = useState([])
  const [historyLoading, setHistoryLoading] = useState(false)
  const [historyError, setHistoryError] = useState('')
  const canViewAttachments = ['SUPER_ADMIN', 'ADMIN', 'MANAGER', 'PROJECT_MANAGER', 'EMPLOYEE'].includes(user?.role)

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const [taskResponse, projectResponse] = await Promise.all([api.get('/tasks'), api.get('/projects')])
      setTasks(taskResponse.data)
      setProjects(projectResponse.data)
      setError('')
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    Promise.all([api.get('/tasks'), api.get('/projects')])
      .then(([taskResponse, projectResponse]) => {
        if (active) {
          setTasks(taskResponse.data)
          setProjects(projectResponse.data)
          setError('')
        }
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  const filteredTasks = useMemo(() => {
    const projectNames = new Map(projects.map((project) => [project.id, project.name]))
    const term = search.trim().toLowerCase()
    return tasks.filter((task) => {
      const matchesText = !term
        || task.title.toLowerCase().includes(term)
        || projectNames.get(task.projectId)?.toLowerCase().includes(term)
      return matchesText
        && (statusFilter === 'ALL' || task.status === statusFilter)
        && (priorityFilter === 'ALL' || task.priority === priorityFilter)
        && (!overdueOnly || task.overdue)
    })
  }, [tasks, projects, search, statusFilter, priorityFilter, overdueOnly])

  const projectNameById = useMemo(() => new Map(projects.map((project) => [project.id, project.name])), [projects])

  const openCreate = () => {
    const projectId = projects[0]?.id || ''
    setTaskForm({ ...emptyTask, projectId })
    setProjectMembers([])
    setCreateOpen(true)
    if (projectId) loadProjectMembers(projectId)
  }

  const loadProjectMembers = async (projectId) => {
    try {
      const { data } = await api.get(`/projects/${projectId}/members`)
      setProjectMembers(data.filter((member) => member.role === 'EMPLOYEE' && member.active))
    } catch (requestError) {
      setProjectMembers([])
      showToast(getErrorMessage(requestError), 'error')
    }
  }

  const createTask = async (event) => {
    event.preventDefault()
    setSaving(true)
    try {
      await api.post('/tasks', {
        ...taskForm,
        projectId: Number(taskForm.projectId),
        assigneeIds: taskForm.assigneeIds.map(Number),
        dueDate: taskForm.dueDate || null,
        title: taskForm.title.trim(),
      })
      showToast('Task created and assigned')
      setCreateOpen(false)
      await loadData()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setSaving(false)
    }
  }

  const updateEmployeeTask = async (task, status, progressPercent) => {
    setOperationTaskId(task.id)
    try {
      await api.patch(`/tasks/${task.id}/status`, { status, progressPercent })
      showToast(status === 'UNDER_REVIEW' ? 'Task submitted for review' : 'Task progress updated')
      setProgressTask(null)
      await loadData()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setOperationTaskId(null)
    }
  }

  const openAttachments = async (task) => {
    setAttachmentsTask(task)
    setAttachments([])
    setAttachmentsError('')
    setSelectedAttachment(null)
    setAttachmentsLoading(true)
    try {
      const { data } = await api.get(`/tasks/${task.id}/attachments`)
      setAttachments(data)
    } catch (requestError) {
      setAttachmentsError(getErrorMessage(requestError))
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setAttachmentsLoading(false)
    }
  }

  const refreshAttachments = async (taskId) => {
    try {
      const { data } = await api.get(`/tasks/${taskId}/attachments`)
      setAttachments(data)
      setAttachmentsError('')
    } catch (requestError) {
      setAttachmentsError(getErrorMessage(requestError))
      throw requestError
    }
  }

  const selectAttachment = (file) => {
    if (!file) return
    const extension = file.name.toLowerCase().split('.').pop()
    const expectedContentType = attachmentContentTypes[extension]
    if (!expectedContentType || file.type.toLowerCase() !== expectedContentType) {
      setSelectedAttachment(null)
      showToast(attachmentFormatMessage, 'error')
      return
    }
    setSelectedAttachment(file)
  }

  const uploadAttachment = async () => {
    if (!attachmentsTask || !selectedAttachment) return
    setAttachmentUploadBusy(true)
    const formData = new FormData()
    formData.append('file', selectedAttachment)
    try {
      await api.post(`/tasks/${attachmentsTask.id}/attachments`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      setSelectedAttachment(null)
      showToast('Document uploaded successfully')
      try {
        await refreshAttachments(attachmentsTask.id)
      } catch (requestError) {
        showToast(`Document uploaded, but the list could not be refreshed: ${getErrorMessage(requestError)}`, 'error')
      }
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setAttachmentUploadBusy(false)
    }
  }

  const downloadAttachment = async (attachment) => {
    if (!attachmentsTask) return
    setAttachmentDownloadId(attachment.id)
    try {
      const { data } = await api.get(
        `/tasks/${attachmentsTask.id}/attachments/${attachment.id}/download`,
        { responseType: 'blob' },
      )
      const objectUrl = window.URL.createObjectURL(data)
      const link = document.createElement('a')
      link.href = objectUrl
      link.download = attachment.fileName
      document.body.appendChild(link)
      link.click()
      link.remove()
      window.URL.revokeObjectURL(objectUrl)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setAttachmentDownloadId(null)
    }
  }

  const openComments = async (task) => {
    setCommentsTask(task)
    setComments([])
    setCommentText('')
    setCommentsLoading(true)
    try {
      const { data } = await getTaskComments(task.id)
      setComments(data)
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setCommentsLoading(false)
    }
  }

  const postComment = async (event) => {
    event.preventDefault()
    if (!commentsTask || !commentText.trim()) return
    setCommentSaving(true)
    try {
      await createTaskComment(commentsTask.id, commentText.trim())
      setCommentText('')
      const { data } = await getTaskComments(commentsTask.id)
      setComments(data)
      showToast('Comment posted')
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setCommentSaving(false)
    }
  }

  const openStatusHistory = async (task) => {
    setHistoryTask(task)
    setStatusHistory([])
    setHistoryError('')
    setHistoryLoading(true)
    try {
      const { data } = await getTaskStatusHistory(task.id)
      setStatusHistory(data)
    } catch (requestError) {
      setHistoryError(getErrorMessage(requestError))
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setHistoryLoading(false)
    }
  }

  const review = async (approve) => {
    if (!reviewTask || (!approve && !reviewRemarks.trim())) return
    setReviewBusy(true)
    try {
      if (approve) await api.post(`/tasks/${reviewTask.id}/approve`)
      else await api.post(`/tasks/${reviewTask.id}/request-changes`, { remarks: reviewRemarks.trim() })
      showToast(approve ? 'Task approved' : 'Changes requested')
      setReviewTask(null)
      setReviewRemarks('')
      await loadData()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setReviewBusy(false)
    }
  }

  const handleProjectChange = (projectId) => {
    setTaskForm((current) => ({ ...current, projectId, assigneeIds: [] }))
    setProjectMembers([])
    if (projectId) loadProjectMembers(projectId)
  }

  const dueDateLabel = (task) => {
    if (!task.dueDate) return '—'
    return task.overdue ? <Typography component="span" color="error.main" fontWeight={700}>{task.dueDate} · Overdue</Typography> : task.dueDate
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Tasks"
        description="Plan assignments, track progress, and complete reviews."
        actionLabel={canCreate ? 'Create task' : undefined}
        actionIcon={<Add />}
        onAction={openCreate}
      />
      {error && <Alert severity="error">{error}</Alert>}
      <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} className="filter-toolbar">
        <TextField label="Search tasks or projects" size="small" value={search} onChange={(event) => setSearch(event.target.value)} />
        <FormControl size="small" sx={{ minWidth: 165 }}>
          <InputLabel>Status</InputLabel>
          <Select label="Status" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
            <MenuItem value="ALL">All statuses</MenuItem>
            {['PENDING', 'IN_PROGRESS', 'UNDER_REVIEW', 'COMPLETED'].map((status) => <MenuItem key={status} value={status}>{status.replaceAll('_', ' ')}</MenuItem>)}
          </Select>
        </FormControl>
        <FormControl size="small" sx={{ minWidth: 145 }}>
          <InputLabel>Priority</InputLabel>
          <Select label="Priority" value={priorityFilter} onChange={(event) => setPriorityFilter(event.target.value)}>
            <MenuItem value="ALL">All priorities</MenuItem>
            {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((priority) => <MenuItem key={priority} value={priority}>{priority}</MenuItem>)}
          </Select>
        </FormControl>
        <FormControlLabel control={<Checkbox checked={overdueOnly} onChange={(event) => setOverdueOnly(event.target.checked)} />} label="Overdue only" />
      </Stack>

      <Box className="content-card table-scroll">
        {loading ? (
          <Box sx={{ p: 2 }}><Skeleton height={50} /><Skeleton height={50} /><Skeleton height={50} /></Box>
        ) : filteredTasks.length ? (
          <Table aria-label="Tasks">
            <TableHead>
              <TableRow>
                <TableCell>Task</TableCell><TableCell>Project</TableCell><TableCell>Status / Priority</TableCell>
                <TableCell>Due date</TableCell><TableCell>Progress</TableCell><TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {filteredTasks.map((task) => (
                <TableRow key={task.id} hover>
                  <TableCell>
                    <Typography fontWeight={700}>{task.title}</Typography>
                    {task.description && <Typography variant="caption" color="text.secondary">{task.description}</Typography>}
                  </TableCell>
                  <TableCell>{projectNameById.get(task.projectId) || `Project #${task.projectId}`}</TableCell>
                  <TableCell><Stack spacing={0.75} sx={{ alignItems: 'flex-start' }}><StatusChip value={task.status} /><StatusChip value={task.priority} /></Stack></TableCell>
                  <TableCell>{dueDateLabel(task)}</TableCell>
                  <TableCell sx={{ minWidth: 130 }}>
                    <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                      <LinearProgress variant="determinate" value={task.progressPercent || 0} sx={{ flex: 1 }} />
                      <Typography variant="caption">{task.progressPercent || 0}%</Typography>
                    </Stack>
                  </TableCell>
                  <TableCell align="right">
                    <Button size="small" onClick={() => openStatusHistory(task)}>History</Button>
                    <Button size="small" startIcon={<RateReviewOutlined />} onClick={() => openComments(task)}>
                      Comments
                    </Button>
                    {isEmployee && task.status === 'PENDING' && (
                      <Button
                        size="small"
                        startIcon={<TaskAltOutlined />}
                        disabled={operationTaskId === task.id}
                        onClick={() => updateEmployeeTask(task, 'IN_PROGRESS')}
                      >
                        Start
                      </Button>
                    )}
                    {isEmployee && canViewAttachments && (
                      <Button
                        size="small"
                        startIcon={<FileTextOutlined />}
                        onClick={() => openAttachments(task)}
                      >
                        Attachments
                      </Button>
                    )}
                    {isEmployee && task.status === 'IN_PROGRESS' && (
                      <>
                        <Button size="small" startIcon={<EditOutlined />} onClick={() => { setProgressTask(task); setProgressValue(task.progressPercent || 1) }}>Progress</Button>
                        <Button
                          size="small"
                          startIcon={<SendOutlined />}
                          disabled={operationTaskId === task.id}
                          onClick={() => updateEmployeeTask(task, 'UNDER_REVIEW')}
                        >
                          Submit
                        </Button>
                      </>
                    )}
                    {isManager && task.status === 'UNDER_REVIEW' && (
                      <Button size="small" startIcon={<RateReviewOutlined />} onClick={() => { setReviewTask(task); setReviewRemarks('') }}>Review</Button>
                    )}
                    {!isEmployee && canViewAttachments && (
                      <Button
                        size="small"
                        startIcon={<FileTextOutlined />}
                        onClick={() => openAttachments(task)}
                      >
                        Attachments
                      </Button>
                    )}
                    {task.status === 'COMPLETED' && <CheckCircleOutline style={{ color: '#16A34A' }} aria-label="Completed" />}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        ) : <EmptyState title="No tasks found" description="Try changing your filters or create a task for a project." />}
      </Box>

      <Dialog open={createOpen} onClose={() => !saving && setCreateOpen(false)} fullWidth maxWidth="sm">
        <Box component="form" onSubmit={createTask}>
          <DialogTitle>Create and assign task</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              <FormControl fullWidth required>
                <InputLabel>Project</InputLabel>
                <Select label="Project" value={taskForm.projectId} onChange={(event) => handleProjectChange(event.target.value)}>
                  {projects.map((project) => <MenuItem key={project.id} value={project.id}>{project.name}</MenuItem>)}
                </Select>
              </FormControl>
              <TextField label="Task title" required slotProps={{ htmlInput: { maxLength: 200 } }} value={taskForm.title} onChange={(event) => setTaskForm({ ...taskForm, title: event.target.value })} />
              <TextField label="Description" multiline minRows={2} value={taskForm.description} onChange={(event) => setTaskForm({ ...taskForm, description: event.target.value })} />
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <FormControl fullWidth required>
                  <InputLabel>Priority</InputLabel>
                  <Select label="Priority" value={taskForm.priority} onChange={(event) => setTaskForm({ ...taskForm, priority: event.target.value })}>
                    {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((priority) => <MenuItem key={priority} value={priority}>{priority}</MenuItem>)}
                  </Select>
                </FormControl>
                <TextField label="Due date" type="date" fullWidth slotProps={{ inputLabel: { shrink: true } }} value={taskForm.dueDate} onChange={(event) => setTaskForm({ ...taskForm, dueDate: event.target.value })} />
              </Stack>
              <FormControl fullWidth required>
                <InputLabel>Assignees</InputLabel>
                <Select
                  multiple
                  label="Assignees"
                  value={taskForm.assigneeIds}
                  onChange={(event) => setTaskForm({ ...taskForm, assigneeIds: event.target.value })}
                  renderValue={(ids) => projectMembers.filter((member) => ids.includes(member.id)).map((member) => `${member.firstName} ${member.lastName}`).join(', ')}
                >
                  {projectMembers.map((member) => (
                    <MenuItem key={member.id} value={member.id}>
                      <Checkbox checked={taskForm.assigneeIds.includes(member.id)} />
                      {member.firstName} {member.lastName}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>
              {!projectMembers.length && <Typography variant="caption" color="text.secondary">Add employees to the project team before assigning tasks.</Typography>}
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button onClick={() => setCreateOpen(false)} disabled={saving}>Cancel</Button>
            <Button type="submit" variant="contained" disabled={saving || !taskForm.projectId || !taskForm.assigneeIds.length}>
              {saving ? 'Creating…' : 'Create task'}
            </Button>
          </DialogActions>
        </Box>
      </Dialog>

      <Dialog
        open={Boolean(commentsTask)}
        onClose={() => !commentSaving && setCommentsTask(null)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Task comments</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <Typography fontWeight={700}>{commentsTask?.title}</Typography>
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
          <Button onClick={() => setCommentsTask(null)} disabled={commentSaving}>Close</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={Boolean(progressTask)} onClose={() => !operationTaskId && setProgressTask(null)} fullWidth maxWidth="xs">
        <DialogTitle>Update task progress</DialogTitle>
        <DialogContent>
          <Typography variant="body2" color="text.secondary">{progressTask?.title}</Typography>
          <Slider
            aria-label="Task progress"
            value={progressValue}
            onChange={(_, value) => setProgressValue(value)}
            valueLabelDisplay="auto"
            min={1}
            max={100}
            sx={{ mt: 4 }}
          />
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setProgressTask(null)} disabled={Boolean(operationTaskId)}>Cancel</Button>
          <Button
            variant="contained"
            disabled={Boolean(operationTaskId)}
            onClick={() => updateEmployeeTask(progressTask, 'IN_PROGRESS', progressValue)}
          >
            Save progress
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog
        open={Boolean(attachmentsTask)}
        onClose={() => !attachmentUploadBusy && !attachmentDownloadId && setAttachmentsTask(null)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Task attachments</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <Typography fontWeight={700}>{attachmentsTask?.title}</Typography>
            {isEmployee && (
              <Stack spacing={1}>
                <Button
                  component="label"
                  variant="outlined"
                  startIcon={<UploadOutlined />}
                  disabled={attachmentUploadBusy}
                >
                  Choose file
                  <input
                    aria-label="Upload task attachment"
                    hidden
                    type="file"
                    accept={attachmentAccept}
                    onChange={(event) => {
                      selectAttachment(event.target.files?.[0])
                      event.target.value = ''
                    }}
                  />
                  <Typography variant="caption" color="text.secondary">
                    Supported formats: .pdf, .jpg, .jpeg, .png, .docx
                  </Typography>
                </Button>
                {selectedAttachment && (
                  <Typography variant="body2" color="text.secondary">
                    Selected: {selectedAttachment.name}
                  </Typography>
                )}
                <Button
                  variant="contained"
                  onClick={uploadAttachment}
                  disabled={!selectedAttachment || attachmentUploadBusy}
                >
                  {attachmentUploadBusy ? 'Uploading…' : 'Upload attachment'}
                </Button>
                {attachmentUploadBusy && <LinearProgress aria-label="Upload progress" />}
              </Stack>
            )}
            {isEmployee && <Divider />}
            {attachmentsError && <Alert severity="error">{attachmentsError}</Alert>}
            {attachmentsLoading ? (
              <LinearProgress aria-label="Loading attachments" />
            ) : attachments.length ? (
              <Stack spacing={1.5}>
                {attachments.map((attachment) => (
                  <Stack
                    key={attachment.id}
                    direction={{ xs: 'column', sm: 'row' }}
                    spacing={1}
                    sx={{ alignItems: { sm: 'center' }, justifyContent: 'space-between' }}
                  >
                    <Box>
                      <Typography fontWeight={600}>{attachment.fileName}</Typography>
                      <Typography variant="caption" color="text.secondary">
                        Uploaded by {attachment.uploadedBy} · {new Date(attachment.uploadedAt).toLocaleString()}
                      </Typography>
                    </Box>
                    {['SUPER_ADMIN', 'ADMIN', 'MANAGER', 'PROJECT_MANAGER'].includes(user?.role) && (
                      <Button
                        size="small"
                        startIcon={<DownloadOutlined />}
                        disabled={attachmentDownloadId === attachment.id}
                        onClick={() => downloadAttachment(attachment)}
                      >
                        {attachmentDownloadId === attachment.id ? 'Downloading…' : 'Download'}
                      </Button>
                    )}
                  </Stack>
                ))}
              </Stack>
            ) : (
              !attachmentsLoading && !attachmentsError && <Typography color="text.secondary">No documents uploaded yet.</Typography>
            )}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button
            onClick={() => setAttachmentsTask(null)}
            disabled={attachmentUploadBusy || Boolean(attachmentDownloadId)}
          >
            Close
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog open={Boolean(reviewTask)} onClose={() => !reviewBusy && setReviewTask(null)} fullWidth maxWidth="sm">
        <DialogTitle>Review task</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <Typography fontWeight={700}>{reviewTask?.title}</Typography>
            <Typography variant="body2" color="text.secondary">Approve the submitted work or request changes with feedback.</Typography>
            <TextField
              label="Feedback remarks"
              multiline
              minRows={3}
              required
              value={reviewRemarks}
              onChange={(event) => setReviewRemarks(event.target.value)}
              slotProps={{ htmlInput: { maxLength: 5000 } }}
              helperText="Required when requesting changes."
            />
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setReviewTask(null)} disabled={reviewBusy}>Cancel</Button>
          <Button color="warning" disabled={reviewBusy || !reviewRemarks.trim()} onClick={() => review(false)}>Request changes</Button>
          <Button variant="contained" disabled={reviewBusy} onClick={() => review(true)}>Approve</Button>
        </DialogActions>
      </Dialog>

      <Dialog
        open={Boolean(historyTask)}
        onClose={() => !historyLoading && setHistoryTask(null)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Status history · {historyTask?.title}</DialogTitle>
        <DialogContent>
          <Stack spacing={1.5} sx={{ pt: 1 }}>
            {historyError && <Alert severity="error">{historyError}</Alert>}
            {historyLoading ? (
              <LinearProgress aria-label="Loading status history" />
            ) : statusHistory.length ? (
              statusHistory.map((entry) => (
                <Box key={entry.id} sx={{ p: 1.5, border: 1, borderColor: 'divider', borderRadius: 2 }}>
                  <Typography fontWeight={700}>
                    {entry.fromStatus ? entry.fromStatus.replaceAll('_', ' ') : 'Created'}
                    {' → '}
                    {entry.toStatus.replaceAll('_', ' ')}
                  </Typography>
                  <Typography variant="caption" color="text.secondary">
                    {entry.changedByName || 'Former user'} · {new Date(entry.createdAt).toLocaleString()}
                  </Typography>
                  {entry.comment && <Typography variant="body2" sx={{ mt: 0.5 }}>{entry.comment}</Typography>}
                </Box>
              ))
            ) : (
              !historyError && <Typography color="text.secondary">No status changes recorded.</Typography>
            )}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setHistoryTask(null)} disabled={historyLoading}>Close</Button>
        </DialogActions>
      </Dialog>
    </Stack>
  )
}
