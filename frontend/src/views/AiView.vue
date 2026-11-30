<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>AI 工作台</h1>
        <p>岗位文本智能抽取与区域人才需求预测，结果用于技能标签治理与专业动态调整。</p>
      </div>
      <div class="head-actions">
        <el-tag effect="plain" type="success">大模型抽取 · AC-AI-01</el-tag>
        <el-tag effect="plain">趋势预测 · AC-AI-02</el-tag>
      </div>
    </div>

    <div class="ai-grid">
      <div class="panel">
        <div class="panel-head">
          <div class="panel-title">岗位 JD 智能抽取</div>
          <span class="panel-sub">输出技能 / 工具 / 工程能力三类标签</span>
        </div>

        <el-input
          v-model="jdText"
          type="textarea"
          :rows="8"
          maxlength="2000"
          show-word-limit
          resize="vertical"
          placeholder="粘贴岗位描述文本，例如：熟悉 Java、Spring Boot，了解大模型应用开发，熟练使用 Git、Docker…"
        />

        <div class="sample-row">
          <span class="sample-label">示例文本</span>
          <el-button v-for="sample in samples" :key="sample.label" size="small" plain @click="fillSample(sample.text)">
            {{ sample.label }}
          </el-button>
        </div>

        <div class="extract-actions">
          <el-button type="primary" :icon="MagicStick" :loading="extracting" :disabled="!jdText.trim()" @click="handleExtract">
            开始抽取
          </el-button>
          <el-button :icon="Delete" @click="clearExtract">清空</el-button>
          <span v-if="extraction?.modelName || extraction?.model" class="model-tag">
            模型：{{ extraction?.modelName || extraction?.model }}
          </span>
        </div>

        <div v-loading="extracting" class="extract-result">
          <template v-if="extraction">
            <div class="result-group">
              <div class="result-label">
                <span class="badge skill">技能</span>
                <span class="count">{{ extraction.skills?.length ?? 0 }} 项</span>
              </div>
              <div v-if="extraction.skills?.length" class="tag-scroll">
                <el-tag v-for="tag in extraction.skills" :key="tag" type="primary" effect="light" size="small">{{ tag }}</el-tag>
              </div>
              <div v-else class="muted">未识别到技能标签</div>
            </div>
            <div class="result-group">
              <div class="result-label">
                <span class="badge tool">工具</span>
                <span class="count">{{ extraction.tools?.length ?? 0 }} 项</span>
              </div>
              <div v-if="extraction.tools?.length" class="tag-scroll">
                <el-tag v-for="tag in extraction.tools" :key="tag" type="success" effect="light" size="small">{{ tag }}</el-tag>
              </div>
              <div v-else class="muted">未识别到工具标签</div>
            </div>
            <div class="result-group">
              <div class="result-label">
                <span class="badge ability">能力</span>
                <span class="count">{{ extraction.abilities?.length ?? 0 }} 项</span>
              </div>
              <div v-if="extraction.abilities?.length" class="tag-scroll">
                <el-tag v-for="tag in extraction.abilities" :key="tag" type="warning" effect="light" size="small">{{ tag }}</el-tag>
              </div>
              <div v-else class="muted">未识别到工程能力标签</div>
            </div>
          </template>
          <el-empty v-else-if="!extracting" description="粘贴岗位描述并点击“开始抽取”，查看三类标签结果" :image-size="72" />
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <div class="panel-title">人才需求预测</div>
          <span class="panel-sub">区域 × 未来 1-6 个月</span>
        </div>

        <div class="forecast-form">
          <el-select v-model="forecastRegion" style="width: 128px">
            <el-option v-for="item in REGION_OPTIONS" :key="item" :label="item" :value="item" />
          </el-select>
          <el-input-number v-model="forecastMonths" :min="1" :max="6" :step="1" />
          <el-button type="primary" :icon="TrendCharts" :loading="forecastLoading" @click="handleForecast">生成预测</el-button>
        </div>

        <el-alert
          v-if="forecast?.warning"
          type="warning"
          :title="forecast.warning"
          :closable="false"
          show-icon
          class="forecast-alert"
        />
        <el-alert
          v-if="forecastMessage"
          :type="forecastMessageType"
          :title="forecastMessage"
          :closable="false"
          show-icon
          class="forecast-alert"
        />

        <BaseChart
          :option="forecastOption"
          :loading="forecastLoading"
          :empty="!forecast?.points?.length"
          empty-text="请选择区域与预测月数后生成预测"
          height="286px"
        />

        <div v-if="forecast?.points?.length" class="forecast-foot">
          <div class="foot-item">
            <span>预测模型</span>
            <strong>{{ forecast.model || '—' }}</strong>
          </div>
          <div class="foot-item">
            <span>峰值需求</span>
            <strong>{{ formatNumber(peakDemand) }}</strong>
          </div>
          <div class="foot-item">
            <span>生成时间</span>
            <strong>{{ formatDateTime(forecast.generatedAt) }}</strong>
          </div>
        </div>
      </div>
    </div>

    <div class="grid grid-2">
      <div class="panel">
        <div class="panel-head">
          <div class="panel-title">历史预测记录</div>
          <div class="head-actions">
            <el-select v-model="historyRegion" size="small" style="width: 108px" @change="loadHistory">
              <el-option label="全部区域" value="" />
              <el-option v-for="item in REGION_OPTIONS" :key="item" :label="item" :value="item" />
            </el-select>
            <el-button size="small" :icon="Refresh" :loading="historyLoading" @click="loadHistory">刷新</el-button>
          </div>
        </div>
        <el-table v-loading="historyLoading" :data="history" size="small" max-height="330">
          <el-table-column prop="region" label="区域" width="82" />
          <el-table-column label="预测月份" width="100">
            <template #default="{ row }">{{ row.forecastMonth || row.month || '—' }}</template>
          </el-table-column>
          <el-table-column label="需求量" width="90">
            <template #default="{ row }">{{ formatNumber(row.demandValue ?? row.demand) }}</template>
          </el-table-column>
          <el-table-column label="模型" min-width="110">
            <template #default="{ row }">{{ row.modelName || row.model || '—' }}</template>
          </el-table-column>
          <el-table-column label="生成时间" min-width="140">
            <template #default="{ row }">{{ formatDateTime(row.createdAt || row.generatedAt) }}</template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无历史预测记录" :image-size="70" />
          </template>
        </el-table>
      </div>

      <div class="panel">
        <div class="panel-head">
          <div class="panel-title">抽取记录</div>
          <el-button size="small" :icon="Refresh" :loading="extractionLoading" @click="loadExtractions">刷新</el-button>
        </div>
        <el-table v-loading="extractionLoading" :data="extractions" size="small" max-height="330">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column label="关联岗位" width="90">
            <template #default="{ row }">{{ row.jobId ?? '—' }}</template>
          </el-table-column>
          <el-table-column label="技能标签" min-width="180">
            <template #default="{ row }">
              <div class="tag-scroll">
                <el-tag v-for="tag in splitTags(row.skills, 2)" :key="tag" size="small" type="primary" effect="plain">{{ tag }}</el-tag>
                <span v-if="splitTags(row.skills).length > 2" class="more-tag">+{{ splitTags(row.skills).length - 2 }}</span>
                <span v-if="splitTags(row.skills).length === 0" class="muted">—</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="工具" min-width="130">
            <template #default="{ row }">
              <div class="tag-scroll">
                <el-tag v-for="tag in splitTags(row.tools, 2)" :key="tag" size="small" type="success" effect="plain">{{ tag }}</el-tag>
                <span v-if="splitTags(row.tools).length === 0" class="muted">—</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="模型" width="100">
            <template #default="{ row }">{{ row.modelName || '—' }}</template>
          </el-table-column>
          <el-table-column label="抽取时间" width="140">
            <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无抽取记录" :image-size="70" />
          </template>
        </el-table>
        <div class="pager">
          <el-pagination
            v-model:current-page="extractionPage"
            :page-size="extractionSize"
            :total="extractionTotal"
            layout="total, prev, pager, next"
            small
            background
            @current-change="loadExtractions"
          />
        </div>
      </div>
    </div>

    <div class="panel classify-panel">
      <div class="panel-head">
        <div class="panel-title">企业行业识别</div>
        <div class="head-actions">
          <el-tag v-if="classifyResult" size="small" :type="classifyResult.fallback ? 'warning' : 'success'" effect="light">
            {{ classifyResult.fallback ? '规则回退' : 'AI 识别' }}
          </el-tag>
          <el-button size="small" :icon="Refresh" :loading="classifyLoading" @click="handleClassify">识别覆盖企业</el-button>
        </div>
      </div>
      <p class="classify-hint">
        按企业软件、数据服务、人工智能、云计算四类口径，对看板覆盖企业做 0/1 判定，并标注识别来源。
      </p>
      <el-table v-loading="classifyLoading" :data="classifyItems" size="small" max-height="300">
        <el-table-column prop="companyName" label="企业名称" min-width="200" />
        <el-table-column label="行业属性" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="row.aiFlag === 1 ? 'success' : 'info'" effect="light">
              {{ row.aiFlag === 1 ? '相关企业' : '其他企业' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="aiFlag" width="80" align="center">
          <template #default="{ row }">{{ row.aiFlag }}</template>
        </el-table-column>
        <template #empty>
          <el-empty description="点击“识别覆盖企业”开始" :image-size="70" />
        </template>
      </el-table>
      <p v-if="classifyResult?.note" class="classify-note">
        {{ classifyResult.note }} · {{ classifyResult.provider }} / {{ classifyResult.model }}
      </p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Delete, MagicStick, Refresh, TrendCharts } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import type { EChartsOption } from 'echarts'
import BaseChart from '@/components/BaseChart.vue'
import { classifyCompanies, extractJobDescription, fetchExtractions, fetchForecast, fetchForecastHistory } from '@/api/ai'
import { fetchJobStats } from '@/api/data'
import { ApiError } from '@/api/http'
import { REGION_OPTIONS } from '@/utils/constants'
import { formatDateTime, formatNumber, splitTags } from '@/utils/format'
import type {
  CompanyClassifyResult,
  ExtractionRecord,
  ExtractionResult,
  ForecastHistoryItem,
  ForecastResult,
  PageResult
} from '@/types'

const samples = [
  {
    label: 'Java 后端',
    text: '岗位职责：负责企业级 Java 后端服务设计与开发；熟悉 Spring Boot、Spring Cloud、MyBatis，掌握 MySQL、Redis、消息队列；熟练使用 Git、Maven、Docker；具备良好的工程化能力与团队协作意识。'
  },
  {
    label: '大模型应用',
    text: '负责大模型应用开发与落地；熟悉 Python、PyTorch、LangChain，了解 RAG 与 Agent 架构；熟练使用 Git、Docker、向量数据库；具备模型微调与提示词工程经验。'
  },
  {
    label: '数据分析',
    text: '负责业务数据分析与可视化；熟练使用 SQL、Python、Pandas，掌握 Tableau / Power BI；了解数据仓库与指标体系；具备较强的业务理解与沟通能力。'
  }
]

const jdText = ref('')
const extracting = ref(false)
const extraction = ref<ExtractionResult | null>(null)

const forecastRegion = ref('江苏')
const forecastMonths = ref(3)
const forecastLoading = ref(false)
const forecast = ref<ForecastResult | null>(null)
const forecastMessage = ref('')
const forecastMessageType = ref<'warning' | 'error'>('warning')

const historyRegion = ref('')
const historyLoading = ref(false)
const history = ref<ForecastHistoryItem[]>([])

const extractionLoading = ref(false)
const extractions = ref<ExtractionRecord[]>([])
const extractionPage = ref(1)
const extractionSize = ref(10)
const extractionTotal = ref(0)

const classifyLoading = ref(false)
const classifyResult = ref<CompanyClassifyResult | null>(null)
const classifyItems = computed(() => classifyResult.value?.items ?? [])

async function handleClassify(): Promise<void> {
  classifyLoading.value = true
  try {
    const stats = await fetchJobStats()
    const companies = (stats?.topCompanies ?? []).slice(0, 8)
    if (!companies.length) {
      ElMessage.warning('暂无覆盖企业数据，请先导入岗位样本')
      return
    }
    classifyResult.value = await classifyCompanies(
      companies.map((item, index) => ({ id: String(index + 1), companyName: item.name }))
    )
  } catch {
    /* 全局错误提示已处理 */
  } finally {
    classifyLoading.value = false
  }
}

const peakDemand = computed(() => {
  const points = forecast.value?.points ?? []
  return points.length ? Math.max(...points.map((item) => item.demand)) : 0
})

const forecastOption = computed<EChartsOption>(() => {
  const points = forecast.value?.points ?? []
  return {
    grid: { left: 10, right: 22, top: 28, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map((item) => item.month),
      axisLine: { lineStyle: { color: 'rgba(15,37,64,.12)' } },
      axisTick: { show: false },
      axisLabel: { color: '#7b8da3', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#7b8da3', fontSize: 11 },
      splitLine: { lineStyle: { color: 'rgba(15,37,64,.06)' } }
    },
    series: [
      {
        name: '岗位需求量',
        type: 'line',
        smooth: true,
        symbolSize: 8,
        data: points.map((item) => item.demand),
        itemStyle: { color: '#0e7c86' },
        lineStyle: { width: 3, color: '#12b5a5' },
        label: { show: true, position: 'top', color: '#4a6076', fontSize: 11 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(18,181,165,.32)' },
            { offset: 1, color: 'rgba(18,181,165,.02)' }
          ])
        }
      }
    ]
  }
})

