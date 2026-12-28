import { request } from './client'
import type { Dataset, DatasetSummary, Page } from './types'

export function listDatasets(signal?: AbortSignal): Promise<Page<DatasetSummary>> {
  return request('/api/datasets', { signal })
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
