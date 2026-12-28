// These mirror the backend's response records. Keep them in step with the DTOs.

export type Classification =
  | 'PERSONAL'
  | 'CONTACT'
  | 'FINANCIAL'
  | 'GEOGRAPHIC'
  | 'ORGANIZATIONAL'
  | 'GENERAL'

export type InferredType =
  | 'INTEGER'
  | 'DECIMAL'
  | 'BOOLEAN'
  | 'DATE'
  | 'TIMESTAMP'
  | 'STRING'
  | 'UNKNOWN'

export type ReviewStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'MODIFIED'

export type TagColor =
  | 'GRAY'
  | 'RED'
  | 'ORANGE'
  | 'GREEN'
  | 'TEAL'
  | 'BLUE'
  | 'PURPLE'
  | 'PINK'

export interface Tag {
  id: number
  name: string
  color: TagColor
}

export interface TagUsage extends Tag {
  columnCount: number
}

export interface Recommendation {
  classification: Classification
  /** Rule strength from 0 to 1, not a probability. Null when no rule matched. */
  score: number | null
  reasons: string[]
}

export interface DatasetColumn {
  id: number
  position: number
  name: string
  inferredType: InferredType
  nullCount: number
  sampleValues: string[]
  recommendation: Recommendation
  reviewStatus: ReviewStatus
  finalClassification: Classification | null
  /** The reviewer's decision, or the recommendation until there is one. Null if rejected. */
  effectiveClassification: Classification | null
  tags: Tag[]
}

export interface Dataset {
  id: number
  name: string
  description: string | null
  originalFilename: string
  fileSizeBytes: number
  rowCount: number
  createdAt: string
  updatedAt: string
  columns: DatasetColumn[]
}

export interface DatasetSummary {
  id: number
  name: string
  rowCount: number
  columnCount: number
  pendingReviewCount: number
  classifications: Classification[]
  createdAt: string
}

export interface Page<T> {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}
