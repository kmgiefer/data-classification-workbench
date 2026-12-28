import { useEffect, useId, useRef, type ReactNode } from 'react'

import { Button } from './Button'
import styles from './Dialog.module.css'

interface Props {
  title: string
  /** While true, the dialog cannot be dismissed. */
  busy?: boolean
  onClose: () => void
  children: ReactNode
}

/** A modal built on the native element, which handles focus, Escape and the backdrop. */
export function Dialog({ title, busy = false, onClose, children }: Props) {
  const ref = useRef<HTMLDialogElement>(null)
  const titleId = useId()

  useEffect(() => {
    if (!ref.current?.open) {
      ref.current?.showModal()
    }
  }, [])

  return (
    <dialog
      ref={ref}
      className={styles.dialog}
      aria-labelledby={titleId}
      onCancel={(event) => {
        // A file input also fires a cancel event, which bubbles up to here.
        if (busy && event.target === ref.current) {
          event.preventDefault()
        }
      }}
      onClose={onClose}
    >
      <h2 id={titleId}>{title}</h2>
      {children}
    </dialog>
  )
}

/** Closes the dialog it is in. The browser then returns focus to where it was before. */
export function DialogCloseButton(props: { disabled?: boolean; children: ReactNode }) {
  return <Button {...props} onClick={(event) => event.currentTarget.closest('dialog')?.close()} />
}
