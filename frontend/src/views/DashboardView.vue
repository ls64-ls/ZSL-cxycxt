<template>
  <div class="page dashboard">
    <div class="page-head">
      <div>
        <h1>产业数据看板</h1>
        <p>长三角软件产业人才需求总览，覆盖岗位趋势、技能结构、区域分布与专业建设依据。</p>
      </div>
      <div class="head-actions">
        <el-select v-model="quarter" style="width: 128px" @change="load">
          <el-option v-for="item in quarterOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="region" style="width: 130px" @change="load">
          <el-option v-for="item in regionOptions" :key="item" :label="item === '全部' ? '全部区域' : item" :value="item" />
        </el-select>
        <el-button :loading="loading" :icon="Refresh" @click="load">刷新</el-button>
        <el-button type="primary" :icon="Document" @click="router.push('/reports')">生成报告</el-button>
      </div>
    </div>

    <el-alert v-if="error" type="error" :closable="false" show-icon :title="error" class="page-alert">
      <template #default>
        <span>图表数据加载失败，请确认网关与数据服务已启动后重试。</span>
        <el-button link type="primary" @click="load">重新加载</el-button>
      </template>
    </el-alert>

    <div class="kpi-grid">
      <div v-for="(item, index) in kpiList" :key="item.label" class="kpi-card">
        <div class="kpi-label">
          <span class="kpi-icon" :style="{ background: item.bg, color: item.color }">
            <el-icon :size="17"><component :is="item.icon" /></el-icon>
          </span>
          {{ item.label }}
        </div>
        <div class="kpi-value">
          {{ item.value }}<small v-if="item.unit">{{ item.unit }}</small>
        </div>
        <div class="kpi-foot">{{ item.foot }}</div>
        <span class="kpi-index">0{{ index + 1 }}</span>
      </div>
    </div>

    <div v-if="!loading && !hasData" class="panel empty-panel">
      <el-empty description="暂无数据，请先导入岗位样本">
        <el-button type="primary" :icon="UploadFilled" @click="goImport">前往岗位数据导入</el-button>
      </el-empty>
    </div>

    <template v-else>
      <div class="grid grid-3">
        <div class="panel span-2">
          <div class="panel-head">
            <div class="panel-title">岗位需求月度趋势</div>
            <span class="panel-sub">按采集月份统计岗位样本量</span>
          </div>
          <BaseChart :option="trendOption" :loading="loading" :empty="trendData.length === 0" empty-text="暂无趋势数据" height="310px" />
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">薪资区间分布</div>
            <span class="panel-sub">单位：岗位数</span>
          </div>
          <BaseChart :option="salaryOption" :loading="loading" :empty="salaryData.length === 0" empty-text="暂无薪资数据" height="310px" />
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">区域分布</div>
            <span class="panel-sub">江苏 / 浙江 / 上海 / 安徽</span>
          </div>
          <BaseChart :option="regionOption" :loading="loading" :empty="regionData.length === 0" empty-text="暂无区域数据" height="300px" />
        </div>

        <div class="panel span-2">
          <div class="panel-head">
            <div class="panel-title">长三角岗位区域地图</div>
            <span class="panel-sub">按省份展示岗位样本分布</span>
          </div>
          <BaseChart :option="mapOption" :loading="loading" :empty="regionData.length === 0" empty-text="暂无区域数据" height="300px" />
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">技能词云</div>
            <span class="panel-sub">高频技能标签 Top 30</span>
          </div>
          <BaseChart :option="wordCloudOption" :loading="loading" :empty="heat.length === 0" empty-text="暂无技能标签数据" height="300px" />
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">岗位热度 Top 10</div>
            <span class="panel-sub">按岗位样本量排序</span>
          </div>
          <BaseChart :option="topJobsOption" :loading="loading" :empty="topJobs.length === 0" empty-text="暂无岗位热度数据" height="300px" />
        </div>

        <div class="panel span-2">
          <div class="panel-head">
            <div class="panel-title">企业招聘 Top 10</div>
            <span class="panel-sub">发布岗位样本数量领先的企业</span>
          </div>
          <div v-if="topCompanies.length === 0" class="empty-block">
            <strong>暂无企业排行数据</strong>
            <span>导入岗位样本后自动生成企业招聘排行</span>
          </div>
          <div v-else class="company-grid">
            <div v-for="(company, index) in topCompanies" :key="company.name" class="company-item">
              <span class="rank" :class="rankClass(index)">{{ index + 1 }}</span>
              <span class="company-name" :title="company.name">{{ company.name }}</span>
              <span class="company-bar">
                <span :style="{ width: `${companyPercent(company.count)}%` }"></span>
              </span>
              <span class="company-count">{{ formatNumber(company.count) }}</span>
            </div>
          </div>
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">高频技能</div>
            <span class="panel-sub">Top 8</span>
          </div>
          <div v-if="topSkillsList.length === 0" class="empty-block">
            <strong>暂无技能数据</strong>
          </div>
          <div v-else class="skill-list">
            <div v-for="(skill, index) in topSkillsList" :key="skill.name" class="skill-item">
              <span class="skill-rank">{{ index + 1 }}</span>
              <div class="skill-info">
                <div class="skill-line">
                  <span class="skill-name">{{ skill.name }}</span>
                  <span class="skill-count">{{ formatNumber(skill.count) }}</span>
                </div>
                <div class="skill-track">
                  <span :style="{ width: `${skillPercent(skill.count)}%` }"></span>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="panel span-2">
          <div class="panel-head">
            <div class="panel-title">重点岗位需求明细</div>
            <span class="panel-sub">按样本量排序，占比基于当前筛选口径</span>
          </div>
          <el-table v-if="topJobDetails.length > 0" :data="topJobDetails" size="small">
            <el-table-column prop="name" label="岗位名称" min-width="150" show-overflow-tooltip />
            <el-table-column label="岗位样本" width="96" align="right">
              <template #default="{ row }">{{ formatNumber(row.count) }}</template>
            </el-table-column>
            <el-table-column label="需求占比" width="96" align="right">
              <template #default="{ row }">{{ row.share.toFixed(2) }}%</template>
            </el-table-column>
            <el-table-column prop="coreSkills" label="核心技能" min-width="220" show-overflow-tooltip />
            <el-table-column label="需求等级" width="98" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="levelTagType(row.level)" effect="light">{{ row.level }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
          <div v-else class="empty-block">
            <strong>暂无重点岗位数据</strong>
            <span>导入岗位样本后自动生成</span>
          </div>
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">AI 协同岗位结构</div>
            <span class="panel-sub">按岗位名称关键词归类</span>
          </div>
          <BaseChart :option="aiStructureOption" :loading="insightLoading" :empty="aiStructure.length === 0" empty-text="暂无 AI 岗位样本" height="300px" />
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">新兴技能预警</div>
            <span class="panel-sub">近 90 天对比上一周期</span>
          </div>
          <div v-if="emergingSkills.length === 0" class="empty-block">
            <strong>暂无新兴技能信号</strong>
            <span>需要连续两个周期的技能样本</span>
          </div>
          <div v-else class="skill-list">
            <div v-for="(skill, index) in emergingSkills" :key="skill.name" class="skill-item">
              <span class="skill-rank">{{ index + 1 }}</span>
              <div class="skill-info">
                <div class="skill-line">
                  <span class="skill-name">{{ skill.name }}</span>
                  <span class="skill-count">{{ formatNumber(skill.recentCount) }} 次</span>
                </div>
                <div class="skill-track">
                  <span :style="{ width: `${growthPercent(skill)}%` }"></span>
                </div>
              </div>
              <span class="growth-tag" :class="growthClass(skill)">{{ growthText(skill) }}</span>
            </div>
          </div>
        </div>

        <div class="panel span-2">
          <div class="panel-head">
            <div class="panel-title">数据溯源与质量</div>
            <span class="panel-sub">最近一次导入任务与质检结果</span>
          </div>
          <div v-if="!latestTask" class="empty-block">
            <strong>暂无导入记录</strong>
            <span>前往「数据导入与分析」导入岗位样本</span>
          </div>
          <div v-else class="quality-grid">
            <div class="quality-item">
              <span class="quality-label">最近导入任务</span>
              <strong class="quality-value quality-file" :title="latestTask.fileName || latestTask.taskId">
                {{ latestTask.fileName || latestTask.taskId }}
              </strong>
              <span class="quality-foot">{{ formatDateTime(latestTask.createdAt) }}</span>
            </div>
            <div class="quality-item">
              <span class="quality-label">导入状态</span>
              <strong class="quality-value">
                <el-tag size="small" :type="taskTagType(latestTask.status)" effect="light">
                  {{ TASK_STATUS_LABELS[latestTask.status] || latestTask.status }}
                </el-tag>
              </strong>
              <span class="quality-foot">成功 {{ formatNumber(latestTask.success) }} / 失败 {{ formatNumber(latestTask.failed) }}</span>
            </div>
            <div class="quality-item">
              <span class="quality-label">质检问题</span>
              <strong class="quality-value">
                {{ quality ? formatNumber(quality.issueCount) : '—' }}<small> 项</small>
              </strong>
              <span class="quality-foot">{{ quality ? `已校验 ${formatNumber(quality.checked)} 条样本` : '质检报告尚未生成' }}</span>
            </div>
            <div class="quality-item">
              <span class="quality-label">数据更新时间</span>
              <strong class="quality-value">{{ insight?.latestUpdatedAt || '—' }}</strong>
              <span class="quality-foot">来源：岗位样本库最新写入时间</span>
            </div>
          </div>
          <div class="quality-links">
            <el-button link type="primary" @click="router.push('/jobs')">查看数据导入与分析</el-button>
            <span class="quality-note">看板指标均由岗位样本实时聚合，未使用演示数据；AI 岗位按岗位名称关键词识别。</span>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import type { EChartsOption } from 'echarts'
import 'echarts-wordcloud'
import dayjs from 'dayjs'
import { Briefcase, CollectionTag, Cpu, Document, OfficeBuilding, Refresh, UploadFilled } from '@element-plus/icons-vue'
import BaseChart from '@/components/BaseChart.vue'
import changsanjiaoGeo from '@/assets/geo/changsanjiao.json'
import {
  fetchDashboardInsight,
  fetchImportTasks,
  fetchJobStats,
  fetchQualityReport,
  fetchSkillHeat
} from '@/api/data'
import type { DashboardQuery } from '@/api/data'
import { CHART_COLORS, REGION_FILTER_OPTIONS, TASK_STATUS_LABELS } from '@/utils/constants'
import { formatDateTime, formatNumber } from '@/utils/format'
import type {
  DashboardInsight,
  EmergingSkill,
  ImportTask,
  JobStats,
  NameCount,
  NameValue,
  QualityReport
} from '@/types'

echarts.registerMap('changsanjiao', changsanjiaoGeo as Parameters<typeof echarts.registerMap>[1])

const REGION_GEO_NAME: Record<string, string> = {
  江苏: '江苏省',
  浙江: '浙江省',
  上海: '上海市',
  安徽: '安徽省'
}

const router = useRouter()

const regionOptions = REGION_FILTER_OPTIONS
const region = ref('全部')
const quarter = ref('ALL')
const availableQuarters = ref<{ label: string; value: string }[]>([])
const loading = ref(false)
const insightLoading = ref(false)
const error = ref('')
const stats = ref<JobStats | null>(null)
const heat = ref<NameValue[]>([])
const insight = ref<DashboardInsight | null>(null)
const latestTask = ref<ImportTask | null>(null)
const quality = ref<QualityReport | null>(null)

const quarterOptions = computed(() => [{ label: '全部时间', value: 'ALL' }, ...availableQuarters.value])
const aiStructure = computed(() => insight.value?.aiStructure ?? [])
const emergingSkills = computed(() => insight.value?.emergingSkills ?? [])
const topJobDetails = computed(() => insight.value?.topJobDetails ?? [])

const trendData = computed(() => stats.value?.trend ?? [])
const salaryData = computed(() => stats.value?.salaryDistribution ?? [])
const regionData = computed(() => stats.value?.regionDistribution ?? [])
const topJobs = computed(() => (stats.value?.topJobs ?? []).slice(0, 10))
const topCompanies = computed(() => (stats.value?.topCompanies ?? []).slice(0, 10))
const topSkillsList = computed<NameCount[]>(() => {
  const skills = stats.value?.topSkills ?? []
  if (skills.length > 0) return skills.slice(0, 8)
  return heat.value.slice(0, 8).map((item) => ({ name: item.name, count: item.value }))
})

const hasData = computed(() => {
  const s = stats.value
  if (!s) return false
  return Boolean(
    s.totalCount ||
      s.companyCount ||
      s.trend?.length ||
      s.salaryDistribution?.length ||
      s.regionDistribution?.length ||
      s.topJobs?.length ||
      s.topCompanies?.length ||
      heat.value.length
  )
})

const kpiList = computed(() => {
  const s = stats.value
  const aiRatio = insight.value?.aiJobRatio
  return [
    {
      label: '岗位需求总量',
      value: formatNumber(s?.totalCount ?? 0),
      unit: '条',
      foot: region.value === '全部' ? '覆盖长三角四地' : `当前区域：${region.value}`,
      color: '#0e7c86',
      bg: 'rgba(14,124,134,.1)',
      icon: Briefcase
    },
    {
      label: '技能标签数量',
      value: formatNumber(heat.value.length || s?.topSkills?.length || 0),
      unit: '个',
      foot: 'AI 抽取并标准化后的标签',
      color: '#12b5a5',
      bg: 'rgba(18,181,165,.12)',
      icon: CollectionTag
    },
    {
      label: 'AI 岗位占比',
      value: aiRatio === undefined ? '—' : aiRatio.toFixed(1),
      unit: aiRatio === undefined ? '' : '%',
      foot: '按岗位名称关键词识别',
      color: '#6366f1',
      bg: 'rgba(99,102,241,.12)',
      icon: Cpu
    },
    {
      label: '数据覆盖企业',
      value: formatNumber(s?.companyCount ?? 0),
      unit: '家',
      foot: '去重后的招聘企业',
      color: '#1e88e5',
      bg: 'rgba(30,136,229,.1)',
      icon: OfficeBuilding
    }
  ]
})

const axisLabel = { color: '#7b8da3', fontSize: 11 }
const splitLine = { lineStyle: { color: 'rgba(15,37,64,.06)' } }

const trendOption = computed<EChartsOption>(() => ({
  grid: { left: 10, right: 20, top: 24, bottom: 6, containLabel: true },
  tooltip: { trigger: 'axis', backgroundColor: '#ffffff', borderColor: 'rgba(15,37,64,.1)', textStyle: { color: '#10233b' } },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: trendData.value.map((item) => item.month),
    axisLine: { lineStyle: { color: 'rgba(15,37,64,.12)' } },
    axisTick: { show: false },
    axisLabel
  },
  yAxis: { type: 'value', axisLabel, splitLine },
  series: [
    {
      name: '岗位数',
      type: 'line',
      smooth: true,
      symbolSize: 7,
      data: trendData.value.map((item) => item.count),
      itemStyle: { color: '#0e7c86' },
      lineStyle: { width: 3, color: '#12b5a5' },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(18,181,165,.34)' },
          { offset: 1, color: 'rgba(18,181,165,.02)' }
        ])
      }
    }
  ]
}))

