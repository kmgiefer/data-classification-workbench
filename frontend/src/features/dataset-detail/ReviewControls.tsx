import { useState } from 'react'

import type { ApiError } from '../../api/client'
import { reviewColumn, type Review } from '../../api/columns'
import type { Classification, DatasetColumn } from '../../api/types'
import { Button } from '../../components/Button'
import { CLASSIFICATIONS, CLASSIFICATION_LABELS } from '../../components/classification'
import { ErrorBanner } from '../../components/ErrorBanner'
import { toApiError } from '../../hooks/useAsync'
import styles from './ReviewControls.module.css'

const STATUS_TEXT = {
  PENDING: 'Not reviewed',
  ACCEPTED: 'Accepted',
  REJECTED: 'Rejected, unclassified',
  MODIFIED: 'Changed',
}

interface Props {
  column: DatasetColumn
  onReviewed: (column: DatasetColumn) => void
}

/** Every option stays available after a decision, so a mistake takes one click to correct. */
export function ReviewControls({ column, onReviewed }: Props) {
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)
  const { reviewStatus, finalClassification, recommendation } = column

  // Controls are not disabled while saving, because a disabled button loses keyboard focus.
  async function save(review: Review) {
    if (saving) {
      return
    }
    setSaving(true)
    setError(null)
    try {
      onReviewed(await reviewColumn(column.id, review))
    } catch (failure) {
      setError(toApiError(failure))
    } finally {
      setSaving(false)
    }
  }

  return (
    <div role="group" aria-label={`Review ${column.name}`} aria-busy={saving} className={styles.controls}>
      <p role="status" data-status={reviewStatus} className={styles.status}>
        {saving ? 'Saving…' : STATUS_TEXT[reviewStatus]}
      </p>
      <div className={styles.actions}>
        <Button aria-pressed={reviewStatus === 'ACCEPTED'} onClick={() => save({ decision: 'ACCEPT' })}>
          Accept
        </Button>
        <Button aria-pressed={reviewStatus === 'REJECTED'} onClick={() => save({ decision: 'REJECT' })}>
          Reject
        </Button>
        <select
          aria-label="Change classification"
          data-active={reviewStatus === 'MODIFIED'}
          value={reviewStatus === 'MODIFIED' ? (finalClassification ?? '') : ''}
          onChange={(event) =>
            save({ decision: 'MODIFY', classification: event.target.value as Classification })
          }
        >
          <option value="" disabled>
            Change to…
          </option>
          {CLASSIFICATIONS.filter((option) => option !== recommendation.classification).map((option) => (
            <option key={option} value={option}>
              {CLASSIFICATION_LABELS[option]}
            </option>
          ))}
        </select>
      </div>
      {error && <ErrorBanner error={error} />}
    </div>
  )
}
