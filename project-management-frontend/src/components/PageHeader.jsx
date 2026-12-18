import { Box, Button, Stack, Typography } from '@mui/material'

export default function PageHeader({ title, description, actionLabel, onAction, actionIcon }) {
  return (
    <Stack
      direction={{ xs: 'column', sm: 'row' }}
      spacing={2}
      sx={{
        alignItems: { xs: 'stretch', sm: 'center' },
        justifyContent: 'space-between',
      }}
      className="page-header"
    >
      <Box>
        <Typography variant="h4" component="h1">{title}</Typography>
        {description && <Typography color="text.secondary" sx={{ mt: 0.5 }}>{description}</Typography>}
      </Box>
      {actionLabel && (
        <Button
          variant="contained"
          startIcon={actionIcon}
          onClick={onAction}
          sx={{ alignSelf: { xs: 'flex-start', sm: 'center' } }}
        >
          {actionLabel}
        </Button>
      )}
    </Stack>
  )
}
