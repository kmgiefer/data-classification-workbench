import type { ReactNode } from 'react'

import { useSave } from '../hooks/useSave'
import { Button } from './Button'
import { Dialog, DialogCloseButton } from './Dialog'
import { ErrorBanner } from './ErrorBanner'

interface Props {
  /** The name of the thing to delete. */
  name: string
  confirmLabel: string
  onDelete: () => Promise<void>
  onDeleted: () => void
  onClose: () => void
  /** What else will be lost. */
  children: ReactNode
}

export function ConfirmDeleteDialog({ name, confirmLabel, onDelete, onDeleted, onClose, children }: Props) {
  const { saving, error, save } = useSave()

  return (
    <Dialog title={`Delete “${name}”?`} busy={saving} onClose={onClose}>
      <p>{children} This cannot be undone.</p>
      {error && <ErrorBanner error={error} />}
      <div className="dialog-actions">
        <DialogCloseButton disabled={saving}>Cancel</DialogCloseButton>
        <Button variant="danger" disabled={saving} onClick={() => save(onDelete, onDeleted)}>
          {saving ? 'Deleting…' : confirmLabel}
        </Button>
      </div>
    </Dialog>
  )
}
