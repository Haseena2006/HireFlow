import { useCallback, useEffect, useRef, useState } from 'react'
import { errorMessage } from '../lib/errors'

/**
 * Run an async loader whenever `deps` change. Ignores stale responses.
 * Returns { data, loading, error, reload, setData }.
 */
export function useAsync(loader, deps = []) {
  const [state, setState] = useState({ data: null, loading: true, error: null })
  const seq = useRef(0)

  const run = useCallback(() => {
    const id = ++seq.current
    setState((s) => ({ ...s, loading: true, error: null }))
    return Promise.resolve()
      .then(loader)
      .then((data) => { if (id === seq.current) setState({ data, loading: false, error: null }) })
      .catch((err) => { if (id === seq.current) setState((s) => ({ data: s.data, loading: false, error: errorMessage(err) })) })
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)

  useEffect(() => { run() }, [run])

  const setData = useCallback((updater) =>
    setState((s) => ({ ...s, data: typeof updater === 'function' ? updater(s.data) : updater })), [])

  return { ...state, reload: run, setData }
}
