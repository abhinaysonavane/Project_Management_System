import { Plus as Add, Pencil as EditOutlined } from 'lucide-react'
import {
  Alert,
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControl,
  FormControlLabel,
  IconButton,
  InputLabel,
  MenuItem,
  Select,
  Skeleton,
  Stack,
  Switch,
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
import api, { updateUserStatus } from '../services/api'

const emptyForm = {
  firstName: '',
  lastName: '',
  email: '',
  password: '',
  employeeCode: '',
  phone: '',
  departmentId: '',
  roleName: '',
  active: true,
}

function canToggleUserStatus(currentUser, targetUser) {
  if (!currentUser || !targetUser || currentUser.id == null || targetUser.id == null) return false
  if (String(currentUser.id) === String(targetUser.id)) return false

  const targetRole = targetUser.role
  if (currentUser.role === 'SUPER_ADMIN') {
    return ['ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE'].includes(targetRole)
  }
  if (currentUser.role === 'ADMIN') {
    return ['PROJECT_MANAGER', 'EMPLOYEE'].includes(targetRole)
  }
  return false
}

function getErrorMessage(error) {
  return error.response?.data?.message || 'The request could not be completed.'
}

export default function UsersPage() {
  const { user: currentUser } = useAuth()
  const showToast = useFeedback()
  const [users, setUsers] = useState([])
  const [departments, setDepartments] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState('ALL')
  const [activeFilter, setActiveFilter] = useState('ACTIVE')
  const [dialogOpen, setDialogOpen] = useState(false)
  const [selected, setSelected] = useState(null)
  const [form, setForm] = useState(emptyForm)
  const [saving, setSaving] = useState(false)
  const [confirming, setConfirming] = useState(null)
  const [togglingStatus, setTogglingStatus] = useState(false)

  const roles = currentUser?.role === 'SUPER_ADMIN' ? ['ADMIN'] : ['PROJECT_MANAGER', 'EMPLOYEE']
  const filterRoles = currentUser?.role === 'SUPER_ADMIN'
    ? ['SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE']
    : roles

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const [usersResponse, departmentsResponse] = await Promise.all([
        api.get('/users'),
        api.get('/departments'),
      ])
      setUsers(usersResponse.data)
      setDepartments(departmentsResponse.data)
      setError('')
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    Promise.all([api.get('/users'), api.get('/departments')])
      .then(([usersResponse, departmentsResponse]) => {
        if (active) {
          setUsers(usersResponse.data)
          setDepartments(departmentsResponse.data)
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

  const filteredUsers = useMemo(() => users.filter((item) => {
    const term = search.trim().toLowerCase()
    const matchesText = !term || [
      item.firstName, item.lastName, item.email, item.employeeCode, item.role, item.departmentName,
    ].some((value) => value?.toLowerCase().includes(term))
    const matchesRole = roleFilter === 'ALL' || item.role === roleFilter
    const matchesActive = activeFilter === 'ALL'
      || (activeFilter === 'ACTIVE' ? item.active : !item.active)
    return matchesText && matchesRole && matchesActive
  }), [users, search, roleFilter, activeFilter])

  const openDialog = (item = null) => {
    setSelected(item)
    setForm(item ? {
      firstName: item.firstName,
      lastName: item.lastName,
      email: item.email,
      password: '',
      employeeCode: item.employeeCode || '',
      phone: item.phone || '',
      departmentId: item.departmentId || '',
      roleName: item.role,
      active: item.active,
    } : { ...emptyForm, roleName: roles[0] })
    setDialogOpen(true)
  }

  const saveUser = async (event) => {
    event.preventDefault()
    setSaving(true)
    const requestBody = {
      firstName: form.firstName.trim(),
      lastName: form.lastName.trim(),
      email: form.email.trim(),
      employeeCode: form.employeeCode.trim() || null,
      phone: form.phone.trim() || null,
      departmentId: form.departmentId ? Number(form.departmentId) : null,
      roleName: form.roleName,
    }
    if (selected && canToggleUserStatus(currentUser, selected)) {
      requestBody.active = form.active
    }
    if (form.password) requestBody.password = form.password

    try {
      if (selected) {
        await api.put(`/users/${selected.id}`, requestBody)
      } else {
        await api.post('/users', { ...requestBody, password: form.password })
      }
      showToast(selected ? 'User updated' : 'User created')
      setDialogOpen(false)
      await loadData()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setSaving(false)
    }
  }

  const toggleUserStatus = async () => {
    if (!confirming) return
    setTogglingStatus(true)
    try {
      await updateUserStatus(confirming.user.id, confirming.active)
      showToast(confirming.active ? 'User activated' : 'User deactivated')
      if (selected?.id === confirming.user.id) {
        setForm((current) => ({ ...current, active: confirming.active }))
      }
      setConfirming(null)
      await loadData()
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setTogglingStatus(false)
    }
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="People"
        description="Manage accounts, roles, and department assignments."
        actionLabel="Add user"
        actionIcon={<Add />}
        onAction={() => openDialog()}
      />
      {error && <Alert severity="error">{error}</Alert>}
      <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} className="filter-toolbar">
        <TextField label="Search people" size="small" value={search} onChange={(event) => setSearch(event.target.value)} />
        <FormControl size="small" sx={{ minWidth: 170 }}>
          <InputLabel>Role</InputLabel>
          <Select label="Role" value={roleFilter} onChange={(event) => setRoleFilter(event.target.value)}>
            <MenuItem value="ALL">All roles</MenuItem>
          {filterRoles.map((role) => <MenuItem key={role} value={role}>{role.replaceAll('_', ' ')}</MenuItem>)}
          </Select>
        </FormControl>
        <FormControl size="small" sx={{ minWidth: 150 }}>
          <InputLabel>Status</InputLabel>
          <Select label="Status" value={activeFilter} onChange={(event) => setActiveFilter(event.target.value)}>
            <MenuItem value="ACTIVE">Active</MenuItem><MenuItem value="INACTIVE">Inactive</MenuItem><MenuItem value="ALL">All status</MenuItem>
          </Select>
        </FormControl>
      </Stack>

      <Box className="content-card table-scroll">
        {loading ? (
          <Box sx={{ p: 2 }}><Skeleton height={50} /><Skeleton height={50} /><Skeleton height={50} /></Box>
        ) : filteredUsers.length ? (
          <Table aria-label="Users">
            <TableHead>
              <TableRow>
                <TableCell>Name</TableCell><TableCell>Email</TableCell><TableCell>Role</TableCell>
                <TableCell>Department</TableCell><TableCell>Status</TableCell><TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {filteredUsers.map((item) => {
                const canManage = currentUser?.role === 'SUPER_ADMIN'
                  ? item.role === 'ADMIN'
                  : ['PROJECT_MANAGER', 'EMPLOYEE'].includes(item.role)
                const canToggleStatus = canToggleUserStatus(currentUser, item)
                return (
                <TableRow key={item.id} hover>
                  <TableCell>
                    <Typography fontWeight={600}>{item.firstName} {item.lastName}</Typography>
                    <Typography variant="caption" color="text.secondary">{item.employeeCode || 'No employee code'}</Typography>
                  </TableCell>
                  <TableCell>{item.email}</TableCell>
                  <TableCell><Chip size="small" label={item.role.replaceAll('_', ' ')} variant="outlined" /></TableCell>
                  <TableCell>{item.departmentName || '—'}</TableCell>
                  <TableCell><Chip size="small" label={item.active ? 'Active' : 'Inactive'} color={item.active ? 'success' : 'default'} /></TableCell>
                  <TableCell align="right">
                    {canManage && <Tooltip title="Edit"><IconButton aria-label={`Edit ${item.firstName} ${item.lastName}`} onClick={() => openDialog(item)}><EditOutlined /></IconButton></Tooltip>}
                    {canToggleStatus && (
                      <Button
                        size="small"
                        color={item.active ? 'error' : 'primary'}
                        aria-label={`${item.active ? 'Deactivate' : 'Activate'} ${item.firstName} ${item.lastName}`}
                        onClick={() => setConfirming({ user: item, active: !item.active })}
                      >
                        {item.active ? 'Deactivate' : 'Activate'}
                      </Button>
                    )}
                  </TableCell>
                </TableRow>
                )
              })}
            </TableBody>
          </Table>
        ) : <EmptyState title="No users found" description="Try a different search or create a new account." />}
      </Box>

      <Dialog open={dialogOpen} onClose={() => !saving && setDialogOpen(false)} fullWidth maxWidth="sm">
        <Box component="form" onSubmit={saveUser}>
          <DialogTitle>{selected ? 'Edit user' : 'Create user'}</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <TextField label="First name" required fullWidth value={form.firstName} onChange={(event) => setForm({ ...form, firstName: event.target.value })} />
                <TextField label="Last name" required fullWidth value={form.lastName} onChange={(event) => setForm({ ...form, lastName: event.target.value })} />
              </Stack>
              <TextField label="Work email" type="email" required fullWidth value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} />
              <TextField
                label={selected ? 'New password (optional)' : 'Password'}
                type="password"
                required={!selected}
                fullWidth
                slotProps={{ htmlInput: { minLength: 8, maxLength: 72, autoComplete: 'new-password' } }}
                value={form.password}
                onChange={(event) => setForm({ ...form, password: event.target.value })}
              />
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <TextField label="Employee code" fullWidth value={form.employeeCode} onChange={(event) => setForm({ ...form, employeeCode: event.target.value })} />
                <TextField label="Phone" fullWidth value={form.phone} onChange={(event) => setForm({ ...form, phone: event.target.value })} />
              </Stack>
              <FormControl fullWidth required>
                <InputLabel>Role</InputLabel>
                <Select label="Role" value={form.roleName} onChange={(event) => setForm({ ...form, roleName: event.target.value })}>
                  {roles.map((role) => <MenuItem key={role} value={role}>{role.replaceAll('_', ' ')}</MenuItem>)}
                </Select>
              </FormControl>
              <FormControl fullWidth>
                <InputLabel>Department</InputLabel>
                <Select
                  label="Department"
                  value={form.departmentId}
                  onChange={(event) => setForm({ ...form, departmentId: event.target.value })}
                >
                  <MenuItem value="">No department</MenuItem>
                  {departments.map((department) => <MenuItem key={department.id} value={department.id}>{department.name}</MenuItem>)}
                </Select>
              </FormControl>
              {selected && canToggleUserStatus(currentUser, selected) && (
                <FormControlLabel
                  control={(
                    <Switch
                      checked={Boolean(form.active)}
                      slotProps={{ input: { 'aria-label': 'User active status' } }}
                      onChange={(event) => setConfirming({ user: selected, active: event.target.checked })}
                    />
                  )}
                  label={form.active ? 'Active' : 'Inactive'}
                />
              )}
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button onClick={() => setDialogOpen(false)} disabled={saving}>Cancel</Button>
            <Button type="submit" variant="contained" disabled={saving || !form.roleName}>
              {saving ? 'Saving…' : selected ? 'Save changes' : 'Create user'}
            </Button>
          </DialogActions>
        </Box>
      </Dialog>

      <ConfirmDialog
        open={Boolean(confirming)}
        title={`${confirming?.active ? 'Activate' : 'Deactivate'} user?`}
        message={`${confirming?.active ? 'Activate' : 'Deactivate'} ${confirming?.user?.firstName} ${confirming?.user?.lastName}?`}
        confirmLabel={confirming?.active ? 'Activate' : 'Deactivate'}
        loading={togglingStatus}
        onCancel={() => setConfirming(null)}
        onConfirm={toggleUserStatus}
      />
    </Stack>
  )
}
