import { Alert, Button } from '@mui/material'
import { Component } from 'react'

export default class ErrorBoundary extends Component {
  state = { hasError: false }

  static getDerivedStateFromError() {
    return { hasError: true }
  }

  componentDidCatch(error, info) {
    console.error('Page rendering failed:', error, info)
  }

  render() {
    if (this.state.hasError) {
      return (
        <Alert
          severity="error"
          action={(
            <Button color="inherit" size="small" onClick={() => this.setState({ hasError: false })}>
              Try again
            </Button>
          )}
        >
          This page could not be displayed. Try again.
        </Alert>
      )
    }

    return this.props.children
  }
}
