import { string } from 'yup'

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
