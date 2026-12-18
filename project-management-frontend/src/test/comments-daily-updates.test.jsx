import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import TasksPage from '../pages/TasksPage'
import DailyUpdatesPage from '../pages/DailyUpdatesPage'
import api, {
  createDailyWorkUpdate,
  createTaskComment,
  getDailyWorkUpdates,
  getTaskComments,
} from '../services/api'

vi.mock('../context/auth', () => ({ useAuth: vi.fn() }))
vi.mock('../context/FeedbackContext', () => ({ useFeedback: vi.fn() }))
vi.mock('../services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    patch: vi.fn(),
  },
  createTaskComment: vi.fn(),
  getTaskComments: vi.fn(),
  createProjectComment: vi.fn(),
  getProjectComments: vi.fn(),
  createDailyWorkUpdate: vi.fn(),
  getDailyWorkUpdates: vi.fn(),
}))

const task = {
  id: 11,
  projectId: 3,
  title: 'Prepare report',
  description: '',
  status: 'IN_PROGRESS',
  priority: 'MEDIUM',
  progressPercent: 20,
  assigneeIds: [9],
  overdue: false,
}

describe('comments and daily work updates', () => {
  const showToast = vi.fn()

  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(useAuth).mockReturnValue({ user: { id: 9, role: 'EMPLOYEE' } })
    vi.mocked(useFeedback).mockReturnValue(showToast)
    api.get.mockImplementation((url) => Promise.resolve({
      data: url === '/tasks'
        ? [task]
        : url === '/projects' ? [{ id: 3, name: 'Project' }] : [],
    }))
    getTaskComments.mockResolvedValue({
      data: [{ id: 5, content: 'Starting on the report', authorName: 'Ada Employee', authorRole: 'EMPLOYEE', createdAt: '2026-12-18T08:30:00' }],
    })
    createTaskComment.mockResolvedValue({ data: {} })
    getDailyWorkUpdates.mockResolvedValue({ data: [] })
    createDailyWorkUpdate.mockResolvedValue({ data: {} })
  })

  it('loads task comments and posts a new comment', async () => {
    render(<TasksPage />)

    fireEvent.click(await screen.findByRole('button', { name: 'Comments' }))
    expect(await screen.findByText('Starting on the report')).toBeInTheDocument()
    expect(screen.getByText(/Ada Employee · EMPLOYEE/)).toBeInTheDocument()
    fireEvent.change(screen.getAllByRole('textbox').at(-1), { target: { value: 'I finished the first draft.' } })
    fireEvent.click(screen.getByRole('button', { name: 'Post comment' }))

    await waitFor(() => expect(createTaskComment).toHaveBeenCalledWith(11, 'I finished the first draft.'))
    expect(getTaskComments).toHaveBeenCalledTimes(2)
    expect(showToast).toHaveBeenCalledWith('Comment posted')
  }, 15000)

  it('submits a daily update for a selected task and refreshes the list', async () => {
    render(<DailyUpdatesPage />)

    const selects = screen.getAllByRole('combobox')
    fireEvent.mouseDown(selects[0])
    fireEvent.click(await screen.findByRole('option', { name: 'Project' }))
    fireEvent.mouseDown(screen.getAllByRole('combobox')[1])
    fireEvent.click(await screen.findByRole('option', { name: 'Prepare report' }))
    fireEvent.change(screen.getAllByRole('spinbutton')[0], { target: { value: '7.5' } })
    fireEvent.change(screen.getAllByRole('spinbutton')[1], { target: { value: '65' } })
    fireEvent.change(screen.getAllByRole('textbox').at(-1), {
      target: { value: 'Completed the analysis section.' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Submit update' }))

    await waitFor(() => expect(createDailyWorkUpdate).toHaveBeenCalledWith(expect.objectContaining({
      taskId: 11,
      hoursWorked: 7.5,
      progressPercent: 65,
      description: 'Completed the analysis section.',
    })))
    expect(getDailyWorkUpdates).toHaveBeenCalledTimes(2)
    expect(showToast).toHaveBeenCalledWith('Daily work update submitted')
  })

  it('shows updates to a manager with project and user filters', async () => {
    vi.mocked(useAuth).mockReturnValue({ user: { id: 7, role: 'PROJECT_MANAGER' } })
    getDailyWorkUpdates.mockResolvedValue({
      data: [{
        id: 22,
        workDate: '2026-12-18',
        userName: 'Ada Employee',
        userRole: 'EMPLOYEE',
        projectName: 'Project',
        taskTitle: 'Prepare report',
        hoursWorked: 6,
        progressPercent: 55,
        description: 'Implemented the report.',
      }],
    })
    render(<DailyUpdatesPage />)

    expect(await screen.findByText('Implemented the report.')).toBeInTheDocument()
    expect(screen.getByLabelText('User ID')).toBeInTheDocument()
    expect(within(screen.getByRole('table', { name: 'Daily work updates' })).getByText('Ada Employee')).toBeInTheDocument()
  })
})
