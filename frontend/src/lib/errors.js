/** Extract a readable message from an Axios error shaped like the backend ErrorResponse. */
export function errorMessage(err, fallback = 'Something went wrong. Try again.') {
  const data = err?.response?.data
  if (data?.message) return data.message
  if (err?.response?.status === 413) return 'The file is too large.'
  if (err?.code === 'ERR_NETWORK') return 'Cannot reach the server. Check your connection.'
  return fallback
}

/** Apply backend `fieldErrors` to a react-hook-form instance. Returns true if any were applied. */
export function applyFieldErrors(err, setError) {
  const fe = err?.response?.data?.fieldErrors
  if (!fe || typeof fe !== 'object') return false
  const keys = Object.keys(fe)
  keys.forEach((k) => setError(k, { type: 'server', message: fe[k] }))
  return keys.length > 0
}
