import { useId, useLayoutEffect, useRef, type ReactNode } from 'react'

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

  // Closing on unmount makes the browser return focus to whatever opened the dialog. It has to be
  // a layout effect, because by the time an ordinary effect cleans up, the element is gone.
  useLayoutEffect(() => {
    const dialog = ref.current
    dialog?.showModal()
    return () => dialog?.close()
  }, [])

  return (
    <dialog
      ref={ref}
      tabIndex={-1}
      className={styles.dialog}
      aria-labelledby={titleId}
      onCancel={(event) => {
        // A file input also fires a cancel event, which bubbles up to here.
        if (busy && event.target === ref.current) {
          event.preventDefault()
        }
      }}
      onClose={() => {
        // React's development mode mounts twice, so a close event can arrive after reopening.
        if (!ref.current?.open) {
          onClose()
        }
      }}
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
