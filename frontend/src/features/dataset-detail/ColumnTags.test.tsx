import { fireEvent, render, screen, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import type { TagUsage } from '../../api/types'
import { column, jsonResponse } from '../../test/fixtures'
import { ColumnTags } from './ColumnTags'

const gdpr: TagUsage = { id: 1, name: 'gdpr', color: 'BLUE', columnCount: 1 }
const legacy: TagUsage = { id: 2, name: 'legacy', color: 'RED', columnCount: 0 }

describe('ColumnTags', () => {
  const save = vi.fn<(path: string, body: unknown) => Promise<Response>>()
  const onChange = vi.fn()

  beforeEach(async () => {
    vi.resetAllMocks()
    vi.stubGlobal('fetch', async (path: string, init?: RequestInit) =>
      init?.method ? save(path, JSON.parse(init.body as string)) : jsonResponse([gdpr, legacy]),
    )
    render(<ColumnTags column={column({ tags: [gdpr] })} onChange={onChange} />)
    fireEvent.click(screen.getByRole('button', { name: 'Edit tags on email' }))
    await screen.findByRole('checkbox', { name: 'legacy' })
  })

  const checkbox = (name: string) => screen.getByRole<HTMLInputElement>('checkbox', { name })
  const apply = () => fireEvent.click(screen.getByRole('button', { name: 'Apply tags' }))

  it('starts from the current tags and saves the whole new set', async () => {
    const changed = column({ tags: [legacy] })
    save.mockResolvedValue(jsonResponse(changed))
    expect([checkbox('gdpr').checked, checkbox('legacy').checked]).toEqual([true, false])

    fireEvent.click(checkbox('gdpr'))
    fireEvent.click(checkbox('legacy'))
    apply()

    await vi.waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
    expect(save).toHaveBeenCalledWith('/api/columns/11/tags', { tagIds: [2] })
    expect(onChange).toHaveBeenCalledWith(changed)
  })

  it('selects a tag that was just created', async () => {
    save.mockResolvedValue(jsonResponse({ id: 3, name: 'new', color: 'BLUE' }, 201))

    fireEvent.change(screen.getByLabelText('New tag', { selector: 'input' }), { target: { value: 'new' } })
    fireEvent.click(screen.getByRole('button', { name: 'Create tag' }))

    expect((await screen.findByRole<HTMLInputElement>('checkbox', { name: 'new' })).checked).toBe(true)
  })

  it('keeps focus in the dialog when loading tags again', async () => {
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    vi.stubGlobal('fetch', async () => new Response('', { status: 502 }))
    fireEvent.click(screen.getByRole('button', { name: 'Edit tags on email' }))

    fireEvent.click(await screen.findByRole('button', { name: 'Try again' }))

    expect(document.activeElement).toBe(screen.getByRole('dialog'))
  })

  it('stays open and explains when saving fails', async () => {
    save.mockResolvedValue(new Response('', { status: 502 }))

    apply()

    const alert = await within(screen.getByRole('dialog')).findByRole('alert')
    expect(alert.textContent).toContain('not responding')
    expect(onChange).not.toHaveBeenCalled()
  })
})
