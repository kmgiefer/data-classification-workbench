import { useCallback, useEffect, useRef } from 'react'
import { useNavigate, type NavigateOptions } from 'react-router'

/**
 * For moving on after a slow request. It does nothing once the person has left the page that
 * started the request, so it cannot pull them away from where they are now.
 */
export function useNavigateFromHere() {
  const navigate = useNavigate()
  const isHere = useRef(false)

  useEffect(() => {
    isHere.current = true
    return () => {
      isHere.current = false
    }
  }, [])

  return useCallback(
    (to: string, options?: NavigateOptions) => {
      if (isHere.current) {
        navigate(to, options)
      }
    },
    [navigate],
  )
}
