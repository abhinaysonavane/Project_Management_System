import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import TasksPage from '../pages/TasksPage'
import api from '../services/api'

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
  status: 'PENDING',
  priority: 'MEDIUM',
  progressPercent: 0,
  assigneeIds: [9],
  overdue: false,
}

const attachment = {
  id: 42,
  fileName: 'report.docx',
  uploadedBy: 'Ada Lovelace',
  uploadedAt: '2026-11-27T10:00:00',
  fileSize: 1024,
}

describe('task attachments', () => {
  const showToast = vi.fn()

  beforeEach(() => {
    vi.clearAllMocks()
    api.get.mockImplementation((url) => {
      if (url === '/tasks') return Promise.resolve({ data: [task] })
      if (url === '/projects') return Promise.resolve({ data: [{ id: 3, name: 'Project' }] })
      if (url === '/tasks/11/attachments') return Promise.resolve({ data: [attachment] })
      return Promise.resolve({ data: new Blob(['document']) })
    })
    vi.mocked(useAuth).mockReturnValue({ user: { role: 'EMPLOYEE' } })
    vi.mocked(useFeedback).mockReturnValue(showToast)
  })

  it('shows the employee upload control and rejects unsupported formats and MIME types', async () => {
    render(<TasksPage />)

    fireEvent.click(await screen.findByRole('button', { name: 'Attachments' }))
    const fileInput = screen.getByLabelText('Upload task attachment')
    expect(fileInput).toHaveAttribute(
      'accept',
      '.pdf,.jpg,.jpeg,.png,.docx,application/pdf,image/jpeg,image/png,application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    )
    fireEvent.change(fileInput, {
      target: { files: [new File(['not an image'], 'notes.gif', { type: 'image/gif' })] },
    })
    fireEvent.change(fileInput, {
      target: { files: [new File(['wrong MIME'], 'notes.pdf', { type: 'image/png' })] },
    })

    expect(await screen.findByText('Supported formats: .pdf, .jpg, .jpeg, .png, .docx')).toBeInTheDocument()
    expect(showToast).toHaveBeenLastCalledWith(
      'Choose a PDF, JPEG, PNG, or DOCX file (.pdf, .jpg, .jpeg, .png, .docx).',
      'error',
    )
    expect(screen.queryByText('Selected: notes.pdf')).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Upload attachment' })).toBeDisabled()
  })

  it.each(['PROJECT_MANAGER', 'MANAGER', 'ADMIN', 'SUPER_ADMIN'])(
    '%s can view uploaded documents and the download action',
    async (role) => {
      vi.mocked(useAuth).mockReturnValue({ user: { role } })
      render(<TasksPage />)

      fireEvent.click(await screen.findByRole('button', { name: 'Attachments' }))
      expect(await screen.findByText('report.docx')).toBeInTheDocument()
      expect(screen.getByText(/Uploaded by Ada Lovelace/)).toBeInTheDocument()
      expect(screen.getByRole('button', { name: 'Download' })).toBeInTheDocument()
    },
  )

  it.each([
    ['pdf', 'application/pdf'],
    ['jpg', 'image/jpeg'],
    ['jpeg', 'image/jpeg'],
    ['png', 'image/png'],
    ['docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'],
  ])('uploads a valid .%s attachment and refreshes the list', async (extension, contentType) => {
    render(<TasksPage />)
    fireEvent.click(await screen.findByRole('button', { name: 'Attachments' }))
    fireEvent.change(screen.getByLabelText('Upload task attachment'), {
      target: { files: [new File(['document'], `report.${extension}`, { type: contentType })] },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Upload attachment' }))

    await waitFor(() => expect(api.post).toHaveBeenCalledWith(
      '/tasks/11/attachments',
      expect.any(FormData),
      { headers: { 'Content-Type': 'multipart/form-data' } },
    ))
    expect(api.post.mock.calls[0][1].get('file').name).toBe(`report.${extension}`)
    await waitFor(() => expect(api.get).toHaveBeenCalledTimes(4))
    expect(showToast).toHaveBeenCalledWith('Document uploaded successfully')
  })
})
