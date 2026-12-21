import { useCallback, useEffect, useState } from 'react'
import { get, messageOf } from './api'

/** Loads a list, and loads it again whenever the user comes back to this browser tab */
export function useList<T>(path: string) {
  const [items, setItems] = useState<T[]>()
  const [error, setError] = useState('')

  const reload = useCallback(async () => {
    try {
      setItems(await get<T[]>(path))
      setError('')
    } catch (e) {
      setError(messageOf(e))
    }
  }, [path])

  useEffect(() => {
    reload()
    window.addEventListener('focus', reload)
    return () => window.removeEventListener('focus', reload)
  }, [reload])

  return { items, error, reload }
}
