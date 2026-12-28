import { fireEvent, render, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'

import { Button } from './Button'

it('keeps focus but does nothing while disabled', () => {
  const onClick = vi.fn()
  const onSubmit = vi.fn((event: Event) => event.preventDefault())
  const form = (disabled: boolean) => (
    <form ref={(element) => element?.addEventListener('submit', onSubmit)}>
      <Button type="submit" disabled={disabled} onClick={onClick}>
        Save
      </Button>
    </form>
  )
  const { rerender } = render(form(false))
  const button = screen.getByRole('button', { name: 'Save' })
  button.focus()

  rerender(form(true))
  fireEvent.click(button)

  expect(document.activeElement).toBe(button)
  expect(button.ariaDisabled).toBe('true')
  expect(onClick).not.toHaveBeenCalled()
  expect(onSubmit).not.toHaveBeenCalled()
})
