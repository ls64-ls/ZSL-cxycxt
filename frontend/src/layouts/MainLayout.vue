<template>
  <div class="layout">
    <aside class="sidebar" :class="{ compact: isCollapse }">
      <div class="brand">
        <div class="brand-mark">
          <el-icon :size="22"><DataAnalysis /></el-icon>
        </div>
        <div v-if="!isCollapse" class="brand-text">
          <strong>产业人才智析</strong>
          <span>南京工业职业技术大学</span>
        </div>
      </div>

      <div v-if="!isCollapse" class="workspace">
        <el-icon :size="16"><OfficeBuilding /></el-icon>
        <div class="workspace-text">
          <strong>南京工业职业技术大学</strong>
          <span>产业人才智析 · 长三角</span>
        </div>
      </div>

      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          :collapse="isCollapse"
          :collapse-transition="false"
          class="side-menu"
          router
        >
          <template v-for="group in menuGroups" :key="group.title">
            <div v-if="!isCollapse" class="menu-caption">{{ group.title }}</div>
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <template #title>{{ item.title }}</template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>

      <div v-if="!isCollapse" class="side-footer">
        <div class="status-card">
          <div class="status-head">
            <span class="dot"></span>
            <span>系统状态</span>
            <em>在线</em>
          </div>
          <div class="status-row">
            <span>当前角色</span>
            <strong :title="roleText">{{ roleText }}</strong>
          </div>
          <div class="status-row">
            <span>数据范围</span>
            <strong>长三角</strong>
          </div>
        </div>
        <span class="version">RCYC Platform · v1.0</span>
      </div>
    </aside>

    <div class="layout-main">
      <header class="topbar">
        <div class="topbar-left">
          <el-button class="collapse-btn" text circle @click="toggleCollapse">
            <el-icon :size="18">
              <Expand v-if="isCollapse" />
              <Fold v-else />
            </el-icon>
          </el-button>
          <div class="title-block">
            <div class="page-title">{{ pageTitle }}</div>
            <div class="page-sub">{{ pageSubtitle }}</div>
          </div>
        </div>

        <div class="topbar-center">
          <el-input
            v-model="searchKeyword"
            class="global-search"
            placeholder="搜索岗位、技能或企业"
            clearable
            @keyup.enter="goSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <span class="update-time">数据更新至 {{ dataUpdatedAt || '—' }}</span>
        </div>

        <div class="topbar-right">
          <el-tag class="role-tag" effect="plain" round>{{ roleText }}</el-tag>
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-chip">
              <span class="avatar">{{ avatarText }}</span>
              <span class="user-meta">
                <strong>{{ auth.displayName }}</strong>
                <small>{{ auth.user?.username }}</small>
              </span>
              <el-icon class="caret"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>{{ roleText }}</el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="main-area">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, onMounted, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  DataAnalysis,
  DataLine,
  DocumentChecked,
  Expand,
  Fold,
  MagicStick,
  OfficeBuilding,
  Postcard,
  Reading,
  Search,
  Setting,
  SwitchButton,
  Tickets,
  UploadFilled
} from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { fetchLatestUpdatedAt } from '@/api/data'
import { SYSTEM_ROLES } from '@/utils/constants'

interface MenuItem {
  path: string
  title: string
  icon: Component
  roles?: string[]
}

