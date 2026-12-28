import { fireEvent, render, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'

import { dataset, jsonResponse } from '../../test/fixtures'
import { DetailsDialog } from './DetailsDialog'

it('saves only what changed', async () => {
  const saved = dataset({ name: 'Clients', description: 'From the CRM' })
  const fetch = vi.fn<typeof globalThis.fetch>().mockResolvedValue(jsonResponse(saved))
  vi.stubGlobal('fetch', fetch)
  const onSaved = vi.fn()
  render(<DetailsDialog dataset={dataset()} onClose={vi.fn()} onSaved={onSaved} />)
  const name = screen.getByLabelText<HTMLInputElement>('Name')
  const button = screen.getByRole<HTMLButtonElement>('button', { name: 'Save details' })
  expect(name.value).toBe('Customers')

  fireEvent.change(name, { target: { value: ' ' } })
  expect(button.disabled).toBe(true)
  fireEvent.change(name, { target: { value: 'Clients' } })
  fireEvent.click(button)
  // Typing now would be lost when the dialog closes.
  expect(name.readOnly).toBe(true)

  await vi.waitFor(() => expect(onSaved).toHaveBeenCalledWith(saved))
  expect(fetch).toHaveBeenCalledWith('/api/datasets/5', expect.objectContaining({ method: 'PATCH' }))
  // An untouched description is left out, so it cannot overwrite someone else's change.
  expect(JSON.parse(fetch.mock.calls[0][1]?.body as string)).toEqual({ name: 'Clients' })
})
