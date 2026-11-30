<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>报告与成果</h1>
        <p>汇聚年度报告生成任务与专业建设成果台账，报告评审与发布在系统外完成。</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadAll">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">生成年度报告</el-button>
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

    <div class="grid-3">
      <div class="panel span-2">
        <div class="panel-head">
          <div class="panel-title">报告任务清单</div>
          <span class="panel-sub">年度报告异步生成记录，最近 {{ reports.length }} 条</span>
        </div>
        <el-table v-loading="loading" :data="reports" size="small" empty-text="暂无报告任务" max-height="420">
          <el-table-column label="报告名称" min-width="220">
            <template #default="{ row }">
              <div class="report-name">
                <strong>{{ row.reportYear }} 年度{{ reportTypeLabel(row.reportType) }}</strong>
                <span>{{ row.taskId }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="96" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="statusTagType(row.status)" effect="light">
                {{ statusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="文件大小" width="100" align="right">
            <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
          </el-table-column>
          <el-table-column label="创建人" width="96" align="center">
            <template #default="{ row }">{{ row.createdBy || '—' }}</template>
          </el-table-column>
          <el-table-column label="创建时间" width="150">
            <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="92" align="center">
            <template #default="{ row }">
              <el-button
                v-if="row.status === 'DONE'"
                link
                type="primary"
                :loading="downloadingId === row.taskId"
                @click="handleDownload(row)"
              >
                下载
              </el-button>
              <span v-else-if="row.status === 'FAILED'" class="fail-text" :title="row.message">生成失败</span>
              <span v-else class="pending-text">生成中</span>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="panel">
        <div class="panel-head">
          <div class="panel-title">评审与发布</div>
          <span class="panel-sub">系统外流程</span>
        </div>
        <el-alert
          type="info"
          :closable="false"
          show-icon
          title="评审与发布在系统外完成"
          description="本系统负责数据汇总与报告文件生成，专家评审、校内审批与对外发布由线下流程承担，系统不记录审批结论。"
        />
        <div class="process-list">
          <div v-for="step in processSteps" :key="step.title" class="process-item">
            <span class="process-dot" :class="step.state"></span>
            <div class="process-body">
              <strong>{{ step.title }}</strong>
              <span>{{ step.description }}</span>
            </div>
          </div>
        </div>
      </div>

      <div class="panel span-2">
        <div class="panel-head">
          <div class="panel-title">年度建设成果台账</div>
          <span class="panel-sub">按创建时间归集课程、知识技能点与项目案例</span>
        </div>
        <el-table v-loading="ledgerLoading" :data="ledger" size="small" empty-text="暂无成果记录">
          <el-table-column prop="year" label="年度" width="90" align="center" />
          <el-table-column prop="course" label="课程" width="90" align="right" />
          <el-table-column prop="point" label="知识技能点" width="110" align="right" />
          <el-table-column prop="project" label="项目案例" width="100" align="right" />
          <el-table-column label="合计" width="90" align="right">
            <template #default="{ row }">{{ row.course + row.point + row.project }}</template>
          </el-table-column>
        </el-table>
        <p class="ledger-note">
          仅统计已记录创建时间的成果；每年成果数据来自课程库、知识技能点库与项目案例库的真实记录。
        </p>
      </div>
    </div>

    <el-dialog v-model="createVisible" title="生成年度报告" width="420px" :close-on-click-modal="false">
      <el-form label-width="88px">
        <el-form-item label="报告年度">
          <el-input-number v-model="form.year" :min="2000" :max="2100" controls-position="right" />
        </el-form-item>
        <el-form-item label="输出格式">
          <el-radio-group v-model="form.format">
            <el-radio-button value="docx">Word</el-radio-button>
            <el-radio-button value="pdf">PDF</el-radio-button>
            <el-radio-button value="excel">Excel</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <p class="dialog-tip">报告由后台异步生成，完成后可在任务清单中下载。</p>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreate">开始生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import {
  CircleCheck,
  Clock,
  Plus,
  Refresh,
  Tickets,
  WarningFilled
} from '@element-plus/icons-vue'
import { fetchReportTasks, fetchReportTask, submitReportTask } from '@/api/data'
import { fetchCourses, fetchKnowledgePoints, fetchProjectCases } from '@/api/curriculum'
import { downloadFile } from '@/api/http'
import { formatDateTime, formatNumber, currentYear } from '@/utils/format'
import type { Course, KnowledgePoint, ProjectCase, ReportTask } from '@/types'

const loading = ref(false)
const ledgerLoading = ref(false)
const creating = ref(false)
const downloadingId = ref('')
const createVisible = ref(false)
const reports = ref<ReportTask[]>([])
const totalReports = ref(0)
const courses = ref<Course[]>([])
const points = ref<KnowledgePoint[]>([])
const projects = ref<ProjectCase[]>([])

const form = reactive<{ year: number; format: 'docx' | 'pdf' | 'excel' }>({
  year: currentYear(),
  format: 'docx'
})

const REPORT_TYPE_LABELS: Record<string, string> = {
  ANNUAL_DOCX: '人才需求分析报告（Word）',
  ANNUAL_PDF: '人才需求分析报告（PDF）',
  ANNUAL_EXCEL: '人才需求统计表（Excel）'
}

const STATUS_LABELS: Record<string, string> = {
  PENDING: '排队中',
  RUNNING: '生成中',
  DONE: '已完成',
  FAILED: '失败'
}

const statusCounts = computed(() => {
  const counts = { done: 0, running: 0, failed: 0 }
  reports.value.forEach((item) => {
    if (item.status === 'DONE') counts.done += 1
    else if (item.status === 'FAILED') counts.failed += 1
    else counts.running += 1
  })
  return counts
})

const kpiList = computed(() => [
  {
    label: '报告任务总数',
    value: formatNumber(totalReports.value),
    unit: '个',
    foot: '系统内全部生成任务',
    color: '#0e7c86',
    bg: 'rgba(14,124,134,.1)',
    icon: Tickets
  },
  {
    label: '已生成报告',
    value: formatNumber(statusCounts.value.done),
    unit: '份',
    foot: `基于最近 ${reports.value.length} 条任务`,
    color: '#12b5a5',
    bg: 'rgba(18,181,165,.12)',
    icon: CircleCheck
  },
  {
    label: '生成中任务',
    value: formatNumber(statusCounts.value.running),
    unit: '个',
    foot: '排队或后台渲染中',
    color: '#f59e0b',
    bg: 'rgba(245,158,11,.12)',
    icon: Clock
  },
  {
    label: '失败任务',
    value: formatNumber(statusCounts.value.failed),
    unit: '个',
    foot: '可在列表查看失败原因',
    color: '#ef6c6c',
    bg: 'rgba(239,108,108,.12)',
    icon: WarningFilled
  }
])

const processSteps = computed(() => {
  const generated = statusCounts.value.done > 0
  return [
    { title: '岗位数据汇总', description: '由数据服务实时聚合岗位样本与技能指标', state: 'done' },
    {
      title: '报告生成',
      description: generated ? '已完成至少一份年度报告' : '等待生成年度报告',
      state: generated ? 'done' : 'active'
    },
    { title: '专家评审', description: '系统外组织评审会并形成意见', state: 'external' },
    { title: '对外发布', description: '系统外完成审核与发布', state: 'external' }
  ]
})

const ledger = computed(() => {
  const rows = new Map<number, { year: number; course: number; point: number; project: number }>()
  const ensure = (year: number) => {
    let row = rows.get(year)
    if (!row) {
      row = { year, course: 0, point: 0, project: 0 }
      rows.set(year, row)
    }
    return row
  }
  const collect = (list: { createdAt?: string }[], key: 'course' | 'point' | 'project') => {
    list.forEach((item) => {
      if (!item.createdAt) return
      const date = dayjs(item.createdAt)
      if (!date.isValid()) return
      ensure(date.year())[key] += 1
    })
  }
  collect(courses.value, 'course')
  collect(points.value, 'point')
  collect(projects.value, 'project')
  return [...rows.values()].sort((a, b) => b.year - a.year)
})

function reportTypeLabel(type: string): string {
  return REPORT_TYPE_LABELS[type] ?? '年度报告'
}

function statusLabel(status: string): string {
  return STATUS_LABELS[status] ?? status
}

function statusTagType(status: string): 'success' | 'warning' | 'danger' | 'info' {
  if (status === 'DONE') return 'success'
  if (status === 'FAILED') return 'danger'
  if (status === 'RUNNING') return 'warning'
  return 'info'
}

function formatSize(bytes?: number): string {
  if (!bytes || bytes <= 0) return '—'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(2)} MB`
}

async function loadReports(): Promise<void> {
  loading.value = true
  try {
    const page = await fetchReportTasks(1, 50)
    reports.value = page?.records ?? []
    totalReports.value = page?.total ?? reports.value.length
  } catch {
    reports.value = []
    totalReports.value = 0
  } finally {
    loading.value = false
  }
}

async function loadLedger(): Promise<void> {
  ledgerLoading.value = true
  try {
    const [courseList, pointList, projectList] = await Promise.all([
      fetchCourses(),
      fetchKnowledgePoints(),
      fetchProjectCases()
    ])
    courses.value = Array.isArray(courseList) ? courseList : []
    points.value = Array.isArray(pointList) ? pointList : []
    projects.value = Array.isArray(projectList) ? projectList : []
  } catch {
    courses.value = []
    points.value = []
    projects.value = []
  } finally {
    ledgerLoading.value = false
  }
}

async function loadAll(): Promise<void> {
  await Promise.all([loadReports(), loadLedger()])
}

function openCreate(): void {
  form.year = currentYear()
  form.format = 'docx'
  createVisible.value = true
}

async function handleCreate(): Promise<void> {
  creating.value = true
  try {
    const task = await submitReportTask(form.format, form.year)
    createVisible.value = false
    ElMessage.success('报告任务已提交，正在后台生成')
    await loadReports()
    void pollTask(task.taskId)
  } finally {
    creating.value = false
  }
}

async function pollTask(taskId: string): Promise<void> {
  for (let i = 0; i < 10; i += 1) {
    await new Promise((resolve) => setTimeout(resolve, 1500))
    const task = await fetchReportTask(taskId).catch(() => null)
    if (!task || task.status === 'DONE' || task.status === 'FAILED') {
      await loadReports()
      if (task?.status === 'DONE') ElMessage.success('报告生成完成，可下载')
      if (task?.status === 'FAILED') ElMessage.error(task.message || '报告生成失败')
      return
    }
  }
  await loadReports()
}

async function handleDownload(task: ReportTask): Promise<void> {
  downloadingId.value = task.taskId
  const extension = task.fileName?.split('.').pop()
  const fallback = `${task.reportYear}年度人才需求分析报告.${extension || 'docx'}`
  try {
    await downloadFile(`/data/reports/async/${task.taskId}/download`, undefined, fallback)
  } finally {
    downloadingId.value = ''
  }
}

onMounted(loadAll)
</script>

<style scoped>
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.kpi-icon {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.report-name {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.report-name strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-800);
}

.report-name span {
  font-size: 11px;
  color: var(--ink-400);
}

.fail-text {
  font-size: 12px;
  color: #ef6c6c;
  cursor: help;
}

.pending-text {
  font-size: 12px;
  color: var(--ink-400);
}

.process-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-top: 18px;
}

.process-item {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.process-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  margin-top: 5px;
  flex: 0 0 9px;
  background: #cbd5e1;
}

.process-dot.done {
  background: #12b5a5;
}

.process-dot.active {
  background: #f59e0b;
}

.process-dot.external {
  background: #94a3b8;
}

.process-body {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.process-body strong {
  font-size: 13px;
  color: var(--ink-800);
}

.process-body span {
  font-size: 11.5px;
  color: var(--ink-400);
}

.ledger-note {
  margin: 12px 0 0;
  font-size: 11.5px;
  color: var(--ink-400);
}

.dialog-tip {
  margin: 0;
  font-size: 12px;
  color: var(--ink-400);
}

@media (max-width: 1279px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 860px) {
  .kpi-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
