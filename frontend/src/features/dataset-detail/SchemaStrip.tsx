import type { Classification, DatasetColumn } from '../../api/types'
import { CLASSIFICATION_LABELS } from '../../components/classification'
import { ClassificationBadge } from '../../components/ClassificationBadge'
import styles from './SchemaStrip.module.css'

const ORDER = Object.keys(CLASSIFICATION_LABELS) as Classification[]

/** The whole schema at a glance: one band per column, in file order, colored by classification. */
export function SchemaStrip({ columns }: { columns: DatasetColumn[] }) {
  const counts = ORDER.map((classification) => ({
    classification,
    count: columns.filter((column) => column.effectiveClassification === classification).length,
  })).filter(({ count }) => count > 0)

  return (
    <section className={styles.strip} aria-label="Classification summary">
      <div className={styles.bands} aria-hidden="true">
        {columns.map((column) => (
          <span
            key={column.id}
            title={column.name}
            data-classification={column.effectiveClassification ?? undefined}
          />
        ))}
      </div>
      <ul>
        {counts.map(({ classification, count }) => (
          <li key={classification}>
            <ClassificationBadge classification={classification} /> {count}
          </li>
        ))}
      </ul>
    </section>
  )
}
