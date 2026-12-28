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

  it('moves focus to the new page after following a link', async () => {
    serve({ 'GET /api/tags': () => jsonResponse([]) })
    open('/nowhere')
    expect(document.activeElement).toBe(document.body)

    fireEvent.click(screen.getByRole('link', { name: 'Tags' }))

    expect(await screen.findByRole('heading', { name: 'Tags' })).toBeTruthy()
    expect(document.activeElement).toBe(screen.getByRole('main'))
  })

  it('keeps focus on the page when trying again', async () => {
    serve({ 'GET /api/datasets/5': () => new Response('', { status: 502 }) })
    open('/datasets/5')

    fireEvent.click(await screen.findByRole('button', { name: 'Try again' }))

    expect(document.activeElement).toBe(screen.getByRole('main'))
  })

  it('deletes a dataset after a warning, then returns to the catalog', async () => {
    const remove = vi.fn(() => new Response(null, { status: 204 }))
    serve({
      'GET /api/datasets/5': () => jsonResponse(dataset()),
      'DELETE /api/datasets/5': remove,
      'GET /api/datasets': () => jsonResponse(emptyPage),
      'GET /api/tags': () => jsonResponse([]),
    })
    open('/datasets/5')

    fireEvent.click(await screen.findByRole('button', { name: 'Delete dataset' }))
    const dialog = within(screen.getByRole('dialog', { name: 'Delete “Customers”?' }))
    expect(dialog.getByText(/cannot be undone/)).toBeTruthy()
    expect(remove).not.toHaveBeenCalled()
    fireEvent.click(dialog.getByRole('button', { name: 'Delete dataset' }))

    expect(await screen.findByText('No datasets yet')).toBeTruthy()
    expect(remove).toHaveBeenCalledOnce()
  })

  it('stays on the dataset and explains when deleting fails', async () => {
    serve({
      'GET /api/datasets/5': () => jsonResponse(dataset()),
      'DELETE /api/datasets/5': () => new Response('', { status: 502 }),
    })
    open('/datasets/5')

    fireEvent.click(await screen.findByRole('button', { name: 'Delete dataset' }))
    const dialog = within(screen.getByRole('dialog'))
    fireEvent.click(dialog.getByRole('button', { name: 'Delete dataset' }))

    expect((await dialog.findByRole('alert')).textContent).toContain('not responding')
  })

  it('survives a page that crashes, and recovers on the next page', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    serve({
      'GET /api/datasets/5': () => jsonResponse({ ...dataset(), columns: null }),
      'GET /api/tags': () => jsonResponse([]),
    })
    open('/datasets/5')
    expect(await screen.findByRole('heading', { name: 'Something went wrong' })).toBeTruthy()

    fireEvent.click(screen.getByRole('link', { name: 'Tags' }))

    expect(await screen.findByRole('heading', { name: 'Tags' })).toBeTruthy()
  })
})
