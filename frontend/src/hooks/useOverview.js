import { analyticsApi } from '../api/analytics'
import { useAsync } from './useAsync'

export function useOverview(days) {
  return useAsync(() => analyticsApi.overview(days), [days])
}
