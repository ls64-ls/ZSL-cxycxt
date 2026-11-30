<template>
  <div class="login-page">
    <section class="brand-panel">
      <div class="grid-overlay"></div>
      <div class="orb orb-a"></div>
      <div class="orb orb-b"></div>

      <div class="brand-top">
        <div class="brand-mark">
          <el-icon :size="24"><DataAnalysis /></el-icon>
        </div>
        <div class="brand-name">
          <strong>南京工业职业技术大学</strong>
          <span>计算机与软件学院 · 人工智能学院</span>
        </div>
      </div>

      <div class="brand-body">
        <p class="eyebrow">INDUSTRY DATA · TALENT FORECAST</p>
        <h1>产业数据库与<br />人才需求预测系统</h1>
        <p class="lead">
          汇聚长三角软件和信息技术服务业岗位数据，以 AI 抽取与趋势预测支撑专业动态调整、课程内容更新与实践项目建设。
        </p>

        <div class="capability-list">
          <div v-for="(item, index) in capabilities" :key="item.title" class="capability">
            <span class="cap-index">0{{ index + 1 }}</span>
            <span class="cap-content">
              <strong>{{ item.title }}</strong>
              <small>{{ item.desc }}</small>
            </span>
          </div>
        </div>
      </div>

      <div class="brand-foot">
        <span v-for="region in regions" :key="region" class="region-chip">{{ region }}</span>
        <span class="foot-note">数据来源可追溯 · 采集时间全程留痕</span>
      </div>
    </section>

    <section class="form-panel">
      <div class="login-card">
        <div class="card-head">
          <h2>登录工作台</h2>
          <p>请使用系统分配的账号登录，按角色展示对应功能与数据范围。</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent="handleLogin">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="User" clearable autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
              autocomplete="current-password"
            />
          </el-form-item>

          <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" show-icon class="login-error" />

          <el-button type="primary" native-type="submit" class="submit-btn" :loading="loading">
            {{ loading ? '正在登录…' : '登 录' }}
          </el-button>
        </el-form>

        <div class="demo-block">
          <div class="demo-title">
            <span>演示账号</span>
            <small>点击即可填充</small>
          </div>
          <div class="demo-grid">
            <button
              v-for="account in demoAccounts"
              :key="account.username"
              type="button"
              class="demo-item"
              :class="{ active: form.username === account.username }"
              @click="fillAccount(account)"
            >
              <span class="demo-user">{{ account.username }}</span>
              <span class="demo-role">{{ account.roleLabel }}</span>
            </button>
          </div>
        </div>

        <div class="card-foot">
          <el-icon><InfoFilled /></el-icon>
          <span>本系统仅限校内授权人员使用，关键操作将记录审计日志。</span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { DataAnalysis, InfoFilled, Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { ApiError } from '@/api/http'
import { REGION_OPTIONS, ROLE_LABELS } from '@/utils/constants'

interface DemoAccount {
  username: string
  password: string
  roleCode: string
  roleLabel: string
}

const capabilities = [
  { title: '岗位数据汇聚', desc: '多源采集、去重清洗、导入质量报告与来源溯源' },
  { title: 'AI 标签抽取', desc: '技能 / 工具 / 工程能力三类标签自动抽取与归一' },
  { title: '人才需求预测', desc: '按区域与时间维度输出未来岗位需求趋势' },
  { title: '课程专业联动', desc: '知识技能点、项目案例与专业调整建议闭环' }
]

const regions = REGION_OPTIONS

const demoAccounts: DemoAccount[] = [
  { username: 'admin', password: 'Admin@123', roleCode: 'SYS_ADMIN', roleLabel: ROLE_LABELS.SYS_ADMIN },
  { username: 'security', password: 'Admin@123', roleCode: 'SEC_ADMIN', roleLabel: ROLE_LABELS.SEC_ADMIN },
  { username: 'auditor', password: 'Admin@123', roleCode: 'AUDITOR', roleLabel: ROLE_LABELS.AUDITOR },
  { username: 'leader', password: 'Admin@123', roleCode: 'MAJOR_LEADER', roleLabel: ROLE_LABELS.MAJOR_LEADER },
  { username: 'teacher', password: 'Admin@123', roleCode: 'TEACHER', roleLabel: ROLE_LABELS.TEACHER },
  { username: 'analyst', password: 'Admin@123', roleCode: 'ANALYST', roleLabel: ROLE_LABELS.ANALYST }
]

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const errorMessage = ref('')
const form = reactive({ username: '', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function fillAccount(account: DemoAccount): void {
  form.username = account.username
  form.password = account.password
  errorMessage.value = ''
}

async function handleLogin(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  errorMessage.value = ''
  try {
    await auth.login(form.username.trim(), form.password)
    ElMessage.success(`欢迎回来，${auth.displayName}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    router.replace(redirect)
  } catch (error) {
    errorMessage.value = error instanceof ApiError ? error.message : '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(420px, 0.88fr);
  background: #f4f8fc;
}

.brand-panel {
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 46px 56px;
  color: #e8f4ff;
  background:
    radial-gradient(120% 70% at 0% 0%, rgba(34, 211, 238, 0.22), transparent 55%),
    radial-gradient(90% 60% at 100% 100%, rgba(18, 181, 165, 0.24), transparent 62%),
    linear-gradient(150deg, #061a2b 0%, #0b2438 48%, #08283a 100%);
}

.grid-overlay {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(148, 197, 224, 0.07) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 197, 224, 0.07) 1px, transparent 1px);
  background-size: 58px 58px;
  mask-image: radial-gradient(ellipse at 30% 30%, #000 20%, transparent 75%);
  pointer-events: none;
}

.orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(8px);
  pointer-events: none;
}

.orb-a {
  width: 320px;
  height: 320px;
  right: -90px;
  top: 18%;
  background: radial-gradient(circle, rgba(45, 212, 191, 0.28), transparent 68%);
}

.orb-b {
  width: 260px;
  height: 260px;
  left: -70px;
  bottom: -40px;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.22), transparent 68%);
}

.brand-top {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  z-index: 1;
}

.brand-mark {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #041a24;
  background: linear-gradient(135deg, #5eead4, #22d3ee);
  box-shadow: 0 10px 26px rgba(34, 211, 238, 0.3);
}

.brand-name {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.brand-name strong {
  font-size: 16px;
  letter-spacing: 0.8px;
  color: #f4fbff;
}

.brand-name span {
  font-size: 12px;
  color: rgba(188, 216, 235, 0.65);
}

.brand-body {
  position: relative;
  z-index: 1;
  max-width: 620px;
  padding: 26px 0;
}

.eyebrow {
  margin: 0 0 18px;
  font-size: 12px;
  letter-spacing: 3px;
  color: rgba(94, 234, 212, 0.85);
}

.brand-body h1 {
  margin: 0;
  font-size: 42px;
  line-height: 1.28;
  letter-spacing: 1px;
  font-weight: 700;
  color: #ffffff;
}

.lead {
  margin: 20px 0 34px;
  max-width: 540px;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(200, 223, 240, 0.78);
}

.capability-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.capability {
  display: flex;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(148, 197, 224, 0.14);
  backdrop-filter: blur(6px);
}

.cap-index {
  font-size: 12px;
  font-weight: 700;
  color: #5eead4;
  letter-spacing: 1px;
  padding-top: 2px;
}

.cap-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.cap-content strong {
  font-size: 14px;
  color: #f0f9ff;
  font-weight: 600;
}

.cap-content small {
  font-size: 12px;
  line-height: 1.6;
  color: rgba(178, 208, 228, 0.66);
}

.brand-foot {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  font-size: 12px;
  color: rgba(170, 203, 224, 0.6);
}

.region-chip {
  padding: 4px 12px;
  border-radius: 999px;
  border: 1px solid rgba(94, 234, 212, 0.28);
  color: rgba(153, 246, 228, 0.86);
  font-size: 12px;
}

.foot-note {
  margin-left: 6px;
}

.form-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 42px 48px;
  background:
    radial-gradient(600px 300px at 100% 0%, rgba(18, 181, 165, 0.1), transparent 60%),
    #f4f8fc;
}

.login-card {
  width: 100%;
  max-width: 432px;
  padding: 38px 38px 30px;
  border-radius: 22px;
  background: #ffffff;
  border: 1px solid rgba(15, 37, 64, 0.06);
  box-shadow: 0 24px 60px rgba(15, 37, 64, 0.1);
}

.card-head h2 {
  margin: 0 0 8px;
  font-size: 24px;
  color: var(--ink-900);
  letter-spacing: 0.5px;
}

.card-head p {
  margin: 0 0 26px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink-500);
}

.login-error {
  margin-bottom: 16px;
}

.submit-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  letter-spacing: 4px;
  border: none;
  background: linear-gradient(120deg, #0e7c86, #12b5a5);
  box-shadow: 0 10px 24px rgba(14, 124, 134, 0.28);
}

.submit-btn:hover {
  background: linear-gradient(120deg, #0b6a74, #0fa294);
}

.demo-block {
  margin-top: 28px;
  padding-top: 22px;
  border-top: 1px dashed rgba(15, 37, 64, 0.12);
}

.demo-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.demo-title span {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-700);
}

.demo-title small {
  font-size: 12px;
  color: var(--ink-400);
}

.demo-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 9px;
}

.demo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  padding: 9px 12px;
  border-radius: 10px;
  border: 1px solid rgba(15, 37, 64, 0.09);
  background: #f8fbfe;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.demo-item:hover {
  border-color: rgba(18, 181, 165, 0.5);
  background: #effaf8;
  transform: translateY(-1px);
}

.demo-item.active {
  border-color: transparent;
  background: linear-gradient(120deg, rgba(14, 124, 134, 0.1), rgba(18, 181, 165, 0.14));
  box-shadow: inset 0 0 0 1px rgba(18, 181, 165, 0.45);
}

.demo-user {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-900);
}

.demo-role {
  font-size: 11px;
  color: var(--ink-500);
}

.card-foot {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  margin-top: 24px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink-400);
}

@media (max-width: 1080px) {
  .login-page {
    grid-template-columns: minmax(0, 1fr);
  }

  .brand-panel {
    display: none;
  }

  .form-panel {
    padding: 28px 18px;
  }

  .login-card {
    padding: 30px 24px 24px;
  }
}
</style>