const salaryOption = computed<EChartsOption>(() => ({
  grid: { left: 8, right: 16, top: 26, bottom: 6, containLabel: true },
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: salaryData.value.map((item) => item.name),
    axisLine: { lineStyle: { color: 'rgba(15,37,64,.12)' } },
    axisTick: { show: false },
    axisLabel: { ...axisLabel, interval: 0 }
  },
  yAxis: { type: 'value', axisLabel, splitLine },
  series: [
    {
      name: '岗位数',
      type: 'bar',
      barWidth: '48%',
      data: salaryData.value.map((item) => item.count),
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#38bdf8' },
          { offset: 1, color: '#0e7c86' }
        ])
      }
    }
  ]
}))

const regionOption = computed<EChartsOption>(() => ({
  color: CHART_COLORS,
  tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 条（{d}%）' },
  legend: { bottom: 0, icon: 'circle', itemWidth: 9, itemHeight: 9, textStyle: { color: '#64748b', fontSize: 12 } },
  series: [
    {
      name: '区域分布',
      type: 'pie',
      radius: ['48%', '72%'],
      center: ['50%', '43%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#ffffff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      emphasis: {
        label: { show: true, fontSize: 14, fontWeight: 600, formatter: '{b}\n{d}%' }
      },
      data: regionData.value.map((item) => ({ name: item.name, value: item.count }))
    }
  ]
}))

