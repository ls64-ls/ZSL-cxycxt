import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { SYSTEM_ROLES } from '@/utils/constants'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: '产业数据看板', subtitle: '长三角软件产业人才需求与技能结构总览' }
      },
      {
        path: 'jobs',
        name: 'jobs',
        component: () => import('@/views/JobsView.vue'),
        meta: { title: '岗位与技能分析', subtitle: '岗位样本检索、语义搜索与数据溯源' }
      },
      {
        path: 'import',
        name: 'import',
        component: () => import('@/views/ImportView.vue'),
        meta: { title: '数据导入与分析', subtitle: '五步完成岗位样本导入、清洗与技能抽取' }
      },
      {
        path: 'reports',
        name: 'reports',
        component: () => import('@/views/ReportsView.vue'),
        meta: { title: '报告与成果', subtitle: '年度报告、评审发布状态与专业建设成果台账' }
      },
      {
        path: 'ai',
        name: 'ai',
        component: () => import('@/views/AiView.vue'),
        meta: { title: 'AI 工作台', subtitle: '岗位文本标签抽取与区域人才需求预测' }
      },
      {
        path: 'curriculum',
        name: 'curriculum',
        component: () => import('@/views/CurriculumView.vue'),
        meta: { title: '课程与技能点', subtitle: '课程库、知识技能点与项目案例' }
      },
      {
        path: 'adjustments',
        name: 'adjustments',
        component: () => import('@/views/AdjustmentsView.vue'),
        meta: { title: '专业调整建议', subtitle: '按岗位与技能数据生成培养方案调整建议并跟踪评审进度' }
      },
      {
        path: 'system',
        name: 'system',
        component: () => import('@/views/SystemView.vue'),
        meta: {
          title: '系统管理',
          subtitle: '用户账号、角色权限与操作审计日志',
          roles: SYSTEM_ROLES
        }
      },
      {
        path: '403',
        name: 'forbidden',
        component: () => import('@/views/ForbiddenView.vue'),
        meta: { title: '无权访问' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  auth.restore()

  if (to.meta.public) {
    if (auth.isLoggedIn && to.path === '/login') return { path: '/dashboard' }
    return true
  }

  if (!auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  const roles = to.meta.roles as string[] | undefined
  if (roles && roles.length > 0 && !auth.hasRole(roles)) {
    return { path: '/403', query: { from: to.fullPath } }
  }

  return true
})

router.afterEach((to) => {
  const title = (to.meta.title as string | undefined) ?? '产业数据库与人才需求预测系统'
  document.title = `${title} · 产业数据库与人才需求预测系统`
})

export default router
