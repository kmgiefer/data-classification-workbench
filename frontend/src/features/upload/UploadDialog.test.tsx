import { fireEvent, render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { dataset, jsonResponse } from '../../test/fixtures'
import { UploadDialog } from './UploadDialog'

const csv = new File(['id\n1\n'], 'people.csv', { type: 'text/csv' })

describe('UploadDialog', () => {
  const fetch = vi.fn<typeof globalThis.fetch>()
  const onUploaded = vi.fn()
  const onClose = vi.fn()

  beforeEach(() => {
    vi.resetAllMocks()
    vi.stubGlobal('fetch', fetch)
    render(<UploadDialog onClose={onClose} onUploaded={onUploaded} />)
  })

  const choose = (file: File) =>
    fireEvent.change(screen.getByLabelText(/csv file/i, { selector: 'input[type=file]' }), {
      target: { files: [file] },
    })
  const uploadButton = () => screen.getByRole<HTMLButtonElement>('button', { name: 'Upload' })

  it('needs a file first', () => {
    expect(uploadButton().disabled).toBe(true)
  })

  it('sends the file and its details, then reports the new dataset', async () => {
    fetch.mockResolvedValue(jsonResponse(dataset(), 201))

    choose(csv)
    fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Customers' } })
    fireEvent.click(uploadButton())

    await vi.waitFor(() => expect(onUploaded).toHaveBeenCalledWith(dataset()))
    const [path, init] = fetch.mock.calls[0]
    const form = init?.body as FormData
    expect(path).toBe('/api/datasets')
    expect(form.get('file')).toMatchObject({ name: 'people.csv' })
    expect(form.get('name')).toBe('Customers')
  })

  it('cannot be submitted twice or dismissed while uploading', async () => {
    fetch.mockReturnValue(new Promise(() => {}))

    choose(csv)
    fireEvent.click(uploadButton())

    const busy = await screen.findByRole<HTMLButtonElement>('button', { name: 'Uploading…' })
    expect(busy.disabled).toBe(true)
    // fireEvent returns false when the event's default action was prevented.
    expect(fireEvent(screen.getByRole('dialog'), new Event('cancel', { cancelable: true }))).toBe(false)
  })

  it('shows which lines are wrong and allows another try', async () => {
    fetch.mockResolvedValue(
      jsonResponse(
        {
          detail: 'The file could not be read as CSV.',
          code: 'CSV_MALFORMED',
          errors: [{ line: 3, message: 'Expected 4 columns but found 3' }],
        },
        422,
      ),
    )

    choose(csv)
    fireEvent.click(uploadButton())

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toContain('The file could not be read as CSV.')
    expect(alert.textContent).toContain('Line 3: Expected 4 columns but found 3')
    expect(uploadButton().disabled).toBe(false)
    expect(onUploaded).not.toHaveBeenCalled()
  })

  it('refuses a file over 10 MB without sending it', () => {
    choose(new File([new Uint8Array(10 * 1024 * 1024 + 1)], 'big.csv'))

    expect(screen.getByRole('alert').textContent).toContain('The limit is 10 MB.')
    expect(uploadButton().disabled).toBe(true)
    expect(fetch).not.toHaveBeenCalled()
  })

  it('closes on cancel', () => {
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(onClose).toHaveBeenCalledOnce()
  })
})
