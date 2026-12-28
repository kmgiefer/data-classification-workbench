import { useState, type SubmitEvent } from 'react'

import { updateDataset } from '../../api/datasets'
import type { Dataset } from '../../api/types'
import { Button } from '../../components/Button'
import { Dialog, DialogCloseButton } from '../../components/Dialog'
import { ErrorBanner } from '../../components/ErrorBanner'
import { Field } from '../../components/Field'
import { useSave } from '../../hooks/useSave'
import styles from './DetailsDialog.module.css'

interface Props {
  dataset: Dataset
  onClose: () => void
  onSaved: (dataset: Dataset) => void
}

export function DetailsDialog({ dataset, onClose, onSaved }: Props) {
  const [name, setName] = useState(dataset.name)
  const [description, setDescription] = useState(dataset.description ?? '')
  const { saving, error, save } = useSave()

  function submit(event: SubmitEvent) {
    event.preventDefault()
    // Sending an untouched field could overwrite a change someone else made to it.
    const changes = {
      name: name === dataset.name ? undefined : name,
      description: description === (dataset.description ?? '') ? undefined : description,
    }
    save(() => updateDataset(dataset.id, changes), onSaved)
  }

  return (
    <Dialog title="Edit details" busy={saving} onClose={onClose}>
      <form className={styles.form} onSubmit={submit}>
        <Field label="Name">
          <input
            value={name}
            maxLength={150}
            readOnly={saving}
            onChange={(event) => setName(event.target.value)}
          />
        </Field>
        <Field label="Description (optional)">
          <textarea
            value={description}
            maxLength={1000}
            rows={4}
            readOnly={saving}
            onChange={(event) => setDescription(event.target.value)}
          />
        </Field>
        {error && <ErrorBanner error={error} />}
        <div className="dialog-actions">
          <DialogCloseButton disabled={saving}>Cancel</DialogCloseButton>
          <Button type="submit" variant="primary" disabled={saving || name.trim() === ''}>
            {saving ? 'Saving…' : 'Save details'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
