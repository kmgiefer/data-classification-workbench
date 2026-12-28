import { useState, type DragEvent, type SubmitEvent } from 'react'

import { ApiError } from '../../api/client'
import { uploadDataset } from '../../api/datasets'
import type { Dataset } from '../../api/types'
import { Button } from '../../components/Button'
import { Dialog, DialogCloseButton } from '../../components/Dialog'
import { ErrorBanner } from '../../components/ErrorBanner'
import { formatBytes } from '../../components/format'
import { toApiError } from '../../hooks/useAsync'
import styles from './UploadDialog.module.css'

/** The server enforces this too. Checking here saves sending a file that would be refused. */
const MAX_BYTES = 10 * 1024 * 1024

interface Props {
  onClose: () => void
  onUploaded: (dataset: Dataset) => void
}

export function UploadDialog({ onClose, onUploaded }: Props) {
  const [file, setFile] = useState<File | null>(null)
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [uploading, setUploading] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  function chooseFile(chosen: File | undefined) {
    if (!chosen || uploading) {
      return
    }
    const tooLarge = chosen.size > MAX_BYTES
    setFile(tooLarge ? null : chosen)
    setError(
      tooLarge
        ? new ApiError(
            `${chosen.name} is ${formatBytes(chosen.size)}. The limit is 10 MB.`,
            413,
            'FILE_TOO_LARGE',
          )
        : null,
    )
  }

  function drop(event: DragEvent) {
    event.preventDefault()
    chooseFile(event.dataTransfer.files[0])
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault()
    if (!file) {
      return
    }
    setUploading(true)
    setError(null)
    try {
      onUploaded(await uploadDataset({ file, name, description }))
    } catch (failure) {
      setError(toApiError(failure))
      setUploading(false)
    }
  }

  return (
    <Dialog title="Upload a CSV file" busy={uploading} onClose={onClose}>
      <form className={styles.form} onSubmit={submit}>
        <label className={styles.dropZone} onDragOver={(event) => event.preventDefault()} onDrop={drop}>
          <input
            type="file"
            accept=".csv,text/csv"
            disabled={uploading}
            onChange={(event) => {
              chooseFile(event.target.files?.[0])
              // Lets the same file be chosen again after it has been corrected.
              event.target.value = ''
            }}
          />
          {file ? (
            <span>
              <strong>{file.name}</strong> ({formatBytes(file.size)}). Choose a different file
            </span>
          ) : (
            <span>
              <strong>Choose a CSV file</strong> or drop it here
            </span>
          )}
          <small>Comma-separated, UTF-8, with a header row. Up to 10 MB.</small>
        </label>

        <label className={styles.field}>
          Name
          <input
            value={name}
            maxLength={150}
            disabled={uploading}
            placeholder={file?.name.replace(/\.csv$/i, '')}
            onChange={(event) => setName(event.target.value)}
          />
        </label>
        <label className={styles.field}>
          Description (optional)
          <textarea
            value={description}
            maxLength={1000}
            rows={2}
            disabled={uploading}
            onChange={(event) => setDescription(event.target.value)}
          />
        </label>

        <p className={styles.notice}>
          Up to 5 values from each column are stored and shown as samples. Do not upload real
          personal data.
        </p>

        {error && <ErrorBanner error={error} />}

        <div className={styles.actions}>
          <DialogCloseButton disabled={uploading}>Cancel</DialogCloseButton>
          <Button type="submit" variant="primary" disabled={!file || uploading}>
            {uploading ? 'Uploading…' : 'Upload'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
