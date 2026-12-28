import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

import { column, dataset, jsonResponse } from '../test/fixtures'
import { App } from './App'

const emptyPage = { items: [], page: 0, size: 20, totalItems: 0, totalPages: 0 }

/** Answers each "METHOD path" with a fixed response. */
function serve(routes: Record<string, () => Response>) {
  vi.stubGlobal('fetch', async (path: string, init?: RequestInit) =>
    routes[`${init?.method ?? 'GET'} ${path}`](),
  )
}

function open(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  )
}

describe('App', () => {
  it('goes from an empty catalog through upload to the new dataset', async () => {
    serve({
      'GET /api/datasets': () => jsonResponse(emptyPage),
      'POST /api/datasets': () => jsonResponse(dataset(), 201),
      'GET /api/datasets/5': () => jsonResponse(dataset()),
    })
    open('/')
    await screen.findByText('No datasets yet')

    fireEvent.click(screen.getByRole('button', { name: 'Upload CSV' }))
    fireEvent.change(screen.getByLabelText(/csv file/i, { selector: 'input[type=file]' }), {
      target: { files: [new File(['id\n1\n'], 'customers.csv')] },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Upload' }))

    expect(await screen.findByRole('heading', { name: 'Customers' })).toBeTruthy()
    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('lists datasets with links to their pages', async () => {
    const item = {
      id: 5,
      name: 'Customers',
      rowCount: 1200,
      columnCount: 9,
      pendingReviewCount: 4,
      classifications: ['CONTACT'],
      createdAt: '2026-12-28T17:00:00Z',
    }
    serve({
      'GET /api/datasets': () => jsonResponse({ ...emptyPage, items: [item], totalItems: 21 }),
    })
    open('/')

    const link = await screen.findByRole('link', { name: 'Customers' })
    expect(link.getAttribute('href')).toBe('/datasets/5')
    expect(screen.getByText('1,200')).toBeTruthy()
    expect(screen.getByText('Showing the 1 newest of 21 datasets.')).toBeTruthy()
  })

  it('shows each column with its samples, recommendation and reasons', async () => {
    const fax = column({
      id: 12,
      name: 'fax',
      inferredType: 'UNKNOWN',
      nullCount: 4,
      sampleValues: [],
      recommendation: { classification: 'GENERAL', score: null, reasons: ['No rule matched'] },
    })
    serve({
      'GET /api/datasets/5': () => jsonResponse(dataset({ columns: [column(), fax] })),
    })
    open('/datasets/5')

    const email = within(await screen.findByRole('row', { name: /^email/ }))
    expect(email.getByText('string')).toBeTruthy()
    expect(email.getByText('1 (25%)')).toBeTruthy()
    expect(email.getByText('ana@example.com')).toBeTruthy()
    expect(email.getByText('Contact')).toBeTruthy()
    expect(email.getByText('Strong match')).toBeTruthy()
    expect(email.getByText("Column name contains 'email'")).toBeTruthy()
    const empty = within(screen.getByRole('row', { name: /^fax/ }))
    expect(empty.getByText('No values')).toBeTruthy()
    expect(empty.queryByText(/match$/)).toBeNull()
  })

  it.each([
    ['9', 404],
    ['abc', 400],
  ])('explains that dataset %s does not exist', async (id, status) => {
    serve({
      [`GET /api/datasets/${id}`]: () => jsonResponse({ detail: 'No.', code: 'ANY' }, status),
    })
    open(`/datasets/${id}`)

    expect(await screen.findByRole('heading', { name: 'Dataset not found' })).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Try again' })).toBeNull()
  })

  it('offers another try when the server is down', async () => {
    serve({ 'GET /api/datasets/5': () => new Response('', { status: 502 }) })
    open('/datasets/5')

    expect(await screen.findByRole('button', { name: 'Try again' })).toBeTruthy()
  })

  it('handles unknown addresses', () => {
    open('/nowhere')

    expect(screen.getByRole('heading', { name: 'Page not found' })).toBeTruthy()
  })
})
