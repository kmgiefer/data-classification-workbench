import { Button } from './Button'

/** This button disappears once loading restarts, so it first moves focus to the page around it. */
export function RetryButton({ onRetry }: { onRetry: () => void }) {
  return (
    <Button
      onClick={(event) => {
        event.currentTarget.closest('main')?.focus({ preventScroll: true })
        onRetry()
      }}
    >
      Try again
    </Button>
  )
}
