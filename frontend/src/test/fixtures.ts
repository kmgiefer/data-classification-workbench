import type { Dataset, DatasetColumn } from '../api/types'

export function column(overrides: Partial<DatasetColumn> = {}): DatasetColumn {
  return {
    id: 11,
    position: 0,
    name: 'email',
    inferredType: 'STRING',
    nullCount: 1,
    sampleValues: ['ana@example.com'],
    recommendation: {
      classification: 'CONTACT',
      score: 0.99,
      reasons: ["Column name contains 'email'"],
    },
    reviewStatus: 'PENDING',
    finalClassification: null,
    effectiveClassification: 'CONTACT',
    tags: [],
    ...overrides,
  }
}

export function dataset(overrides: Partial<Dataset> = {}): Dataset {
  return {
    id: 5,
    name: 'Customers',
    description: null,
    originalFilename: 'customers.csv',
    fileSizeBytes: 2048,
    rowCount: 4,
    createdAt: '2026-12-28T17:00:00Z',
    updatedAt: '2026-12-28T17:00:00Z',
    columns: [column()],
    ...overrides,
  }
}

export function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status })
}
