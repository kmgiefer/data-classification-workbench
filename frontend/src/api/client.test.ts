import { describe, expect, it, vi } from 'vitest'

import { jsonResponse } from '../test/fixtures'
import { request } from './client'

describe('request', () => {
  it('returns the parsed body', async () => {
    vi.stubGlobal('fetch', async () => jsonResponse({ id: 5 }))

    expect(await request('/api/datasets/5')).toEqual({ id: 5 })
  })

  it('turns Problem Details into an ApiError', async () => {
    const problems = [{ line: 3, message: 'Expected 4 columns but found 3' }]
    vi.stubGlobal('fetch', async () =>
      jsonResponse({ detail: 'Not CSV.', code: 'CSV_MALFORMED', errors: problems }, 422),
    )

    await expect(request('/api/datasets')).rejects.toMatchObject({
      message: 'Not CSV.',
      status: 422,
      code: 'CSV_MALFORMED',
      problems,
    })
  })

  it('explains an error page that did not come from the API', async () => {
    vi.stubGlobal('fetch', async () => new Response('<h1>Bad Gateway</h1>', { status: 502 }))

    await expect(request('/api/datasets')).rejects.toMatchObject({
      status: 502,
      code: 'UNREACHABLE',
    })
  })

  it('explains a failed connection', async () => {
    vi.stubGlobal('fetch', async () => {
      throw new TypeError('Failed to fetch')
    })

    await expect(request('/api/datasets')).rejects.toMatchObject({
      code: 'UNREACHABLE',
      message: expect.stringContaining('not responding'),
    })
  })
})
