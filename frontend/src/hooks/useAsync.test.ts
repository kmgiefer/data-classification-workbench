import { act, renderHook, waitFor } from '@testing-library/react'
import { expect, it, vi } from 'vitest'

import { ApiError } from '../api/client'
import { useAsync } from './useAsync'

it('ignores a slow response after the request has changed', async () => {
  let finishFirst: (value: string) => void = () => {}
  const first = () => new Promise<string>((resolve) => (finishFirst = resolve))
  const second = async () => 'second'

  const { result, rerender } = renderHook(({ load }) => useAsync(load), {
    initialProps: { load: first },
  })
  rerender({ load: second })
  await waitFor(() => expect(result.current).toMatchObject({ status: 'ready', data: 'second' }))
  await act(async () => finishFirst('first'))

  expect(result.current).toMatchObject({ status: 'ready', data: 'second' })
})

it('changes loaded data in place', async () => {
  const load = async () => 1

  const { result } = renderHook(() => useAsync(load))
  await waitFor(() => expect(result.current.status).toBe('ready'))
  act(() => result.current.update((value) => value + 1))

  expect(result.current).toMatchObject({ status: 'ready', data: 2 })
})

it('can try again after an error', async () => {
  const load = vi
    .fn<() => Promise<string>>()
    .mockRejectedValueOnce(new ApiError('Down', 0, 'UNREACHABLE'))
    .mockResolvedValue('up')

  const { result } = renderHook(() => useAsync(load))
  await waitFor(() => expect(result.current.status).toBe('error'))
  act(() => result.current.reload())

  expect(result.current.status).toBe('loading')
  await waitFor(() => expect(result.current).toMatchObject({ status: 'ready', data: 'up' }))
})
