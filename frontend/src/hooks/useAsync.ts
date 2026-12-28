import { useCallback, useEffect, useState } from 'react'

import { ApiError } from '../api/client'

type Result<T> =
  | { status: 'loading' }
  | { status: 'ready'; data: T }
  | { status: 'error'; error: ApiError }

type Load<T> = (signal: AbortSignal) => Promise<T>

/**
 * Loads data when the component mounts and whenever `load` changes, so callers must keep `load`
 * stable with useCallback. A result counts only for the request that produced it: a slow, older
 * response can never replace a newer one.
 */
export function useAsync<T>(load: Load<T>): Result<T> & { reload: () => void } {
  const [attempt, setAttempt] = useState(0)
  const [settled, setSettled] = useState<{
    load: Load<T>
    attempt: number
    result: Result<T>
  } | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    const settle = (result: Result<T>) => {
      if (!controller.signal.aborted) {
        setSettled({ load, attempt, result })
      }
    }
    load(controller.signal).then(
      (data) => settle({ status: 'ready', data }),
      (error: unknown) => settle({ status: 'error', error: toApiError(error) }),
    )
    return () => controller.abort()
  }, [load, attempt])

  const reload = useCallback(() => setAttempt((previous) => previous + 1), [])
  const isCurrent = settled?.load === load && settled.attempt === attempt
  return { ...(isCurrent ? settled.result : { status: 'loading' }), reload }
}

export function toApiError(error: unknown): ApiError {
  return error instanceof ApiError
    ? error
    : new ApiError('Something went wrong. Please try again.', 0, 'UNEXPECTED')
}