const aiStructureOption = computed<EChartsOption>(() => ({
  color: CHART_COLORS,
  tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 条（{d}%）' },
  legend: { bottom: 0, icon: 'circle', itemWidth: 9, itemHeight: 9, textStyle: { color: '#64748b', fontSize: 12 } },
  series: [
    {
      name: 'AI 协同岗位',
      type: 'pie',
      radius: ['46%', '70%'],
      center: ['50%', '43%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#ffffff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      emphasis: {
        label: { show: true, fontSize: 13, fontWeight: 600, formatter: '{b}\n{d}%' }
      },
      data: aiStructure.value.map((item) => ({ name: item.name, value: item.count }))
    }
  ]
}))

const mapMax = computed(() => Math.max(1, ...regionData.value.map((item) => item.count)))

const mapOption = computed<EChartsOption>(() => ({
  tooltip: {
    trigger: 'item',
    formatter: (params: unknown) => {
      const item = params as { name?: string; value?: number }
      const label = (item.name ?? '').replace(/(省|市)$/, '')
      return `${label}<br/>岗位数：${item.value ?? 0}`
    }
  },
  visualMap: {
    min: 0,
    max: mapMax.value,
    left: 8,
    bottom: 8,
    itemWidth: 10,
    itemHeight: 70,
    text: ['高', '低'],
    textStyle: { color: '#7b8da3', fontSize: 11 },
    calculable: true,
    inRange: { color: ['#e3f4f5', '#5cc9be', '#0e7c86'] }
  },
  series: [
    {
      name: '岗位数',
      type: 'map',
      map: 'changsanjiao',
      roam: false,
      zoom: 1.12,
      label: { show: true, color: '#33506b', fontSize: 11 },
      itemStyle: { areaColor: '#eef6f8', borderColor: '#b9dbe2', borderWidth: 1 },
      emphasis: {
        label: { color: '#0b2b3a', fontWeight: 600 },
        itemStyle: { areaColor: '#8ed8d0' }
      },
      data: regionData.value.map((item) => ({
        name: REGION_GEO_NAME[item.name] ?? item.name,
        value: item.count
      }))
    }
  ]
}))