function fillSample(text: string): void {
  jdText.value = text
}

function clearExtract(): void {
  jdText.value = ''
  extraction.value = null
}

async function handleExtract(): Promise<void> {
  const text = jdText.value.trim()
  if (!text) {
    ElMessage.warning('请先输入岗位描述文本')
    return
  }
  extracting.value = true
  try {
    const result = await extractJobDescription(text)
    extraction.value = {
      skills: Array.isArray(result?.skills) ? result.skills : [],
      tools: Array.isArray(result?.tools) ? result.tools : [],
      abilities: Array.isArray(result?.abilities) ? result.abilities : [],
      modelName: result?.modelName || result?.model
    }
    ElMessage.success('抽取完成')
  } catch {
    extraction.value = null
  } finally {
    extracting.value = false
  }
}

async function handleForecast(): Promise<void> {
  forecastLoading.value = true
  forecast.value = null
  forecastMessage.value = ''
  try {
    const result = await fetchForecast(forecastRegion.value, forecastMonths.value)
    if (!result?.points?.length) {
      forecastMessageType.value = 'warning'
      forecastMessage.value = '该区域历史数据不足，无法预测'
      return
    }
    forecast.value = result
  } catch (error) {
    if (error instanceof ApiError && error.status === 422) {
      forecastMessageType.value = 'warning'
      forecastMessage.value = '该区域历史数据不足，无法预测'
    } else {
      forecastMessageType.value = 'error'
      forecastMessage.value = error instanceof Error ? error.message : '预测失败，请稍后重试'
    }
  } finally {
    forecastLoading.value = false
  }
}

