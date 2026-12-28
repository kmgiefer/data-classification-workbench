import type { Tag, TagUsage } from '../../api/types'

/** Adds or replaces a tag, keeping the usage count and the server's alphabetical order. */
export function withTag(tags: TagUsage[], saved: Tag): TagUsage[] {
  const columnCount = tags.find((tag) => tag.id === saved.id)?.columnCount ?? 0
  return [...tags.filter((tag) => tag.id !== saved.id), { ...saved, columnCount }].sort((a, b) =>
    a.name.localeCompare(b.name, undefined, { sensitivity: 'base' }),
  )
}
