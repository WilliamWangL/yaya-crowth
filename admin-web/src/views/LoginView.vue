<template>
  <div class="login-page">
    <section class="login-hero">
      <div class="login-brand">
        <div class="mark">芽</div>
        <div>
          <div class="nm">芽芽成长</div>
          <div class="sb">运营管理后台 · 内部使用</div>
        </div>
      </div>

      <div class="login-headline">
        <h1>把每一份<em>成长记录</em><br />变成可信的运营动作</h1>
        <p>
          从辅食食谱审核、联盟商品推广到返利结算与提现复核，运营与财务在同一个工作台完成，
          每一次敏感操作都留有审计轨迹。
        </p>
      </div>

      <div class="login-features">
        <div class="login-feature">
          <div class="k">
            <el-icon><Dish /></el-icon>
            内容审核
          </div>
          <div class="s">食谱待审队列、过敏原与月龄校验</div>
        </div>
        <div class="login-feature">
          <div class="k">
            <el-icon><Tickets /></el-icon>
            联盟台账
          </div>
          <div class="s">订单归因、佣金核算与冲正</div>
        </div>
        <div class="login-feature">
          <div class="k">
            <el-icon><Wallet /></el-icon>
            双人复核
          </div>
          <div class="s">初审与复核分离，资金流向可追溯</div>
        </div>
        <div class="login-feature">
          <div class="k">
            <el-icon><DataLine /></el-icon>
            数据看板
          </div>
          <div class="s">活跃、点击与佣金趋势一屏掌握</div>
        </div>
      </div>

      <div class="login-foot">
        芽芽成长 · 6–36 月龄科学喂养与成长追踪 · 演示环境
      </div>
    </section>

    <section class="login-side">
      <div class="login-card">
        <h2>登录后台</h2>
        <div class="sub">使用运营账号登录，所有敏感操作将记录审计日志</div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" size="large" placeholder="请输入账号" clearable>
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              @keyup.enter="submit"
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-button class="login-submit" type="primary" :loading="loading" @click="submit">
            登录工作台
          </el-button>
        </el-form>

        <div class="demo-box">
          <div class="t">演示账号（密码均为 admin123）</div>
          <div class="demo-chips">
            <button
              v-for="item in demoAccounts"
              :key="item.username"
              type="button"
              class="demo-chip"
              @click="useAccount(item)"
            >
              {{ item.name }} · {{ item.role }}
            </button>
          </div>
          <div class="demo-note">点击账号可自动填充，无需手工输入。</div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { api } from '../api'
import { setSession } from '../store'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: 'admin', password: 'admin123' })

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const demoAccounts = [
  { username: 'admin', name: '周行', role: '超级管理员' },
  { username: 'linlan', name: '林岚', role: '内容运营' },
  { username: 'zhaoke', name: '赵可', role: '订单运营' },
  { username: 'zhenglin', name: '郑霖', role: '财务审核' }
]

function useAccount(item) {
  form.username = item.username
  form.password = 'admin123'
}

function submit() {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const data = await api.login(form.username, form.password)
      setSession(data.accessToken, data.admin)
      ElMessage.success(`欢迎回来，${data.admin?.displayName || form.username}`)
      const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
      router.replace(redirect)
    } catch (e) {
      ElMessage.error(e.message || '登录失败')
    } finally {
      loading.value = false
    }
  })
}
</script>
