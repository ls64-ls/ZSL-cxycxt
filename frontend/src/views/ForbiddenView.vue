<template>
  <div class="forbidden-wrap">
    <div class="forbidden-card">
      <div class="lock-mark">
        <el-icon :size="34"><Lock /></el-icon>
      </div>
      <div class="code">403</div>
      <h2>无权访问该页面</h2>
      <p>当前账号的角色权限不足以查看该功能。系统按“系统管理员 / 安全管理员 / 审计员 / 专业负责人 / 教师 / 数据分析员”进行权限隔离。</p>
      <div v-if="auth.isLoggedIn" class="current-role">
        当前角色：<el-tag effect="plain" size="small">{{ auth.roleNames }}</el-tag>
      </div>
      <div class="actions">
        <el-button type="primary" @click="router.replace('/dashboard')">返回数据看板</el-button>
        <el-button @click="switchAccount">切换账号</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { Lock } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

function switchAccount(): void {
  auth.logout()
  router.replace('/login')
}
</script>

<style scoped>
.forbidden-wrap {
  min-height: calc(100vh - 160px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 30px 16px;
}

.forbidden-card {
  position: relative;
  overflow: hidden;
  width: 100%;
  max-width: 560px;
  text-align: center;
  padding: 48px 44px 40px;
  border-radius: 22px;
  background: #ffffff;
  border: 1px solid var(--line);
  box-shadow: 0 20px 50px rgba(15, 37, 64, 0.09);
}

.forbidden-card::before {
  content: '';
  position: absolute;
  right: -70px;
  top: -80px;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(18, 181, 165, 0.14), transparent 65%);
}

.lock-mark {
  width: 72px;
  height: 72px;
  margin: 0 auto 18px;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #0e7c86;
  background: linear-gradient(135deg, rgba(18, 181, 165, 0.16), rgba(30, 136, 229, 0.12));
}

.code {
  font-size: 46px;
  font-weight: 800;
  letter-spacing: 4px;
  color: #0e7c86;
  line-height: 1;
  margin-bottom: 12px;
}

h2 {
  margin: 0 0 12px;
  font-size: 20px;
  color: var(--ink-900);
}

p {
  margin: 0 auto 18px;
  max-width: 420px;
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink-500);
}

.current-role {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-500);
  margin-bottom: 24px;
}

.actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
}
</style>
