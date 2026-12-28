import type { ReactNode } from 'react'

import styles from './Field.module.css'

/** A labelled form control. The label wraps the control, so no ids are needed. */
export function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <label className={styles.field}>
      {label}
      {children}
    </label>
  )
}
