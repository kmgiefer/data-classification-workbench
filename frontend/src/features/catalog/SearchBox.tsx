import { useEffect, useLayoutEffect, useRef, useState } from 'react'

import { Field } from '../../components/Field'

const DELAY_MS = 250

interface Props {
  /** The search currently applied. */
  value: string
  autoFocus: boolean
  onSearch: (text: string) => void
}

/** Searches shortly after typing stops, so each keystroke does not send a request. */
export function SearchBox({ value, autoFocus, onSearch }: Props) {
  const [text, setText] = useState(value)
  const timer = useRef<number>(undefined)
  const lastSent = useRef<string | null>(null)

  // The delayed search must use the newest callback. The one from when the key was pressed would
  // undo any filter chosen since.
  const latestOnSearch = useRef(onSearch)
  useLayoutEffect(() => {
    latestOnSearch.current = onSearch
  }, [onSearch])

  // Follow a change made elsewhere, dropping any search still waiting. Our own search coming back
  // is not such a change: the person may have typed more since it was sent.
  useEffect(() => {
    if (value !== lastSent.current) {
      window.clearTimeout(timer.current)
      setText(value)
    }
    lastSent.current = null
  }, [value])

  useEffect(() => () => window.clearTimeout(timer.current), [])

  function type(next: string) {
    setText(next)
    window.clearTimeout(timer.current)
    timer.current = window.setTimeout(() => {
      lastSent.current = next.trim()
      latestOnSearch.current(next.trim())
    }, DELAY_MS)
  }

  return (
    <Field label="Search">
      <input
        type="search"
        value={text}
        autoFocus={autoFocus}
        maxLength={100}
        placeholder="Dataset, description or column name"
        onChange={(event) => type(event.target.value)}
      />
    </Field>
  )
}
