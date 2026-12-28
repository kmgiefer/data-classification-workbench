import { useCallback, useEffect, useState } from 'react'

import { ApiError } from '../api/client'

type Result<T> =
  /** `previous` is the last data loaded, for callers that prefer it to an empty page. */
  | { status: 'loading'; previous?: T }
  | { status: 'ready'; data: T }
  | { status: 'error'; error: ApiError }

interface Actions<T> {
  reload: () => void
  /** Changes the loaded data in place, for example after saving part of it. */
  update: (change: (data: T) => T) => void
}

type Load<T> = (signal: AbortSignal) => Promise<T>

/**
 * Loads data when the component mounts and whenever `load` changes, so callers must keep `load`
 * stable with useCallback. A result counts only for the request that produced it: a slow, older
 * response can never replace a newer one.
 */
export function useAsync<T>(load: Load<T>): Result<T> & Actions<T> {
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
  const update = useCallback(
    (change: (data: T) => T) =>
      setSettled((previous) =>
        previous?.result.status === 'ready'
          ? { ...previous, result: { status: 'ready', data: change(previous.result.data) } }
          : previous,
      ),
    [],
  )
  const isCurrent = settled?.load === load && settled.attempt === attempt
  if (isCurrent) {
    return { ...settled.result, reload, update }
  }
  const previous = settled?.result.status === 'ready' ? settled.result.data : undefined
  return { status: 'loading', previous, reload, update }
}

export function toApiError(error: unknown): ApiError {
  return error instanceof ApiError
    ? error
    : new ApiError('Something went wrong. Please try again.', 0, 'UNEXPECTED')
}
