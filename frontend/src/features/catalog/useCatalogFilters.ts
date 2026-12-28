import { useSearchParams } from 'react-router'

const FILTERS = ['q', 'classification', 'tag'] as const

export type Filter = (typeof FILTERS)[number]

/** Keeps filters and page in the address, so a view survives a refresh and can be shared. */
export function useCatalogFilters() {
  const [parameters, setParameters] = useSearchParams()

  // Pages count from 1 in the address and from 0 in the API.
  const page = Math.max(1, Number.parseInt(parameters.get('page') ?? '', 10) || 1)

  function setFilter(name: Filter, value: string) {
    setParameters(
      (previous) => {
        const next = new URLSearchParams(previous)
        next.delete('page')
        if (value) {
          next.set(name, value)
        } else {
          next.delete(name)
        }
        return next
      },
      // Typing a search should not fill the browser history.
      { replace: true },
    )
  }

  function setPage(next: number) {
    setParameters((previous) => {
      const changed = new URLSearchParams(previous)
      changed.set('page', String(next))
      return changed
    })
  }

  return {
    q: parameters.get('q') ?? '',
    classification: parameters.get('classification') ?? '',
    tag: parameters.get('tag') ?? '',
    page,
    isFiltered: FILTERS.some((name) => parameters.get(name)),
    setFilter,
    setPage,
    clear: () => setParameters({}, { replace: true }),
  }
}