const wordCloudOption = computed<EChartsOption>(() => {
  const items = heat.value.slice(0, 30)
  return {
    tooltip: { show: true },
    series: [
      {
        type: 'wordCloud',
        shape: 'circle',
        left: 'center',
        top: 'center',
        width: '94%',
        height: '94%',
        sizeRange: [14, 44],
        rotationRange: [0, 0],
        gridSize: 10,
        drawOutOfBound: false,
        textStyle: {
          fontFamily: "'PingFang SC', 'Microsoft YaHei', sans-serif",
          fontWeight: 600
        },
        emphasis: {
          textStyle: { textShadowBlur: 10, textShadowColor: 'rgba(15,37,64,.22)' }
        },
        data: items.map((item, index) => ({
          name: item.name,
          value: item.value,
          textStyle: { color: CHART_COLORS[index % CHART_COLORS.length] }
        }))
      }
    ]
  } as unknown as EChartsOption
})

const topJobsOption = computed<EChartsOption>(() => {
  const data = [...topJobs.value].slice(0, 10).reverse()
  return {
    grid: { left: 8, right: 44, top: 12, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', axisLabel, splitLine: { show: false }, axisLine: { show: false } },
    yAxis: {
      type: 'category',
      data: data.map((item) => item.name),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#4a6076', fontSize: 11, width: 96, overflow: 'truncate' }
    },
    series: [
      {
        name: '岗位数',
        type: 'bar',
        barWidth: 11,
        data: data.map((item) => item.count),
        itemStyle: {
          borderRadius: [0, 6, 6, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#12b5a5' },
            { offset: 1, color: '#1e88e5' }
          ])
        },
        label: { show: true, position: 'right', color: '#64748b', fontSize: 11 }
      }
    ]
  }
})

