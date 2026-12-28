import { request } from './client'
import type { Classification, DatasetColumn } from './types'

export type Review =
  | { decision: 'ACCEPT' | 'REJECT' }
  | { decision: 'MODIFY'; classification: Classification }

export function reviewColumn(columnId: number, review: Review): Promise<DatasetColumn> {
  return request(`/api/columns/${columnId}/review`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(review),
  })
}
