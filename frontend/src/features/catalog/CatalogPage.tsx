import { useCallback, useState } from 'react'
import { useNavigate } from 'react-router'

import { listDatasets } from '../../api/datasets'
import { listTags } from '../../api/tags'
import type { DatasetSummary, Page } from '../../api/types'
import { Button } from '../../components/Button'
import { CLASSIFICATIONS, CLASSIFICATION_LABELS } from '../../components/classification'
import { ErrorBanner } from '../../components/ErrorBanner'
import { Field } from '../../components/Field'
import { formatCount } from '../../components/format'
import { useAsync } from '../../hooks/useAsync'
import { UploadDialog } from '../upload/UploadDialog'
import styles from './CatalogPage.module.css'
import { DatasetTable } from './DatasetTable'
import { SearchBox } from './SearchBox'
import { useCatalogFilters } from './useCatalogFilters'

export function CatalogPage() {
  const filters = useCatalogFilters()
  const { q, classification, tag, page } = filters
  const datasets = useAsync(
    useCallback(
      (signal: AbortSignal) => listDatasets({ q, classification, tagId: tag, page: page - 1 }, signal),
      [q, classification, tag, page],
    ),
  )
  const tags = useAsync(listTags)
  const [uploading, setUploading] = useState(false)
  const navigate = useNavigate()

  // While a new search loads, the previous results stay visible, so the page does not flicker.
  const shown =
    datasets.status === 'ready'
      ? datasets.data
      : datasets.status === 'loading'
        ? datasets.previous
        : undefined

  return (
    <>
      <title>Datasets | Data Classification Workbench</title>
      <header className={styles.header}>
        <h1>Datasets</h1>
        <Button variant="primary" onClick={() => setUploading(true)}>
          Upload CSV
        </Button>
      </header>

      <search className={styles.filters}>
        <SearchBox value={q} onSearch={(text) => filters.setFilter('q', text)} />
        <Field label="Classification">
          <select
            value={classification}
            onChange={(event) => filters.setFilter('classification', event.target.value)}
          >
            <option value="">Any</option>
            {CLASSIFICATIONS.map((option) => (
              <option key={option} value={option}>
                {CLASSIFICATION_LABELS[option]}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Tag">
          <select
            value={tag}
            disabled={tags.status !== 'ready'}
            onChange={(event) => filters.setFilter('tag', event.target.value)}
          >
            <option value="">Any</option>
            {tags.status === 'ready' &&
              tags.data.map((option) => (
                <option key={option.id} value={option.id}>
                  {option.name}
                </option>
              ))}
          </select>
        </Field>
        {filters.isFiltered && <Button onClick={filters.clear}>Clear filters</Button>}
      </search>

      {datasets.status === 'error' && (
        <ErrorBanner error={datasets.error}>
          <Button onClick={datasets.reload}>Try again</Button>
        </ErrorBanner>
      )}
      <p role="status" className={styles.count}>
        {shown ? formatCount(shown.totalItems, 'dataset') : datasets.status === 'loading' && 'Loading datasets…'}
      </p>
      {shown && (
        <Results
          results={shown}
          stale={datasets.status === 'loading'}
          isFiltered={filters.isFiltered}
          page={page}
          onPageChange={filters.setPage}
        />
      )}

      {uploading && (
        <UploadDialog
          onClose={() => setUploading(false)}
          onUploaded={(dataset) => navigate(`/datasets/${dataset.id}`)}
        />
      )}
    </>
  )
}

interface ResultsProps {
  results: Page<DatasetSummary>
  stale: boolean
  isFiltered: boolean
  page: number
  onPageChange: (page: number) => void
}

function Results({ results, stale, isFiltered, page, onPageChange }: ResultsProps) {
  if (results.totalItems === 0) {
    return (
      <div className={styles.empty}>
        <h2>{isFiltered ? 'No matching datasets' : 'No datasets yet'}</h2>
        <p>
          {isFiltered
            ? 'Try a different search, or clear the filters.'
            : 'Upload a CSV file to see its columns, their types, and a recommended classification for each one.'}
        </p>
      </div>
    )
  }

  return (
    <>
      {results.items.length > 0 && <DatasetTable datasets={results.items} stale={stale} />}
      {(results.totalPages > 1 || page > 1) && (
        <nav className={styles.pages} aria-label="Pages">
          <Button
            disabled={page <= 1}
            // From beyond the end, go straight to the last page that exists.
            onClick={() => onPageChange(Math.min(page - 1, results.totalPages))}
          >
            Previous
          </Button>
          <span>
            Page {page} of {results.totalPages}
          </span>
          <Button disabled={page >= results.totalPages} onClick={() => onPageChange(page + 1)}>
            Next
          </Button>
        </nav>
      )}
    </>
  )
}
