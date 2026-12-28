import { clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'

/** Joins class names; a later class wins over an earlier one for the same property. */
export const cn = (...classes) => twMerge(clsx(classes))
