import { apiDelete, apiGet, apiPost, apiPut, downloadFile } from './http'
import type {
  AdviceItem,
  Course,
  CurriculumStats,
  KnowledgePoint,
  PageResult,
  ProjectCase
} from '@/types'

export function fetchCurriculumStats(): Promise<CurriculumStats> {
  return apiGet<CurriculumStats>('/curriculum/stats')
}

export function fetchCourses(): Promise<Course[]> {
  return apiGet<Course[]>('/curriculum/courses/all')
}

export function createCourse(payload: Partial<Course>): Promise<Course> {
  return apiPost<Course>('/curriculum/courses', payload)
}

export function updateCourse(id: number, payload: Partial<Course>): Promise<Course> {
  return apiPut<Course>(`/curriculum/courses/${id}`, payload)
}

export function deleteCourse(id: number): Promise<unknown> {
  return apiDelete<unknown>(`/curriculum/courses/${id}`)
}

export function fetchCoursePoints(courseId: number): Promise<KnowledgePoint[]> {
  return apiGet<KnowledgePoint[]>(`/curriculum/courses/${courseId}/points`)
}

export function bindCoursePoints(courseId: number, pointIds: number[]): Promise<KnowledgePoint[]> {
  return apiPost<KnowledgePoint[]>(`/curriculum/courses/${courseId}/points`, { pointIds })
}

export function fetchKnowledgePoints(): Promise<KnowledgePoint[]> {
  return apiGet<KnowledgePoint[]>('/curriculum/knowledge-points')
}

export function createKnowledgePoint(payload: Partial<KnowledgePoint>): Promise<KnowledgePoint> {
  return apiPost<KnowledgePoint>('/curriculum/knowledge-points', payload)
}

export function updateKnowledgePoint(id: number, payload: Partial<KnowledgePoint>): Promise<KnowledgePoint> {
  return apiPut<KnowledgePoint>(`/curriculum/knowledge-points/${id}`, payload)
}

export function deleteKnowledgePoint(id: number): Promise<unknown> {
  return apiDelete<unknown>(`/curriculum/knowledge-points/${id}`)
}

export function fetchProjectCases(courseId?: number): Promise<ProjectCase[]> {
  return apiGet<ProjectCase[]>('/curriculum/project-cases', courseId ? { courseId } : undefined)
}

export function createProjectCase(payload: Partial<ProjectCase>): Promise<ProjectCase> {
  return apiPost<ProjectCase>('/curriculum/project-cases', payload)
}

export function updateProjectCase(id: number, payload: Partial<ProjectCase>): Promise<ProjectCase> {
  return apiPut<ProjectCase>(`/curriculum/project-cases/${id}`, payload)
}

export function deleteProjectCase(id: number): Promise<unknown> {
  return apiDelete<unknown>(`/curriculum/project-cases/${id}`)
}

export function fetchAdvice(params: { page?: number; size?: number; status?: string }): Promise<PageResult<AdviceItem>> {
  const query: Record<string, unknown> = { page: params.page ?? 1, size: params.size ?? 10 }
  if (params.status) query.status = params.status
  return apiGet<PageResult<AdviceItem>>('/curriculum/advice', query)
}

export function createAdvice(payload: { title: string; content: string }): Promise<AdviceItem> {
  return apiPost<AdviceItem>('/curriculum/advice', payload)
}

export function approveAdvice(
  id: number,
  payload: { decision: 'APPROVED' | 'REJECTED'; comment: string }
): Promise<unknown> {
  return apiPost<unknown>(`/curriculum/advice/${id}/approve`, payload)
}

export function exportAdviceReport(format: 'docx' | 'pdf'): Promise<void> {
  const fileName = format === 'pdf' ? '专业调整建议报告.pdf' : '专业调整建议报告.docx'
  return downloadFile('/curriculum/advice/export', { format }, fileName)
}
