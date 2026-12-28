import { useState } from 'react'

import type { ApiError } from '../api/client'
import { toApiError } from './useAsync'

/** Runs one save at a time, and tracks whether it is running and how the last one failed. */
export function useSave() {
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  async function save<T>(send: () => Promise<T>, onSaved: (result: T) => void) {
    if (saving) {
      return
    }
    setSaving(true)
    setError(null)
    try {
      onSaved(await send())
    } catch (failure) {
      setError(toApiError(failure))
    } finally {
      setSaving(false)
    }
  }

  return { saving, error, save }
}
