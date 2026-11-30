<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>数据导入与分析</h1>
        <p>按五步流程完成岗位样本导入，系统自动识别字段、清洗去重并触发技能抽取。</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Refresh" :loading="refreshing" @click="refreshAll">刷新</el-button>
        <el-button type="primary" :icon="Upload" @click="scrollToUpload">开始导入</el-button>
      </div>
    </div>

    <div class="kpi-grid">
      <div v-for="item in kpiList" :key="item.label" class="kpi-card">
        <div class="kpi-label">
          <span class="kpi-icon" :style="{ background: item.bg, color: item.color }">
            <el-icon :size="17"><component :is="item.icon" /></el-icon>
          </span>
          {{ item.label }}
        </div>
        <div class="kpi-value">{{ item.value }}<small v-if="item.unit">{{ item.unit }}</small></div>
        <div class="kpi-foot">{{ item.foot }}</div>
      </div>
    </div>

    <div class="panel flow-panel">
      <div class="panel-head">
        <div class="panel-title">导入流程</div>
        <span class="panel-sub">{{ flowHint }}</span>
      </div>
      <el-steps :active="stepActive" finish-status="success" align-center>
        <el-step title="上传文件" description="CSV / Excel" />
        <el-step title="字段映射" description="按模板列名自动识别" />
        <el-step title="数据清洗" description="校验、去重与覆盖更新" />
        <el-step title="自动抽取" description="技能 / 工具 / 能力" />
        <el-step title="完成" description="查看质量报告" />
      </el-steps>
    </div>

    <div class="import-grid">
      <div class="panel">
        <div class="panel-head">
          <div class="panel-title">导入任务</div>
          <span class="panel-sub">共 {{ formatNumber(taskTotal) }} 条任务</span>
        </div>

        <div id="upload-zone" class="upload-zone">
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
              <div class="el-upload__tip">仅支持 .xlsx / .xls / .csv，单批次不超过 5000 条</div>
            </template>
          </el-upload>
          <div class="upload-actions">
            <span class="file-state">
              {{ selectedFile ? `已选择：${selectedFile.name}` : '尚未选择文件' }}
            </span>
            <el-button type="primary" :loading="importing" :disabled="!selectedFile" @click="handleImport">
              {{ importing ? '上传中…' : '开始导入' }}
            </el-button>
          </div>
        </div>

        <div v-if="mappingLoading || mappingResult" class="mapping-card">
          <div class="mapping-head">
            <div class="section-title">字段映射预览</div>
            <span class="mapping-source">
              <el-tag v-if="mappingResult" size="small" :type="mappingResult.fallback ? 'warning' : 'success'" effect="light">
                {{ mappingResult.fallback ? '规则回退' : 'AI 映射' }}
              </el-tag>
              <span v-if="mappingResult" class="muted">{{ mappingResult.provider }} · {{ mappingResult.model }}</span>
            </span>
          </div>
          <el-table v-loading="mappingLoading" :data="mappingResult?.items ?? []" size="small" max-height="240">
            <el-table-column prop="mappingField" label="外部表头" min-width="110" />
            <el-table-column label="系统字段" min-width="110">
              <template #default="{ row }">{{ row.fieldValue || '—' }}</template>
            </el-table-column>
            <el-table-column prop="matchType" label="匹配方式" width="110" />
            <el-table-column prop="level" label="置信度" width="80" />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === '已映射' ? 'success' : 'info'" effect="light">
                  {{ row.status }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
          <p v-if="mappingResult?.note" class="mapping-note">{{ mappingResult.note }}</p>
        </div>

        <div v-if="currentTask" class="task-card">
          <div class="task-head">
            <div class="task-id">
              <span class="muted">任务号</span>
              <strong>{{ currentTask.taskId }}</strong>
              <el-tag :type="taskTagType(currentTask.status)" size="small">
                {{ TASK_STATUS_LABELS[currentTask.status] || currentTask.status }}
              </el-tag>
            </div>
            <span v-if="currentTask.fileName" class="muted">{{ currentTask.fileName }}</span>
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
          />
          <el-alert
            v-else-if="currentTask.status === 'FAILED'"
            type="error"
            :closable="false"
            show-icon
            :title="currentTask.message || '导入失败，请检查文件格式后重试。'"
          />
          <el-alert
            v-else
            type="success"
            :closable="false"
            show-icon
            :title="`导入完成：成功 ${currentTask.success} 条，失败 ${currentTask.failed} 条。`"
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
        </div>

        <div class="section-title section-gap">
          最近导入任务
          <el-button size="small" :icon="Refresh" :loading="taskListLoading" @click="loadTasks">刷新</el-button>
        </div>
        <el-table v-loading="taskListLoading" :data="tasks">
          <el-table-column prop="taskId" label="任务号" min-width="180" />
          <el-table-column prop="fileName" label="文件名" min-width="150">
            <template #default="{ row }">{{ row.fileName || '—' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="taskTagType(row.status)" size="small">
                {{ TASK_STATUS_LABELS[row.status] || row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="成功 / 失败" width="130">
            <template #default="{ row }">
              <span class="text-success">{{ row.success ?? 0 }}</span> /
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
            <el-empty description="暂无导入任务，请先上传岗位样本文件" :image-size="80" />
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
      </div>

      <aside class="side-col">
        <div class="panel">
          <div class="panel-title">导入规范</div>
          <ul class="rule-list">
            <li>支持 .csv / .xlsx / .xls，单批次不超过 5000 条。</li>
            <li>公司名称、岗位为必填列，工作地点影响区域统计。</li>
            <li>重复记录按 公司 + 岗位 + 采集时间 覆盖更新。</li>
            <li>导入完成后自动清洗去重，并触发技能标签抽取。</li>
          </ul>
        </div>

        <div class="panel">
          <div class="panel-title">字段识别说明</div>
          <p class="panel-hint">系统按模板列名自动映射到系统字段，导入后可在岗位详情核对。</p>
          <el-table :data="FIELD_MAPPING" size="small" max-height="380">
            <el-table-column prop="source" label="模板列名" min-width="110" />
            <el-table-column prop="target" label="系统字段" min-width="130" />
            <el-table-column prop="required" label="必填" width="64" />
          </el-table>
        </div>
      </aside>
    </div>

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
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { UploadFile, UploadFiles } from 'element-plus'
import { CircleCheck, Refresh, Tickets, Timer, Upload, UploadFilled } from '@element-plus/icons-vue'
import {
  fetchExtractionProgress,
  fetchImportTask,
  fetchImportTasks,
  fetchQualityReport,
  importJobs,
  previewImportMapping
} from '@/api/data'
import { formatDateTime, formatNumber } from '@/utils/format'
import { TASK_STATUS_LABELS } from '@/utils/constants'
import type {
  ExtractionProgress,
  FieldMappingResult,
  ImportErrorItem,
  ImportTask,
  QualityIssue,
  QualityReport
} from '@/types'

interface FieldMapping {
  source: string
  target: string
  required: string
}

const FIELD_MAPPING: FieldMapping[] = [
  { source: '公司名称', target: '企业名称', required: '必填' },
  { source: '岗位', target: '岗位名称', required: '必填' },
  { source: '工作地点', target: '城市', required: '建议' },
  { source: '公司简介', target: '企业简介', required: '—' },
  { source: '公司规模', target: '企业规模', required: '—' },
  { source: '公司地址', target: '企业地址', required: '—' },
  { source: '行业', target: '所属行业', required: '—' },
  { source: '职位状态', target: '职位状态', required: '—' },
  { source: '职位描述', target: '岗位描述', required: '—' },
  { source: '待遇', target: '薪资区间', required: '—' },
  { source: '经验', target: '经验要求', required: '—' },
  { source: '学历', target: '学历要求', required: '—' },
  { source: '发布时间', target: '采集时间', required: '—' }
]

const importing = ref(false)
const selectedFile = ref<File | null>(null)
const fileList = ref<UploadFile[]>([])
const mappingLoading = ref(false)
const mappingResult = ref<FieldMappingResult | null>(null)

const currentTask = ref<ImportTask | null>(null)
let pollTimer: number | undefined

const tasks = ref<ImportTask[]>([])
const taskPage = ref(1)
const taskTotal = ref(0)
const taskListLoading = ref(false)
const refreshLoading = ref(false)

const progress = ref<ExtractionProgress>({ total: 0, done: 0, pending: 0, percent: 0 })

const qualityVisible = ref(false)
const qualityLoading = ref(false)
const qualityTaskId = ref('')
const quality = ref<QualityReport | null>(null)

const refreshing = computed(() => refreshLoading.value || taskListLoading.value)

const kpiList = computed(() => [
  {
    label: '导入任务',
    value: formatNumber(taskTotal.value),
    unit: '条',
    foot: '累计导入任务记录',
    icon: Tickets,
    color: '#0e7c86',
    bg: 'rgba(14,124,134,.1)'
  },
  {
    label: '已抽取记录',
    value: formatNumber(progress.value.done),
    unit: '条',
    foot: '已完成技能标签抽取',
    icon: CircleCheck,
    color: '#0f9d76',
    bg: 'rgba(15,157,118,.12)'
  },
  {
    label: '待抽取记录',
    value: formatNumber(progress.value.pending),
    unit: '条',
    foot: '等待后台抽取队列处理',
    icon: Timer,
    color: '#f59e0b',
    bg: 'rgba(245,158,11,.14)'
  },
  {
    label: '抽取完成度',
    value: String(progress.value.percent ?? 0),
    unit: '%',
    foot: `样本总量 ${formatNumber(progress.value.total)} 条`,
    icon: UploadFilled,
    color: '#1e88e5',
    bg: 'rgba(30,136,229,.1)'
  }
])

const flowHint = computed(() => {
  const task = currentTask.value
  if (task) {
    if (task.status === 'DONE') return progress.value.pending > 0 ? '导入完成，正在等待自动抽取' : '导入与抽取已完成'
    if (task.status === 'FAILED') return '导入失败，请查看失败明细'
    return '后台处理中，进度每 2 秒自动刷新'
  }
  return selectedFile.value ? '文件已选择，确认后开始导入' : '等待上传岗位样本文件'
})

const stepActive = computed(() => {
  const task = currentTask.value
  if (task) {
    if (task.status === 'DONE') return progress.value.pending > 0 ? 3 : 5
    return 2
  }
  return selectedFile.value ? 1 : 0
})

const taskPercent = computed(() => {
  const task = currentTask.value
  if (!task) return 0
  if (task.status === 'DONE') return 100
  const processed = (task.success ?? 0) + (task.failed ?? 0)
  if (!task.total) return task.status === 'RUNNING' ? 30 : 0
  return Math.min(100, Math.round((processed / task.total) * 100))
})

const taskErrors = computed<ImportErrorItem[]>(() => {
  const errors = currentTask.value?.errors
  return Array.isArray(errors) ? errors : []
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
  return result
})

function taskTagType(status?: string): 'success' | 'warning' | 'info' | 'danger' | 'primary' {
  if (status === 'DONE') return 'success'
  if (status === 'FAILED') return 'danger'
  if (status === 'RUNNING') return 'primary'
  return 'info'
}

function scrollToUpload(): void {
  document.getElementById('upload-zone')?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

function handleFileChange(file: UploadFile, files: UploadFiles): void {
  fileList.value = files.slice(-1)
  selectedFile.value = file.raw ?? null
  void loadMappingPreview(file.raw)
}

function handleFileRemove(): void {
  fileList.value = []
  selectedFile.value = null
  mappingResult.value = null
  mappingLoading.value = false
}

async function loadMappingPreview(file?: File): Promise<void> {
  if (!file) {
    mappingResult.value = null
    return
  }
  mappingLoading.value = true
  mappingResult.value = null
  try {
    mappingResult.value = await previewImportMapping(file)
  } catch {
    /* 全局错误提示已处理，映射预览失败不阻断导入 */
  } finally {
    mappingLoading.value = false
  }
}

function handleExceed(): void {
  ElMessage.warning('单次仅支持一个文件，请先移除已选择的文件后重试')
}

async function handleImport(): Promise<void> {
  const file = selectedFile.value
  if (!file) return
  importing.value = true
  const fileName = file.name
  try {
    const result = await importJobs(file)
    ElMessage.success('文件已接收，正在后台处理')
    fileList.value = []
    selectedFile.value = null
    mappingResult.value = null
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
      startPolling(taskId)
    }
    await loadTasks()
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
      await Promise.all([loadTasks(), loadProgress()])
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
  if (task.status === 'PENDING' || task.status === 'RUNNING') {
    startPolling(task.taskId)
  }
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

async function loadProgress(): Promise<void> {
  try {
    const result = await fetchExtractionProgress()
    progress.value = {
      total: result?.total ?? 0,
      done: result?.done ?? 0,
      pending: result?.pending ?? 0,
      percent: result?.percent ?? 0
    }
  } catch {
    progress.value = { total: 0, done: 0, pending: 0, percent: 0 }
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

async function refreshAll(): Promise<void> {
  refreshLoading.value = true
  try {
    await Promise.all([loadTasks(), loadProgress()])
  } finally {
    refreshLoading.value = false
  }
}

onMounted(() => {
  void loadTasks()
  void loadProgress()
})
onBeforeUnmount(stopPolling)
</script>

<style scoped>
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.kpi-icon {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.flow-panel {
  margin-bottom: 16px;
}

.flow-panel :deep(.el-steps) {
  padding: 8px 0 4px;
}

.import-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(280px, 1fr);
  gap: 16px;
  align-items: start;
}

.side-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.upload-zone {
  padding: 4px 0 2px;
}

.upload-icon {
  font-size: 44px;
  color: #9db4c9;
  margin-bottom: 8px;
}

.upload-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 12px 0 4px;
}

.file-state {
  font-size: 12.5px;
  color: var(--ink-500);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.mapping-card {
  margin-top: 14px;
  padding: 14px 16px;
  border-radius: 12px;
  background: #f7fbfa;
  border: 1px solid #dcefe9;
}

.mapping-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.mapping-source {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 11.5px;
}

.mapping-note {
  margin: 8px 0 0;
  font-size: 11.5px;
  color: var(--ink-400);
}

.task-card {
  margin-top: 14px;
  padding: 14px 16px;
  border-radius: 12px;
  background: #f8fbfe;
  border: 1px solid #e6eef7;
}

.task-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.task-id {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.task-progress {
  margin-bottom: 14px;
}

.task-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.metric {
  padding: 10px 12px;
  border-radius: 10px;
  background: #ffffff;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.metric span {
  font-size: 12px;
  color: var(--ink-400);
}

.metric strong {
  font-size: 19px;
  color: var(--ink-900);
  font-variant-numeric: tabular-nums;
}

.metric.success strong {
  color: #0f9d76;
}

.metric.danger strong {
  color: #d9534f;
}

.section-gap {
  margin-top: 18px;
  justify-content: space-between;
}

.error-list {
  margin-top: 12px;
}

.text-success {
  color: #0f9d76;
}

.text-danger {
  color: #d9534f;
}

.rule-list {
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 9px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--ink-600);
}

.panel-hint {
  margin: 0 0 10px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink-400);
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

@media (max-width: 1180px) {
  .import-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .kpi-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
