import type { Tag } from '../api/types'
import styles from './TagChip.module.css'

export function TagChip({ tag }: { tag: Pick<Tag, 'name' | 'color'> }) {
  return (
    <span className={styles.chip} data-tag-color={tag.color}>
      {tag.name}
    </span>
  )
}
