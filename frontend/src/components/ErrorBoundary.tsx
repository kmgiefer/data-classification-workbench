import { Component, type ReactNode } from 'react'

/**
 * Shows a message when a page crashes, instead of a blank screen. React offers this only through a
 * class. Give it a new `key` to start again, for example on another page.
 */
export class ErrorBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  render() {
    if (!this.state.failed) {
      return this.props.children
    }
    return (
      <div role="alert">
        <h1>Something went wrong</h1>
        <p>This page could not be shown. Reload it, or choose another page above.</p>
      </div>
    )
  }
}
