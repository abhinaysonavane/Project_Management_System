import { Plus as Add, Trash2 as DeleteOutline, Pencil as EditOutlined } from 'lucide-react'
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  IconButton,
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
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import api from '../services/api'

function getErrorMessage(error) {
  return error.response?.data?.message || 'The request could not be completed.'
}

export default function DepartmentsPage() {
  const { user } = useAuth()
  const showToast = useFeedback()
  const canManageDepartments = user?.role === 'SUPER_ADMIN'
  const [departments, setDepartments] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [dialogOpen, setDialogOpen] = useState(false)
  const [selected, setSelected] = useState(null)
  const [form, setForm] = useState({ name: '', description: '' })
  const [saving, setSaving] = useState(false)
  const [confirming, setConfirming] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const loadDepartments = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await api.get('/departments')
      setDepartments(data)
      setError('')
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    api.get('/departments')
      .then(({ data }) => {
        if (active) {
          setDepartments(data)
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

  const filteredDepartments = useMemo(() => {
    const term = search.trim().toLowerCase()
    return departments.filter((department) => !term
      || department.name.toLowerCase().includes(term)
      || department.description?.toLowerCase().includes(term))
  }, [departments, search])

  const openDialog = (department = null) => {
    setSelected(department)
    setForm({ name: department?.name || '', description: department?.description || '' })
    setDialogOpen(true)
  }

  const saveDepartment = async (event) => {
    event.preventDefault()
    setSaving(true)
    try {
      const request = selected
        ? api.put(`/departments/${selected.id}`, form)
        : api.post('/departments', form)
      await request
      showToast(selected ? 'Department updated' : 'Department created')
      setDialogOpen(false)
      await loadDepartments()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setSaving(false)
    }
  }

  const deleteDepartment = async () => {
    if (!confirming) return
    setDeleting(true)
    try {
      await api.delete(`/departments/${confirming.id}`)
      showToast('Department deleted')
      setConfirming(null)
      await loadDepartments()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setDeleting(false)
    }
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Departments"
        description="Organize people and work across your company."
        actionLabel={canManageDepartments ? 'Add department' : undefined}
        actionIcon={<Add />}
        onAction={() => openDialog()}
      />
      {error && <Alert severity="error">{error}</Alert>}
      <TextField
        label="Search departments"
        size="small"
        value={search}
        onChange={(event) => setSearch(event.target.value)}
        sx={{ maxWidth: { sm: 340 } }}
      />
      <Box className="content-card table-scroll">
        {loading ? (
          <Box sx={{ p: 2 }}><Skeleton height={48} /><Skeleton height={48} /><Skeleton height={48} /></Box>
        ) : filteredDepartments.length ? (
          <Table aria-label="Departments">
            <TableHead>
              <TableRow>
                <TableCell>Department</TableCell>
                <TableCell>Description</TableCell>
                {canManageDepartments && <TableCell align="right">Actions</TableCell>}
              </TableRow>
            </TableHead>
            <TableBody>
              {filteredDepartments.map((department) => (
                <TableRow key={department.id} hover>
                  <TableCell><Typography fontWeight={600}>{department.name}</Typography></TableCell>
                  <TableCell>{department.description || '—'}</TableCell>
                  {canManageDepartments && (
                    <TableCell align="right">
                      <Tooltip title="Edit"><IconButton aria-label={`Edit ${department.name}`} onClick={() => openDialog(department)}><EditOutlined /></IconButton></Tooltip>
                      <Tooltip title="Delete"><IconButton aria-label={`Delete ${department.name}`} color="error" onClick={() => setConfirming(department)}><DeleteOutline /></IconButton></Tooltip>
                    </TableCell>
                  )}
                </TableRow>
              ))}
            </TableBody>
          </Table>
        ) : (
          <EmptyState
            title={departments.length ? 'No departments found' : 'No departments'}
            description={departments.length ? 'Try a different search.' : 'Create your first department to organize users.'}
          />
        )}
      </Box>

      <Dialog open={dialogOpen} onClose={() => !saving && setDialogOpen(false)} fullWidth maxWidth="sm">
        <Box component="form" onSubmit={saveDepartment}>
          <DialogTitle>{selected ? 'Edit department' : 'Create department'}</DialogTitle>
          <DialogContent>
            <Stack spacing={2.25} sx={{ pt: 1 }}>
              <TextField
                label="Department name"
                required
                autoFocus
                slotProps={{ htmlInput: { maxLength: 150 } }}
                value={form.name}
                onChange={(event) => setForm((current) => ({ ...current, name: event.target.value }))}
              />
              <TextField
                label="Description"
                multiline
                minRows={3}
                value={form.description}
                onChange={(event) => setForm((current) => ({ ...current, description: event.target.value }))}
              />
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button onClick={() => setDialogOpen(false)} disabled={saving}>Cancel</Button>
            <Button type="submit" variant="contained" disabled={saving || !form.name.trim()}>
              {saving ? 'Saving…' : selected ? 'Save changes' : 'Create'}
            </Button>
          </DialogActions>
        </Box>
      </Dialog>

      <ConfirmDialog
        open={Boolean(confirming)}
        title="Delete department?"
        message={`Delete “${confirming?.name}”? Users and projects will no longer be associated with this department.`}
        confirmLabel="Delete department"
        loading={deleting}
        onCancel={() => setConfirming(null)}
        onConfirm={deleteDepartment}
      />
    </Stack>
  )
}