interface MenuGroup {
  title: string
  items: MenuItem[]
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const isCollapse = ref(false)
const searchKeyword = ref('')
const dataUpdatedAt = ref('')

const baseMenuGroups: MenuGroup[] = [
  {
    title: '工作台',
    items: [{ path: '/dashboard', title: '产业数据看板', icon: markRaw(DataLine) }]
  },
  {
    title: '分析洞察',
    items: [
      { path: '/jobs', title: '岗位与技能分析', icon: markRaw(Postcard) },
      { path: '/adjustments', title: '专业调整建议', icon: markRaw(DocumentChecked) },
      { path: '/ai', title: 'AI 工作台', icon: markRaw(MagicStick) }
    ]
  },
  {
    title: '专业建设',
    items: [{ path: '/curriculum', title: '课程与技能点', icon: markRaw(Reading) }]
  },
  {
    title: '数据与质量',
    items: [
      { path: '/import', title: '数据导入与分析', icon: markRaw(UploadFilled) },
      { path: '/reports', title: '报告与成果', icon: markRaw(Tickets) }
    ]
  },
  {
    title: '系统',
    items: [{ path: '/system', title: '系统管理', icon: markRaw(Setting), roles: SYSTEM_ROLES }]
  }
]

const menuGroups = computed<MenuGroup[]>(() =>
  baseMenuGroups
    .map((group) => ({ ...group, items: group.items.filter((item) => auth.hasRole(item.roles)) }))
    .filter((group) => group.items.length > 0)
)

const activeMenu = computed(() => route.fullPath)
const pageTitle = computed(() => (route.meta.title as string) || '数据平台')
const pageSubtitle = computed(() => (route.meta.subtitle as string) || '长三角产业人才数据洞察')
const roleText = computed(() => auth.roleNames)
const avatarText = computed(() => {
  const name = auth.displayName
  return name ? name.slice(0, 1).toUpperCase() : 'U'
})

function toggleCollapse(): void {
  isCollapse.value = !isCollapse.value
}

function goSearch(): void {
  const keyword = searchKeyword.value.trim()
  if (!keyword) return
  router.push({ path: '/jobs', query: { keyword } })
}

async function loadUpdatedAt(): Promise<void> {
  try {
    dataUpdatedAt.value = await fetchLatestUpdatedAt()
  } catch {
    dataUpdatedAt.value = ''
  }
}

async function handleCommand(command: string): Promise<void> {
  if (command !== 'logout') return
  try {
    await ElMessageBox.confirm('确认退出当前账号？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    auth.logout()
    router.replace('/login')
  } catch {
    /* 用户取消 */
  }
}

onMounted(() => {
  if (window.innerWidth < 1100) isCollapse.value = true
  void loadUpdatedAt()
})
</script>

<style scoped>
.layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--bg);
}

.sidebar {
  position: relative;
  width: 236px;
  flex: 0 0 236px;
  display: flex;
  flex-direction: column;
  background:
    radial-gradient(120% 55% at 0% 0%, rgba(34, 211, 238, 0.16), transparent 60%),
    radial-gradient(90% 40% at 100% 100%, rgba(18, 181, 165, 0.14), transparent 65%),
    linear-gradient(180deg, #0a1f33 0%, #0b2438 55%, #081a2a 100%);
  color: #dbe8f4;
  transition: width 0.2s ease, flex-basis 0.2s ease;
  z-index: 10;
}

.sidebar.compact {
  width: 72px;
  flex-basis: 72px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 22px 18px 18px;
}

.brand-mark {
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #041a24;
  background: linear-gradient(135deg, #5eead4, #22d3ee);
  box-shadow: 0 6px 18px rgba(34, 211, 238, 0.28);
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.brand-text strong {
  font-size: 16px;
  letter-spacing: 0.6px;
  color: #f1f8ff;
}

.brand-text span {
  font-size: 11px;
  color: rgba(190, 214, 232, 0.62);
  white-space: nowrap;
}

.workspace {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0 14px 12px;
  padding: 10px 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
  color: #9fd8e6;
}

.workspace-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.workspace-text strong {
  font-size: 12px;
  font-weight: 600;
  color: #eaf6ff;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.workspace-text span {
  font-size: 11px;
  color: rgba(190, 214, 232, 0.6);
}

.menu-scroll {
  flex: 1;
  min-height: 0;
}

.menu-caption {
  padding: 10px 24px 6px;
  font-size: 11px;
  letter-spacing: 2px;
  color: rgba(160, 194, 219, 0.5);
}

.side-menu {
  border-right: none;
  background: transparent;
  padding: 4px 10px;
}

.side-menu :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  margin: 4px 0;
  border-radius: 10px;
  color: rgba(210, 230, 245, 0.78);
  font-size: 14px;
}

.side-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.06);
  color: #ffffff;
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(34, 211, 238, 0.2), rgba(18, 181, 165, 0.08));
  color: #ffffff;
  box-shadow: inset 3px 0 0 #2dd4bf;
}

