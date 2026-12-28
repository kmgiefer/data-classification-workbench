import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import type { DatasetColumn } from '../../api/types'
import { column, dataset, jsonResponse } from '../../test/fixtures'
import { DatasetPage } from './DatasetPage'

const email = column()
const notes = column({
  id: 12,
  position: 1,
  name: 'notes',
  recommendation: { classification: 'GENERAL', score: null, reasons: ['No rule matched'] },
  effectiveClassification: 'GENERAL',
})

describe('reviewing columns', () => {
  const save = vi.fn<(path: string, body: unknown) => Promise<Response>>()

  beforeEach(async () => {
    save.mockReset()
    vi.stubGlobal('fetch', async (path: string, init?: RequestInit) =>
      init?.method
        ? save(path, JSON.parse(init.body as string))
        : jsonResponse(dataset({ columns: [email, notes] })),
    )
    render(
      <MemoryRouter initialEntries={['/datasets/5']}>
        <Routes>
          <Route path="/datasets/:id" element={<DatasetPage />} />
        </Routes>
      </MemoryRouter>,
    )
    await screen.findByText('0 of 2 reviewed')
  })

  const review = (name: string) => within(screen.getByRole('group', { name: `Review ${name}` }))
  const respondWith = (changes: Partial<DatasetColumn>) =>
    save.mockResolvedValue(jsonResponse({ ...email, ...changes }))

  it('accepts a recommendation without touching other columns', async () => {
    respondWith({ reviewStatus: 'ACCEPTED', finalClassification: 'CONTACT' })

    fireEvent.click(review('email').getByRole('button', { name: 'Accept' }))

    expect(await screen.findByText('1 of 2 reviewed')).toBeTruthy()
    expect(save).toHaveBeenCalledWith('/api/columns/11/review', { decision: 'ACCEPT' })
    expect(review('email').getByRole('status').textContent).toBe('Accepted')
    expect(review('email').getByRole('button', { name: 'Accept', pressed: true })).toBeTruthy()
    expect(review('notes').getByRole('status').textContent).toBe('Not reviewed')
  })

  it('rejects a recommendation, leaving the column unclassified', async () => {
    respondWith({ reviewStatus: 'REJECTED', effectiveClassification: null })

    fireEvent.click(review('email').getByRole('button', { name: 'Reject' }))

    expect(await screen.findByText('Unclassified 1')).toBeTruthy()
    expect(save).toHaveBeenCalledWith('/api/columns/11/review', { decision: 'REJECT' })
  })

  it('changes a recommendation to any other classification', async () => {
    respondWith({
      reviewStatus: 'MODIFIED',
      finalClassification: 'PERSONAL',
      effectiveClassification: 'PERSONAL',
    })
    const select = review('email').getByRole<HTMLSelectElement>('combobox')
    expect(within(select).queryByRole('option', { name: 'Contact' })).toBeNull()

    fireEvent.change(select, { target: { value: 'PERSONAL' } })

    expect(await screen.findByText('1 of 2 reviewed')).toBeTruthy()
    expect(save).toHaveBeenCalledWith('/api/columns/11/review', {
      decision: 'MODIFY',
      classification: 'PERSONAL',
    })
    expect(select.value).toBe('PERSONAL')
  })

  it('keeps the old state and explains when saving fails', async () => {
    save.mockResolvedValue(new Response('', { status: 502 }))

    fireEvent.click(review('email').getByRole('button', { name: 'Accept' }))

    expect((await screen.findByRole('alert')).textContent).toContain('not responding')
    expect(review('email').getByRole('status').textContent).toBe('Not reviewed')
  })

  it('keeps a review that finished while details were being saved', async () => {
    let finishEdit: (response: Response) => void = () => {}
    save.mockImplementation((path) =>
      path === '/api/datasets/5'
        ? new Promise((resolve) => (finishEdit = resolve))
        : Promise.resolve(jsonResponse({ ...email, reviewStatus: 'ACCEPTED' })),
    )
    fireEvent.click(screen.getByRole('button', { name: 'Edit details' }))
    fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Clients' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save details' }))
    fireEvent.click(review('email').getByRole('button', { name: 'Accept' }))
    await screen.findByText('1 of 2 reviewed')

    // The server read the columns before the review was stored.
    finishEdit(jsonResponse(dataset({ name: 'Clients', columns: [email, notes] })))

    expect(await screen.findByRole('heading', { name: 'Clients' })).toBeTruthy()
    expect(screen.getByText('1 of 2 reviewed')).toBeTruthy()
  })

  it('ignores more clicks while a decision is being saved', async () => {
    save.mockReturnValue(new Promise(() => {}))

    fireEvent.click(review('email').getByRole('button', { name: 'Accept' }))
    await review('email').findByText('Saving…')
    fireEvent.click(review('email').getByRole('button', { name: 'Reject' }))

    expect(save).toHaveBeenCalledOnce()
  })
})
