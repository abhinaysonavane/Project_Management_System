import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import ActivityLogPage from '../pages/ActivityLogPage'
import TasksPage from '../pages/TasksPage'
import api, { getActivityLogs, getTaskStatusHistory } from '../services/api'

vi.mock('../context/auth', () => ({ useAuth: vi.fn() }))
vi.mock('../context/FeedbackContext', () => ({ useFeedback: vi.fn() }))
vi.mock('../services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    patch: vi.fn(),
    delete: vi.fn(),
  },
  getActivityLogs: vi.fn(),
  getTaskStatusHistory: vi.fn(),
  createTaskComment: vi.fn(),
  getTaskComments: vi.fn(),
}))

const task = {
  id: 11,
  projectId: 3,
  title: 'Prepare report',
  status: 'IN_PROGRESS',
  priority: 'MEDIUM',
  progressPercent: 40,
  assigneeIds: [9],
}

describe('activity and task status history', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(useFeedback).mockReturnValue(vi.fn())
    api.get.mockImplementation((url) => Promise.resolve({
      data: url === '/projects'
        ? [{ id: 3, name: 'Platform refresh' }]
        : url === '/tasks'
          ? [task]
          : url === '/users'
            ? [{ id: 7, firstName: 'Ada', lastName: 'Manager' }]
            : [],
    }))
    getActivityLogs.mockResolvedValue({
      data: [{
        id: 5,
        userId: 7,
        userName: 'Ada Manager',
        entityType: 'TASK',
        entityId: 11,
        projectId: 3,
        action: 'TASK_STATUS_CHANGED',
        details: 'IN_PROGRESS -> UNDER_REVIEW',
        createdAt: '2026-12-18T08:30:00',
      }],
    })
    getTaskStatusHistory.mockResolvedValue({
      data: [{
        id: 21,
        fromStatus: 'IN_PROGRESS',
        toStatus: 'UNDER_REVIEW',
        changedByName: 'Ada Employee',
        comment: 'Ready for review',
        createdAt: '2026-12-18T08:30:00',
      }],
    })
  })

  it('loads activity with project and user filters', async () => {
    vi.mocked(useAuth).mockReturnValue({ user: { id: 1, role: 'ADMIN' } })
    render(<ActivityLogPage />)

    expect(await screen.findByText('TASK STATUS CHANGED')).toBeInTheDocument()
    expect(screen.getByText('Platform refresh')).toBeInTheDocument()
    fireEvent.mouseDown(screen.getByRole('combobox', { name: 'User' }))
    fireEvent.click(await screen.findByRole('option', { name: 'Ada Manager' }))

    await waitFor(() => expect(getActivityLogs).toHaveBeenLastCalledWith({ userId: '7' }))
  })

  it('shows task status transitions and review remarks', async () => {
    vi.mocked(useAuth).mockReturnValue({ user: { id: 1, role: 'ADMIN' } })
    render(<TasksPage />)

    fireEvent.click(await screen.findByRole('button', { name: 'History' }))

    const dialog = await screen.findByRole('dialog', { name: /Status history/ })
    expect(getTaskStatusHistory).toHaveBeenCalledWith(11)
    expect(within(dialog).getByText('IN PROGRESS → UNDER REVIEW')).toBeInTheDocument()
    expect(within(dialog).getByText(/Ada Employee/)).toBeInTheDocument()
    expect(within(dialog).getByText('Ready for review')).toBeInTheDocument()
  })
})