async function loadHistory(): Promise<void> {
  historyLoading.value = true
  try {
    const result = await fetchForecastHistory(historyRegion.value || undefined)
    if (Array.isArray(result)) {
      history.value = result
    } else {
      const page = result as unknown as PageResult<ForecastHistoryItem>
      history.value = Array.isArray(page?.records) ? page.records : []
    }
  } catch {
    history.value = []
  } finally {
    historyLoading.value = false
  }
}

async function loadExtractions(): Promise<void> {
  extractionLoading.value = true
  try {
    const result = await fetchExtractions(extractionPage.value, extractionSize.value)
    extractions.value = Array.isArray(result?.records) ? result.records : []
    extractionTotal.value = result?.total ?? extractions.value.length
  } catch {
    extractions.value = []
    extractionTotal.value = 0
  } finally {
    extractionLoading.value = false
  }
}

onMounted(() => {
  void loadHistory()
  void loadExtractions()
})
</script>

<style scoped>
.ai-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.sample-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin: 12px 0 4px;
}

.sample-label {
  font-size: 12px;
  color: var(--ink-400);
}

.extract-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin: 10px 0 16px;
}

.model-tag {
  margin-left: auto;
  font-size: 12px;
  color: var(--ink-400);
}

.extract-result {
  min-height: 190px;
  border-radius: 12px;
  background: #f8fbfe;
  border: 1px dashed rgba(15, 37, 64, 0.1);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.result-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.result-label {
  display: flex;
  align-items: center;
  gap: 10px;
}

.badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
}

.badge.skill {
  color: #0b5ea8;
  background: rgba(30, 136, 229, 0.12);
}

.badge.tool {
  color: #0b7f74;
  background: rgba(18, 181, 165, 0.14);
}

.badge.ability {
  color: #a16207;
  background: rgba(245, 158, 11, 0.16);
}

.count {
  font-size: 11px;
  color: var(--ink-400);
}

.forecast-form {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.forecast-alert {
  margin-bottom: 12px;
}

.forecast-foot {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 10px;
}

.foot-item {
  padding: 10px 12px;
  border-radius: 10px;
  background: #f7fafc;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.foot-item span {
  font-size: 11.5px;
  color: var(--ink-400);
}

.foot-item strong {
  font-size: 13px;
  color: var(--ink-700);
  font-variant-numeric: tabular-nums;
}

.more-tag {
  font-size: 11px;
  color: var(--ink-400);
}

.classify-panel {
  margin-top: 16px;
}

.classify-hint {
  margin: 0 0 10px;
  font-size: 12px;
  color: var(--ink-400);
}

.classify-note {
  margin: 8px 0 0;
  font-size: 11.5px;
  color: var(--ink-400);
}

@media (max-width: 1180px) {
  .ai-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 768px) {
  .forecast-foot {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
