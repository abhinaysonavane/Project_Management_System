import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import UsersPage from '../pages/UsersPage'
import api, { updateUserStatus } from '../services/api'

vi.mock('../context/auth', () => ({ useAuth: vi.fn() }))
vi.mock('../context/FeedbackContext', () => ({ useFeedback: vi.fn() }))
vi.mock('../services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
  },
  updateUserStatus: vi.fn(),
}))

const user = (id, role, active = true) => ({
  id,
  firstName: 'Test',
  lastName: role,
  email: `${role.toLowerCase()}@example.com`,
  employeeCode: null,
  phone: null,
  departmentId: null,
  departmentName: null,
  role,
  active,
})

describe('user status controls', () => {
  const showToast = vi.fn()

  beforeEach(() => {
    vi.clearAllMocks()
    api.get.mockImplementation((url) => Promise.resolve({
      data: url === '/users' ? [user(2, 'EMPLOYEE')] : [],
    }))
    api.put.mockResolvedValue({ data: {} })
    updateUserStatus.mockResolvedValue({ data: {} })
    vi.mocked(useAuth).mockReturnValue({ user: { id: 99, role: 'SUPER_ADMIN' } })
    vi.mocked(useFeedback).mockReturnValue(showToast)
  })

  it.each([
    ['SUPER_ADMIN', 'ADMIN', true],
    ['SUPER_ADMIN', 'PROJECT_MANAGER', true],
    ['SUPER_ADMIN', 'EMPLOYEE', true],
    ['ADMIN', 'PROJECT_MANAGER', true],
    ['ADMIN', 'EMPLOYEE', true],
    ['SUPER_ADMIN', 'SUPER_ADMIN', false],
    ['ADMIN', 'ADMIN', false],
    ['ADMIN', 'SUPER_ADMIN', false],
    ['PROJECT_MANAGER', 'EMPLOYEE', false],
    ['EMPLOYEE', 'EMPLOYEE', false],
  ])('%s status action for %s is visible: %s', async (actorRole, targetRole, visible) => {
    vi.mocked(useAuth).mockReturnValue({ user: { id: 99, role: actorRole } })
    api.get.mockImplementation((url) => Promise.resolve({
      data: url === '/users' ? [user(2, targetRole)] : [],
    }))
    render(<UsersPage />)

    const action = `Deactivate Test ${targetRole}`
    if (visible) {
      expect(await screen.findByRole('button', { name: action })).toBeInTheDocument()
    } else {
      await screen.findByText(`${targetRole.toLowerCase()}@example.com`)
      expect(screen.queryByRole('button', { name: action })).not.toBeInTheDocument()
    }
  })

  it('hides the status action for the current user', async () => {
    api.get.mockImplementation((url) => Promise.resolve({
      data: url === '/users' ? [user(99, 'ADMIN')] : [],
    }))
    render(<UsersPage />)

    await screen.findByText('admin@example.com')
    expect(screen.queryByRole('button', { name: 'Deactivate Test ADMIN' })).not.toBeInTheDocument()
  })

  it('confirms status changes before calling the API and refreshes the list', async () => {
    api.get.mockImplementation((url) => Promise.resolve({
      data: url === '/users' ? [user(2, 'EMPLOYEE', false)] : [],
    }))
    render(<UsersPage />)

    fireEvent.mouseDown(screen.getAllByRole('combobox')[1])
    fireEvent.click(await screen.findByRole('option', { name: 'All status' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Activate Test EMPLOYEE' }))

    const dialog = screen.getByRole('dialog')
    expect(within(dialog).getByText(/Activate Test EMPLOYEE/)).toBeInTheDocument()
    fireEvent.click(within(dialog).getByRole('button', { name: 'Activate' }))

    await waitFor(() => expect(updateUserStatus).toHaveBeenCalledWith(2, true))
    await waitFor(() => expect(api.get).toHaveBeenCalledTimes(4))
    expect(showToast).toHaveBeenCalledWith('User activated')
  })

  it.each([
    ['NewPassword1!', true],
    ['', false],
  ])('sends the optional edit password as expected (%s)', async (password, included) => {
    api.get.mockImplementation((url) => Promise.resolve({
      data: url === '/users' ? [user(2, 'ADMIN')] : [],
    }))
    render(<UsersPage />)

    fireEvent.click(await screen.findByRole('button', { name: 'Edit Test ADMIN' }))
    expect(screen.getByLabelText('User active status')).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('New password (optional)'), {
      target: { value: password },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Save changes' }))

    await waitFor(() => expect(api.put).toHaveBeenCalled())
    const requestBody = api.put.mock.calls[0][1]
    if (included) {
      expect(requestBody).toHaveProperty('password', password)
    } else {
      expect(requestBody).not.toHaveProperty('password')
    }
    expect(requestBody).toHaveProperty('active', true)
  }, 10000)
})