const maxCompanyCount = computed(() => Math.max(1, ...topCompanies.value.map((item) => item.count)))
const maxSkillCount = computed(() => Math.max(1, ...topSkillsList.value.map((item) => item.count)))

function companyPercent(count: number): number {
  return Math.max(8, Math.round((count / maxCompanyCount.value) * 100))
}

function skillPercent(count: number): number {
  return Math.max(8, Math.round((count / maxSkillCount.value) * 100))
}

function rankClass(index: number): string {
  if (index === 0) return 'rank-1'
  if (index === 1) return 'rank-2'
  if (index === 2) return 'rank-3'
  return ''
}

const maxGrowth = computed(() =>
  Math.max(1, ...emergingSkills.value.map((item) => Math.abs(item.growthRate ?? 0)))
)

function growthPercent(skill: EmergingSkill): number {
  return Math.max(8, Math.round((Math.abs(skill.growthRate ?? 0) / maxGrowth.value) * 100))
}

function growthText(skill: EmergingSkill): string {
  if (skill.growthRate === null || skill.growthRate === undefined) return '新增'
  return `${skill.growthRate > 0 ? '+' : ''}${skill.growthRate.toFixed(1)}%`
}

function growthClass(skill: EmergingSkill): string {
  if (skill.growthRate === null || skill.growthRate === undefined) return 'growth-new'
  return skill.growthRate >= 0 ? 'growth-up' : 'growth-down'
}

