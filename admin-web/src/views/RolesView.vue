<template>
  <div>
    <div class="page-title">
      <h2>角色权限</h2>
      <span class="sub">角色定义与模块权限分配</span>
    </div>
    <p class="page-desc">
      权限按模块划分，与左侧导航一一对应；账号登录后可见的菜单与可调用接口均由角色权限决定。
      内置角色不可删除，超级管理员角色权限锁定为全部；自定义角色可自由组合权限。
    </p>

    <div class="filters">
      <span class="tag-soft green">内置 {{ builtinCount }} 个</span>
      <span class="tag-soft blue">自定义 {{ roles.length - builtinCount }} 个</span>
      <span class="spacer"></span>
      <span class="hint">共 {{ roles.length }} 个角色</span>
      <el-button size="small" type="primary" plain @click="openCreate">
        <el-icon style="margin-right: 4px"><Plus /></el-icon>新建角色
      </el-button>
    </div>

    <div class="table-panel">
      <el-table v-loading="loading" :data="roles" size="small" style="width: 100%">
        <el-table-column label="角色" min-width="170">
          <template #default="{ row }">
            <div style="font-weight: 600">{{ row.name }}</div>
            <span class="role-code">{{ row.code }}</span>
          </template>
        </el-table-column>
        <el-table-column label="说明" min-width="200">
          <template #default="{ row }"><span class="small">{{ row.remark || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.builtin ? 'warning' : 'success'">{{ row.builtin ? '内置' : '自定义' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="模块权限" min-width="250">
          <template #default="{ row }">
            <span class="perm-summary">
              <el-tag v-if="row.permissions.includes('*')" size="small" type="danger">全部权限</el-tag>
              <template v-else>
                <el-tag v-for="key in row.permissions.slice(0, 3)" :key="key" size="small" type="info">
                  {{ permLabel(key) }}
                </el-tag>
                <el-tag v-if="row.permissions.length > 3" size="small">+{{ row.permissions.length - 3 }}</el-tag>
              </template>
            </span>
          </template>
        </el-table-column>
        <el-table-column label="成员" width="80">
          <template #default="{ row }">{{ row.memberCount }} 人</template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" size="small" :disabled="row.builtin" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-hint">暂无角色</div>
        </template>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="640px" destroy-on-close>
      <el-alert
        v-if="locked"
        type="info"
        :closable="false"
        show-icon
        title="超级管理员为内置锁定角色，拥有全部权限，不可修改或删除。"
        style="margin-bottom: 12px"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px" :disabled="locked">
        <el-form-item label="角色编码" prop="code">
          <el-input v-model="form.code" :disabled="Boolean(editingId)" maxlength="24"
                    placeholder="大写字母开头，如 AUDIT_VIEWER" />
        </el-form-item>
        <el-form-item label="角色名称" prop="name">
          <el-input v-model="form.name" maxlength="32" placeholder="例如：审计只读" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.remark" maxlength="120" placeholder="一句话描述角色职责（可选）" />
        </el-form-item>
        <el-form-item label="模块权限" prop="permissions">
          <div class="perm-groups">
            <div v-for="group in permGroups" :key="group.label" class="perm-group">
              <div class="g-head">
                <el-checkbox
                  :model-value="groupAll(group)"
                  :indeterminate="groupIndeterminate(group)"
                  :disabled="locked"
                  @change="(val) => toggleGroup(group, val)"
                >{{ group.label }}</el-checkbox>
                <span class="cnt">{{ groupCheckedCount(group) }} / {{ group.items.length }}</span>
              </div>
              <div class="perm-items">
                <el-checkbox
                  v-for="item in group.items"
                  :key="item.key"
                  :model-value="form.permissions.includes(item.key)"
                  :disabled="locked"
                  @change="(val) => togglePerm(item.key, val)"
                >{{ item.label }}</el-checkbox>
              </div>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">{{ locked ? '关闭' : '取消' }}</el-button>
        <el-button v-if="!locked" type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'

const loading = ref(false)
const roles = ref([])
const catalog = ref([])

const dialogVisible = ref(false)
const editingId = ref(null)
const editingCode = ref('')
const formRef = ref()
const submitting = ref(false)
const form = reactive({ code: '', name: '', remark: '', permissions: [] })

const locked = computed(() => editingCode.value === 'SUPER_ADMIN')
const dialogTitle = computed(() => {
  if (locked.value) return '查看角色 · 超级管理员'
  return editingId.value ? '编辑角色' : '新建角色'
})
const builtinCount = computed(() => roles.value.filter((item) => item.builtin).length)

const permGroups = computed(() => {
  const groups = []
  catalog.value.forEach((item) => {
    let group = groups.find((g) => g.label === item.group)
    if (!group) {
      group = { label: item.group, items: [] }
      groups.push(group)
    }
    group.items.push(item)
  })
  return groups
})

const rules = {
  code: [
    { required: true, message: '请输入角色编码', trigger: 'blur' },
    { pattern: /^[A-Z][A-Z0-9_]{1,23}$/, message: '大写字母开头的 2–24 位大写字母、数字或下划线', trigger: 'blur' }
  ],
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  permissions: [
    {
      validator: (rule, value, callback) => {
        if (!value || !value.length) callback(new Error('至少选择一个权限'))
        else callback()
      },
      trigger: 'change'
    }
  ]
}

function permLabel(key) {
  return catalog.value.find((item) => item.key === key)?.label || key
}

function groupAll(group) {
  return group.items.every((item) => form.permissions.includes(item.key))
}

function groupIndeterminate(group) {
  const count = groupCheckedCount(group)
  return count > 0 && count < group.items.length
}

function groupCheckedCount(group) {
  return group.items.filter((item) => form.permissions.includes(item.key)).length
}

function toggleGroup(group, val) {
  const keys = group.items.map((item) => item.key)
  const rest = form.permissions.filter((key) => !keys.includes(key))
  form.permissions = val ? [...rest, ...keys] : rest
}

function togglePerm(key, val) {
  form.permissions = val
    ? [...form.permissions, key]
    : form.permissions.filter((item) => item !== key)
}

async function load() {
  loading.value = true
  try {
    const [roleList, permissions] = await Promise.all([api.roles(), api.permissions()])
    roles.value = roleList || []
    catalog.value = permissions || []
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  editingCode.value = ''
  Object.assign(form, { code: '', name: '', remark: '', permissions: ['dashboard'] })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  editingCode.value = row.code
  Object.assign(form, {
    code: row.code,
    name: row.name,
    remark: row.remark,
    permissions: row.permissions.includes('*')
      ? catalog.value.map((item) => item.key)
      : [...row.permissions]
  })
  dialogVisible.value = true
}

function submit() {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const body = {
        code: form.code,
        name: form.name,
        remark: form.remark,
        permissions: form.permissions
      }
      if (editingId.value) {
        await api.updateRole(editingId.value, body)
        ElMessage.success('角色已更新，成员下次请求即生效')
      } else {
        await api.createRole(body)
        ElMessage.success(`角色 ${form.name} 已创建`)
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

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确认删除角色 ${row.name}（${row.code}）？删除后不可恢复。`, '删除角色', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await api.deleteRole(row.id)
    ElMessage.success('角色已删除')
    load()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(load)
</script>