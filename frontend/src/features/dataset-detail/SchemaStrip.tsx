import type { DatasetColumn } from '../../api/types'
import { CLASSIFICATIONS } from '../../components/classification'
import { ClassificationBadge } from '../../components/ClassificationBadge'
import styles from './SchemaStrip.module.css'

/** The whole schema at a glance: one band per column, in file order, colored by classification. */
export function SchemaStrip({ columns }: { columns: DatasetColumn[] }) {
  const counts = CLASSIFICATIONS.map((classification) => ({
    classification,
    count: columns.filter((column) => column.effectiveClassification === classification).length,
  })).filter(({ count }) => count > 0)
  const unclassified = columns.filter((column) => column.effectiveClassification === null).length
  const reviewed = columns.filter((column) => column.reviewStatus !== 'PENDING').length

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
        {unclassified > 0 && <li>Unclassified {unclassified}</li>}
        <li className={styles.progress}>
          {reviewed} of {columns.length} reviewed
        </li>
      </ul>
    </section>
  )
}
