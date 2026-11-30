<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>岗位与技能分析</h1>
        <p>检索长三角岗位样本，查看技能要求与数据溯源；批量导入请前往数据导入与分析。</p>
      </div>
      <div class="head-actions">
        <el-button type="primary" :icon="Upload" @click="goImport">数据导入与分析</el-button>
        <el-button :loading="reindexing" :icon="RefreshRight" @click="handleReindex">重建检索索引</el-button>
        <el-dropdown trigger="click" @command="handleAnnualReport">
          <el-button :loading="reportLoading">
            <el-icon><Download /></el-icon>
            年度报告（{{ year }}）
            <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="docx">导出 Word 报告</el-dropdown-item>
              <el-dropdown-item command="pdf">导出 PDF 报告</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <div class="filter-bar">
      <el-input
        v-model="filters.keyword"
        placeholder="搜索岗位 / 企业 / 技能"
        clearable
        :prefix-icon="Search"
        style="width: 228px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="filters.region" placeholder="区域" clearable style="width: 132px">
        <el-option v-for="item in REGION_OPTIONS" :key="item" :label="item" :value="item" />
      </el-select>
      <el-input v-model="filters.city" placeholder="城市" clearable style="width: 132px" />
      <el-input v-model="filters.skill" placeholder="技能标签" clearable style="width: 148px" />
      <div class="salary-range">
        <el-input-number v-model="filters.salaryMin" :min="0" :max="500" :controls="false" placeholder="最低" />
        <span class="range-sep">-</span>
        <el-input-number v-model="filters.salaryMax" :min="0" :max="500" :controls="false" placeholder="最高" />
        <span class="range-unit">K</span>
      </div>
      <el-tooltip content="按语义相似度返回前 20 条，仅支持区域筛选，不支持分页" placement="top">
        <el-switch v-model="semanticMode" active-text="语义" inline-prompt @change="handleSearch" />
      </el-tooltip>
      <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
      <el-button :icon="RefreshLeft" @click="resetFilters">重置</el-button>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">岗位样本列表</div>
        <span class="panel-sub">共 {{ formatNumber(total) }} 条记录</span>
      </div>

      <el-table
        v-loading="loading"
        :data="jobs"
        row-class-name="clickable-row"
        stripe
        @row-click="openDetail"
      >
        <el-table-column label="岗位名称" min-width="170">
          <template #default="{ row }">
            <div class="job-title">{{ row.jobTitle || '未命名岗位' }}</div>
            <div class="job-company">{{ row.companyName || '未知企业' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="区域 / 城市" width="140">
          <template #default="{ row }">
            <el-tag v-if="row.region" size="small" effect="plain">{{ row.region }}</el-tag>
            <span class="city-text">{{ row.city || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="薪资" width="130">
          <template #default="{ row }">
            <span class="salary">{{ formatSalary(row.salaryMin, row.salaryMax) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="学历 / 经验" width="140">
          <template #default="{ row }">
            <div class="sub-line">{{ row.education || '不限' }}</div>
            <div class="sub-line muted">{{ row.experience || '经验不限' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="技能要求" min-width="210">
          <template #default="{ row }">
            <div class="tag-scroll">
              <el-tag v-for="tag in splitTags(row.skillsRequired, 3)" :key="tag" size="small" type="success" effect="plain">
                {{ tag }}
              </el-tag>
              <span v-if="splitTags(row.skillsRequired).length > 3" class="more-tag">
                +{{ splitTags(row.skillsRequired).length - 3 }}
              </span>
              <span v-if="splitTags(row.skillsRequired).length === 0" class="muted">—</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="采集时间" width="150">
          <template #default="{ row }">
            <span class="muted">{{ formatDateTime(row.collectedAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="openDetail(row)">查看详情</el-button>
          </template>
        </el-table-column>

        <template #empty>
          <el-empty description="暂无岗位样本，请先导入岗位样本文件" :image-size="92">
            <el-button type="primary" :icon="Upload" @click="goImport">立即导入</el-button>
          </el-empty>
        </template>
      </el-table>

      <div v-if="!semanticMode" class="pager">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSizeChange"
          @current-change="loadJobs"
        />
      </div>
    </div>

    <el-drawer v-model="detailVisible" title="岗位样本详情" size="min(540px, 94vw)" class="job-drawer">
      <div v-loading="detailLoading" class="drawer-body">
        <template v-if="detail">
          <div class="detail-head">
            <div>
              <h3>{{ detail.jobTitle || '未命名岗位' }}</h3>
              <p>{{ detail.companyName || '未知企业' }}</p>
            </div>
            <el-tag type="success" effect="plain">{{ formatSalary(detail.salaryMin, detail.salaryMax) }}</el-tag>
          </div>

          <div class="detail-tags">
            <el-tag v-if="detail.region" effect="plain">{{ detail.region }}</el-tag>
            <el-tag v-if="detail.city" effect="plain" type="info">{{ detail.city }}</el-tag>
            <el-tag v-if="detail.education" effect="plain" type="info">{{ detail.education }}</el-tag>
            <el-tag v-if="detail.experience" effect="plain" type="info">{{ detail.experience }}</el-tag>
          </div>

          <el-descriptions :column="2" border class="detail-desc">
            <el-descriptions-item label="岗位 ID">{{ detail.id }}</el-descriptions-item>
            <el-descriptions-item label="招聘人数">{{ detail.headcount ?? '—' }}</el-descriptions-item>
            <el-descriptions-item label="区域">{{ detail.region || '—' }}</el-descriptions-item>
            <el-descriptions-item label="城市">{{ detail.city || '—' }}</el-descriptions-item>
            <el-descriptions-item label="采集渠道">{{ traceInfo.channel || detail.sourceChannel || '—' }}</el-descriptions-item>
            <el-descriptions-item label="采集时间">{{ formatDateTime(traceInfo.collectedAt || detail.collectedAt) }}</el-descriptions-item>
            <el-descriptions-item label="数据状态">{{ dataStatusText }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ formatDateTime(detail.updatedAt) }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section">
            <div class="section-title">技能要求</div>
            <div v-if="detailSkills.length" class="tag-scroll">
              <el-tag v-for="tag in detailSkills" :key="tag" type="success" effect="light" size="small">{{ tag }}</el-tag>
            </div>
            <div v-else class="muted">暂未抽取技能标签</div>
          </div>

          <div class="detail-section">
            <div class="section-title">岗位描述</div>
            <p class="job-description">{{ detail.description || '暂无岗位描述' }}</p>
          </div>

          <div class="detail-section trace-box">
            <div class="section-title">
              溯源信息
              <el-tag size="small" effect="plain" type="warning">AC-DATA-02</el-tag>
            </div>
            <div class="trace-row">
              <span class="trace-label">原始链接</span>
              <a v-if="traceUrl" :href="traceUrl" target="_blank" rel="noopener noreferrer" class="trace-link">
                {{ traceUrl }}
              </a>
              <span v-else class="muted">暂无来源链接</span>
            </div>
            <div class="trace-row">
              <span class="trace-label">来源渠道</span>
              <span>{{ traceInfo.channel || detail.sourceChannel || '—' }}</span>
            </div>
            <div class="trace-row">
              <span class="trace-label">采集时间</span>
              <span>{{ formatDateTime(traceInfo.collectedAt || detail.collectedAt) }}</span>
            </div>
            <p class="trace-tip">数据来源渠道、采集时间与原始链接全程留存，支持审计追溯。</p>
          </div>
        </template>
        <el-empty v-else description="岗位详情加载失败" />
      </div>
    </el-drawer>

    <el-dialog v-model="importVisible" title="导入岗位样本" width="580px" destroy-on-close @closed="resetImportForm">
      <div class="import-tip">
        <el-icon><InfoFilled /></el-icon>
        <span>支持 Excel / CSV 模板文件，单批次 5000 条以内。导入过程自动去重，重复数据将覆盖更新。</span>
      </div>
      <el-upload
        drag
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls,.csv"
        :file-list="fileList"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
        :on-exceed="handleExceed"
      >
        <el-icon class="upload-icon"><UploadFilled /></el-icon>
        <div class="el-upload__text">将文件拖到此处，或<em>点击选择文件</em></div>
        <template #tip>
          <div class="el-upload__tip">仅支持 .xlsx / .xls / .csv 格式，文件大小建议不超过 20MB</div>
        </template>
      </el-upload>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" :disabled="!selectedFile" @click="handleImport">
          {{ importing ? '上传中…' : '开始导入' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="progressVisible" title="导入任务进度" width="660px" @closed="stopPolling">
      <template v-if="currentTask">
        <div class="task-summary">
          <div class="task-id">
            <span class="muted">任务号</span>
            <strong>{{ currentTask.taskId }}</strong>
            <el-tag :type="taskTagType(currentTask.status)" size="small">{{ TASK_STATUS_LABELS[currentTask.status] || currentTask.status }}</el-tag>
          </div>
          <div class="task-file" v-if="currentTask.fileName">{{ currentTask.fileName }}</div>
        </div>

        <el-progress
          :percentage="taskPercent"
          :status="currentTask.status === 'FAILED' ? 'exception' : currentTask.status === 'DONE' ? 'success' : undefined"
          :stroke-width="12"
          class="task-progress"
        />

        <div class="task-metrics">
          <div class="metric">
            <span>总行数</span>
            <strong>{{ formatNumber(currentTask.total) }}</strong>
          </div>
          <div class="metric success">
            <span>成功</span>
            <strong>{{ formatNumber(currentTask.success) }}</strong>
          </div>
          <div class="metric danger">
            <span>失败</span>
            <strong>{{ formatNumber(currentTask.failed) }}</strong>
          </div>
        </div>

        <el-alert
          v-if="currentTask.status === 'PENDING' || currentTask.status === 'RUNNING'"
          type="info"
          :closable="false"
          show-icon
          title="任务正在后台处理，页面每 2 秒自动刷新进度。"
          class="task-alert"
        />
        <el-alert
          v-else-if="currentTask.status === 'FAILED'"
          type="error"
          :closable="false"
          show-icon
          :title="currentTask.message || '导入任务执行失败，请检查文件格式后重试。'"
          class="task-alert"
        />
        <el-alert
          v-else
          type="success"
          :closable="false"
          show-icon
          :title="`导入完成：成功 ${currentTask.success} 条，失败 ${currentTask.failed} 条。`"
          class="task-alert"
        />

        <div v-if="taskErrors.length" class="error-list">
          <div class="section-title">失败明细</div>
          <el-table :data="taskErrors" size="small" max-height="220" border>
            <el-table-column prop="row" label="行号" width="90" />
            <el-table-column label="失败原因" min-width="320">
              <template #default="{ row }">{{ row.reason || row.message || '未知原因' }}</template>
            </el-table-column>
          </el-table>
        </div>
      </template>
      <template #footer>
        <el-button @click="progressVisible = false">关闭</el-button>
        <el-button type="primary" @click="openQuality(currentTask?.taskId || '')">查看质量报告</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="taskListVisible" title="导入任务列表" width="900px">
      <div class="table-toolbar" style="margin-bottom: 12px">
        <span class="muted">最近导入任务记录</span>
        <el-button size="small" :icon="Refresh" :loading="taskListLoading" @click="loadTasks">刷新</el-button>
      </div>
      <el-table v-loading="taskListLoading" :data="tasks" size="default">
        <el-table-column prop="taskId" label="任务号" min-width="180" />
        <el-table-column prop="fileName" label="文件名" min-width="150">
          <template #default="{ row }">{{ row.fileName || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="taskTagType(row.status)" size="small">{{ TASK_STATUS_LABELS[row.status] || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="总数 / 成功 / 失败" width="170">
          <template #default="{ row }">
            {{ row.total ?? 0 }} / <span class="text-success">{{ row.success ?? 0 }}</span> /
            <span class="text-danger">{{ row.failed ?? 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewTask(row)">查看进度</el-button>
            <el-button link type="primary" @click="openQuality(row.taskId)">质量报告</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无导入任务" :image-size="80" />
        </template>
      </el-table>
      <div class="pager">
        <el-pagination
          v-model:current-page="taskPage"
          :page-size="10"
          :total="taskTotal"
          layout="total, prev, pager, next"
          background
          @current-change="loadTasks"
        />
      </div>
    </el-dialog>

    <el-dialog v-model="qualityVisible" title="数据质量报告" width="760px">
      <div v-loading="qualityLoading" class="quality-body">
        <template v-if="quality">
          <div class="quality-head">
            <span class="muted">任务号</span>
            <strong>{{ quality.taskId || qualityTaskId }}</strong>
          </div>
          <div v-if="qualitySummary.length" class="quality-stats">
            <div v-for="item in qualitySummary" :key="item.label" class="quality-stat">
              <span>{{ item.label }}</span>
              <strong>{{ formatNumber(item.value) }}</strong>
            </div>
          </div>
          <div v-if="qualityIssues.length" class="quality-issues">
            <div class="section-title">问题明细（{{ qualityIssues.length }} 条）</div>
            <el-table :data="qualityIssues" size="small" border max-height="320">
              <el-table-column label="行号" width="90">
                <template #default="{ row }">{{ row.row ?? '—' }}</template>
              </el-table-column>
              <el-table-column label="字段" width="130">
                <template #default="{ row }">{{ row.field || '—' }}</template>
              </el-table-column>
              <el-table-column label="问题描述" min-width="240">
                <template #default="{ row }">{{ row.reason || row.message || '—' }}</template>
              </el-table-column>
              <el-table-column label="级别" width="90">
                <template #default="{ row }">
                  <el-tag v-if="row.level" size="small" type="warning" effect="plain">{{ row.level }}</el-tag>
                  <span v-else class="muted">—</span>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <el-empty v-else description="未发现数据质量问题" :image-size="80" />
        </template>
        <el-empty v-else-if="!qualityLoading" description="质量报告暂不可用" :image-size="80" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadFile, UploadFiles } from 'element-plus'
import {
  ArrowDown,
  Download,
  InfoFilled,
  Refresh,
  RefreshLeft,
  RefreshRight,
  Search,
  Upload,
  UploadFilled
} from '@element-plus/icons-vue'
import {
  fetchImportTask,
  fetchImportTasks,
  fetchJobDetail,
  fetchJobTrace,
  fetchJobs,
  fetchQualityReport,
  importJobs,
  reindexJobs,
  semanticSearchJobs,
  type JobQuery
} from '@/api/data'
import { downloadFile } from '@/api/http'
import { formatDateTime, formatNumber, formatSalary, splitTags, currentYear } from '@/utils/format'
import { REGION_OPTIONS, TASK_STATUS_LABELS } from '@/utils/constants'
import type {
  ImportErrorItem,
  ImportTask,
  JobSample,
  JobTrace,
  QualityIssue,
  QualityReport
} from '@/types'

const loading = ref(false)
const jobs = ref<JobSample[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const semanticMode = ref(false)
const route = useRoute()
const router = useRouter()

const filters = reactive<{
  keyword: string
  region: string
  city: string
  skill: string
  salaryMin: number | undefined
  salaryMax: number | undefined
}>({
  keyword: '',
  region: '',
  city: '',
  skill: '',
  salaryMin: undefined,
  salaryMax: undefined
})

const year = currentYear()
const reindexing = ref(false)
const reportLoading = ref(false)

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<JobSample | null>(null)
const trace = ref<JobTrace[]>([])

const importVisible = ref(false)
const importing = ref(false)
const selectedFile = ref<File | null>(null)
const fileList = ref<UploadFile[]>([])

const progressVisible = ref(false)
const currentTask = ref<ImportTask | null>(null)
let pollTimer: number | undefined

const taskListVisible = ref(false)
const taskListLoading = ref(false)
const tasks = ref<ImportTask[]>([])
const taskPage = ref(1)
const taskTotal = ref(0)

const qualityVisible = ref(false)
const qualityLoading = ref(false)
const qualityTaskId = ref('')
const quality = ref<QualityReport | null>(null)

const detailSkills = computed(() => {
  if (detail.value?.skills?.length) return detail.value.skills
  return splitTags(detail.value?.skillsRequired)
})
const traceInfo = computed<JobTrace>(() => trace.value[0] ?? {})
const traceUrl = computed(() => traceInfo.value.originalUrl || traceInfo.value.sourceUrl || detail.value?.sourceUrl || '')
const dataStatusText = computed(() => {
  const status = detail.value?.dataStatus
  if (status === 1) return '已清洗'
  if (status === 2) return '已抽取'
  if (status === 0) return '未清洗'
  return '—'
})

const taskErrors = computed<ImportErrorItem[]>(() => {
  const errors = currentTask.value?.errors
  return Array.isArray(errors) ? errors : []
})

const taskPercent = computed(() => {
  const task = currentTask.value
  if (!task) return 0
  if (task.status === 'DONE') return 100
  const processed = (task.success ?? 0) + (task.failed ?? 0)
  if (!task.total) return task.status === 'RUNNING' ? 30 : 0
  return Math.min(100, Math.round((processed / task.total) * 100))
})

const qualityIssues = computed<QualityIssue[]>(() => {
  const report = quality.value
  if (!report) return []
  if (Array.isArray(report.issues)) return report.issues
  const extra = report as Record<string, unknown>
  for (const key of ['details', 'errors', 'problems', 'items']) {
    const value = extra[key]
    if (Array.isArray(value)) return value as QualityIssue[]
  }
  return []
})

const qualitySummary = computed<{ label: string; value: number }[]>(() => {
  const report = quality.value
  if (!report) return []
  const result: { label: string; value: number }[] = []
  const labels: Record<string, string> = {
    total: '总行数',
    checked: '校验行数',
    issueCount: '问题条数',
    duplicateCount: '重复条数',
    missingCount: '缺失条数',
    invalidCount: '异常条数'
  }
  for (const [key, label] of Object.entries(labels)) {
    const value = report[key]
    if (typeof value === 'number') result.push({ label, value })
  }
  if (report.summary) {
    for (const [key, value] of Object.entries(report.summary)) {
      if (typeof value === 'number') result.push({ label: key, value })
    }
  }
  const shown = new Set([...Object.keys(labels), 'summary', ...Object.keys(report.summary ?? {})])
  for (const [key, value] of Object.entries(report)) {
    if (typeof value === 'number' && !shown.has(key)) {
      result.push({ label: key, value })
    }
  }
  return result
})

function taskTagType(status?: string): 'success' | 'warning' | 'info' | 'danger' | 'primary' {
  if (status === 'DONE') return 'success'
  if (status === 'FAILED') return 'danger'
  if (status === 'RUNNING') return 'primary'
  return 'info'
}

function buildQuery(): JobQuery {
  const query: JobQuery = { page: page.value, size: size.value }
  if (filters.keyword.trim()) query.keyword = filters.keyword.trim()
  if (filters.region) query.region = filters.region
  if (filters.city.trim()) query.city = filters.city.trim()
  if (filters.skill.trim()) query.skill = filters.skill.trim()
  if (filters.salaryMin !== undefined) query.minSalary = filters.salaryMin
  if (filters.salaryMax !== undefined) query.maxSalary = filters.salaryMax
  return query
}

async function loadJobs(): Promise<void> {
  loading.value = true
  try {
    if (semanticMode.value && filters.keyword.trim()) {
      const result = await semanticSearchJobs({
        query: filters.keyword.trim(),
        region: filters.region || undefined,
        size: 20
      })
      jobs.value = result.records
      total.value = result.total
      return
    }
    const result = await fetchJobs(buildQuery())
    jobs.value = Array.isArray(result?.records) ? result.records : []
    total.value = result?.total ?? jobs.value.length
  } catch {
    jobs.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch(): void {
  page.value = 1
  loadJobs()
}

function handleSizeChange(): void {
  page.value = 1
  loadJobs()
}

function resetFilters(): void {
  filters.keyword = ''
  filters.region = ''
  filters.city = ''
  filters.skill = ''
  filters.salaryMin = undefined
  filters.salaryMax = undefined
  semanticMode.value = false
  handleSearch()
}

async function openDetail(row: JobSample): Promise<void> {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  trace.value = []
  try {
    detail.value = await fetchJobDetail(row.id)
    trace.value = detail.value.traces ?? []
  } catch {
    detail.value = row
  }
  if (!trace.value.length) {
    try {
      trace.value = await fetchJobTrace(row.id)
    } catch {
      trace.value = []
    }
  }
  detailLoading.value = false
}

function goImport(): void {
  router.push('/import')
}

function handleFileChange(file: UploadFile, files: UploadFiles): void {
  fileList.value = files.slice(-1)
  selectedFile.value = file.raw ?? null
}

function handleFileRemove(): void {
  fileList.value = []
  selectedFile.value = null
}

function handleExceed(): void {
  ElMessage.warning('单次仅支持一个文件，请先移除已选择的文件后重试')
}

function resetImportForm(): void {
  fileList.value = []
  selectedFile.value = null
  importing.value = false
}

async function handleImport(): Promise<void> {
  const file = selectedFile.value
  if (!file) return
  importing.value = true
  const fileName = file.name
  try {
    const result = await importJobs(file)
    ElMessage.success('文件已接收，正在后台处理')
    importVisible.value = false
    const taskId = result?.taskId
    if (taskId) {
      currentTask.value = {
        taskId,
        fileName,
        status: 'PENDING',
        total: 0,
        success: 0,
        failed: 0
      }
      progressVisible.value = true
      startPolling(taskId)
    }
  } catch {
    /* 全局错误提示已处理 */
  } finally {
    importing.value = false
  }
}

function startPolling(taskId: string): void {
  stopPolling()
  void pollTask(taskId)
  pollTimer = window.setInterval(() => {
    void pollTask(taskId)
  }, 2000)
}

function stopPolling(): void {
  if (pollTimer !== undefined) {
    window.clearInterval(pollTimer)
    pollTimer = undefined
  }
}

async function pollTask(taskId: string): Promise<void> {
  try {
    const task = await fetchImportTask(taskId)
    if (!task) return
    currentTask.value = {
      ...task,
      taskId: task.taskId || taskId,
      total: task.total ?? 0,
      success: task.success ?? 0,
      failed: task.failed ?? 0
    }
    if (task.status === 'DONE' || task.status === 'FAILED') {
      stopPolling()
      await loadJobs()
      if (taskListVisible.value) await loadTasks()
      if (task.status === 'DONE') {
        ElMessage.success(`导入任务完成：成功 ${task.success ?? 0} 条`)
      }
    }
  } catch {
    stopPolling()
  }
}

function viewTask(task: ImportTask): void {
  currentTask.value = {
    ...task,
    total: task.total ?? 0,
    success: task.success ?? 0,
    failed: task.failed ?? 0
  }
  progressVisible.value = true
  if (task.status === 'PENDING' || task.status === 'RUNNING') {
    startPolling(task.taskId)
  }
}

async function openTaskList(): Promise<void> {
  taskListVisible.value = true
  await loadTasks()
}

async function loadTasks(): Promise<void> {
  taskListLoading.value = true
  try {
    const result = await fetchImportTasks(taskPage.value, 10)
    tasks.value = Array.isArray(result?.records) ? result.records : []
    taskTotal.value = result?.total ?? tasks.value.length
  } catch {
    tasks.value = []
    taskTotal.value = 0
  } finally {
    taskListLoading.value = false
  }
}

async function openQuality(taskId: string): Promise<void> {
  if (!taskId) {
    ElMessage.warning('请先选择导入任务')
    return
  }
  qualityTaskId.value = taskId
  quality.value = null
  qualityVisible.value = true
  qualityLoading.value = true
  try {
    quality.value = await fetchQualityReport(taskId)
  } catch {
    quality.value = null
  } finally {
    qualityLoading.value = false
  }
}

async function handleReindex(): Promise<void> {
  try {
    await ElMessageBox.confirm('重建检索索引将重新构建岗位检索数据，可能耗时较长，确认继续？', '重建检索索引', {
      confirmButtonText: '开始重建',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  reindexing.value = true
  try {
    await reindexJobs()
    ElMessage.success('检索索引重建已完成')
  } catch {
    /* 全局提示 */
  } finally {
    reindexing.value = false
  }
}

async function handleAnnualReport(format: string): Promise<void> {
  reportLoading.value = true
  const suffix = format === 'pdf' ? 'pdf' : 'docx'
  try {
    await downloadFile('/data/reports/annual', { format: suffix, year }, `年度分析报告.${suffix}`)
    ElMessage.success('年度报告已开始下载')
  } catch {
    /* downloadFile 已提示 */
  } finally {
    reportLoading.value = false
  }
}

watch(
  () => route.query.keyword,
  (value) => {
    if (typeof value !== 'string') return
    filters.keyword = value
    page.value = 1
    void loadJobs()
  }
)

onMounted(() => {
  const preset = route.query.keyword
  if (typeof preset === 'string' && preset.trim()) {
    filters.keyword = preset.trim()
  }
  void loadJobs()
})
onBeforeUnmount(stopPolling)
</script>

<style scoped>
.salary-range {
  display: flex;
  align-items: center;
  gap: 4px;
}

.salary-range :deep(.el-input-number) {
  width: 78px;
}

.range-sep,
.range-unit {
  color: var(--ink-400);
  font-size: 12px;
}

.job-title {
  font-weight: 600;
  color: var(--ink-900);
  font-size: 13.5px;
}

.job-company {
  margin-top: 3px;
  font-size: 12px;
  color: var(--ink-400);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.city-text {
  margin-left: 6px;
  font-size: 12px;
  color: var(--ink-500);
}

.salary {
  color: #0b7f74;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.sub-line {
  font-size: 12px;
  line-height: 1.7;
}

.more-tag {
  font-size: 11px;
  color: var(--ink-400);
  padding: 0 4px;
}

:deep(.clickable-row) {
  cursor: pointer;
}

.drawer-body {
  min-height: 240px;
  padding: 0 4px 20px;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
}

.detail-head h3 {
  margin: 0 0 6px;
  font-size: 19px;
  color: var(--ink-900);
}

.detail-head p {
  margin: 0;
  color: var(--ink-500);
  font-size: 13px;
}

.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 18px;
}

.detail-desc {
  margin-bottom: 20px;
}

.detail-section {
  margin-top: 20px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-700);
  margin-bottom: 10px;
}

.job-description {
  margin: 0;
  font-size: 13px;
  line-height: 1.9;
  color: var(--ink-700);
  white-space: pre-wrap;
  background: #f8fbfe;
  border-radius: 10px;
  padding: 14px 16px;
}

.trace-box {
  padding: 14px 16px;
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(18, 181, 165, 0.07), rgba(30, 136, 229, 0.05));
  border: 1px solid rgba(18, 181, 165, 0.18);
}

.trace-row {
  display: flex;
  gap: 10px;
  font-size: 12.5px;
  color: var(--ink-700);
  padding: 5px 0;
  align-items: flex-start;
}

.trace-label {
  flex: 0 0 72px;
  color: var(--ink-400);
}

.trace-link {
  word-break: break-all;
}

.trace-tip {
  margin: 10px 0 0;
  font-size: 11.5px;
  color: var(--ink-400);
  line-height: 1.6;
}

.import-tip {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 12px;
  margin-bottom: 16px;
  border-radius: 10px;
  background: #f2faf9;
  color: #4a6076;
  font-size: 12.5px;
  line-height: 1.6;
}

.upload-icon {
  font-size: 46px;
  color: #9db4c9;
  margin-bottom: 8px;
}

.task-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.task-id {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.task-file {
  font-size: 12px;
  color: var(--ink-400);
}

.task-progress {
  margin-bottom: 18px;
}

.task-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.metric {
  padding: 12px 14px;
  border-radius: 10px;
  background: #f7fafc;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.metric span {
  font-size: 12px;
  color: var(--ink-400);
}

.metric strong {
  font-size: 20px;
  color: var(--ink-900);
  font-variant-numeric: tabular-nums;
}

.metric.success strong {
  color: #0f9d76;
}

.metric.danger strong {
  color: #d9534f;
}

.task-alert {
  margin-bottom: 14px;
}

.error-list {
  margin-top: 6px;
}

.text-success {
  color: #0f9d76;
}

.text-danger {
  color: #d9534f;
}

.quality-body {
  min-height: 180px;
}

.quality-head {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 16px;
  font-size: 13px;
}

.quality-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 12px;
  margin-bottom: 18px;
}

.quality-stat {
  padding: 12px 14px;
  border-radius: 10px;
  background: #f7fafc;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.quality-stat span {
  font-size: 12px;
  color: var(--ink-400);
}

.quality-stat strong {
  font-size: 18px;
  color: var(--ink-900);
}

.quality-issues {
  margin-top: 6px;
}

@media (max-width: 768px) {
  .salary-range {
    width: 100%;
  }

  .salary-range :deep(.el-input-number) {
    flex: 1;
    width: auto;
  }
}
</style>
