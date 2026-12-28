import { Link } from 'react-router'

import type { DatasetSummary } from '../../api/types'
import { ClassificationBadge } from '../../components/ClassificationBadge'
import { formatDate, formatNumber } from '../../components/format'
import styles from './DatasetTable.module.css'

export function DatasetTable({ datasets, stale }: { datasets: DatasetSummary[]; stale: boolean }) {
  return (
    <div className="table-scroll">
      <table aria-busy={stale} className={styles.table}>
        <caption className="visually-hidden">Datasets, newest first</caption>
        <thead>
          <tr>
            <th scope="col">Name</th>
            <th scope="col">Classifications</th>
            <th scope="col">To review</th>
            <th scope="col">Columns</th>
            <th scope="col">Rows</th>
            <th scope="col">Uploaded</th>
          </tr>
        </thead>
        <tbody>
          {datasets.map((dataset) => (
            <tr key={dataset.id}>
              <th scope="row" className={styles.name}>
                <Link to={`/datasets/${dataset.id}`}>{dataset.name}</Link>
              </th>
              <td>
                <span className={styles.badges}>
                  {dataset.classifications.map((classification) => (
                    <ClassificationBadge key={classification} classification={classification} />
                  ))}
                </span>
              </td>
              <td>{formatNumber(dataset.pendingReviewCount)}</td>
              <td>{formatNumber(dataset.columnCount)}</td>
              <td>{formatNumber(dataset.rowCount)}</td>
              <td className={styles.date}>{formatDate(dataset.createdAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
