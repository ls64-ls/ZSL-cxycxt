export const ROLE_LABELS: Record<string, string> = {
  SYS_ADMIN: '系统管理员',
  SEC_ADMIN: '安全管理员',
  AUDITOR: '审计员',
  MAJOR_LEADER: '专业负责人',
  TEACHER: '教师',
  ANALYST: '数据分析员'
}

export const REGION_OPTIONS = ['江苏', '浙江', '上海', '安徽']

export const REGION_FILTER_OPTIONS = ['全部', ...REGION_OPTIONS]

export const SYSTEM_ROLES = ['SYS_ADMIN', 'AUDITOR', 'SEC_ADMIN']

export const MANAGE_CURRICULUM_ROLES = ['MAJOR_LEADER', 'SYS_ADMIN']

export const STATUS_LABELS: Record<string, string> = {
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已驳回'
}

export const TASK_STATUS_LABELS: Record<string, string> = {
  PENDING: '排队中',
  RUNNING: '处理中',
  DONE: '已完成',
  FAILED: '失败'
}

export const CHART_COLORS = ['#1e88e5', '#12b5a5', '#6366f1', '#f59e0b', '#ef6c6c', '#0ea5e9', '#8b5cf6', '#14b8a6', '#f472b6', '#64748b']
