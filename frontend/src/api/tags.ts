import { request, requestWithoutBody, sendJson } from './client'
import type { Tag, TagColor, TagUsage } from './types'

export interface TagInput {
  name: string
  color: TagColor
}

export function listTags(signal?: AbortSignal): Promise<TagUsage[]> {
  return request('/api/tags', { signal })
}

export function createTag(input: TagInput): Promise<Tag> {
  return sendJson('POST', '/api/tags', input)
}

export function updateTag(id: number, input: TagInput): Promise<Tag> {
  return sendJson('PUT', `/api/tags/${id}`, input)
}

export function deleteTag(id: number): Promise<void> {
  return requestWithoutBody(`/api/tags/${id}`, { method: 'DELETE' })
}
