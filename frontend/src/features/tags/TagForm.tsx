import { useState, type ReactNode, type SubmitEvent } from 'react'

import { createTag, updateTag } from '../../api/tags'
import type { Tag, TagColor } from '../../api/types'
import { Button } from '../../components/Button'
import { ErrorBanner } from '../../components/ErrorBanner'
import { Field } from '../../components/Field'
import { useSave } from '../../hooks/useSave'
import styles from './TagForm.module.css'

const COLOR_LABELS: Record<TagColor, string> = {
  GRAY: 'Gray',
  RED: 'Red',
  ORANGE: 'Orange',
  GREEN: 'Green',
  TEAL: 'Teal',
  BLUE: 'Blue',
  PURPLE: 'Purple',
  PINK: 'Pink',
}

interface Props {
  /** The tag to change. Without one, the form creates a tag. */
  tag?: Tag
  onSaved: (tag: Tag) => void
  /** Extra buttons, such as Cancel. */
  children?: ReactNode
}

export function TagForm({ tag, onSaved, children }: Props) {
  const [name, setName] = useState(tag?.name ?? '')
  const [color, setColor] = useState<TagColor>(tag?.color ?? 'BLUE')
  const { saving, error, save } = useSave()

  function submit(event: SubmitEvent) {
    event.preventDefault()
    save(
      () => (tag ? updateTag(tag.id, { name, color }) : createTag({ name, color })),
      (saved) => {
        if (!tag) {
          setName('')
        }
        onSaved(saved)
      },
    )
  }

  return (
    <form className={styles.form} aria-label={tag ? `Edit ${tag.name}` : 'New tag'} onSubmit={submit}>
      <div className={styles.fields}>
        <Field label={tag ? 'Name' : 'New tag'}>
          <input
            value={name}
            maxLength={50}
            readOnly={saving}
            autoFocus={tag !== undefined}
            onChange={(event) => setName(event.target.value)}
          />
        </Field>
        <Field label="Color">
          <select value={color} onChange={(event) => setColor(event.target.value as TagColor)}>
            {Object.entries(COLOR_LABELS).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </Field>
        <Button type="submit" disabled={name.trim() === ''}>
          {saving ? 'Saving…' : tag ? 'Save' : 'Create tag'}
        </Button>
        {children}
      </div>
      {error && <ErrorBanner error={error} />}
    </form>
  )
}
