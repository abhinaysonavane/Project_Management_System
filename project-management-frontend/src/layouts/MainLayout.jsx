import {
  CircleUserRound as AccountCircleOutlined,
  Building2 as BusinessOutlined,
  ListChecks as ChecklistOutlined,
  ChevronLeft,
  ChevronRight,
  X as Close,
  LayoutDashboard as DashboardOutlined,
  Folder as FolderOutlined,
  UsersRound as GroupsOutlined,
  LogOut as Logout,
  Menu as MenuIcon,
  Bell as NotificationsOutlined,
  Activity as ActivityOutlined,
} from 'lucide-react'
import {
  AppBar,
  Alert,
  Avatar,
  Badge,
  Box,
  Divider,
  Drawer,
  IconButton,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Menu,
  MenuItem,
  MenuList,
  Popover,
  Snackbar,
  Stack,
  Toolbar,
  Typography,
  useMediaQuery,
  useTheme,
} from '@mui/material'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/auth'
import { FeedbackContext } from '../context/FeedbackContext'
import api from '../services/api'

const drawerWidth = 264
const collapsedWidth = 76

const navItems = [
  { label: 'Dashboard', path: '/dashboard', icon: <DashboardOutlined />, roles: null },
  { label: 'Projects', path: '/projects', icon: <FolderOutlined />, roles: null },
  { label: 'Tasks', path: '/tasks', icon: <ChecklistOutlined />, roles: null },
  { label: 'Activity log', path: '/activity-logs', icon: <ActivityOutlined />, roles: null },
  { label: 'Daily updates', path: '/daily-updates', icon: <ChecklistOutlined />, roles: null },
  { label: 'Departments', path: '/departments', icon: <BusinessOutlined />, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { label: 'Users', path: '/users', icon: <GroupsOutlined />, roles: ['SUPER_ADMIN', 'ADMIN'] },
  { label: 'Notifications', path: '/notifications', icon: <NotificationsOutlined />, roles: null },
]

function getErrorMessage(error) {
  return error?.response?.data?.message || error?.message || 'Something went wrong. Please try again.'
}

function getNotificationList(data) {
  if (!Array.isArray(data)) {
    throw new Error('The notifications response was invalid.')
  }
  return data.filter((notification) => (
    notification !== null
    && typeof notification === 'object'
    && !Array.isArray(notification)
    && notification.id !== undefined
  ))
}

export default function MainLayout() {
  const { user, logout } = useAuth()
  const theme = useTheme()
  const isMobile = useMediaQuery(theme.breakpoints.down('md'))
  const location = useLocation()
  const navigate = useNavigate()
  const [desktopOpen, setDesktopOpen] = useState(true)
  const [mobileOpen, setMobileOpen] = useState(false)
  const [toast, setToast] = useState({ open: false, message: '', severity: 'success' })
  const [notifications, setNotifications] = useState([])
  const [notificationAnchor, setNotificationAnchor] = useState(null)
  const [profileAnchor, setProfileAnchor] = useState(null)

  const showToast = useCallback((message, severity = 'success') => {
    setToast({ open: true, message, severity })
  }, [])

  const loadNotifications = useCallback(async () => {
    try {
      const { data } = await api.get('/notifications')
      setNotifications(getNotificationList(data))
    } catch (error) {
      showToast(getErrorMessage(error), 'error')
    }
  }, [showToast])

  useEffect(() => {
    let active = true
    api.get('/notifications')
      .then(({ data }) => {
        if (active) setNotifications(getNotificationList(data))
      })
      .catch((error) => {
        if (active) showToast(getErrorMessage(error), 'error')
      })
    return () => { active = false }
  }, [showToast])

  const visibleNavItems = useMemo(
    () => navItems.filter((item) => !item.roles || item.roles.includes(user?.role)),
    [user?.role],
  )
  const activeTitle = visibleNavItems.find((item) => item.path === location.pathname)?.label || 'Workspace'
  const safeNotifications = Array.isArray(notifications) ? notifications : []
  const unreadCount = safeNotifications.filter((notification) => !notification.readAt).length
  const width = desktopOpen ? drawerWidth : collapsedWidth
  const initials = `${user?.firstName?.[0] || ''}${user?.lastName?.[0] || ''}`.toUpperCase()

  const markRead = async (notification) => {
    try {
      const { data } = await api.patch(`/notifications/${notification.id}/read`)
      if (!data || typeof data !== 'object' || data.id === undefined) {
        throw new Error('The notification update response was invalid.')
      }
      setNotifications((current) => (
        Array.isArray(current) ? current.map((item) => item.id === data.id ? data : item) : current
      ))
      showToast('Notification marked as read')
    } catch (error) {
      showToast(getErrorMessage(error), 'error')
    }
  }

  const drawerContents = (
    <Box className="sidebar-content">
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }} className="brand-lockup">
        <Box className="brand-mark">M</Box>
        {(isMobile || desktopOpen) && (
          <Box>
            <Typography fontWeight={800} color="white" sx={{ lineHeight: 1.2 }}>Manasvi</Typography>
            <Typography variant="caption" sx={{ color: 'rgba(255,255,255,.62)' }}>Project Workspace</Typography>
          </Box>
        )}
        {isMobile && (
          <IconButton aria-label="Close navigation" onClick={() => setMobileOpen(false)} sx={{ color: 'white', ml: 'auto !important' }}>
            <Close />
          </IconButton>
        )}
      </Stack>
      <Typography variant="overline" className="sidebar-section-label">
        {(isMobile || desktopOpen) ? 'Workspace' : ''}
      </Typography>
      <List className="nav-list">
        {visibleNavItems.map((item) => (
          <ListItemButton
            key={item.path}
            component={NavLink}
            to={item.path}
            selected={location.pathname === item.path}
            onClick={() => setMobileOpen(false)}
            title={!isMobile && !desktopOpen ? item.label : undefined}
            className="nav-item"
          >
            <ListItemIcon className="nav-icon">{item.icon}</ListItemIcon>
            {(isMobile || desktopOpen) && <ListItemText primary={item.label} />}
          </ListItemButton>
        ))}
      </List>
      {(isMobile || desktopOpen) && (
        <Box className="sidebar-footer">
          <Typography variant="caption" sx={{ color: 'rgba(255,255,255,.55)' }}>MANASVI TECH SOLUTIONS</Typography>
          <Typography variant="caption" display="block" sx={{ color: 'rgba(255,255,255,.35)', mt: 0.5 }}>MVP Workspace</Typography>
        </Box>
      )}
    </Box>
  )

  return (
    <FeedbackContext.Provider value={showToast}>
      <Box className="app-shell">
        <AppBar
          position="fixed"
          elevation={0}
          className="topbar"
          sx={{ width: { md: `calc(100% - ${width}px)` }, ml: { md: `${width}px` } }}
        >
          <Toolbar className="topbar-toolbar">
            <IconButton
              aria-label={isMobile ? 'Open navigation' : desktopOpen ? 'Collapse navigation' : 'Expand navigation'}
              onClick={() => isMobile ? setMobileOpen(true) : setDesktopOpen((open) => !open)}
              edge="start"
              sx={{ mr: 1.5, color: 'text.primary' }}
            >
              {isMobile ? <MenuIcon /> : desktopOpen ? <ChevronLeft /> : <ChevronRight />}
            </IconButton>
            <Typography variant="h6" color="text.primary" className="topbar-title">{activeTitle}</Typography>
            <Box sx={{ flexGrow: 1 }} />
            <IconButton
              aria-label="Notifications"
              onClick={(event) => {
                setNotificationAnchor(event.currentTarget)
                loadNotifications()
              }}
            >
              <Badge badgeContent={unreadCount} color="error" max={99}>
                <NotificationsOutlined />
              </Badge>
            </IconButton>
            <IconButton aria-label="Open profile menu" onClick={(event) => setProfileAnchor(event.currentTarget)} sx={{ ml: 1 }}>
              <Avatar className="profile-avatar">{initials || <AccountCircleOutlined />}</Avatar>
            </IconButton>
          </Toolbar>
        </AppBar>

        <Drawer
          variant={isMobile ? 'temporary' : 'permanent'}
          open={isMobile ? mobileOpen : true}
          onClose={() => setMobileOpen(false)}
          className={`sidebar ${isMobile ? 'sidebar-mobile' : ''}`}
          sx={{
            width: { md: width },
            flexShrink: { md: 0 },
            '& .MuiDrawer-paper': {
              width: isMobile ? drawerWidth : width,
              boxSizing: 'border-box',
            },
          }}
        >
          {drawerContents}
        </Drawer>

        <Box component="main" className="main-content" sx={{ ml: { md: `${width}px` } }}>
          <Toolbar />
          <Box className="page-container">
            <Outlet />
          </Box>
        </Box>

        <Popover
          open={Boolean(notificationAnchor)}
          anchorEl={notificationAnchor}
          onClose={() => setNotificationAnchor(null)}
          anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
          transformOrigin={{ vertical: 'top', horizontal: 'right' }}
          slotProps={{ paper: { className: 'notification-popover' } }}
        >
          <Stack direction="row" sx={{ px: 2, py: 1.5, alignItems: 'center', justifyContent: 'space-between' }}>
            <Typography fontWeight={700}>Notifications</Typography>
            <Typography component={NavLink} to="/notifications" className="text-link" onClick={() => setNotificationAnchor(null)}>
              View all
            </Typography>
          </Stack>
          <Divider />
          {safeNotifications.slice(0, 5).length ? (
            <MenuList dense disablePadding>
              {safeNotifications.slice(0, 5).map((notification) => (
                <MenuItem
                  key={notification.id}
                  onClick={() => notification.readAt ? navigate('/notifications') : markRead(notification)}
                  className={`notification-item ${notification.readAt ? '' : 'unread'}`}
                >
                  <Box>
                    <Typography variant="body2" fontWeight={notification.readAt ? 500 : 700}>
                      {typeof notification.title === 'string' ? notification.title : 'Notification'}
                    </Typography>
                    <Typography variant="caption" color="text.secondary">
                      {typeof notification.message === 'string' ? notification.message : ''}
                    </Typography>
                  </Box>
                </MenuItem>
              ))}
            </MenuList>
          ) : (
            <Box className="notification-empty">
              <Typography variant="body2" color="text.secondary">You’re all caught up.</Typography>
            </Box>
          )}
        </Popover>

        <Menu
          anchorEl={profileAnchor}
          open={Boolean(profileAnchor)}
          onClose={() => setProfileAnchor(null)}
          anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
          transformOrigin={{ vertical: 'top', horizontal: 'right' }}
        >
          <Box sx={{ px: 2, py: 1.5, minWidth: 210 }}>
            <Typography fontWeight={700}>{user?.firstName} {user?.lastName}</Typography>
            <Typography variant="caption" color="text.secondary">{user?.email}</Typography>
            <Typography variant="caption" display="block" color="primary" sx={{ mt: 0.5 }}>{user?.role?.replaceAll('_', ' ')}</Typography>
          </Box>
          <Divider />
          <MenuItem onClick={() => { setProfileAnchor(null); logout() }}>
            <ListItemIcon><Logout fontSize="small" /></ListItemIcon>
            Sign out
          </MenuItem>
        </Menu>

        <Snackbar
          open={toast.open}
          autoHideDuration={4500}
          onClose={() => setToast((current) => ({ ...current, open: false }))}
          anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        >
          <Alert
            onClose={() => setToast((current) => ({ ...current, open: false }))}
            severity={toast.severity}
            variant="filled"
            sx={{ width: '100%' }}
          >
            {toast.message}
          </Alert>
        </Snackbar>
      </Box>
    </FeedbackContext.Provider>
  )
}
