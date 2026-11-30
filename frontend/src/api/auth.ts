import { apiPost } from './http'
import type { LoginResult } from '@/types'

export function login(payload: { username: string; password: string }): Promise<LoginResult> {
  return apiPost<LoginResult>('/auth/login', payload)
}
