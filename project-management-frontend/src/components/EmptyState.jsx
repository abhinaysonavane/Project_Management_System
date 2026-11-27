import { Inbox as InboxOutlined } from 'lucide-react'
import { Box, Typography } from '@mui/material'

export default function EmptyState({ title = 'Nothing here yet', description = 'Try adjusting your filters or add a new item.' }) {
  return (
    <Box className="empty-state">
      <InboxOutlined size={44} style={{ color: '#94a3b8', marginBottom: 8 }} />
      <Typography variant="subtitle1" fontWeight={700}>{title}</Typography>
      <Typography variant="body2" color="text.secondary">{description}</Typography>
    </Box>
  )
}
