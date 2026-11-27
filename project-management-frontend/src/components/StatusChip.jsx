import { Chip } from '@mui/material'

const statusColor = {
  NOT_STARTED: 'default',
  PENDING: 'default',
  IN_PROGRESS: 'info',
  UNDER_REVIEW: 'warning',
  ON_HOLD: 'warning',
  COMPLETED: 'success',
  LOW: 'default',
  MEDIUM: 'info',
  HIGH: 'warning',
  CRITICAL: 'error',
}

export function StatusChip({ value }) {
  const label = value?.replaceAll('_', ' ') || 'Unknown'
  return <Chip size="small" label={label} color={statusColor[value] || 'default'} />
}
