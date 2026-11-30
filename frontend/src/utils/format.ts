import dayjs from 'dayjs'

export function formatNumber(value?: number | null): string {
  if (value === null || value === undefined || Number.isNaN(value)) return '—'
  return Number(value).toLocaleString('zh-CN')
}

export function formatSalary(min?: number | null, max?: number | null): string {
  if ((min === null || min === undefined) && (max === null || max === undefined)) return '面议'
  if (min !== undefined && min !== null && max !== undefined && max !== null) {
    return `${min}K - ${max}K`
  }
  if (min !== undefined && min !== null) return `${min}K 起`
  return `最高 ${max}K`
}

export function formatDateTime(value?: string | null): string {
  if (!value) return '—'
  const d = dayjs(value)
  return d.isValid() ? d.format('YYYY-MM-DD HH:mm') : value
}

export function formatDate(value?: string | null): string {
  if (!value) return '—'
  const d = dayjs(value)
  return d.isValid() ? d.format('YYYY-MM-DD') : value
}

export function splitTags(value?: string[] | string | null, limit?: number): string[] {
  if (!value) return []
  let tags: string[] = []
  if (Array.isArray(value)) {
    tags = value.map((item) => String(item).trim()).filter(Boolean)
  } else {
    tags = String(value)
      .split(/[,，、;；|/\s]+/)
      .map((item) => item.trim())
      .filter(Boolean)
  }
  return limit ? tags.slice(0, limit) : tags
}

export function percent(part?: number, total?: number): number {
  if (!total || total <= 0) return 0
  return Math.min(100, Math.round(((part ?? 0) / total) * 100))
}

export function currentYear(): number {
  return new Date().getFullYear()
}
