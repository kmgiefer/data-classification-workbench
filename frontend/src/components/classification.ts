import type { Classification } from '../api/types'

export const CLASSIFICATION_LABELS: Record<Classification, string> = {
  PERSONAL: 'Personal',
  CONTACT: 'Contact',
  FINANCIAL: 'Financial',
  GEOGRAPHIC: 'Geographic',
  ORGANIZATIONAL: 'Organizational',
  GENERAL: 'General',
}

/** Describes a rule score in words. The cut-offs match the strengths used by the backend rules. */
export function describeStrength(score: number | null): string | null {
  if (score === null) {
    return null
  }
  if (score >= 0.9) {
    return 'Strong match'
  }
  return score >= 0.75 ? 'Likely match' : 'Weak match'
}
