import { useState } from 'react'
import { Link, useNavigate } from 'react-router'

import { listDatasets } from '../../api/datasets'
import type { DatasetSummary, Page } from '../../api/types'
import { Button } from '../../components/Button'
import { ClassificationBadge } from '../../components/ClassificationBadge'
import { ErrorBanner } from '../../components/ErrorBanner'
import { formatDate, formatNumber } from '../../components/format'
import { useAsync } from '../../hooks/useAsync'
import { UploadDialog } from '../upload/UploadDialog'
import styles from './CatalogPage.module.css'

export function CatalogPage() {
  const datasets = useAsync(listDatasets)
  const [uploading, setUploading] = useState(false)
  const navigate = useNavigate()

  return (
    <>
      <title>Datasets | Data Classification Workbench</title>
      <header className={styles.header}>
        <h1>Datasets</h1>
        <Button variant="primary" onClick={() => setUploading(true)}>
          Upload CSV
        </Button>
      </header>

      {datasets.status === 'loading' && <p role="status">Loading datasets…</p>}
      {datasets.status === 'error' && (
        <ErrorBanner error={datasets.error}>
          <Button onClick={datasets.reload}>Try again</Button>
        </ErrorBanner>
      )}
      {datasets.status === 'ready' && <DatasetList page={datasets.data} />}

      {uploading && (
        <UploadDialog
          onClose={() => setUploading(false)}
          onUploaded={(dataset) => navigate(`/datasets/${dataset.id}`)}
        />
      )}
    </>
  )
}

function DatasetList({ page }: { page: Page<DatasetSummary> }) {
  if (page.items.length === 0) {
    return (
      <div className={styles.empty}>
        <h2>No datasets yet</h2>
        <p>
          Upload a CSV file to see its columns, their types, and a recommended classification for
          each one.
        </p>
      </div>
    )
  }

  return (
    <>
      <div className="table-scroll">
        <table>
          <caption className="visually-hidden">Datasets, newest first</caption>
          <thead>
            <tr>
              <th scope="col">Name</th>
              <th scope="col">Classifications</th>
              <th scope="col">To review</th>
              <th scope="col">Columns</th>
              <th scope="col">Rows</th>
              <th scope="col">Uploaded</th>
            </tr>
          </thead>
          <tbody>
            {page.items.map((dataset) => (
              <tr key={dataset.id}>
                <th scope="row" className={styles.name}>
                  <Link to={`/datasets/${dataset.id}`}>{dataset.name}</Link>
                </th>
                <td>
                  <span className={styles.badges}>
                    {dataset.classifications.map((classification) => (
                      <ClassificationBadge key={classification} classification={classification} />
                    ))}
                  </span>
                </td>
                <td>{formatNumber(dataset.pendingReviewCount)}</td>
                <td>{formatNumber(dataset.columnCount)}</td>
                <td>{formatNumber(dataset.rowCount)}</td>
                <td className={styles.date}>{formatDate(dataset.createdAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {page.totalItems > page.items.length && (
        <p>
          Showing the {page.items.length} newest of {formatNumber(page.totalItems)} datasets.
        </p>
      )}
    </>
  )
}
