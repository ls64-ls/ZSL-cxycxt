<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>系统管理</h1>
        <p>维护账号与角色权限，治理技能标签体系，查看数据源同步与 AI 大模型配置。</p>
      </div>
      <div class="head-actions">
        <el-tag effect="plain" type="warning">三员分立 · AC-BIZ-02</el-tag>
        <el-tag effect="plain">数据只读视图</el-tag>
      </div>
    </div>

    <el-alert
      v-if="!canLogs"
      type="error"
      show-icon
      :closable="false"
      title="403 无权访问"
      description="当前角色不具备系统管理权限，请使用系统管理员、安全管理员或审计员账号访问。"
    />

    <template v-else>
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

      <el-tabs v-model="activeTab" class="system-tabs">
      <el-tab-pane v-if="canUsers" label="账号与角色" name="users">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">用户账号</div>
            <div class="head-actions">
              <span class="panel-sub">共 {{ formatNumber(userTotal) }} 个账号</span>
              <el-button type="primary" size="small" :icon="Plus" @click="openUserDialog">新增用户</el-button>
            </div>
          </div>

          <el-table v-loading="usersLoading" :data="users" stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="username" label="用户名" width="140">
              <template #default="{ row }">
                <span class="strong-text">{{ row.username }}</span>
              </template>
            </el-table-column>
            <el-table-column label="姓名" width="120">
              <template #default="{ row }">{{ row.realName || '—' }}</template>
            </el-table-column>
            <el-table-column label="邮箱" min-width="190">
              <template #default="{ row }">{{ row.email || '—' }}</template>
            </el-table-column>
            <el-table-column label="角色" min-width="200">
              <template #default="{ row }">
                <div class="tag-scroll">
                  <el-tag v-for="code in roleCodesOf(row)" :key="code" size="small" effect="plain">{{ ROLE_LABELS[code] || code }}</el-tag>
                  <span v-if="roleCodesOf(row).length === 0" class="muted">—</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.status === 1"
                  inline-prompt
                  active-text="启用"
                  inactive-text="停用"
                  @change="toggleStatus(row, $event)"
                />
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无用户数据" :image-size="80" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="userPage"
              v-model:page-size="userSize"
              :total="userTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @size-change="handleUserSizeChange"
              @current-change="loadUsers"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="技能标签体系" name="skills">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">技能标签体系</div>
            <div class="head-actions">
              <el-input
                v-model="skillKeyword"
                placeholder="搜索技能标签"
                clearable
                :prefix-icon="Search"
                style="width: 200px"
              />
              <span class="panel-sub">共 {{ skillRows.length }} 个标签</span>
              <el-button size="small" :icon="Refresh" :loading="skillLoading" @click="loadSkills">刷新</el-button>
            </div>
          </div>
          <el-table v-loading="skillLoading" :data="skillRows" stripe max-height="520">
            <el-table-column label="排名" width="76">
              <template #default="{ $index }">#{{ $index + 1 }}</template>
            </el-table-column>
            <el-table-column prop="name" label="技能标签" min-width="200" />
            <el-table-column prop="value" label="关联岗位数" width="130" sortable />
            <el-table-column label="热度占比" min-width="180">
              <template #default="{ row }">
                <div class="heat-cell">
                  <div class="heat-track">
                    <span :style="{ width: `${percent(row.value, skillTotal)}%` }"></span>
                  </div>
                  <span class="heat-num">{{ percent(row.value, skillTotal) }}%</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="热度等级" width="110">
              <template #default="{ row }">
                <el-tag :type="skillLevel(row.value).type" size="small" effect="plain">
                  {{ skillLevel(row.value).label }}
                </el-tag>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无技能标签，请先导入岗位样本并完成抽取" :image-size="80" />
            </template>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="数据源与同步" name="sources">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">数据源与同步</div>
            <div class="head-actions">
              <span class="panel-sub">共 {{ formatNumber(taskTotal) }} 条同步记录</span>
              <el-button size="small" :icon="Refresh" :loading="sourceLoading" @click="loadSources">刷新</el-button>
              <el-button size="small" type="primary" plain :icon="UploadFilled" @click="goImport">前往导入</el-button>
            </div>
          </div>
          <p class="panel-hint">当前数据接入以岗位样本文件导入为主，下列为最近同步记录。</p>
          <el-table v-loading="sourceLoading" :data="importTasks" stripe>
            <el-table-column label="数据源" min-width="240">
              <template #default="{ row }">{{ row.fileName || '未命名文件' }}</template>
            </el-table-column>
            <el-table-column label="类型" width="110">
              <template #default="{ row }">{{ fileTypeOf(row.fileName) }}</template>
            </el-table-column>
            <el-table-column label="最近同步" width="160">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="sourceStatusType(row.status)" size="small" effect="plain">
                  {{ TASK_STATUS_LABELS[row.status] || row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default>
                <el-button link type="primary" @click="goImport">查看数据</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无同步记录，请先导入岗位样本" :image-size="80" />
            </template>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="AI 大模型配置" name="models">
        <div class="model-layout">
          <div class="panel">
            <div class="panel-head">
              <div class="panel-title">大模型接入配置</div>
              <div class="head-actions">
                <span class="panel-sub">共 {{ llmModels.length }} 个模型</span>
                <el-button size="small" :icon="Refresh" :loading="llmLoading" @click="loadLlmModels">刷新</el-button>
                <el-button v-if="canManageModels" size="small" type="primary" :icon="Plus" @click="openModelDialog()">新增模型</el-button>
              </div>
            </div>
            <el-table v-loading="llmLoading" :data="llmModels" stripe>
              <el-table-column label="模型 / 服务商" min-width="230">
                <template #default="{ row }">
                  <div class="model-name">
                    <span class="strong-text">{{ row.modelName }}</span>
                    <el-tag v-if="row.isCurrent === 1" size="small" type="success" effect="plain">当前</el-tag>
                  </div>
                  <div class="model-sub">{{ row.modelCode }} · {{ row.provider || '—' }}</div>
                </template>
              </el-table-column>
              <el-table-column label="本年调用" width="110">
                <template #default="{ row }">{{ formatNumber(row.callCount || 0) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="96">
                <template #default="{ row }">
                  <el-tag size="small" effect="plain" :type="row.status === 1 ? 'success' : 'info'">
                    {{ row.status === 1 ? '启用' : '停用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="190" fixed="right">
                <template #default="{ row }">
                  <template v-if="canManageModels">
                    <el-button
                      link
                      type="primary"
                      :disabled="row.isCurrent === 1 || row.status !== 1"
                      @click="activateModel(row)"
                    >
                      设为当前
                    </el-button>
                    <el-button link type="primary" @click="openModelDialog(row)">编辑</el-button>
                    <el-button link type="danger" :disabled="row.isCurrent === 1" @click="removeModel(row)">删除</el-button>
                  </template>
                  <span v-else class="muted">只读</span>
                </template>
              </el-table-column>
              <template #empty>
                <el-empty description="暂无模型配置，请新增模型" :image-size="80" />
              </template>
            </el-table>
            <p class="panel-hint">抽取请求使用「当前」且启用的模型；停用或删除当前模型前需先切换其他模型。</p>
          </div>

          <div class="panel">
            <div class="panel-head">
              <div class="panel-title">模型用量</div>
              <span class="panel-sub">本年</span>
            </div>
            <div class="usage-total">{{ formatNumber(totalCalls) }}<small>次</small></div>
            <div class="usage-caption">本年总调用 · 当前模型占比 {{ currentShare }}%</div>
            <div class="usage-list">
              <div v-for="item in usageRows" :key="item.id" class="usage-row">
                <div class="usage-row-head">
                  <span class="usage-name">{{ item.modelName }}</span>
                  <span class="usage-count">{{ formatNumber(item.calls) }}</span>
                </div>
                <div class="usage-track"><span :style="{ width: `${item.share}%` }"></span></div>
              </div>
              <el-empty v-if="usageRows.length === 0" description="暂无调用记录" :image-size="64" />
            </div>
            <p class="panel-hint usage-tip">{{ concentrationTip }}</p>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="操作日志" name="logs">
        <div class="filter-bar">
          <el-input
            v-model="logUsername"
            placeholder="按操作人账号筛选"
            clearable
            :prefix-icon="Search"
            style="width: 220px"
            @keyup.enter="handleLogSearch"
          />
          <el-button type="primary" :icon="Search" @click="handleLogSearch">查询</el-button>
          <el-button :icon="Refresh" :loading="logsLoading" @click="loadLogs">刷新</el-button>
          <span class="log-hint">
            <el-icon><InfoFilled /></el-icon>
            审计日志仅支持只读查看
          </span>
        </div>

        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">操作审计日志</div>
            <span class="panel-sub">共 {{ formatNumber(logTotal) }} 条记录</span>
          </div>

          <el-table v-loading="logsLoading" :data="logs" stripe>
            <el-table-column label="操作时间" width="160">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作人" width="130">
              <template #default="{ row }">
                <span class="strong-text">{{ row.username || row.operator || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="action" label="操作动作" min-width="170">
              <template #default="{ row }">{{ row.action || '—' }}</template>
            </el-table-column>
            <el-table-column prop="target" label="操作对象" min-width="220" show-overflow-tooltip>
              <template #default="{ row }">{{ row.target || '—' }}</template>
            </el-table-column>
            <el-table-column label="结果" width="100">
              <template #default="{ row }">
                <el-tag :type="row.result === 'SUCCESS' ? 'success' : 'danger'" size="small" effect="plain">
                  {{ row.result === 'SUCCESS' ? '成功' : row.result === 'FAILED' ? '失败' : row.result || '—' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="ip" label="客户端 IP" width="150">
              <template #default="{ row }">{{ row.ip || '—' }}</template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无操作日志" :image-size="80" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="logPage"
              v-model:page-size="logSize"
              :total="logTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next, jumper"
              background
              @size-change="handleLogSizeChange"
              @current-change="loadLogs"
            />
          </div>
        </div>
      </el-tab-pane>
      </el-tabs>
    </template>

    <el-dialog v-model="userDialogVisible" title="新增用户" width="520px" destroy-on-close>
      <el-form ref="userFormRef" :model="userForm" :rules="userRules" label-width="88px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="userForm.username" placeholder="登录账号" maxlength="64" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input v-model="userForm.password" type="password" show-password placeholder="至少 8 位，含大小写与特殊字符" maxlength="64" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="userForm.realName" placeholder="真实姓名" maxlength="64" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="userForm.email" placeholder="name@example.com" maxlength="100" />
        </el-form-item>
        <el-form-item label="角色" prop="roleCodes">
          <el-select v-model="userForm.roleCodes" multiple placeholder="请选择角色" style="width: 100%">
            <el-option v-for="(label, code) in ROLE_LABELS" :key="code" :label="label" :value="code" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingUser" @click="saveUser">创建用户</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="modelDialogVisible"
      :title="editingModelId ? '编辑模型' : '新增模型'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="modelFormRef" :model="modelForm" :rules="modelRules" label-width="110px">
        <el-form-item label="模型名称" prop="modelName">
          <el-input v-model="modelForm.modelName" placeholder="展示名称，如 DeepSeek Chat" maxlength="100" />
        </el-form-item>
        <el-form-item label="模型标识" prop="modelCode">
          <el-input v-model="modelForm.modelCode" placeholder="接口模型名，如 deepseek-chat" maxlength="100" />
        </el-form-item>
        <el-form-item label="服务商" prop="provider">
          <el-input v-model="modelForm.provider" placeholder="如 DeepSeek / 通义千问" maxlength="100" />
        </el-form-item>
        <el-form-item label="接入方式">
          <el-input v-model="modelForm.accessType" placeholder="API" maxlength="32" />
        </el-form-item>
        <el-form-item label="API Base URL" prop="baseUrl">
          <el-input v-model="modelForm.baseUrl" placeholder="https://api.deepseek.com/v1" maxlength="255" />
        </el-form-item>
        <el-form-item label="API Key">
          <el-input
            v-model="modelForm.apiKey"
            type="password"
            show-password
            :placeholder="editingModelId ? '留空表示不修改' : 'sk-...'"
            maxlength="255"
          />
        </el-form-item>
        <el-form-item label="启动状态">
          <el-switch
            v-model="modelForm.status"
            :active-value="1"
            :inactive-value="0"
            inline-prompt
            active-text="启用"
            inactive-text="停用"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="modelForm.remark" type="textarea" :rows="2" maxlength="255" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modelDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="modelSaving" @click="saveModel">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  CollectionTag,
  InfoFilled,
  Plus,
  Refresh,
  Search,
  UploadFilled,
  User,
  UserFilled
} from '@element-plus/icons-vue'
import { createUser, fetchAuditLogs, fetchUsers, updateUserStatus } from '@/api/system'
import { fetchImportTasks, fetchSkillHeat } from '@/api/data'
import {
  activateLlmModel,
  createLlmModel,
  deleteLlmModel,
  fetchLlmModels,
  updateLlmModel
} from '@/api/ai'
import { useAuthStore } from '@/stores/auth'
import { ROLE_LABELS, TASK_STATUS_LABELS } from '@/utils/constants'
import { formatDateTime, formatNumber, percent } from '@/utils/format'
import type { AuditLog, ImportTask, LlmModel, LlmModelPayload, NameValue, SysUser } from '@/types'

const router = useRouter()
const auth = useAuthStore()
const canUsers = computed(() => auth.hasRole(['SYS_ADMIN']))
const canLogs = computed(() => auth.hasRole(['SYS_ADMIN', 'AUDITOR', 'SEC_ADMIN']))
const canManageModels = computed(() => auth.hasRole(['SYS_ADMIN']))

const activeTab = ref(canUsers.value ? 'users' : 'logs')

const users = ref<SysUser[]>([])
const usersLoading = ref(false)
const userPage = ref(1)
const userSize = ref(10)
const userTotal = ref(0)

const logs = ref<AuditLog[]>([])
const logsLoading = ref(false)
const logPage = ref(1)
const logSize = ref(10)
const logTotal = ref(0)
const logUsername = ref('')

const taskTotal = ref(0)
const skillHeat = ref<NameValue[]>([])
const skillLoading = ref(false)
const skillKeyword = ref('')
const importTasks = ref<ImportTask[]>([])
const sourceLoading = ref(false)

const llmModels = ref<LlmModel[]>([])
const llmLoading = ref(false)
const modelSaving = ref(false)
const modelDialogVisible = ref(false)
const editingModelId = ref<number | null>(null)
const modelFormRef = ref<FormInstance>()

const modelForm = reactive({
  modelName: '',
  modelCode: '',
  provider: 'DeepSeek',
  accessType: 'API',
  baseUrl: '',
  apiKey: '',
  status: 1,
  remark: ''
})

const modelRules: FormRules = {
  modelName: [{ required: true, message: '请输入模型名称', trigger: 'blur' }],
  modelCode: [{ required: true, message: '请输入模型标识', trigger: 'blur' }],
  provider: [{ required: true, message: '请输入服务商', trigger: 'blur' }],
  baseUrl: [{ required: true, message: '请输入 API Base URL', trigger: 'blur' }]
}

const totalCalls = computed(() =>
  llmModels.value.reduce((sum, item) => sum + Number(item.callCount || 0), 0)
)

const currentModel = computed(() => llmModels.value.find((item) => item.isCurrent === 1) ?? null)

const usageRows = computed(() => {
  const total = totalCalls.value
  return llmModels.value
    .map((item) => {
      const calls = Number(item.callCount || 0)
      return {
        id: item.id,
        modelName: item.modelName,
        calls,
        share: total > 0 ? Math.round((calls / total) * 1000) / 10 : 0
      }
    })
    .sort((a, b) => b.calls - a.calls)
})

const currentShare = computed(() => {
  const total = totalCalls.value
  if (total <= 0) return 0
  return Math.round((Number(currentModel.value?.callCount || 0) / total) * 1000) / 10
})

const concentrationTip = computed(() => {
  if (totalCalls.value <= 0) {
    return '本年尚无抽取调用记录，执行岗位抽取后此处展示各模型占比。'
  }
  const top = usageRows.value[0]
  if (top && top.share >= 60) {
    return `调用较集中：${top.modelName} 占 ${top.share}%。`
  }
  return '调用分布较均衡，无单一模型占比超过 60%。'
})

const roleTypeCount = Object.keys(ROLE_LABELS).length

const kpiList = computed(() => [
  {
    label: '系统账号',
    value: canUsers.value ? formatNumber(userTotal.value) : '—',
    unit: canUsers.value ? '个' : '',
    foot: '三员分立 + 业务角色账号',
    icon: UserFilled,
    color: '#0e7c86',
    bg: 'rgba(14,124,134,.1)'
  },
  {
    label: '角色类型',
    value: formatNumber(roleTypeCount),
    unit: '类',
    foot: '系统管理员 / 安全 / 审计 + 业务',
    icon: User,
    color: '#1e88e5',
    bg: 'rgba(30,136,229,.1)'
  },
  {
    label: '技能标签',
    value: formatNumber(skillHeat.value.length),
    unit: '个',
    foot: '按关联岗位热度排序',
    icon: CollectionTag,
    color: '#12b5a5',
    bg: 'rgba(18,181,165,.12)'
  },
  {
    label: '导入任务',
    value: formatNumber(taskTotal.value),
    unit: '条',
    foot: importTasks.value[0]?.createdAt
      ? `最近同步：${formatDateTime(importTasks.value[0].createdAt)}`
      : '暂无同步记录',
    icon: UploadFilled,
    color: '#f59e0b',
    bg: 'rgba(245,158,11,.14)'
  }
])

const skillTotal = computed(() => skillHeat.value.reduce((sum, item) => sum + Number(item.value || 0), 0))

const skillRows = computed(() => {
  const keyword = skillKeyword.value.trim().toLowerCase()
  if (!keyword) return skillHeat.value
  return skillHeat.value.filter((item) => item.name.toLowerCase().includes(keyword))
})

const userDialogVisible = ref(false)
const savingUser = ref(false)
const userFormRef = ref<FormInstance>()
const userForm = reactive({
  username: '',
  password: '',
  realName: '',
  email: '',
  roleCodes: [] as string[]
})

const userRules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 8, message: '密码长度不少于 8 位', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  roleCodes: [{ required: true, message: '请至少选择一个角色', trigger: 'change', type: 'array' }]
}

function roleCodesOf(row: SysUser): string[] {
  if (Array.isArray(row.roles) && row.roles.length > 0) return row.roles
  if (Array.isArray(row.roleCodes) && row.roleCodes.length > 0) return row.roleCodes
  return []
}

async function loadUsers(): Promise<void> {
  if (!canUsers.value) return
  usersLoading.value = true
  try {
    const result = await fetchUsers(userPage.value, userSize.value)
    users.value = Array.isArray(result?.records) ? result.records : []
    userTotal.value = result?.total ?? users.value.length
  } catch {
    users.value = []
    userTotal.value = 0
  } finally {
    usersLoading.value = false
  }
}

function handleUserSizeChange(): void {
  userPage.value = 1
  loadUsers()
}

async function loadLogs(): Promise<void> {
  if (!canLogs.value) return
  logsLoading.value = true
  try {
    const result = await fetchAuditLogs({
      page: logPage.value,
      size: logSize.value,
      username: logUsername.value.trim() || undefined
    })
    logs.value = Array.isArray(result?.records) ? result.records : []
    logTotal.value = result?.total ?? logs.value.length
  } catch {
    logs.value = []
    logTotal.value = 0
  } finally {
    logsLoading.value = false
  }
}

function handleLogSearch(): void {
  logPage.value = 1
  loadLogs()
}

function handleLogSizeChange(): void {
  logPage.value = 1
  loadLogs()
}

async function loadSkills(): Promise<void> {
  skillLoading.value = true
  try {
    const result = await fetchSkillHeat(200)
    skillHeat.value = Array.isArray(result) ? result : []
  } catch {
    skillHeat.value = []
  } finally {
    skillLoading.value = false
  }
}

async function loadSources(): Promise<void> {
  sourceLoading.value = true
  try {
    const result = await fetchImportTasks(1, 20)
    importTasks.value = Array.isArray(result?.records) ? result.records : []
    taskTotal.value = result?.total ?? importTasks.value.length
  } catch {
    importTasks.value = []
    taskTotal.value = 0
  } finally {
    sourceLoading.value = false
  }
}

async function loadLlmModels(): Promise<void> {
  llmLoading.value = true
  try {
    const result = await fetchLlmModels()
    llmModels.value = Array.isArray(result) ? result : []
  } catch {
    llmModels.value = []
  } finally {
    llmLoading.value = false
  }
}

function openModelDialog(row?: LlmModel): void {
  if (row) {
    editingModelId.value = row.id
    modelForm.modelName = row.modelName
    modelForm.modelCode = row.modelCode
    modelForm.provider = row.provider ?? ''
    modelForm.accessType = row.accessType || 'API'
    modelForm.baseUrl = row.baseUrl ?? ''
    modelForm.apiKey = ''
    modelForm.status = row.status
    modelForm.remark = row.remark ?? ''
  } else {
    editingModelId.value = null
    modelForm.modelName = ''
    modelForm.modelCode = ''
    modelForm.provider = 'DeepSeek'
    modelForm.accessType = 'API'
    modelForm.baseUrl = ''
    modelForm.apiKey = ''
    modelForm.status = 1
    modelForm.remark = ''
  }
  modelDialogVisible.value = true
}

async function saveModel(): Promise<void> {
  if (!modelFormRef.value) return
  const valid = await modelFormRef.value.validate().catch(() => false)
  if (!valid) return
  const payload: LlmModelPayload = {
    modelName: modelForm.modelName.trim(),
    modelCode: modelForm.modelCode.trim(),
    provider: modelForm.provider.trim(),
    accessType: modelForm.accessType.trim() || 'API',
    baseUrl: modelForm.baseUrl.trim(),
    apiKey: modelForm.apiKey.trim() || undefined,
    status: modelForm.status,
    remark: modelForm.remark.trim() || undefined
  }
  modelSaving.value = true
  try {
    if (editingModelId.value) {
      await updateLlmModel(editingModelId.value, payload)
      ElMessage.success('模型配置已更新')
    } else {
      await createLlmModel(payload)
      ElMessage.success('模型已新增')
    }
    modelDialogVisible.value = false
    await loadLlmModels()
  } catch {
    /* 全局提示 */
  } finally {
    modelSaving.value = false
  }
}

async function activateModel(row: LlmModel): Promise<void> {
  try {
    await ElMessageBox.confirm(`确认将「${row.modelName}」设为当前调用模型？`, '设为当前模型', {
      confirmButtonText: '确认切换',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await activateLlmModel(row.id)
    ElMessage.success('已切换当前模型')
    await loadLlmModels()
  } catch {
    /* 取消或失败 */
  }
}

async function removeModel(row: LlmModel): Promise<void> {
  try {
    await ElMessageBox.confirm(`确认删除模型「${row.modelName}」？`, '删除模型', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteLlmModel(row.id)
    ElMessage.success('模型已删除')
    await loadLlmModels()
  } catch {
    /* 取消或失败 */
  }
}

function skillLevel(value: number): { label: string; type: 'danger' | 'warning' | 'info' } {
  const share = skillTotal.value > 0 ? value / skillTotal.value : 0
  if (share >= 0.04) return { label: '高', type: 'danger' }
  if (share >= 0.015) return { label: '中', type: 'warning' }
  return { label: '长尾', type: 'info' }
}

function fileTypeOf(fileName?: string): string {
  if (!fileName) return '—'
  const ext = fileName.split('.').pop()?.toUpperCase() ?? ''
  if (ext === 'XLS' || ext === 'XLSX') return 'Excel'
  if (ext === 'CSV') return 'CSV'
  if (ext === 'JSON') return 'JSON'
  return ext || '文件'
}

function sourceStatusType(status?: string): 'success' | 'warning' | 'info' | 'danger' | 'primary' {
  if (status === 'DONE') return 'success'
  if (status === 'FAILED') return 'danger'
  if (status === 'RUNNING') return 'primary'
  return 'info'
}

function goImport(): void {
  router.push('/import')
}

function openUserDialog(): void {
  userForm.username = ''
  userForm.password = ''
  userForm.realName = ''
  userForm.email = ''
  userForm.roleCodes = []
  userDialogVisible.value = true
}

async function saveUser(): Promise<void> {
  if (!userFormRef.value) return
  const valid = await userFormRef.value.validate().catch(() => false)
  if (!valid) return
  savingUser.value = true
  try {
    await createUser({
      username: userForm.username.trim(),
      password: userForm.password,
      realName: userForm.realName.trim(),
      email: userForm.email.trim() || undefined,
      roleCodes: userForm.roleCodes
    })
    ElMessage.success('用户创建成功')
    userDialogVisible.value = false
    userPage.value = 1
    await loadUsers()
  } catch {
    /* 全局提示 */
  } finally {
    savingUser.value = false
  }
}

async function toggleStatus(row: SysUser, value: string | number | boolean): Promise<void> {
  const next = value ? 1 : 0
  const action = next === 1 ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(`确认${action}账号「${row.username}」？`, `${action}账号`, {
      confirmButtonText: action,
      cancelButtonText: '取消',
      type: 'warning'
    })
    await updateUserStatus(row.id, next)
    ElMessage.success(`账号已${action}`)
    await loadUsers()
  } catch {
    /* 取消或失败 */
  }
}

onMounted(() => {
  void loadUsers()
  void loadLogs()
  void loadSkills()
  void loadSources()
  void loadLlmModels()
})
</script>

<style scoped>
.model-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.75fr) minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.model-name {
  display: flex;
  align-items: center;
  gap: 8px;
}

.model-sub {
  margin-top: 2px;
  font-size: 12px;
  color: var(--ink-400);
}

.usage-total {
  font-size: 30px;
  font-weight: 700;
  color: var(--ink-900);
  font-variant-numeric: tabular-nums;
}

.usage-total small {
  margin-left: 4px;
  font-size: 13px;
  font-weight: 500;
  color: var(--ink-400);
}

.usage-caption {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink-500);
}

.usage-list {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.usage-row-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  color: var(--ink-700);
  margin-bottom: 5px;
}

.usage-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.usage-count {
  color: var(--ink-500);
  font-variant-numeric: tabular-nums;
}

.usage-track {
  height: 7px;
  border-radius: 999px;
  background: #eef3f9;
  overflow: hidden;
}

.usage-track span {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #12b5a5, #1e88e5);
}

.usage-tip {
  margin-top: 14px;
}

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

.panel-hint {
  margin: 0 0 12px;
  font-size: 12px;
  color: var(--ink-400);
  line-height: 1.6;
}

.heat-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.heat-track {
  flex: 1;
  height: 7px;
  border-radius: 999px;
  background: #eef3f9;
  overflow: hidden;
}

.heat-track span {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #12b5a5, #1e88e5);
}

.heat-num {
  flex: 0 0 40px;
  text-align: right;
  font-size: 12px;
  color: var(--ink-500);
  font-variant-numeric: tabular-nums;
}

.system-tabs :deep(.el-tabs__header) {
  margin-bottom: 14px;
}

.strong-text {
  font-weight: 600;
  color: var(--ink-900);
}

.log-hint {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-left: auto;
  font-size: 12px;
  color: var(--ink-400);
}

@media (max-width: 1279px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .model-layout {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 720px) {
  .kpi-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
