import type { DatasetColumn } from '../../api/types'
import { describeStrength } from '../../components/classification'
import { ClassificationBadge } from '../../components/ClassificationBadge'
import { formatNumber } from '../../components/format'
import styles from './ColumnTable.module.css'
import { ColumnTags } from './ColumnTags'
import { ReviewControls } from './ReviewControls'

interface Props {
  columns: DatasetColumn[]
  rowCount: number
  onColumnChange: (column: DatasetColumn) => void
}

export function ColumnTable({ columns, rowCount, onColumnChange }: Props) {
  return (
    <div className="table-scroll">
      <table>
        <caption className="visually-hidden">Columns, recommended classifications and review decisions</caption>
        <thead>
          <tr>
            <th scope="col">Column</th>
            <th scope="col">Type</th>
            <th scope="col">Missing</th>
            <th scope="col">Sample values</th>
            <th scope="col">Recommended classification</th>
            <th scope="col">Review</th>
          </tr>
        </thead>
        <tbody>
          {columns.map((column) => (
            <ColumnRow
              key={column.id}
              column={column}
              rowCount={rowCount}
              onColumnChange={onColumnChange}
            />
          ))}
        </tbody>
      </table>
    </div>
  )
}

interface RowProps {
  column: DatasetColumn
  rowCount: number
  onColumnChange: (column: DatasetColumn) => void
}

function ColumnRow({ column, rowCount, onColumnChange }: RowProps) {
  const { classification, score, reasons } = column.recommendation
  const strength = describeStrength(score)

  return (
    <tr>
      <th scope="row" className={styles.name}>
        {column.name}
        <ColumnTags column={column} onChange={onColumnChange} />
      </th>
      <td>{column.inferredType.toLowerCase()}</td>
      <td className={styles.missing}>{describeMissing(column.nullCount, rowCount)}</td>
      <td>
        {column.sampleValues.length === 0 ? (
          <span className={styles.muted}>No values</span>
        ) : (
          <ul className={styles.samples}>
            {column.sampleValues.map((value) => (
              <li key={value} title={value}>
                {value}
              </li>
            ))}
          </ul>
        )}
      </td>
      <td className={styles.recommendation}>
        <ClassificationBadge classification={classification} />
        {strength && <span className={styles.muted}> {strength}</span>}
        <ul className={styles.reasons}>
          {reasons.map((reason) => (
            <li key={reason}>{reason}</li>
          ))}
        </ul>
      </td>
      <td>
        <ReviewControls column={column} onReviewed={onColumnChange} />
      </td>
    </tr>
  )
}

function describeMissing(nullCount: number, rowCount: number): string {
  if (nullCount === 0) {
    return 'None'
  }
  const percent = (nullCount / rowCount) * 100
  return `${formatNumber(nullCount)} (${percent < 1 ? '<1' : Math.floor(percent)}%)`
}
