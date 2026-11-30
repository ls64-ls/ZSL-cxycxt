import { apiGet, apiPost, apiPut } from './http'
import type { AuditLog, PageResult, SysUser } from '@/types'

export function fetchUsers(page = 1, size = 10): Promise<PageResult<SysUser>> {
  return apiGet<PageResult<SysUser>>('/users', { page, size })
}

export function createUser(payload: {
  username: string
  password: string
  realName: string
  email?: string
  roleCodes: string[]
}): Promise<SysUser> {
  return apiPost<SysUser>('/users', payload)
}

export function updateUserStatus(id: number, status: 0 | 1): Promise<unknown> {
  return apiPut<unknown>(`/users/${id}/status`, undefined, { params: { status } })
}

export function fetchAuditLogs(params: {
  page?: number
  size?: number
  username?: string
}): Promise<PageResult<AuditLog>> {
  const query: Record<string, unknown> = { page: params.page ?? 1, size: params.size ?? 10 }
  if (params.username) query.username = params.username
  return apiGet<PageResult<AuditLog>>('/audit/logs', query)
}