function levelTagType(level: string): 'danger' | 'warning' | 'info' {
  if (level === '高需求') return 'danger'
  if (level === '稳定') return 'warning'
  return 'info'
}

function taskTagType(status: string): 'success' | 'warning' | 'danger' {
  if (status === 'DONE') return 'success'
  if (status === 'FAILED') return 'danger'
  return 'warning'
}

/** 从趋势月份推导可选季度，仅使用真实样本覆盖的时间范围。 */
function buildQuarters(months: string[]): { label: string; value: string }[] {
  const seen = new Set<string>()
  const list: { label: string; value: string }[] = []
  months.forEach((month) => {
    const date = dayjs(`${month}-01`)
    if (!date.isValid()) return
    const quarterNo = Math.floor(date.month() / 3) + 1
    const value = `${date.year()}-Q${quarterNo}`
    if (seen.has(value)) return
    seen.add(value)
    list.push({ label: `${date.year()} 年第 ${quarterNo} 季度`, value })
  })
  return list.reverse()
}

function quarterRange(): { start?: string; end?: string } {
  if (quarter.value === 'ALL') return {}
  const [yearText, quarterText] = quarter.value.split('-Q')
  const year = Number(yearText)
  const quarterNo = Number(quarterText)
  if (!year || !quarterNo) return {}
  const firstMonth = String((quarterNo - 1) * 3 + 1).padStart(2, '0')
  const start = dayjs(`${year}-${firstMonth}-01`)
  return {
    start: start.format('YYYY-MM-DD'),
    end: start.add(3, 'month').subtract(1, 'day').format('YYYY-MM-DD')
  }
}

function queryParams(): DashboardQuery {
  const params: DashboardQuery = { ...quarterRange() }
  if (region.value !== '全部') params.region = region.value
  return params
}

function normalizeStats(raw: JobStats | null): JobStats {
  return {
    totalCount: raw?.totalCount ?? 0,
    companyCount: raw?.companyCount ?? 0,
    salaryAvg: raw?.salaryAvg ?? 0,
    trend: Array.isArray(raw?.trend) ? raw!.trend : [],
    topSkills: Array.isArray(raw?.topSkills) ? raw!.topSkills : [],
    salaryDistribution: Array.isArray(raw?.salaryDistribution) ? raw!.salaryDistribution : [],
    regionDistribution: Array.isArray(raw?.regionDistribution) ? raw!.regionDistribution : [],
    topCompanies: Array.isArray(raw?.topCompanies) ? raw!.topCompanies : [],
    topJobs: Array.isArray(raw?.topJobs) ? raw!.topJobs : []
  }
}

