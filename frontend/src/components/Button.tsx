import type { ComponentProps } from 'react'

import styles from './Button.module.css'

type Props = ComponentProps<'button'> & { variant?: 'primary' | 'secondary' | 'danger' }

export function Button({ variant = 'secondary', type = 'button', ...props }: Props) {
  return <button {...props} type={type} className={`${styles.button} ${styles[variant]}`} />
}