.side-menu :deep(.el-menu-item.is-active .el-icon) {
  color: #5eead4;
}

.side-menu.el-menu--collapse {
  padding: 4px 8px;
}

.side-menu.el-menu--collapse :deep(.el-menu-item) {
  justify-content: center;
  padding: 0;
}

.side-footer {
  padding: 14px 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 11px;
  color: rgba(170, 200, 220, 0.5);
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.status-card {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 10px 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.status-head {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  color: rgba(214, 234, 247, 0.86);
}

.status-head em {
  margin-left: auto;
  font-style: normal;
  font-size: 11px;
  color: #5eead4;
}

.status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 11px;
  color: rgba(170, 200, 220, 0.62);
}

.status-row strong {
  max-width: 118px;
  font-weight: 500;
  color: rgba(226, 240, 250, 0.9);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.version {
  text-align: center;
  letter-spacing: 0.4px;
}

.layout-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.topbar {
  height: 68px;
  flex: 0 0 68px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--line);
  z-index: 5;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.topbar-center {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
  min-width: 0;
}

.global-search {
  width: 300px;
  max-width: 34vw;
}

.global-search :deep(.el-input__wrapper) {
  border-radius: 999px;
  background: #f6f8fb;
  box-shadow: none;
  border: 1px solid var(--line);
  padding: 0 14px;
}

.update-time {
  font-size: 12px;
  color: var(--ink-400);
  white-space: nowrap;
}

@media (max-width: 1280px) {
  .update-time {
    display: none;
  }
}

@media (max-width: 1100px) {
  .topbar-center {
    display: none;
  }
}

.collapse-btn {
  color: var(--ink-500);
}

.title-block {
  min-width: 0;
}

.page-title {
  font-size: 16px;
  font-weight: 650;
  color: var(--ink-900);
  letter-spacing: 0.3px;
}

.page-sub {
  font-size: 12px;
  color: var(--ink-400);
  margin-top: 3px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.role-tag {
  background: #eefaf8;
  border-color: #bfe9e2;
  color: #0b7f74;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  cursor: pointer;
  padding: 5px 10px 5px 6px;
  border-radius: 999px;
  transition: background 0.2s ease;
  outline: none;
}

.user-chip:hover {
  background: #eef6fa;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  font-size: 14px;
  font-weight: 600;
  background: linear-gradient(135deg, #0e7c86, #12b5a5);
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.user-meta strong {
  font-size: 13px;
  color: var(--ink-900);
  font-weight: 600;
}

.user-meta small {
  font-size: 11px;
  color: var(--ink-400);
}

.caret {
  color: var(--ink-400);
}

.main-area {
  flex: 1;
  overflow-y: auto;
  padding: 22px 26px;
  background:
    radial-gradient(900px 420px at 100% -10%, rgba(18, 181, 165, 0.08), transparent 60%),
    radial-gradient(700px 380px at -10% 0%, rgba(30, 136, 229, 0.06), transparent 60%),
    var(--bg);
}

@media (max-width: 900px) {
  .sidebar {
    width: 72px;
    flex-basis: 72px;
  }

  .topbar {
    padding: 0 14px;
  }

  .main-area {
    padding: 16px 14px;
  }

  .role-tag {
    display: none;
  }

  .user-meta {
    display: none;
  }

  .brand-text,
  .workspace,
  .side-footer {
    display: none;
  }

  .brand {
    justify-content: center;
    padding: 22px 0 18px;
  }
}
</style>
