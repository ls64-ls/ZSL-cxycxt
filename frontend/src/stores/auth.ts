import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { login as loginApi } from '@/api/auth'
import { clearAuthStorage, getToken, setAuthStorage, USER_KEY } from '@/api/http'
import { ROLE_LABELS } from '@/utils/constants'
import type { LoginResult, UserInfo } from '@/types'

function readUser(): UserInfo | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    const parsed = JSON.parse(raw) as UserInfo
    if (!parsed || !Array.isArray(parsed.roles)) return null
    return parsed
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(getToken() ?? '')
  const user = ref<UserInfo | null>(readUser())

  const isLoggedIn = computed(() => Boolean(token.value))
  const roles = computed<string[]>(() => user.value?.roles ?? [])
  const displayName = computed(() => user.value?.realName || user.value?.username || '未登录')
  const roleNames = computed(() => roles.value.map((role) => ROLE_LABELS[role] ?? role).join(' / ') || '—')

  function hasRole(required?: string[]): boolean {
    if (!required || required.length === 0) return true
    return required.some((role) => roles.value.includes(role))
  }

  function applyAuth(result: LoginResult): void {
    token.value = result.token
    user.value = result.user
    setAuthStorage(result.token, result.user)
  }

  async function login(username: string, password: string): Promise<LoginResult> {
    const result = await loginApi({ username, password })
    applyAuth(result)
    return result
  }

  function logout(): void {
    token.value = ''
    user.value = null
    clearAuthStorage()
  }

  function restore(): void {
    token.value = getToken() ?? ''
    user.value = readUser()
  }

  return {
    token,
    user,
    isLoggedIn,
    roles,
    displayName,
    roleNames,
    hasRole,
    login,
    logout,
    restore
  }
})
