import type { ComponentProps } from 'react'

import styles from './Button.module.css'

type Props = ComponentProps<'button'> & { variant?: 'primary' | 'secondary' | 'danger' }

/**
 * Marks itself disabled for assistive technology and ignores clicks, but does not use the native
 * `disabled` attribute. That would drop keyboard focus whenever a button pauses during a save.
 */
export function Button({
  variant = 'secondary',
  type = 'button',
  disabled = false,
  onClick,
  ...props
}: Props) {
  return (
    <button
      {...props}
      type={type}
      aria-disabled={disabled || undefined}
      // Preventing the click also stops a submit button from sending its form.
      onClick={disabled ? (event) => event.preventDefault() : onClick}
      className={`${styles.button} ${styles[variant]}`}
    />
  )
}