async function load(): Promise<void> {
  loading.value = true
  insightLoading.value = true
  error.value = ''
  const params = queryParams()
  try {
    const [statsRes, heatRes, insightRes, taskRes] = await Promise.all([
      fetchJobStats(params),
      fetchSkillHeat(30).catch(() => [] as NameValue[]),
      fetchDashboardInsight(params),
      fetchImportTasks(1, 1).catch(() => null)
    ])
    stats.value = normalizeStats(statsRes)
    heat.value = Array.isArray(heatRes) ? heatRes : []
    insight.value = insightRes ?? null

    if (quarter.value === 'ALL') {
      availableQuarters.value = buildQuarters((statsRes?.trend ?? []).map((item) => item.month))
    }

    const firstTask = taskRes?.records?.[0] ?? null
    latestTask.value = firstTask
    quality.value = firstTask
      ? await fetchQualityReport(firstTask.taskId).catch(() => null)
      : null
  } catch (err) {
    error.value = err instanceof Error ? err.message : '数据加载失败'
    stats.value = null
    heat.value = []
    insight.value = null
  } finally {
    loading.value = false
    insightLoading.value = false
  }
}

function goImport(): void {
  router.push('/jobs')
}

onMounted(load)
</script>

<style scoped>
.page-alert {
  border-radius: 12px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.kpi-card {
  position: relative;
}

.kpi-icon {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.kpi-card .kpi-value {
  color: var(--ink-900);
}

.kpi-index {
  position: absolute;
  right: 18px;
  bottom: 14px;
  font-size: 26px;
  font-weight: 700;
  color: rgba(15, 37, 64, 0.06);
  letter-spacing: 1px;
}

.empty-panel {
  min-height: 420px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.company-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px 26px;
}

.company-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 4px;
  border-bottom: 1px dashed rgba(15, 37, 64, 0.06);
}

.rank {
  width: 22px;
  height: 22px;
  flex: 0 0 22px;
  border-radius: 7px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
  background: #f1f5f9;
}

.rank-1 {
  color: #ffffff;
  background: linear-gradient(135deg, #f59e0b, #fbbf24);
}

.rank-2 {
  color: #ffffff;
  background: linear-gradient(135deg, #64748b, #94a3b8);
}

.rank-3 {
  color: #ffffff;
  background: linear-gradient(135deg, #b45309, #d97706);
}

.company-name {
  flex: 0 1 210px;
  min-width: 0;
  font-size: 13px;
  color: var(--ink-700);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.company-bar {
  flex: 1;
  height: 7px;
  border-radius: 999px;
  background: #eef3f9;
  overflow: hidden;
}

.company-bar span {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #12b5a5, #1e88e5);
  transition: width 0.4s ease;
}

.company-count {
  flex: 0 0 52px;
  text-align: right;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
  color: var(--ink-500);
}

.skill-list {
  display: flex;
  flex-direction: column;
  gap: 11px;
}

.skill-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.skill-rank {
  width: 18px;
  text-align: center;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-400);
}

.skill-info {
  flex: 1;
  min-width: 0;
}

.skill-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 5px;
}

.skill-name {
  font-size: 12.5px;
  color: var(--ink-700);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.skill-count {
  font-size: 11px;
  color: var(--ink-400);
}

.skill-track {
  height: 5px;
  border-radius: 999px;
  background: #eef3f9;
  overflow: hidden;
}

.skill-track span {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(18, 181, 165, 0.9), rgba(34, 211, 238, 0.8));
}

.growth-tag {
  flex: 0 0 auto;
  font-size: 11px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  padding: 2px 7px;
  border-radius: 6px;
}

.growth-up {
  color: #0f766e;
  background: rgba(18, 181, 165, 0.12);
}

.growth-down {
  color: #b45309;
  background: rgba(245, 158, 11, 0.14);
}

.growth-new {
  color: #4f46e5;
  background: rgba(99, 102, 241, 0.12);
}

.quality-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.quality-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 14px 16px;
  border-radius: 12px;
  background: #f7fafc;
  border: 1px solid rgba(15, 37, 64, 0.05);
  min-width: 0;
}

.quality-label {
  font-size: 12px;
  color: var(--ink-400);
}

.quality-value {
  font-size: 18px;
  font-weight: 600;
  color: var(--ink-900);
  font-variant-numeric: tabular-nums;
}

.quality-value small {
  font-size: 12px;
  font-weight: 400;
  color: var(--ink-400);
}

.quality-file {
  font-size: 14px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.quality-foot {
  font-size: 11.5px;
  color: var(--ink-400);
}

.quality-links {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 12px;
}

.quality-note {
  font-size: 11.5px;
  color: var(--ink-400);
}

@media (max-width: 1279px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .quality-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 860px) {
  .kpi-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .company-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .quality-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
