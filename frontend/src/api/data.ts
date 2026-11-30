import { apiGet, apiPost } from './http'
import type {
  DashboardInsight,
  ExtractionProgress,
  FieldMappingResult,
  ImportTask,
  JobSample,
  JobStats,
  JobTrace,
  NameValue,
  PageResult,
  QualityReport,
  ReportTask
} from '@/types'

export interface JobQuery {
  page?: number
  size?: number
  keyword?: string
  region?: string
  city?: string
  skill?: string
  minSalary?: number
  maxSalary?: number
}

export interface DashboardQuery {
  region?: string
  start?: string
  end?: string
}

export function fetchJobStats(params: DashboardQuery = {}): Promise<JobStats> {
  return apiGet<JobStats>('/data/jobs/stats', params as Record<string, unknown>)
}

export function fetchDashboardInsight(params: DashboardQuery = {}): Promise<DashboardInsight> {
  return apiGet<DashboardInsight>('/data/jobs/insights', params as Record<string, unknown>)
}

export function fetchLatestUpdatedAt(): Promise<string> {
  return apiGet<string>('/data/jobs/updated-at')
}

export function fetchSkillHeat(limit = 30): Promise<NameValue[]> {
  return apiGet<NameValue[]>('/data/jobs/skills/heat', { limit })
}

export function fetchExtractionProgress(): Promise<ExtractionProgress> {
  return apiGet<ExtractionProgress>('/data/jobs/extraction-progress')
}

export function fetchJobs(params: JobQuery): Promise<PageResult<JobSample>> {
  return apiGet<PageResult<JobSample>>('/data/jobs', params as Record<string, unknown>)
}

export interface SemanticSearchParams {
  query: string
  region?: string
  size?: number
}

/**
 * 语义检索（AC-AI-03）：后端按向量相似度返回前 N 条，不支持分页。
 */
export async function semanticSearchJobs(params: SemanticSearchParams): Promise<PageResult<JobSample>> {
  const take = params.size ?? 20
  const raw = await apiPost<{ total?: number; list?: JobSample[] }>('/data/jobs/semantic-search', {
    query: params.query,
    region: params.region,
    size: take
  })
  const records = raw?.list ?? []
  return { records, total: records.length, current: 1, size: take }
}

interface JobDetailRaw {
  job?: JobSample
  traces?: JobTrace[]
  skills?: string[]
}

export async function fetchJobDetail(id: number | string): Promise<JobSample> {
  const raw = await apiGet<JobSample & JobDetailRaw>(`/data/jobs/${id}`)
  if (raw && 'job' in raw && raw.job) {
    return { ...raw.job, traces: raw.traces ?? [], skills: raw.skills ?? [] }
  }
  return raw
}

export async function fetchJobTrace(id: number | string): Promise<JobTrace[]> {
  const raw = await apiGet<JobTrace[] | { traces?: JobTrace[] }>(`/data/jobs/${id}/trace`)
  return Array.isArray(raw) ? raw : raw?.traces ?? []
}

export function importJobs(file: File): Promise<{ taskId: string }> {
  const form = new FormData()
  form.append('file', file)
  return apiPost<{ taskId: string }>('/data/import/jobs', form, { timeout: 60000 })
}

export function fetchImportTask(taskId: string): Promise<ImportTask> {
  return apiGet<ImportTask>(`/data/import/tasks/${taskId}`)
}

export function previewImportMapping(file: File): Promise<FieldMappingResult> {
  const form = new FormData()
  form.append('file', file)
  return apiPost<FieldMappingResult>('/data/import/mapping', form, { timeout: 60000 })
}

export function fetchImportTasks(page = 1, size = 10): Promise<PageResult<ImportTask>> {
  return apiGet<PageResult<ImportTask>>('/data/import/tasks', { page, size })
}

export async function fetchQualityReport(taskId: string): Promise<QualityReport> {
  const raw = await apiGet<{
    task?: { taskId?: string; total?: number; success?: number; failed?: number }
    issueCounts?: { issueType: string; count: number }[]
    recentIssues?: { jobId?: number; issueType?: string; detail?: string }[]
  }>('/data/quality/report', { taskId })
  const counts = raw.issueCounts ?? []
  return {
    taskId: raw.task?.taskId ?? taskId,
    total: raw.task?.total ?? 0,
    checked: raw.task?.total ?? 0,
    issueCount: counts.reduce((sum, item) => sum + Number(item.count || 0), 0),
    summary: counts.reduce<Record<string, number>>((acc, item) => {
      acc[item.issueType] = Number(item.count || 0)
      return acc
    }, {}),
    issues: (raw.recentIssues ?? []).map((item) => ({
      row: item.jobId,
      level: item.issueType,
      reason: item.detail
    }))
  }
}

export function reindexJobs(): Promise<unknown> {
  return apiPost<unknown>('/data/jobs/reindex')
}

export function fetchReportTasks(page = 1, size = 10): Promise<PageResult<ReportTask>> {
  return apiGet<PageResult<ReportTask>>('/data/reports/tasks', { page, size })
}

export function fetchReportTask(taskId: string): Promise<ReportTask> {
  return apiGet<ReportTask>(`/data/reports/async/${taskId}`)
}

export function submitReportTask(format: 'docx' | 'pdf' | 'excel', year: number): Promise<ReportTask> {
  return apiPost<ReportTask>(`/data/reports/async?format=${format}&year=${year}`)
}
