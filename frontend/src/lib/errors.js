/** One sentence for the person using the app, whatever went wrong. */
export function errorMessage(error) {
  if (!error) {
    return ''
  }
  if (error.status === 'FETCH_ERROR' || error.status === 'TIMEOUT_ERROR') {
    return 'SkyRoute cannot be reached right now. Check your connection and try again.'
  }
  return error.data?.message ?? 'Something went wrong. Please try again.'
}

/** Messages of the server for single form fields, e.g. { iataCode: '…' }. */
export const fieldErrors = (error) => error?.data?.fieldErrors ?? {}
