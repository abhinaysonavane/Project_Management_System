import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuth } from '../context/auth'
import { useFeedback } from '../context/FeedbackContext'
import ProjectsPage from '../pages/ProjectsPage'
import api, {
  createProjectMilestone,
  deleteProjectDocument,
  deleteProjectMilestone,
  downloadProjectDocument,
  getProjectDocuments,
  getProjectMilestones,
  setProjectMilestoneCompletion,
  updateProjectMilestone,
  uploadProjectDocument,
} from '../services/api'

vi.mock('../context/auth', () => ({ useAuth: vi.fn() }))
vi.mock('../context/FeedbackContext', () => ({ useFeedback: vi.fn() }))
vi.mock('../services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn(),
  },
  createProjectMilestone: vi.fn(),
  updateProjectMilestone: vi.fn(),
  setProjectMilestoneCompletion: vi.fn(),
  deleteProjectMilestone: vi.fn(),
  getProjectMilestones: vi.fn(),
  getProjectDocuments: vi.fn(),
  uploadProjectDocument: vi.fn(),
  downloadProjectDocument: vi.fn(),
  deleteProjectDocument: vi.fn(),
  createProjectComment: vi.fn(),
  getProjectComments: vi.fn(),
}))

const project = { id: 3, name: 'Platform refresh', status: 'IN_PROGRESS', priority: 'MEDIUM', completionPercentage: 25 }
const milestone = {
  id: 8,
  projectId: 3,
  name: 'First release',
  description: 'Deliver the first version',
  dueDate: '2026-12-30',
  completed: false,
}
const document = {
  id: 42,
  projectId: 3,
  fileName: 'architecture.pdf',
  fileType: 'application/pdf',
  fileSize: 1024,
  uploadedBy: 'Ada Admin',
  createdAt: '2026-12-18T08:30:00',
}

describe('project milestones and documents', () => {
  const showToast = vi.fn()

  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(useAuth).mockReturnValue({ user: { id: 1, role: 'ADMIN' } })
    vi.mocked(useFeedback).mockReturnValue(showToast)
    api.get.mockImplementation((url) => Promise.resolve({
      data: url === '/projects' ? [project] : url === '/departments' ? [] : [],
    }))
    getProjectMilestones.mockResolvedValue({ data: [milestone] })
    createProjectMilestone.mockResolvedValue({ data: {} })
    updateProjectMilestone.mockResolvedValue({ data: {} })
    setProjectMilestoneCompletion.mockResolvedValue({ data: { ...milestone, completed: true } })
    deleteProjectMilestone.mockResolvedValue({ data: {} })
    getProjectDocuments.mockResolvedValue({ data: [document] })
    uploadProjectDocument.mockResolvedValue({ data: {} })
    downloadProjectDocument.mockResolvedValue({ data: new Blob(['file']) })
    deleteProjectDocument.mockResolvedValue({ data: {} })
  })

  it('creates a milestone and marks it complete', async () => {
    render(<ProjectsPage />)

    fireEvent.click(await screen.findByRole('button', { name: 'Milestones for Platform refresh' }))
    const milestonesDialog = screen.getByRole('dialog', { name: /Milestones/ })
    fireEvent.click(within(milestonesDialog).getByRole('button', { name: 'Add milestone' }))
    const formDialog = screen.getByRole('dialog', { name: 'Create milestone' })
    const textboxes = within(formDialog).getAllByRole('textbox')
    fireEvent.change(textboxes[0], { target: { value: 'First release' } })
    fireEvent.change(textboxes[1], { target: { value: 'Deliver the first version' } })
    fireEvent.click(within(formDialog).getByRole('button', { name: 'Create milestone' }))

    await waitFor(() => expect(createProjectMilestone).toHaveBeenCalledWith(3, {
      name: 'First release',
      description: 'Deliver the first version',
      dueDate: null,
    }))
    fireEvent.click(await within(milestonesDialog).findByRole('button', { name: 'Complete' }))
    await waitFor(() => expect(setProjectMilestoneCompletion).toHaveBeenCalledWith(3, 8, true))
    expect(showToast).toHaveBeenCalledWith('Milestone completed')
  })

  it('uploads and downloads a project document as an administrator', async () => {
    vi.stubGlobal('URL', {
      createObjectURL: vi.fn(() => 'blob:project-document'),
      revokeObjectURL: vi.fn(),
    })
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    render(<ProjectsPage />)

    fireEvent.click(await screen.findByRole('button', { name: 'Documents for Platform refresh' }))
    const documentsDialog = screen.getByRole('dialog', { name: /Project documents/ })
    expect(await within(documentsDialog).findByText('architecture.pdf')).toBeInTheDocument()
    fireEvent.change(within(documentsDialog).getByLabelText('Upload project document'), {
      target: { files: [new File(['pdf'], 'plan.pdf', { type: 'application/pdf' })] },
    })
    fireEvent.click(within(documentsDialog).getByRole('button', { name: 'Upload' }))

    await waitFor(() => expect(uploadProjectDocument).toHaveBeenCalledWith(3, expect.any(File)))
    fireEvent.click(within(documentsDialog).getByRole('button', { name: 'Download' }))
    await waitFor(() => expect(downloadProjectDocument).toHaveBeenCalledWith(3, 42))
    expect(showToast).toHaveBeenCalledWith('Project document uploaded')
  })

  it('shows documents read-only for a project employee', async () => {
    vi.mocked(useAuth).mockReturnValue({ user: { id: 9, role: 'EMPLOYEE' } })
    render(<ProjectsPage />)

    fireEvent.click(await screen.findByRole('button', { name: 'Documents for Platform refresh' }))
    const documentsDialog = screen.getByRole('dialog', { name: /Project documents/ })
    expect(await within(documentsDialog).findByText('architecture.pdf')).toBeInTheDocument()
    expect(within(documentsDialog).queryByRole('button', { name: 'Choose document' })).not.toBeInTheDocument()
    expect(within(documentsDialog).getByRole('button', { name: 'Download' })).toBeInTheDocument()
  })
})
