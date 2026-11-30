import { apiGet, apiPost } from './http'
import type { AdjustmentItem, AdjustmentPlan } from '@/types'

export function fetchAdjustmentPlan(regenerate = false): Promise<AdjustmentPlan> {
  return apiGet<AdjustmentPlan>('/curriculum/adjustments/plan', regenerate ? { regenerate: true } : undefined)
}

export function adoptAdjustment(id: number): Promise<AdjustmentItem> {
  return apiPost<AdjustmentItem>(`/curriculum/adjustments/${id}/adopt`)
}
