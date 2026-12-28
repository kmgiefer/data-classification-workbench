import { act, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, useLocation } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import type { DatasetSummary } from '../../api/types'
import { jsonResponse } from '../../test/fixtures'
import { CatalogPage } from './CatalogPage'

const customers: DatasetSummary = {
  id: 5,
  name: 'Customers',
  rowCount: 1200,
  columnCount: 9,
  pendingReviewCount: 4,
  classifications: ['CONTACT'],
  createdAt: '2026-12-28T17:00:00Z',
}

describe('CatalogPage', () => {
  const list = vi.fn<(path: string) => Response | Promise<Response>>()
  const results = (items: DatasetSummary[], totalItems = items.length) =>
    jsonResponse({ items, page: 0, size: 20, totalItems, totalPages: Math.ceil(totalItems / 20) })

  beforeEach(() => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    list.mockReset().mockImplementation(() => results([customers]))
    vi.stubGlobal('fetch', async (path: string) =>
      path === '/api/tags'
        ? jsonResponse([{ id: 7, name: 'gdpr', color: 'BLUE', columnCount: 1 }])
        : list(path),
    )
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  function Address() {
    const { pathname, search } = useLocation()
    return <p data-testid="address">{pathname + search}</p>
  }
  function open(path = '/') {
    render(
      <MemoryRouter initialEntries={[path]}>
        <CatalogPage />
        <Address />
      </MemoryRouter>,
    )
    return screen.findByRole('link', { name: 'Customers' })
  }
  const address = () => screen.getByTestId('address').textContent
  const searchBox = () => screen.getByRole<HTMLInputElement>('searchbox')
  const typeSearch = (value: string) => fireEvent.change(searchBox(), { target: { value } })
  const lastRequest = () => list.mock.lastCall?.[0]

  it('lists datasets with links to their pages', async () => {
    const link = await open()

    expect(link.getAttribute('href')).toBe('/datasets/5')
    expect(screen.getByText('1,200')).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('1 dataset')
    expect(screen.queryByRole('navigation', { name: 'Pages' })).toBeNull()
  })

  it('searches once, after typing stops', async () => {
    await open()

    typeSearch('cu')
    typeSearch('cust')
    await act(() => vi.advanceTimersByTimeAsync(300))

    expect(list.mock.calls.map(([path]) => path)).toEqual(['/api/datasets', '/api/datasets?q=cust'])
    expect(address()).toBe('/?q=cust')
  })

  it('keeps text typed while a search is being sent', async () => {
    await open()

    typeSearch('cu')
    act(() => {
      vi.advanceTimersByTime(250)
      typeSearch('cus')
    })

    expect(searchBox().value).toBe('cus')
  })

  it('restores every filter and the page from the address', async () => {
    list.mockImplementation(() => results([customers], 60))
    await open('/?q=cust&classification=CONTACT&tag=7&page=2')

    expect(lastRequest()).toBe('/api/datasets?q=cust&classification=CONTACT&tagId=7&page=1')
    expect(searchBox().value).toBe('cust')
    expect(screen.getByLabelText<HTMLSelectElement>('Classification').value).toBe('CONTACT')
    expect(screen.getByLabelText<HTMLSelectElement>('Tag').value).toBe('7')
    expect(screen.getByText('Page 2 of 3')).toBeTruthy()
  })

  it('goes back to the first page when a filter changes', async () => {
    list.mockImplementation(() => results([customers], 60))
    await open('/?page=2')

    fireEvent.change(screen.getByLabelText('Tag'), { target: { value: '7' } })

    expect(address()).toBe('/?tag=7')
  })

  it('moves between pages', async () => {
    list.mockImplementation(() => results([customers], 40))
    await open()

    fireEvent.click(screen.getByRole('button', { name: 'Next' }))

    expect(address()).toBe('/?page=2')
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Next' }).disabled).toBe(true)
  })

  it('offers a way back from a page beyond the end', async () => {
    list.mockImplementation(() => results([], 40))
    render(
      <MemoryRouter initialEntries={['/?page=9']}>
        <CatalogPage />
        <Address />
      </MemoryRouter>,
    )

    fireEvent.click(await screen.findByRole('button', { name: 'Previous' }))

    expect(address()).toBe('/?page=2')
  })

  it('explains when nothing matches, and clears every filter', async () => {
    await open()
    list.mockImplementation(() => results([]))

    typeSearch('nothing')
    expect(await screen.findByText('No matching datasets')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Clear filters' }))

    expect(address()).toBe('/')
    expect(searchBox().value).toBe('')
  })

  it('keeps showing the old results while new ones load', async () => {
    await open()
    list.mockReturnValue(new Promise(() => {}))

    fireEvent.change(screen.getByLabelText('Classification'), { target: { value: 'GENERAL' } })

    expect(screen.getByRole('table').getAttribute('aria-busy')).toBe('true')
    expect(screen.getByRole('link', { name: 'Customers' })).toBeTruthy()
  })
})
