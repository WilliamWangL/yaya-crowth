<template>
  <div>
    <div class="page-title">
      <h2>账号管理</h2>
      <span class="sub">管理员账号与角色分配</span>
    </div>
    <p class="page-desc">
      新建账号需指定角色，登录权限由角色决定；停用后账号立即无法登录与访问接口。
      重置密码与删除账号仅限持有「账号管理」权限的角色操作，所有操作写入审计日志。
    </p>

    <div class="filters">
      <el-select v-model="filters.role" size="small" style="width: 150px" @change="search">
        <el-option label="全部角色" value="" />
        <el-option v-for="item in roles" :key="item.code" :label="item.name" :value="item.code" />
      </el-select>
      <el-select v-model="filters.status" size="small" style="width: 120px" @change="search">
        <el-option label="全部状态" value="" />
        <el-option label="启用中" value="ACTIVE" />
        <el-option label="已停用" value="DISABLED" />
      </el-select>
      <el-input
        v-model="filters.q"
        size="small"
        style="width: 220px"
        placeholder="搜索账号或姓名"
        clearable
        @keyup.enter="search"
        @clear="search"
      />
      <el-button size="small" type="primary" @click="search">查询</el-button>
      <el-button size="small" @click="resetFilters">重置</el-button>
      <span class="spacer"></span>
      <span class="hint">共 {{ total }} 个账号</span>
      <el-button size="small" type="primary" plain @click="openCreate">
        <el-icon style="margin-right: 4px"><Plus /></el-icon>新建账号
      </el-button>
    </div>

    <div class="table-panel">
      <el-table v-loading="loading" :data="rows" size="small" style="width: 100%">
        <el-table-column label="账号" min-width="140">
          <template #default="{ row }">
            <span class="mono">{{ row.username }}</span>
            <span class="cell-muted mono"> · #{{ row.id }}</span>
            <el-tag v-if="row.id === selfId" size="small" type="success" style="margin-left: 6px">当前</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="姓名" prop="displayName" width="100" />
        <el-table-column label="角色" width="130">
          <template #default="{ row }">
            <el-tag size="small" :type="row.role === 'SUPER_ADMIN' ? 'danger' : 'primary'">{{ row.roleName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusMeta(ADMIN_STATUS, row.status).type">
              {{ statusMeta(ADMIN_STATUS, row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最近登录" width="150">
          <template #default="{ row }">{{ fmtDateTime(row.lastLoginAt) }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="120">
          <template #default="{ row }">{{ fmtShort(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="252" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" size="small" @click="openReset(row)">重置密码</el-button>
            <el-button
              link
              :type="row.status === 'ACTIVE' ? 'warning' : 'success'"
              size="small"
              :disabled="row.id === selfId"
              @click="toggleStatus(row)"
            >{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button>
            <el-button link type="danger" size="small" :disabled="row.id === selfId" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-hint">没有符合条件的账号</div>
        </template>
      </el-table>
      <div class="pager">
        <el-pagination
          v-model:current-page="page"
          small
          layout="total, prev, pager, next"
          :total="total"
          :page-size="pageSize"
          @current-change="load"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑账号' : '新建账号'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="登录账号" prop="username">
          <el-input v-model="form.username" :disabled="Boolean(editingId)" maxlength="32"
                    placeholder="字母开头，3–32 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="姓名" prop="displayName">
          <el-input v-model="form.displayName" maxlength="32" placeholder="例如：苏青" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" style="width: 100%" placeholder="选择角色">
            <el-option v-for="item in roles" :key="item.code" :label="`${item.name}（${item.code}）`" :value="item.code" />
          </el-select>
          <div class="review-hint" style="margin-bottom: 0">角色决定可访问的模块，可在「角色权限」中调整。</div>
        </el-form-item>
        <el-form-item v-if="!editingId" label="初始密码" prop="password">
          <el-input v-model="form.password" type="password" show-password maxlength="32" placeholder="8–32 位" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetVisible" title="重置密码" width="460px" destroy-on-close>
      <el-form ref="resetFormRef" :model="resetForm" :rules="resetRules" label-width="88px">
        <el-form-item label="账号">
          <el-input :model-value="resetTarget?.username" disabled />
        </el-form-item>
        <el-form-item label="新密码" prop="password">
          <el-input v-model="resetForm.password" type="password" show-password maxlength="32" placeholder="8–32 位" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirm">
          <el-input v-model="resetForm.confirm" type="password" show-password maxlength="32" placeholder="再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReset">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import { session } from '../store'
import { ADMIN_STATUS, fmtDateTime, fmtShort, statusMeta } from '../utils'

const loading = ref(false)
const rows = ref([])
const roles = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const selfId = session.admin?.id

const filters = reactive({ role: '', status: '', q: '' })

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const submitting = ref(false)
const form = reactive({ username: '', displayName: '', role: '', password: '' })

const rules = {
  username: [
    { required: true, message: '请输入登录账号', trigger: 'blur' },
    { pattern: /^[a-zA-Z][a-zA-Z0-9_]{2,31}$/, message: '字母开头，3–32 位字母、数字或下划线', trigger: 'blur' }
  ],
  displayName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 8, max: 32, message: '密码长度需为 8–32 位', trigger: 'blur' }
  ]
}

const resetVisible = ref(false)
const resetTarget = ref(null)
const resetFormRef = ref()
const resetForm = reactive({ password: '', confirm: '' })
const resetRules = {
  password: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 32, message: '密码长度需为 8–32 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== resetForm.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function load() {
  loading.value = true
  try {
    const data = await api.admins({
      role: filters.role,
      status: filters.status,
      q: filters.q,
      page: page.value,
      pageSize
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function loadRoles() {
  try {
    roles.value = await api.roles()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function search() {
  page.value = 1
  load()
}

function resetFilters() {
  filters.role = ''
  filters.status = ''
  filters.q = ''
  search()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { username: '', displayName: '', role: '', password: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { username: row.username, displayName: row.displayName, role: row.role, password: '' })
  dialogVisible.value = true
}

function submit() {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      if (editingId.value) {
        await api.updateAdmin(editingId.value, { displayName: form.displayName, role: form.role })
        ElMessage.success('账号已更新')
      } else {
        await api.createAdmin({
          username: form.username,
          displayName: form.displayName,
          role: form.role,
          password: form.password
        })
        ElMessage.success(`账号 ${form.username} 已创建`)
      }
      dialogVisible.value = false
      load()
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      submitting.value = false
    }
  })
}

function openReset(row) {
  resetTarget.value = row
  resetForm.password = ''
  resetForm.confirm = ''
  resetVisible.value = true
}

function submitReset() {
  resetFormRef.value?.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      await api.resetAdminPassword(resetTarget.value.id, resetForm.password)
      ElMessage.success(`已重置 ${resetTarget.value.username} 的密码`)
      resetVisible.value = false
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      submitting.value = false
    }
  })
}

async function toggleStatus(row) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  const tip = next === 'DISABLED'
    ? `停用后 ${row.username} 将立即无法登录与访问后台，确认停用？`
    : `确认启用账号 ${row.username}？`
  try {
    await ElMessageBox.confirm(tip, next === 'DISABLED' ? '停用账号' : '启用账号', {
      type: 'warning',
      confirmButtonText: '确认',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await api.updateAdminStatus(row.id, next)
    ElMessage.success(next === 'DISABLED' ? '账号已停用' : '账号已启用')
    load()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`删除后不可恢复，确认删除账号 ${row.username}（${row.displayName}）？`, '删除账号', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await api.deleteAdmin(row.id)
    ElMessage.success('账号已删除')
    load()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(() => {
  loadRoles()
  load()
})
</script>