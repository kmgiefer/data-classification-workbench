import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router'

import { deleteDataset, getDataset } from '../../api/datasets'
import type { DatasetColumn } from '../../api/types'
import { Button } from '../../components/Button'
import { ConfirmDeleteDialog } from '../../components/ConfirmDeleteDialog'
import { ErrorBanner } from '../../components/ErrorBanner'
import { formatBytes, formatCount, formatDate } from '../../components/format'
import { RetryButton } from '../../components/RetryButton'
import { useAsync } from '../../hooks/useAsync'
import { useNavigateFromHere } from '../../hooks/useNavigateFromHere'
import { ColumnTable } from './ColumnTable'
import styles from './DatasetPage.module.css'
import { DetailsDialog } from './DetailsDialog'
import { SchemaStrip } from './SchemaStrip'

export function DatasetPage() {
  const { id = '' } = useParams()
  const dataset = useAsync(useCallback((signal: AbortSignal) => getDataset(id, signal), [id]))
  const [openDialog, setOpenDialog] = useState<'edit' | 'delete' | null>(null)
  const navigate = useNavigateFromHere()

  function replaceColumn(changed: DatasetColumn) {
    dataset.update((data) => ({
      ...data,
      columns: data.columns.map((column) => (column.id === changed.id ? changed : column)),
    }))
  }

  return (
    <>
      <Link to="/">All datasets</Link>
      {dataset.status === 'loading' && <p role="status">Loading dataset…</p>}
      {dataset.status === 'error' &&
        // 400 means the id in the address is not a number.
        ([400, 404].includes(dataset.error.status) ? (
          <>
            <title>Dataset not found | Data Classification Workbench</title>
            <h1>Dataset not found</h1>
            <p>It may have been deleted, or the address may be wrong.</p>
          </>
        ) : (
          <ErrorBanner error={dataset.error}>
            <RetryButton onRetry={dataset.reload} />
          </ErrorBanner>
        ))}
      {dataset.status === 'ready' && (
        <>
          <title>{`${dataset.data.name} | Data Classification Workbench`}</title>
          <header className={styles.header}>
            <h1>{dataset.data.name}</h1>
            {dataset.data.description && <p>{dataset.data.description}</p>}
            <p className={styles.facts}>
              {[
                dataset.data.originalFilename,
                formatBytes(dataset.data.fileSizeBytes),
                formatCount(dataset.data.rowCount, 'row'),
                formatCount(dataset.data.columns.length, 'column'),
                `uploaded ${formatDate(dataset.data.createdAt)}`,
              ].join(', ')}
            </p>
            <div className={styles.actions}>
              <Button onClick={() => setOpenDialog('edit')}>Edit details</Button>
              <Button onClick={() => setOpenDialog('delete')}>Delete dataset</Button>
            </div>
          </header>
          <SchemaStrip columns={dataset.data.columns} />
          <ColumnTable
            columns={dataset.data.columns}
            rowCount={dataset.data.rowCount}
            onColumnChange={replaceColumn}
          />
          {openDialog === 'edit' && (
            <DetailsDialog
              dataset={dataset.data}
              onClose={() => setOpenDialog(null)}
              onSaved={(saved) => {
                // Not the columns: a review saved in the meantime may be newer than these.
                const { name, description, updatedAt } = saved
                dataset.update((data) => ({ ...data, name, description, updatedAt }))
                setOpenDialog(null)
              }}
            />
          )}
          {openDialog === 'delete' && (
            <ConfirmDeleteDialog
              name={dataset.data.name}
              confirmLabel="Delete dataset"
              onDelete={() => deleteDataset(dataset.data.id)}
              // Replaces this page, so Back does not lead to a dataset that is gone.
              onDeleted={() => navigate('/', { replace: true })}
              onClose={() => setOpenDialog(null)}
            >
              Its review decisions and tag assignments will be deleted too.
            </ConfirmDeleteDialog>
          )}
        </>
      )}
    </>
  )
}
