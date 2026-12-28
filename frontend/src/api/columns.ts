import { sendJson } from './client'
import type { Classification, DatasetColumn } from './types'

export type Review =
  | { decision: 'ACCEPT' | 'REJECT' }
  | { decision: 'MODIFY'; classification: Classification }

export function reviewColumn(columnId: number, review: Review): Promise<DatasetColumn> {
  return sendJson('PUT', `/api/columns/${columnId}/review`, review)
}

/** Gives the column exactly these tags, removing any others. */
export function replaceColumnTags(columnId: number, tagIds: number[]): Promise<DatasetColumn> {
  return sendJson('PUT', `/api/columns/${columnId}/tags`, { tagIds })
}
