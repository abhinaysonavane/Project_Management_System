import { CheckCheck as DoneAllOutlined, Bell as NotificationsNoneOutlined } from 'lucide-react'
import {
  Alert,
  Box,
  Button,
  Divider,
  Skeleton,
  Stack,
  Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import EmptyState from '../components/EmptyState'
import PageHeader from '../components/PageHeader'
import { useFeedback } from '../context/FeedbackContext'
import api from '../services/api'

function getErrorMessage(error) {
  return error.response?.data?.message || 'The request could not be completed.'
}

export default function NotificationsPage() {
  const showToast = useFeedback()
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [markingId, setMarkingId] = useState(null)

  useEffect(() => {
    let active = true
    api.get('/notifications')
      .then(({ data }) => {
        if (active) {
          setNotifications(data)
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

  const markRead = async (notification) => {
    setMarkingId(notification.id)
    try {
      const { data } = await api.patch(`/notifications/${notification.id}/read`)
      setNotifications((current) => current.map((item) => item.id === data.id ? data : item))
      showToast('Notification marked as read')
    } catch (requestError) {
      showToast(getErrorMessage(requestError), 'error')
    } finally {
      setMarkingId(null)
    }
  }

  return (
    <Stack spacing={3}>
      <PageHeader title="Notifications" description="Updates about project work, assignments, and reviews." />
      {error && <Alert severity="error">{error}</Alert>}
      {loading ? (
        <Box className="content-card" sx={{ p: 3 }}><Skeleton height={78} /><Skeleton height={78} /><Skeleton height={78} /></Box>
      ) : notifications.length ? (
        <Box className="content-card notifications-list">
          {notifications.map((notification, index) => (
            <Box key={notification.id}>
              {index > 0 && <Divider />}
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} alignItems={{ sm: 'center' }} className={`notification-row ${notification.readAt ? '' : 'notification-row-unread'}`}>
                <Box className="notification-icon"><NotificationsNoneOutlined /></Box>
                <Box sx={{ flex: 1 }}>
                  <Typography fontWeight={notification.readAt ? 600 : 800}>{notification.title}</Typography>
                  <Typography variant="body2" color="text.secondary">{notification.message}</Typography>
                  <Typography variant="caption" color="text.secondary">
                    {new Date(notification.createdAt).toLocaleString()}
                  </Typography>
                </Box>
                {!notification.readAt && (
                  <Button
                    size="small"
                    startIcon={<DoneAllOutlined />}
                    disabled={markingId === notification.id}
                    onClick={() => markRead(notification)}
                  >
                    Mark as read
                  </Button>
                )}
              </Stack>
            </Box>
          ))}
        </Box>
      ) : <EmptyState title="You’re all caught up" description="New project and task updates will appear here." />}
    </Stack>
  )
}
