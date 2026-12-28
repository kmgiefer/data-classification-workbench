import type { Classification } from '../api/types'
import { CLASSIFICATION_LABELS } from './classification'
import styles from './ClassificationBadge.module.css'

export function ClassificationBadge({ classification }: { classification: Classification }) {
  return (
    <span className={styles.badge} data-classification={classification}>
      {CLASSIFICATION_LABELS[classification]}
    </span>
  )
}
