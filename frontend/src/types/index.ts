export interface UserInfo {
  id: number
  username: string
  realName?: string
  roles: string[]
}

export interface LoginResult {
  token: string
  user: UserInfo
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface NameValue {
  name: string
  value: number
}

export interface NameCount {
  name: string
  count: number
}

export interface TrendPoint {
  month: string
  count: number
}

export interface JobStats {
  totalCount: number
  companyCount: number
  salaryAvg: number
  trend: TrendPoint[]
  topSkills: NameCount[]
  salaryDistribution: NameCount[]
  regionDistribution: NameCount[]
  topCompanies: NameCount[]
  topJobs: NameCount[]
}

export interface JobSample {
  id: number
  jobTitle?: string
  companyName?: string
  region?: string
  city?: string
  salaryMin?: number
  salaryMax?: number
  salaryUnit?: string
  education?: string
  experience?: string
  headcount?: number | string
  skillsRequired?: string
  skills?: string[]
  description?: string
  sourceUrl?: string
  channel?: string
  sourceChannel?: string
  traces?: JobTrace[]
  collectedAt?: string
  createdAt?: string
  dataStatus?: number
  updatedAt?: string
}

export interface JobTrace {
  jobId?: number
  originalUrl?: string
  sourceUrl?: string
  channel?: string
  collectedAt?: string
  traceTime?: string
}

export interface ImportErrorItem {
  row?: number
  reason: string
  field?: string
  message?: string
}

export interface ImportTask {
  taskId: string
  fileName?: string
  status: string
  total: number
  success: number
  failed: number
  errors?: ImportErrorItem[]
  message?: string
  createdAt?: string
  finishedAt?: string
}

export interface QualityIssue {
  row?: number
  field?: string
  reason?: string
  message?: string
  level?: string
  value?: string
}

export interface QualityReport {
  taskId?: string
  total?: number
  checked?: number
  issueCount?: number
  issues?: QualityIssue[]
  summary?: Record<string, number>
  [key: string]: unknown
}

export interface ExtractionProgress {
  total: number
  done: number
  pending: number
  percent: number
}

export interface FieldMappingItem {
  mappingField: string
  fieldKey?: string | null
  fieldValue?: string | null
  matchType: string
  level: string
  status: string
}

export interface FieldMappingResult {
  provider: string
  model: string
  fallback: boolean
  note?: string
  items: FieldMappingItem[]
}

export interface CompanyClassifyItem {
  id: string
  companyName: string
  aiFlag: number
}

export interface CompanyClassifyResult {
  provider: string
  model: string
  fallback: boolean
  note?: string
  items: CompanyClassifyItem[]
}

export interface ExtractionResult {
  skills: string[]
  tools: string[]
  abilities: string[]
  modelName?: string
  model?: string
}

export interface ExtractionRecord {
  id: number
  jobId?: number
  skills?: string[] | string
  tools?: string[] | string
  abilities?: string[] | string
  modelName?: string
  createdAt?: string
}

export interface LlmModel {
  id: number
  modelName: string
  modelCode: string
  provider?: string
  accessType?: string
  baseUrl?: string
  status: number
  isCurrent: number
  remark?: string
  apiKeyConfigured?: boolean
  callCount?: number
  createdAt?: string
  updatedAt?: string
}

export interface LlmModelPayload {
  modelName: string
  modelCode: string
  provider: string
  accessType: string
  baseUrl: string
  apiKey?: string
  status: number
  remark?: string
}

export interface ForecastPoint {
  month: string
  demand: number
}

export interface ForecastResult {
  region: string
  model: string
  points: ForecastPoint[]
  generatedAt?: string
  warning?: string
}

export interface ForecastHistoryItem {
  id?: number
  region: string
  forecastMonth?: string
  month?: string
  demandValue?: number
  demand?: number
  modelName?: string
  model?: string
  createdAt?: string
  generatedAt?: string
}

export interface Course {
  id: number
  courseCode?: string
  courseName?: string
  credit?: number
  description?: string
  createdAt?: string
}

export interface KnowledgePoint {
  id: number
  pointName?: string
  pointType?: string
  description?: string
  createdAt?: string
}

export interface ProjectCase {
  id: number
  caseName?: string
  courseId?: number
  courseName?: string
  difficulty?: string
  resourceUrl?: string
  description?: string
  createdAt?: string
}

export interface AdviceItem {
  id: number
  title: string
  content?: string
  submitterId?: number
  submitterName?: string
  status: string
  approverId?: number
  approverName?: string
  comment?: string
  approvedAt?: string
  createdAt?: string
}

export interface CurriculumStats {
  courseCount?: number
  knowledgePointCount?: number
  projectCaseCount?: number
  adviceCount?: number
  pendingAdviceCount?: number
  pendingCount?: number
  [key: string]: number | undefined
}

export interface SysUser {
  id: number
  username: string
  realName?: string
  email?: string
  phone?: string
  status?: number
  roles?: string[]
  roleCodes?: string[]
  roleNames?: string[]
  createdAt?: string
}

export interface AuditLog {
  id: number
  username?: string
  operator?: string
  action?: string
  target?: string
  result?: string
  ip?: string
  createdAt?: string
}

export interface AdjustmentMetric {
  label: string
  value: string
}

export type AdjustmentCategory = 'DIRECTION' | 'COURSE' | 'SKILL'
export type AdjustmentPriority = 'HIGH' | 'MEDIUM' | 'LOW'
export type AdjustmentStatus = 'PENDING' | 'ADOPTED'

export interface AdjustmentItem {
  id: number
  planYear: number
  suggestionNo: string
  category: AdjustmentCategory
  priority: AdjustmentPriority
  title: string
  basis: string
  metrics: AdjustmentMetric[]
  ownerUnit?: string
  impactScope?: string
  status: AdjustmentStatus
  adoptedBy?: string
  adoptedAt?: string
  generatedAt?: string
}

export type AdjustmentStepStatus = 'DONE' | 'IN_PROGRESS' | 'NOT_STARTED'

export interface AdjustmentProgressStep {
  key: string
  title: string
  status: AdjustmentStepStatus
  description?: string
  time?: string
}

export interface AdjustmentPlan {
  planYear: number
  cycleStart: string
  cycleEnd: string
  stage: string
  dataVersion: string
  generatedAt: string
  sampleJobCount: number
  sampleCompanyCount: number
  salaryAvg: number
  skillSampleCount: number
  totalCount: number
  adoptedCount: number
  items: AdjustmentItem[]
  progress: AdjustmentProgressStep[]
}

export interface InsightSegment {
  name: string
  count: number
  ratio: number
}

export interface EmergingSkill {
  name: string
  recentCount: number
  previousCount: number
  growthRate?: number | null
}

export interface TopJobDetail {
  name: string
  count: number
  coreSkills: string
  share: number
  level: string
}

export interface DashboardInsight {
  aiJobCount: number
  aiJobRatio: number
  aiStructure: InsightSegment[]
  emergingSkills: EmergingSkill[]
  topJobDetails: TopJobDetail[]
  latestUpdatedAt?: string
}

export interface ReportTask {
  id: number
  taskId: string
  reportType: string
  reportYear: number
  status: string
  fileName?: string
  fileSize?: number
  message?: string
  createdBy?: string
  createdAt?: string
  finishedAt?: string
}
