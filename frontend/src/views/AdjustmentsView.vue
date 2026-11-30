<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>{{ plan ? plan.planYear : '2027' }}级专业动态调整建议</h1>
        <p>依据长三角产业分析与岗位数据生成，经院内评审、校级审批后进入培养方案修订。</p>
      </div>
      <div class="head-actions">
        <el-tag v-if="readOnly" type="info" effect="plain" round>只读模式</el-tag>
        <el-button :icon="Refresh" :loading="loading" @click="loadPlan(true)">刷新数据</el-button>
      </div>
    </div>

    <div v-if="plan" class="cycle-bar">
      <div class="cycle-main">
        <span class="cycle-badge">
          <el-icon :size="18"><Calendar /></el-icon>
        </span>
        <div>
          <strong>{{ plan.planYear }}级人才培养方案调整周期</strong>
          <span>{{ plan.cycleStart }} 至 {{ plan.cycleEnd }} · 当前处于「{{ plan.stage }}」阶段</span>
        </div>
      </div>
      <div class="cycle-meta">
        <span>数据依据：{{ plan.dataVersion }}</span>
        <span>生成于 {{ plan.generatedAt }}</span>
      </div>
    </div>

    <div v-if="plan" class="kpi-grid">
      <div v-for="item in kpiList" :key="item.label" class="kpi-card">
        <div class="kpi-label">
          <span class="kpi-icon" :style="{ background: item.bg, color: item.color }">
            <el-icon :size="17"><component :is="item.icon" /></el-icon>
          </span>
          {{ item.label }}
        </div>
        <div class="kpi-value">{{ item.value }}<small>条</small></div>
        <div class="kpi-foot">{{ item.foot }}</div>
      </div>
    </div>

    <div v-loading="loading" class="plan-grid">
      <div class="panel list-panel">
        <div class="panel-head">
          <div class="panel-title">调整建议清单</div>
          <span class="panel-sub">共 {{ plan?.totalCount ?? 0 }} 条建议，按分类筛选查看</span>
        </div>

        <div class="filter-chips">
          <button
            v-for="option in filterOptions"
            :key="option.key"
            type="button"
            class="filter-chip"
            :class="{ active: activeCategory === option.key }"
            @click="activeCategory = option.key"
          >
            {{ option.label }}
            <span>{{ option.count }}</span>
          </button>
        </div>

        <div v-if="filteredItems.length" class="advice-list">
          <article v-for="item in filteredItems" :key="item.id" class="advice-card">
            <div class="card-top">
              <span class="pill" :class="`cat-${CATEGORY_META[item.category].tone}`">
                {{ CATEGORY_META[item.category].label }}
              </span>
              <span class="pill" :class="`pri-${PRIORITY_META[item.priority].tone}`">
                {{ PRIORITY_META[item.priority].label }}
              </span>
              <span class="advice-code">{{ item.suggestionNo }}</span>
              <span class="advice-status" :class="{ adopted: item.status === 'ADOPTED' }">
                {{ item.status === 'ADOPTED' ? '已采纳' : '待确认' }}
              </span>
            </div>

            <h3 class="advice-title">{{ item.title }}</h3>
            <p class="advice-basis">{{ item.basis }}</p>

            <div class="metric-row">
              <span v-for="metric in item.metrics" :key="metric.label" class="metric-chip">
                {{ metric.label }} <strong>{{ metric.value }}</strong>
              </span>
            </div>

            <div class="card-foot">
              <div class="scope">
                责任单位：{{ item.ownerUnit }} · 影响范围：{{ item.impactScope }}
              </div>
              <div class="card-actions">
                <el-button text @click="openDetail(item)">查看详情</el-button>
                <el-button
                  v-if="!readOnly"
                  :type="item.status === 'ADOPTED' ? 'success' : 'primary'"
                  :plain="item.status === 'ADOPTED'"
                  :disabled="item.status === 'ADOPTED'"
                  :loading="adoptingId === item.id"
                  @click="handleAdopt(item)"
                >
                  {{ item.status === 'ADOPTED' ? '已采纳' : '采纳建议' }}
                </el-button>
              </div>
            </div>
          </article>
        </div>
        <div v-else class="empty-block">
          <strong>{{ plan ? '该分类下暂无建议' : '暂未获取到调整建议' }}</strong>
          <span v-if="!plan">请检查数据服务后点击“刷新数据”重试</span>
        </div>
      </div>

      <div class="side-col">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">本栏建议依据</div>
            <span class="panel-sub" v-if="plan">{{ plan.dataVersion }}</span>
          </div>
          <dl v-if="plan" class="basis-list">
            <div>
              <dt>数据版本</dt>
              <dd>{{ plan.dataVersion }}</dd>
            </div>
            <div>
              <dt>样本企业 / 岗位</dt>
              <dd>{{ formatNumber(plan.sampleCompanyCount) }} 家 / {{ formatNumber(plan.sampleJobCount) }} 个</dd>
            </div>
            <div>
              <dt>平均月薪</dt>
              <dd class="salary">¥{{ formatNumber(Math.round(plan.salaryAvg)) }}</dd>
            </div>
            <div>
              <dt>需求技能样本</dt>
              <dd>{{ plan.skillSampleCount }} 项</dd>
            </div>
            <div>
              <dt>已采纳建议</dt>
              <dd>{{ plan.adoptedCount }} / {{ plan.totalCount }} 条</dd>
            </div>
          </dl>
          <p class="basis-note">
            建议由岗位样本量、技能热度及样本占比实时生成，数字随 data-service 岗位数据变化；评审进度仅反映本栏建议的采纳状态。
          </p>
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">评审进度</div>
            <span class="panel-sub">共 4 个阶段</span>
          </div>
          <ol v-if="plan" class="progress-list">
            <li
              v-for="step in plan.progress"
              :key="step.key"
              class="progress-item"
              :class="`is-${step.status.toLowerCase().replace('_', '-')}`"
            >
              <span class="progress-dot">
                <el-icon v-if="step.status === 'DONE'" :size="12"><Check /></el-icon>
              </span>
              <div class="progress-main">
                <div class="progress-title">
                  <strong>{{ step.title }}</strong>
                  <span class="progress-state">{{ STEP_LABELS[step.status] }}</span>
                </div>
                <p>{{ step.description }}</p>
                <small v-if="step.time">{{ step.time }}</small>
              </div>
            </li>
          </ol>
        </div>
      </div>
    </div>

    <div v-if="!plan && !loading" class="panel empty-block">
      <strong>暂未获取到调整建议</strong>
      <span>请确认数据服务已启动后重试</span>
      <el-button type="primary" plain @click="loadPlan(true)">重新加载</el-button>
    </div>

    <el-dialog v-model="detailVisible" title="调整建议详情" width="680px">
      <div v-if="activeItem" class="detail">
        <div class="card-top">
          <span class="pill" :class="`cat-${CATEGORY_META[activeItem.category].tone}`">
            {{ CATEGORY_META[activeItem.category].label }}
          </span>
          <span class="pill" :class="`pri-${PRIORITY_META[activeItem.priority].tone}`">
            {{ PRIORITY_META[activeItem.priority].label }}
          </span>
          <span class="advice-code">{{ activeItem.suggestionNo }}</span>
          <span class="advice-status" :class="{ adopted: activeItem.status === 'ADOPTED' }">
            {{ activeItem.status === 'ADOPTED' ? '已采纳' : '待确认' }}
          </span>
        </div>
        <h3 class="advice-title">{{ activeItem.title }}</h3>
        <p class="advice-basis">{{ activeItem.basis }}</p>
        <div class="metric-row">
          <span v-for="metric in activeItem.metrics" :key="metric.label" class="metric-chip">
            {{ metric.label }} <strong>{{ metric.value }}</strong>
          </span>
        </div>
        <el-descriptions :column="2" border size="small" class="detail-table">
          <el-descriptions-item label="建议编号">{{ activeItem.suggestionNo }}</el-descriptions-item>
          <el-descriptions-item label="计划年度">{{ activeItem.planYear }} 级</el-descriptions-item>
          <el-descriptions-item label="责任单位">{{ activeItem.ownerUnit || '—' }}</el-descriptions-item>
          <el-descriptions-item label="影响范围">{{ activeItem.impactScope || '—' }}</el-descriptions-item>
          <el-descriptions-item label="生成时间">{{ activeItem.generatedAt || '—' }}</el-descriptions-item>
          <el-descriptions-item label="采纳状态">
            {{ activeItem.status === 'ADOPTED' ? `已采纳${activeItem.adoptedBy ? ' · ' + activeItem.adoptedBy : ''}` : '待确认' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button
          v-if="activeItem && !readOnly && activeItem.status === 'PENDING'"
          type="primary"
          :loading="adoptingId === activeItem.id"
          @click="handleAdopt(activeItem)"
        >
          采纳建议
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Calendar,
  Check,
  Collection,
  DataAnalysis,
  Guide,
  Reading,
  Refresh
} from '@element-plus/icons-vue'
import { adoptAdjustment, fetchAdjustmentPlan } from '@/api/adjustments'
import { useAuthStore } from '@/stores/auth'
import { MANAGE_CURRICULUM_ROLES } from '@/utils/constants'
import type {
  AdjustmentCategory,
  AdjustmentItem,
  AdjustmentPlan,
  AdjustmentPriority,
  AdjustmentStepStatus
} from '@/types'

const CATEGORY_META: Record<AdjustmentCategory, { label: string; tone: string }> = {
  DIRECTION: { label: '专业方向', tone: 'blue' },
  COURSE: { label: '课程内容', tone: 'green' },
  SKILL: { label: '技能新点', tone: 'violet' }
}

const PRIORITY_META: Record<AdjustmentPriority, { label: string; tone: string }> = {
  HIGH: { label: '高优先级', tone: 'high' },
  MEDIUM: { label: '中优先级', tone: 'medium' },
  LOW: { label: '低优先级', tone: 'low' }
}

const STEP_LABELS: Record<AdjustmentStepStatus, string> = {
  DONE: '已完成',
  IN_PROGRESS: '进行中',
  NOT_STARTED: '未发起'
}

const auth = useAuthStore()
const plan = ref<AdjustmentPlan | null>(null)
const loading = ref(false)
const activeCategory = ref<'ALL' | AdjustmentCategory>('ALL')
const detailVisible = ref(false)
const activeItem = ref<AdjustmentItem | null>(null)
const adoptingId = ref<number | null>(null)

const readOnly = computed(() => !auth.hasRole(MANAGE_CURRICULUM_ROLES))

const filterOptions = computed(() => {
  const items = plan.value?.items ?? []
  return [
    { key: 'ALL' as const, label: '全部', count: items.length },
    { key: 'DIRECTION' as const, label: '专业方向', count: countBy('DIRECTION') },
    { key: 'COURSE' as const, label: '课程内容', count: countBy('COURSE') },
    { key: 'SKILL' as const, label: '技能新点', count: countBy('SKILL') }
  ]
})

const filteredItems = computed(() => {
  const items = plan.value?.items ?? []
  if (activeCategory.value === 'ALL') return items
  return items.filter((item) => item.category === activeCategory.value)
})

const kpiList = computed(() => {
  const items = plan.value?.items ?? []
  const high = items.filter((item) => item.priority === 'HIGH').length
  const direction = items.filter((item) => item.category === 'DIRECTION')
  const course = items.filter((item) => item.category === 'COURSE')
  const skill = items.filter((item) => item.category === 'SKILL')
  return [
    {
      label: '建议总数',
      value: items.length,
      foot: `高优先级 ${high} 条`,
      icon: DataAnalysis,
      color: '#0e7c86',
      bg: 'rgba(18, 181, 165, 0.12)'
    },
    {
      label: '专业方向',
      value: direction.length,
      foot: `高优先级 ${direction.filter((item) => item.priority === 'HIGH').length} 条`,
      icon: Guide,
      color: '#1e88e5',
      bg: 'rgba(30, 136, 229, 0.12)'
    },
    {
      label: '课程调整',
      value: course.length,
      foot: `高优先级 ${course.filter((item) => item.priority === 'HIGH').length} 条`,
      icon: Reading,
      color: '#0f9f7f',
      bg: 'rgba(15, 159, 127, 0.12)'
    },
    {
      label: '技能新点',
      value: skill.length,
      foot: `高优先级 ${skill.filter((item) => item.priority === 'HIGH').length} 条`,
      icon: Collection,
      color: '#7c3aed',
      bg: 'rgba(124, 58, 237, 0.12)'
    }
  ]
})

function countBy(category: AdjustmentCategory): number {
  return (plan.value?.items ?? []).filter((item) => item.category === category).length
}

function formatNumber(value: number): string {
  return value.toLocaleString('zh-CN')
}

function openDetail(item: AdjustmentItem): void {
  activeItem.value = item
  detailVisible.value = true
}

async function loadPlan(regenerate = false): Promise<void> {
  loading.value = true
  try {
    plan.value = await fetchAdjustmentPlan(regenerate)
    if (activeItem.value) {
      activeItem.value = plan.value.items.find((item) => item.id === activeItem.value?.id) ?? activeItem.value
    }
  } catch {
    plan.value = null
  } finally {
    loading.value = false
  }
}

async function handleAdopt(item: AdjustmentItem): Promise<void> {
  if (item.status === 'ADOPTED' || adoptingId.value !== null) return
  try {
    await ElMessageBox.confirm(
      `确认采纳建议「${item.title}」？采纳后将计入评审进度。`,
      '采纳建议',
      { confirmButtonText: '确认采纳', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  adoptingId.value = item.id
  try {
    await adoptAdjustment(item.id)
    ElMessage.success('已采纳该建议')
    await loadPlan()
  } finally {
    adoptingId.value = null
  }
}

onMounted(() => loadPlan())
</script>

<style scoped>
.cycle-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 14px 20px;
  border-radius: var(--radius-lg);
  border: 1px solid rgba(18, 181, 165, 0.18);
  background: linear-gradient(90deg, rgba(18, 181, 165, 0.08), rgba(34, 211, 238, 0.05));
  box-shadow: var(--shadow-sm);
}

.cycle-main {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cycle-badge {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #0e7c86;
  background: #ffffff;
  box-shadow: 0 4px 12px rgba(14, 124, 134, 0.16);
}

.cycle-main strong {
  display: block;
  font-size: 14px;
  color: var(--ink-900);
}

.cycle-main span {
  font-size: 12px;
  color: var(--ink-500);
}

.cycle-meta {
  display: flex;
  align-items: center;
  gap: 18px;
  font-size: 12px;
  color: var(--ink-500);
  flex-wrap: wrap;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.kpi-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.plan-grid {
  display: grid;
  grid-template-columns: minmax(0, 2.1fr) minmax(300px, 1fr);
  gap: 16px;
  align-items: start;
}

.list-panel {
  min-height: 320px;
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.filter-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: #f6f9fd;
  color: var(--ink-700);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.filter-chip span {
  font-size: 11px;
  color: var(--ink-400);
}

.filter-chip:hover {
  border-color: rgba(18, 181, 165, 0.4);
  color: var(--brand);
}

.filter-chip.active {
  border-color: transparent;
  background: linear-gradient(90deg, #12b5a5, #0e7c86);
  color: #ffffff;
  box-shadow: 0 6px 14px rgba(14, 124, 134, 0.22);
}

.filter-chip.active span {
  color: rgba(255, 255, 255, 0.82);
}

.advice-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.advice-card {
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  padding: 16px 18px;
  background: #ffffff;
  transition: box-shadow 0.2s ease, border-color 0.2s ease;
}

.advice-card:hover {
  border-color: rgba(18, 181, 165, 0.3);
  box-shadow: var(--shadow-sm);
}

.card-top {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.pill {
  padding: 2px 9px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
  line-height: 18px;
}

.cat-blue {
  background: rgba(30, 136, 229, 0.12);
  color: #1e88e5;
}

.cat-green {
  background: rgba(18, 181, 165, 0.14);
  color: #0e7c86;
}

.cat-violet {
  background: rgba(124, 58, 237, 0.12);
  color: #7c3aed;
}

.pri-high {
  background: rgba(239, 108, 108, 0.14);
  color: #d64545;
}

.pri-medium {
  background: rgba(245, 158, 11, 0.16);
  color: #b45309;
}

.pri-low {
  background: rgba(100, 116, 139, 0.12);
  color: #64748b;
}

.advice-code {
  font-size: 12px;
  color: var(--ink-400);
  font-variant-numeric: tabular-nums;
}

.advice-status {
  margin-left: auto;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 11px;
  color: #b45309;
  background: rgba(245, 158, 11, 0.14);
}

.advice-status.adopted {
  color: #0e7c86;
  background: rgba(18, 181, 165, 0.14);
}

.advice-title {
  margin: 10px 0 6px;
  font-size: 15px;
  font-weight: 650;
  color: var(--ink-900);
}

.advice-basis {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink-500);
}

.metric-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.metric-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 6px;
  background: #f6f9fd;
  border: 1px solid var(--line);
  font-size: 12px;
  color: var(--ink-500);
}

.metric-chip strong {
  color: var(--brand);
  font-weight: 600;
}

.card-foot {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
}

.scope {
  font-size: 12px;
  color: var(--ink-400);
}

.card-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.side-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.basis-list {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.basis-list > div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 12px;
}

.basis-list dt {
  color: var(--ink-400);
}

.basis-list dd {
  margin: 0;
  color: var(--ink-900);
  font-weight: 600;
  text-align: right;
}

.basis-list dd.salary {
  color: #d64545;
  font-size: 14px;
}

.basis-note {
  margin: 14px 0 0;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink-400);
}

.progress-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.progress-item {
  position: relative;
  display: flex;
  gap: 12px;
  padding-left: 4px;
}

.progress-item:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 12px;
  top: 20px;
  bottom: -16px;
  width: 1px;
  background: var(--line);
}

.progress-dot {
  width: 18px;
  height: 18px;
  flex: 0 0 18px;
  margin-top: 2px;
  border-radius: 50%;
  border: 2px solid #cbd5e1;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  z-index: 1;
}

.progress-item.is-done .progress-dot {
  border-color: #12b5a5;
  background: #12b5a5;
}

.progress-item.is-in-progress .progress-dot {
  border-color: #f59e0b;
  background: #ffffff;
  box-shadow: 0 0 0 4px rgba(245, 158, 11, 0.16);
}

.progress-main p {
  margin: 3px 0 0;
  font-size: 12px;
  color: var(--ink-400);
  line-height: 1.6;
}

.progress-main small {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink-400);
}

.progress-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.progress-title strong {
  font-size: 13px;
  color: var(--ink-900);
}

.progress-state {
  font-size: 11px;
  color: var(--ink-400);
}

.progress-item.is-done .progress-state {
  color: #0e7c86;
}

.progress-item.is-in-progress .progress-state {
  color: #b45309;
}

.detail-table {
  margin-top: 16px;
}

@media (max-width: 1200px) {
  .plan-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 900px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .kpi-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .advice-status {
    margin-left: 0;
  }
}
</style>
