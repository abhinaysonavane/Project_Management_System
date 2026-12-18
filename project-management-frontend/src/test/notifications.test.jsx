import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useFeedback } from '../context/FeedbackContext'
import NotificationsPage from '../pages/NotificationsPage'
import api from '../services/api'

vi.mock('../context/FeedbackContext', () => ({ useFeedback: vi.fn() }))
vi.mock('../services/api', () => ({
  default: {
    get: vi.fn(),
    patch: vi.fn(),
  },
}))

const notification = {
  id: 21,
  title: 'Task assigned',
  message: 'A new task was assigned to you.',
  createdAt: 'not-a-date',
  readAt: null,
}

describe('notifications page', () => {
  const showToast = vi.fn()

  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(useFeedback).mockReturnValue(showToast)
    api.get.mockResolvedValue({ data: [notification] })
    api.patch.mockResolvedValue({ data: { ...notification, readAt: '2026-03-10T12:00:00Z' } })
  })

  it('shows loading while notifications are being fetched', async () => {
    let resolveRequest
    api.get.mockReturnValue(new Promise((resolve) => {
      resolveRequest = resolve
    }))

    render(<NotificationsPage />)

    expect(screen.getByRole('status', { name: 'Loading notifications' })).toBeInTheDocument()
    resolveRequest({ data: [] })
    expect(await screen.findByText('You’re all caught up')).toBeInTheDocument()
  })

  it('renders notification details and handles an invalid date safely', async () => {
    render(<NotificationsPage />)

    expect(await screen.findByText('Task assigned')).toBeInTheDocument()
    expect(screen.getByText('A new task was assigned to you.')).toBeInTheDocument()
    expect(screen.getByText('Date unavailable')).toBeInTheDocument()
  })

  it('marks a notification as read and shows feedback', async () => {
    render(<NotificationsPage />)

    fireEvent.click(await screen.findByRole('button', { name: 'Mark as read' }))

    await waitFor(() => expect(api.patch).toHaveBeenCalledWith('/notifications/21/read'))
    await waitFor(() => expect(showToast).toHaveBeenCalledWith('Notification marked as read'))
    expect(screen.queryByRole('button', { name: 'Mark as read' })).not.toBeInTheDocument()
  })

  it('renders an empty state for an empty list', async () => {
    api.get.mockResolvedValue({ data: [] })
    render(<NotificationsPage />)

    expect(await screen.findByText('You’re all caught up')).toBeInTheDocument()
  })

  it('shows a request error', async () => {
    api.get.mockRejectedValue(new Error('Network unavailable'))
    render(<NotificationsPage />)

    expect(await screen.findByText('Network unavailable')).toBeInTheDocument()
  })

  it('reports an invalid response instead of rendering a malformed notification list', async () => {
    api.get.mockResolvedValue({ data: { id: 21 } })
    render(<NotificationsPage />)

    expect(await screen.findByText('The notifications response was invalid.')).toBeInTheDocument()
    expect(screen.getByText('You’re all caught up')).toBeInTheDocument()
  })
})
