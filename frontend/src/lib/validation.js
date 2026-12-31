import { number, string } from 'yup'

/** People type spaces and dashes; the server wants +919876543210. */
export const phone = () =>
  string()
    .transform((value) => value?.replace(/[\s()-]/g, ''))
    .matches(/^(\+[1-9][0-9]{7,14})?$/, 'Start with the country code, e.g. +91 98765 43210')

/** Airlines print names in Latin letters only, as in the machine-readable part of a passport. */
export const ticketName = (what) =>
  string()
    .trim()
    .required(`Enter the ${what}`)
    .max(50, 'At most 50 characters')
    .matches(/^[A-Za-z][A-Za-z .'-]*$/, 'Use the letters A to Z, as in the passport')

/** A number typed into a text box. An empty box is no number at all, not a wrong one. */
const typed = (message) =>
  number()
    .transform((value, original) => (String(original).trim() === '' ? undefined : value))
    .typeError(message)

export const whole = (message = 'Enter a whole number') => typed(message).integer(message)

/** Money: 0 or more, with at most two decimals. */
export const amount = () =>
  typed('Enter an amount')
    .min(0, 'Not below 0')
    .test('cents', 'At most two decimals', (value) => value === undefined || Number.isInteger(Math.round(value * 1e4) / 100))
