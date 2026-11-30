import { apiDelete, apiGet, apiPost, apiPut } from './http'
import type {
  CompanyClassifyResult,
  ExtractionRecord,
  ExtractionResult,
  ForecastHistoryItem,
  ForecastResult,
  LlmModel,
  LlmModelPayload,
  PageResult
} from '@/types'

export function extractJobDescription(jobDescription: string): Promise<ExtractionResult> {
  return apiPost<ExtractionResult>('/ai/extract', { jobDescription })
}

export function fetchForecast(region: string, months: number): Promise<ForecastResult> {
  return apiGet<ForecastResult>('/ai/forecast', { region, months }, { silent: true })
}

export function fetchForecastHistory(region?: string): Promise<ForecastHistoryItem[]> {
  return apiGet<ForecastHistoryItem[]>('/ai/forecast/history', region ? { region } : undefined)
}

export function fetchExtractions(page = 1, size = 10): Promise<PageResult<ExtractionRecord>> {
  return apiGet<PageResult<ExtractionRecord>>('/ai/extractions', { page, size })
}

export function fetchLlmModels(): Promise<LlmModel[]> {
  return apiGet<LlmModel[]>('/ai/llm/models', undefined, { silent: true })
}

export function createLlmModel(payload: LlmModelPayload): Promise<LlmModel> {
  return apiPost<LlmModel>('/ai/llm/models', payload)
}

export function updateLlmModel(id: number, payload: LlmModelPayload): Promise<LlmModel> {
  return apiPut<LlmModel>(`/ai/llm/models/${id}`, payload)
}

export function deleteLlmModel(id: number): Promise<void> {
  return apiDelete<void>(`/ai/llm/models/${id}`)
}

export function activateLlmModel(id: number): Promise<LlmModel> {
  return apiPost<LlmModel>(`/ai/llm/models/${id}/activate`)
}

export function classifyCompanies(
  companies: { id: string; companyName: string }[]
): Promise<CompanyClassifyResult> {
  return apiPost<CompanyClassifyResult>('/ai/assist/companies/classify', { companies }, { silent: true })
}
