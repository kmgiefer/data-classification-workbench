import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router'

import { getDataset } from '../../api/datasets'
import type { DatasetColumn } from '../../api/types'
import { Button } from '../../components/Button'
import { ErrorBanner } from '../../components/ErrorBanner'
import { formatBytes, formatCount, formatDate } from '../../components/format'
import { useAsync } from '../../hooks/useAsync'
import { ColumnTable } from './ColumnTable'
import styles from './DatasetPage.module.css'
import { DetailsDialog } from './DetailsDialog'
import { SchemaStrip } from './SchemaStrip'

export function DatasetPage() {
  const { id = '' } = useParams()
  const dataset = useAsync(useCallback((signal: AbortSignal) => getDataset(id, signal), [id]))
  const [editing, setEditing] = useState(false)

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
            <h1>Dataset not found</h1>
            <p>It may have been deleted, or the address may be wrong.</p>
          </>
        ) : (
          <ErrorBanner error={dataset.error}>
            <Button onClick={dataset.reload}>Try again</Button>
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
            <Button onClick={() => setEditing(true)}>Edit details</Button>
          </header>
          <SchemaStrip columns={dataset.data.columns} />
          <ColumnTable
            columns={dataset.data.columns}
            rowCount={dataset.data.rowCount}
            onColumnChange={replaceColumn}
          />
          {editing && (
            <DetailsDialog
              dataset={dataset.data}
              onClose={() => setEditing(false)}
              onSaved={(saved) => {
                // Not the columns: a review saved in the meantime may be newer than these.
                const { name, description, updatedAt } = saved
                dataset.update((data) => ({ ...data, name, description, updatedAt }))
                setEditing(false)
              }}
            />
          )}
        </>
      )}
    </>
  )
}
