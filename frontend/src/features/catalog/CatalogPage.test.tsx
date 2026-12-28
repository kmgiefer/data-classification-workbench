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
  const results = (items: DatasetSummary[], totalItems = items.length, page = 0) =>
    jsonResponse({ items, page, size: 20, totalItems, totalPages: Math.ceil(totalItems / 20) })
  const tags = vi.fn<() => Response>()

  beforeEach(() => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    list.mockReset().mockImplementation(() => results([customers]))
    tags
      .mockReset()
      .mockImplementation(() => jsonResponse([{ id: 7, name: 'gdpr', color: 'BLUE', columnCount: 1 }]))
    vi.stubGlobal('fetch', async (path: string) =>
      path === '/api/tags' ? tags() : list(path),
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
    list.mockImplementation(() => results([customers], 60, 1))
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
    list.mockImplementation((path) => results([customers], 40, path.includes('page=1') ? 1 : 0))
    await open()

    fireEvent.click(screen.getByRole('button', { name: 'Next' }))

    expect(await screen.findByText('Page 2 of 2')).toBeTruthy()
    expect(address()).toBe('/?page=2')
    expect(screen.getByRole('button', { name: 'Next' }).ariaDisabled).toBe('true')
  })

  it('offers a way back from a page beyond the end', async () => {
    list.mockImplementation(() => results([], 40, 8))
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

  it('keeps a filter chosen just after typing', async () => {
    await open()

    typeSearch('cust')
    fireEvent.change(screen.getByLabelText('Classification'), { target: { value: 'CONTACT' } })
    await act(() => vi.advanceTimersByTimeAsync(300))

    expect(address()).toBe('/?classification=CONTACT&q=cust')
  })

  it.each(['/?q=cust', '/?classification=CONTACT'])(
    'forgets unsent typing when filters are cleared at %s',
    async (path) => {
      await open(path)

      typeSearch('custo')
      fireEvent.click(screen.getByRole('button', { name: 'Clear filters' }))
      await act(() => vi.advanceTimersByTimeAsync(300))

      expect(address()).toBe('/')
      expect(searchBox().value).toBe('')
      expect(document.activeElement).toBe(searchBox())
    },
  )

  it('does not call the catalog empty while results load after clearing', async () => {
    list.mockImplementation(() => results([]))
    render(
      <MemoryRouter initialEntries={['/?q=nothing']}>
        <CatalogPage />
      </MemoryRouter>,
    )
    await screen.findByText('No matching datasets')
    list.mockReturnValue(new Promise(() => {}))

    fireEvent.click(screen.getByRole('button', { name: 'Clear filters' }))

    expect(screen.queryByText('No datasets yet')).toBeNull()
    expect(screen.getByRole('status').textContent).toBe('Loading datasets…')
  })

  it('pauses paging while results load', async () => {
    list.mockImplementation(() => results([customers], 60))
    await open()
    list.mockReturnValue(new Promise(() => {}))

    fireEvent.click(screen.getByRole('button', { name: 'Next' }))

    expect(screen.getByText('Page 1 of 3')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Next' }).ariaDisabled).toBe('true')
  })

  it('explains when tags cannot be loaded, and can try again', async () => {
    tags.mockImplementationOnce(() => new Response('', { status: 502 }))
    await open('/?tag=7')
    await screen.findByRole('alert')
    expect(screen.getByRole('option', { name: 'Selected tag', selected: true })).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByRole('option', { name: 'gdpr', selected: true })).toBeTruthy()
    expect(screen.queryByRole('alert')).toBeNull()
  })

  it('shows that a filter uses a deleted tag', async () => {
    await open('/?tag=99')

    expect(await screen.findByRole('option', { name: 'Unknown tag', selected: true })).toBeTruthy()
  })

  it('keeps showing the old results while new ones load', async () => {
    await open()
    list.mockReturnValue(new Promise(() => {}))

    fireEvent.change(screen.getByLabelText('Classification'), { target: { value: 'GENERAL' } })

    expect(screen.getByRole('table').getAttribute('aria-busy')).toBe('true')
    expect(screen.getByRole('link', { name: 'Customers' })).toBeTruthy()
  })
})
