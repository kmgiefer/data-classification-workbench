import type { ReactNode } from 'react'

import type { ApiError, Problem } from '../api/client'
import styles from './ErrorBanner.module.css'

export function ErrorBanner({ error, children }: { error: ApiError; children?: ReactNode }) {
  return (
    <div role="alert" className={styles.banner}>
      <p>{error.message}</p>
      {error.problems.length > 0 && (
        <ul>
          {error.problems.map((problem) => (
            <li key={describe(problem)}>{describe(problem)}</li>
          ))}
        </ul>
      )}
      {children}
    </div>
  )
}

function describe({ line, field, message }: Problem): string {
  if (line !== undefined) {
    return `Line ${line}: ${message}`
  }
  return field === undefined ? message : `${field}: ${message}`
}
