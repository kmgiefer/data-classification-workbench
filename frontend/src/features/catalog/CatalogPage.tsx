import { useCallback, useState } from 'react'

import { listDatasets } from '../../api/datasets'
import { listTags } from '../../api/tags'
import type { DatasetSummary, Page } from '../../api/types'
import { Button } from '../../components/Button'
import { CLASSIFICATIONS, CLASSIFICATION_LABELS } from '../../components/classification'
import { ErrorBanner } from '../../components/ErrorBanner'
import { Field } from '../../components/Field'
import { formatCount } from '../../components/format'
import { RetryButton } from '../../components/RetryButton'
import { useAsync } from '../../hooks/useAsync'
import { useNavigateFromHere } from '../../hooks/useNavigateFromHere'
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
  const [searchBoxKey, setSearchBoxKey] = useState(0)
  const navigate = useNavigateFromHere()

  // While a new search loads, the previous results stay visible, so the page does not flicker.
  // Previous empty results do not: their message would describe the wrong search.
  const previous = datasets.status === 'loading' ? datasets.previous : undefined
  const shown = datasets.status === 'ready' ? datasets.data : previous?.totalItems ? previous : undefined

  const isKnownTag = tags.status === 'ready' && tags.data.some((option) => String(option.id) === tag)

  function clearFilters() {
    filters.clear()
    // A new key gives a fresh search box, which also drops text that was typed but not sent yet.
    setSearchBoxKey((key) => key + 1)
  }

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
        <SearchBox
          key={searchBoxKey}
          value={q}
          // The "Clear filters" button is gone once it has been used, so focus moves here.
          autoFocus={searchBoxKey > 0}
          onSearch={(text) => filters.setFilter('q', text)}
        />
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
            {tag && !isKnownTag && (
              <option value={tag}>{tags.status === 'ready' ? 'Unknown tag' : 'Selected tag'}</option>
            )}
            {tags.status === 'ready' &&
              tags.data.map((option) => (
                <option key={option.id} value={option.id}>
                  {option.name}
                </option>
              ))}
          </select>
        </Field>
        {filters.isFiltered && <Button onClick={clearFilters}>Clear filters</Button>}
      </search>

      {tags.status === 'error' && datasets.status !== 'error' && (
        <ErrorBanner error={tags.error}>
          <RetryButton onRetry={tags.reload} />
        </ErrorBanner>
      )}
      {datasets.status === 'error' && (
        <ErrorBanner error={datasets.error}>
          <RetryButton onRetry={datasets.reload} />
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
  onPageChange: (page: number) => void
}

function Results({ results, stale, isFiltered, onPageChange }: ResultsProps) {
  // Describes the results on screen, which may be older than the address.
  const page = results.page + 1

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
            disabled={stale || page <= 1}
            // From beyond the end, go straight to the last page that exists.
            onClick={() => onPageChange(Math.min(page - 1, results.totalPages))}
          >
            Previous
          </Button>
          <span>
            Page {page} of {results.totalPages}
          </span>
          <Button disabled={stale || page >= results.totalPages} onClick={() => onPageChange(page + 1)}>
            Next
          </Button>
        </nav>
      )}
    </>
  )
}
