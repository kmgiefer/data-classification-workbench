import { fireEvent, render, screen, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { jsonResponse } from '../../test/fixtures'
import { TagsPage } from './TagsPage'

describe('TagsPage', () => {
  const save = vi.fn<(method: string, path: string, body: unknown) => Promise<Response>>()

  beforeEach(async () => {
    save.mockReset()
    vi.stubGlobal('fetch', async (path: string, init?: RequestInit) =>
      init?.method
        ? save(init.method, path, init.body && JSON.parse(init.body as string))
        : jsonResponse([
            { id: 1, name: 'archive', color: 'GRAY', columnCount: 0 },
            { id: 2, name: 'legacy', color: 'RED', columnCount: 3 },
          ]),
    )
    render(<TagsPage />)
    await screen.findByText('On 3 columns')
  })

  const names = () => screen.getAllByRole('listitem').map((item) => item.textContent)

  it('adds a new tag in alphabetical order', async () => {
    save.mockResolvedValue(jsonResponse({ id: 3, name: 'GDPR', color: 'BLUE' }, 201))

    const form = within(screen.getByRole('form', { name: 'New tag' }))
    fireEvent.change(form.getByLabelText('New tag'), { target: { value: 'GDPR' } })
    fireEvent.click(form.getByRole('button', { name: 'Create tag' }))

    await screen.findByText('GDPR')
    expect(save).toHaveBeenCalledWith('POST', '/api/tags', { name: 'GDPR', color: 'BLUE' })
    expect(names()).toEqual([
      expect.stringContaining('archive'),
      expect.stringContaining('GDPR'),
      expect.stringContaining('legacy'),
    ])
  })

  it('renames a tag and keeps its usage count', async () => {
    save.mockResolvedValue(jsonResponse({ id: 2, name: 'old', color: 'RED' }))

    fireEvent.click(screen.getByRole('button', { name: 'Edit legacy' }))
    const form = within(screen.getByRole('form', { name: 'Edit legacy' }))
    fireEvent.change(form.getByLabelText('Name'), { target: { value: 'old' } })
    fireEvent.click(form.getByRole('button', { name: 'Save' }))

    expect(await screen.findByText('old')).toBeTruthy()
    expect(save).toHaveBeenCalledWith('PUT', '/api/tags/2', { name: 'old', color: 'RED' })
    expect(screen.getByText('On 3 columns')).toBeTruthy()
    expect(document.activeElement).toBe(screen.getByRole('button', { name: 'Edit old' }))
  })

  it('returns focus to the Edit button after cancelling', () => {
    fireEvent.click(screen.getByRole('button', { name: 'Edit legacy' }))
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(document.activeElement).toBe(screen.getByRole('button', { name: 'Edit legacy' }))
  })

  it('shows why a name was refused and keeps what was typed', async () => {
    const detail = "A tag named 'legacy' already exists."
    save.mockResolvedValue(jsonResponse({ detail, code: 'CONFLICT' }, 409))

    const input = screen.getByLabelText<HTMLInputElement>('New tag', { selector: 'input' })
    fireEvent.change(input, { target: { value: 'legacy' } })
    fireEvent.click(screen.getByRole('button', { name: 'Create tag' }))

    expect((await screen.findByRole('alert')).textContent).toContain(detail)
    expect(input.value).toBe('legacy')
  })

  it('warns how many columns are affected before deleting', async () => {
    save.mockResolvedValue(new Response(null, { status: 204 }))

    fireEvent.click(screen.getByRole('button', { name: 'Delete legacy' }))
    const dialog = within(screen.getByRole('dialog'))
    expect(dialog.getByText(/removed from 3 columns/)).toBeTruthy()
    expect(save).not.toHaveBeenCalled()
    fireEvent.click(dialog.getByRole('button', { name: 'Delete tag' }))

    const confirmation = await screen.findByText('Deleted “legacy”.')
    expect(document.activeElement).toBe(confirmation)
    expect(screen.queryByText('legacy')).toBeNull()
    expect(save).toHaveBeenCalledWith('DELETE', '/api/tags/2', undefined)
    expect(screen.queryByRole('dialog')).toBeNull()
  })
})
