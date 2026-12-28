import { fireEvent, render, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'

import { dataset, jsonResponse } from '../../test/fixtures'
import { DetailsDialog } from './DetailsDialog'

it('saves the changed name and description', async () => {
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
  fireEvent.change(screen.getByLabelText('Description (optional)'), { target: { value: 'From the CRM' } })
  fireEvent.click(button)

  await vi.waitFor(() => expect(onSaved).toHaveBeenCalledWith(saved))
  expect(fetch).toHaveBeenCalledWith('/api/datasets/5', expect.objectContaining({ method: 'PATCH' }))
  expect(JSON.parse(fetch.mock.calls[0][1]?.body as string)).toEqual({
    name: 'Clients',
    description: 'From the CRM',
  })
})
