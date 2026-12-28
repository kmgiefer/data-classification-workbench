import { useEffect, useRef, useState } from 'react'

import { Field } from '../../components/Field'

const DELAY_MS = 250

interface Props {
  /** The search currently applied. */
  value: string
  onSearch: (text: string) => void
}

/** Searches shortly after typing stops, so each keystroke does not send a request. */
export function SearchBox({ value, onSearch }: Props) {
  const [text, setText] = useState(value)
  const [applied, setApplied] = useState(value)
  const [sent, setSent] = useState<string | null>(null)
  const timer = useRef<number>(undefined)

  useEffect(() => () => window.clearTimeout(timer.current), [])

  // Follow changes made elsewhere, such as "Clear filters", but not the echo of our own search:
  // the person may have typed more since it was sent.
  if (value !== applied) {
    setApplied(value)
    setSent(null)
    if (value !== sent) {
      setText(value)
    }
  }

  function type(next: string) {
    setText(next)
    window.clearTimeout(timer.current)
    timer.current = window.setTimeout(() => {
      setSent(next.trim())
      onSearch(next.trim())
    }, DELAY_MS)
  }

  return (
    <Field label="Search">
      <input
        type="search"
        value={text}
        maxLength={100}
        placeholder="Dataset, description or column name"
        onChange={(event) => type(event.target.value)}
      />
    </Field>
  )
}
