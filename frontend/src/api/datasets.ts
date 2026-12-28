import { request, requestWithoutBody, sendJson } from './client'
import type { Dataset, DatasetSummary, Page } from './types'

export interface DatasetQuery {
  q: string
  classification: string
  tagId: string
  /** Counted from 0. */
  page: number
}

export function listDatasets(query: DatasetQuery, signal?: AbortSignal): Promise<Page<DatasetSummary>> {
  const parameters = new URLSearchParams()
  for (const [name, value] of Object.entries(query)) {
    // Skips empty text and page 0, which are the server's defaults.
    if (value) {
      parameters.set(name, String(value))
    }
  }
  return request(`/api/datasets${parameters.size > 0 ? `?${parameters}` : ''}`, { signal })
}

export function getDataset(id: string, signal?: AbortSignal): Promise<Dataset> {
  return request(`/api/datasets/${encodeURIComponent(id)}`, { signal })
}

export function uploadDataset(upload: {
  file: File
  name: string
  description: string
}): Promise<Dataset> {
  const form = new FormData()
  form.set('file', upload.file)
  form.set('name', upload.name)
  form.set('description', upload.description)
  return request('/api/datasets', { method: 'POST', body: form })
}

/** Changes only the details that are given. */
export function updateDataset(
  id: number,
  details: { name?: string; description?: string },
): Promise<Dataset> {
  return sendJson('PATCH', `/api/datasets/${id}`, details)
}

export function deleteDataset(id: number): Promise<void> {
  return requestWithoutBody(`/api/datasets/${id}`, { method: 'DELETE' })
}
