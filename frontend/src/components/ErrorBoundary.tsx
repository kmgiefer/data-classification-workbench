import { Component, type ReactNode } from 'react'

interface Props {
  /** After a crash, a change to this value tries the page again. */
  resetKey: string
  children: ReactNode
}

/**
 * Shows a message when a page crashes, instead of a blank screen. React offers this only through a
 * class.
 */
export class ErrorBoundary extends Component<Props, { failed: boolean }> {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  componentDidUpdate(previous: Props, { failed }: { failed: boolean }) {
    if (failed && previous.resetKey !== this.props.resetKey) {
      // Cannot loop: if the page crashes again, the key is the same on the next update.
      // oxlint-disable-next-line react/no-did-update-set-state
      this.setState({ failed: false })
    }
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
