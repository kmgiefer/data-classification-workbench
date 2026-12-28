import { useState } from 'react'

import { deleteTag, listTags } from '../../api/tags'
import type { Tag, TagUsage } from '../../api/types'
import { Button } from '../../components/Button'
import { ConfirmDeleteDialog } from '../../components/ConfirmDeleteDialog'
import { ErrorBanner } from '../../components/ErrorBanner'
import { formatCount } from '../../components/format'
import { RetryButton } from '../../components/RetryButton'
import { TagChip } from '../../components/TagChip'
import { useAsync } from '../../hooks/useAsync'
import { TagForm } from './TagForm'
import { withTag } from './tagList'
import styles from './TagsPage.module.css'

/** Defined outside the component, so that React calls it only when the element appears. */
const focusOnAppear = (element: HTMLElement | null) => element?.focus()

export function TagsPage() {
  const tags = useAsync(listTags)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [deleting, setDeleting] = useState<TagUsage | null>(null)
  const [deleted, setDeleted] = useState<TagUsage | null>(null)
  // The tag whose Edit button gets focus back when its form closes.
  const [lastEditedId, setLastEditedId] = useState<number | null>(null)

  function startEditing(id: number) {
    setEditingId(id)
    setLastEditedId(null)
  }

  function stopEditing() {
    setLastEditedId(editingId)
    setEditingId(null)
  }

  function showSaved(saved: Tag) {
    tags.update((list) => withTag(list, saved))
  }

  return (
    <>
      <title>Tags | Data Classification Workbench</title>
      <h1>Tags</h1>
      {tags.status === 'loading' && <p role="status">Loading tags…</p>}
      {tags.status === 'error' && (
        <ErrorBanner error={tags.error}>
          <RetryButton onRetry={tags.reload} />
        </ErrorBanner>
      )}
      {tags.status === 'ready' && (
        <>
          <TagForm onSaved={showSaved} />
          {deleted && (
            <p key={deleted.id} ref={focusOnAppear} role="status" tabIndex={-1}>
              Deleted “{deleted.name}”.
            </p>
          )}
          {tags.data.length === 0 ? (
            <p>
              No tags yet. Create one here, then assign it to columns on any dataset page. Tags can
              mark anything the classifications do not cover, such as a retention rule.
            </p>
          ) : (
            <ul className={styles.list}>
              {tags.data.map((tag) => (
                <li key={tag.id}>
                  {editingId === tag.id ? (
                    <TagForm
                      tag={tag}
                      onSaved={(saved) => {
                        showSaved(saved)
                        stopEditing()
                      }}
                    >
                      <Button onClick={stopEditing}>Cancel</Button>
                    </TagForm>
                  ) : (
                    <div className={styles.row}>
                      <TagChip tag={tag} />
                      <span className={styles.usage}>
                        {tag.columnCount === 0 ? 'Not used' : `On ${formatCount(tag.columnCount, 'column')}`}
                      </span>
                      <Button
                        aria-label={`Edit ${tag.name}`}
                        autoFocus={lastEditedId === tag.id}
                        onClick={() => startEditing(tag.id)}
                      >
                        Edit
                      </Button>
                      <Button aria-label={`Delete ${tag.name}`} onClick={() => setDeleting(tag)}>
                        Delete
                      </Button>
                    </div>
                  )}
                </li>
              ))}
            </ul>
          )}
        </>
      )}
      {deleting && (
        <ConfirmDeleteDialog
          name={deleting.name}
          confirmLabel="Delete tag"
          onDelete={() => deleteTag(deleting.id)}
          onClose={() => setDeleting(null)}
          onDeleted={() => {
            tags.update((list) => list.filter((tag) => tag.id !== deleting.id))
            setDeleting(null)
            setDeleted(deleting)
          }}
        >
          {deleting.columnCount === 0
            ? 'No columns use this tag.'
            : `It will be removed from ${formatCount(deleting.columnCount, 'column')}.`}
        </ConfirmDeleteDialog>
      )}
    </>
  )
}
