import axios, { type AxiosError, type AxiosRequestConfig, type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'

export const API_BASE = '/api/v1'

export const TOKEN_KEY = 'token'
export const USER_KEY = 'user'

export interface ApiEnvelope<T = unknown> {
  code: number
  message?: string
  data: T
}

export interface RequestConfig extends AxiosRequestConfig {
  /** 不弹出全局错误提示（由页面自行处理） */
  silent?: boolean
}

export class ApiError extends Error {
  status: number

  constructor(message: string, status = 0) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setAuthStorage(token: string, user: unknown): void {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function clearAuthStorage(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

const http = axios.create({
  baseURL: API_BASE,
  timeout: 30000
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

function redirectToLogin(): void {
  clearAuthStorage()
  if (window.location.pathname !== '/login') {
    const redirect = encodeURIComponent(window.location.pathname + window.location.search)
    window.location.replace(`/login?redirect=${redirect}`)
  }
}

http.interceptors.response.use(
  (response: AxiosResponse) => {
    const payload = response.data
    if (payload instanceof Blob) return payload
    if (payload && typeof payload === 'object' && 'code' in payload) {
      const body = payload as ApiEnvelope
      if (body.code === 200) return body.data
      ElMessage.error(body.message || '请求处理失败')
      return Promise.reject(new ApiError(body.message || '请求处理失败', body.code))
    }
    return payload
  },
  (error: AxiosError<ApiEnvelope>) => {
    const status = error.response?.status ?? 0
    const config = error.config as RequestConfig | undefined
    const body = error.response?.data
    let message = status ? `请求失败（${status}）` : '网络异常，请检查后端服务是否已启动'
    if (body && typeof body === 'object' && body.message) {
      message = body.message
    } else if (status === 401) {
      message = '登录状态已失效，请重新登录'
    } else if (status === 403) {
      message = '当前账号无权访问该资源'
    }

    if (status === 401) {
      if (!config?.silent) ElMessage.error(message)
      redirectToLogin()
      return Promise.reject(new ApiError(message, status))
    }

    if (!config?.silent) ElMessage.error(message)
    return Promise.reject(new ApiError(message, status))
  }
)

export function apiGet<T>(url: string, params?: Record<string, unknown>, config?: RequestConfig): Promise<T> {
  return http.get(url, { params, ...config }) as unknown as Promise<T>
}

export function apiPost<T>(url: string, data?: unknown, config?: RequestConfig): Promise<T> {
  return http.post(url, data, config) as unknown as Promise<T>
}

export function apiPut<T>(url: string, data?: unknown, config?: RequestConfig): Promise<T> {
  return http.put(url, data, config) as unknown as Promise<T>
}

export function apiDelete<T>(url: string, config?: RequestConfig): Promise<T> {
  return http.delete(url, config) as unknown as Promise<T>
}

function parseFileName(disposition?: string): string | undefined {
  if (!disposition) return undefined
  const utf8 = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  if (utf8?.[1]) {
    try {
      return decodeURIComponent(utf8[1].trim())
    } catch {
      return utf8[1].trim()
    }
  }
  const plain = /filename="?([^";]+)"?/i.exec(disposition)
  return plain?.[1]?.trim()
}

function saveBlob(blob: Blob, fileName: string): void {
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

/** 以 blob 方式下载文件，并尽量保留后端 Content-Disposition 中的文件名 */
export async function downloadFile(
  url: string,
  params: Record<string, unknown> | undefined,
  fallbackName: string
): Promise<void> {
  const token = getToken()
  try {
    const response = await axios.get<Blob>(`${API_BASE}${url}`, {
      params,
      responseType: 'blob',
      timeout: 60000,
      headers: token ? { Authorization: `Bearer ${token}` } : undefined
    })
    const blob = response.data
    const contentType = String(response.headers['content-type'] ?? '')
    if (blob.type.includes('application/json') || contentType.includes('application/json')) {
      const text = await blob.text()
      let message = '文件导出失败'
      try {
        const body = JSON.parse(text) as ApiEnvelope
        message = body.message || message
      } catch {
        /* ignore parse error */
      }
      ElMessage.error(message)
      throw new ApiError(message)
    }
    const fileName = parseFileName(response.headers['content-disposition']) || fallbackName
    saveBlob(blob, fileName)
  } catch (error) {
    if (error instanceof ApiError) throw error
    const err = error as AxiosError
    if (err.response?.status === 401) {
      redirectToLogin()
    }
    const message = err.response?.status
      ? `文件导出失败（${err.response.status}）`
      : '文件导出失败，请稍后重试'
    ElMessage.error(message)
    throw new ApiError(message, err.response?.status ?? 0)
  }
}
