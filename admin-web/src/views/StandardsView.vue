<template>
  <div>
    <div class="page-title">
      <h2>标准与配置</h2>
      <span class="sub">生长标准版本、算法口径与运营配置</span>
    </div>
    <p class="page-desc">生长标准仅「已生效」版本参与百分位计算；切换版本前请核对校验和与适用范围。</p>

    <div class="formula-grid">
      <div class="formula-card">
        <h4>百分位换算</h4>
        <div class="formula">P = Φ(Z) × 100%</div>
        <p>将 Z 分数按标准正态分布累积概率换算为百分位，小程序展示取整数并限定 1–99。</p>
      </div>
      <div class="formula-card">
        <h4>LMS 曲线</h4>
        <div class="formula">Z = ((X / M)^L − 1) / (L × S)</div>
        <p>基于 WHO / 中国九市儿童体格发育调查的 L、M、S 参数，按月龄与性别取对应参考值。</p>
      </div>
      <div class="formula-card">
        <h4>数据口径</h4>
        <div class="formula">最新记录 · 同日取后录入</div>
        <p>同一宝宝同一天多条记录以最后一次测量为准；早产儿按矫正月龄计算至 24 月龄。</p>
      </div>
    </div>

    <div class="section-title">
      生长标准
      <span class="tag-soft green">已生效 {{ enabledCount }}</span>
      <span class="tag-soft">待生效 {{ pendingCount }}</span>
      <el-button size="small" text type="primary" style="margin-left: auto" @click="loadStandards">刷新</el-button>
    </div>

    <div class="table-panel mb-12">
      <el-table v-loading="standardLoading" :data="standards" size="small" style="width: 100%">
        <el-table-column label="标准代码" min-width="180">
          <template #default="{ row }">
            <div class="cell-title mono">{{ row.code }}</div>
            <div class="cell-sub">{{ row.name }}</div>
          </template>
        </el-table-column>
        <el-table-column label="指标" width="94">
          <template #default="{ row }">{{ STANDARD_INDICATOR[row.indicator] || row.indicator }}</template>
        </el-table-column>
        <el-table-column label="分组" width="68">
          <template #default="{ row }">{{ STANDARD_GENDER[row.gender] || row.gender }}</template>
        </el-table-column>
        <el-table-column label="年龄范围" width="96">
          <template #default="{ row }">{{ ageRange(row.ageMin, row.ageMax) }}</template>
        </el-table-column>
        <el-table-column label="测量方式" min-width="120">
          <template #default="{ row }">{{ row.measureMethod || '—' }}</template>
        </el-table-column>
        <el-table-column label="版本" width="104">
          <template #default="{ row }"><span class="mono">{{ row.version }}</span></template>
        </el-table-column>
        <el-table-column label="来源" min-width="150">
          <template #default="{ row }">{{ row.source || '—' }}</template>
        </el-table-column>
        <el-table-column label="校验和" width="110">
          <template #default="{ row }"><span class="mono cell-muted">{{ row.checksum || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="生效日期" width="104">
          <template #default="{ row }">{{ row.effectiveDate || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="88">
          <template #default="{ row }">
            <el-tag size="small" :type="statusMeta(STANDARD_STATUS, row.status).type">
              {{ statusMeta(STANDARD_STATUS, row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="82" class-name="col-actions">
          <template #default="{ row }">
            <el-button
              v-if="row.status !== 'ENABLED'"
              size="small"
              text
              type="primary"
              @click="changeStandard(row, 'ENABLED')"
            >
              启用
            </el-button>
            <el-button v-else size="small" text type="warning" @click="changeStandard(row, 'DISABLED')">
              停用
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-hint">暂无生长标准</div>
        </template>
      </el-table>
    </div>

    <div class="section-title">
      系统配置
      <span class="tag-soft">{{ configs.length }} 项</span>
      <el-button size="small" text type="primary" style="margin-left: auto" @click="loadConfigs">刷新</el-button>
    </div>

    <div class="table-panel">
      <el-table v-loading="configLoading" :data="configs" size="small" style="width: 100%">
        <el-table-column label="配置项" min-width="220">
          <template #default="{ row }">
            <div class="cell-title mono">{{ row.cfgKey }}</div>
            <div class="cell-sub">{{ row.remark || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="当前值" min-width="240">
          <template #default="{ row }"><span class="mono">{{ row.cfgValue }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="82" class-name="col-actions">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="openConfig(row)">编辑</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-hint">暂无配置项</div>
        </template>
      </el-table>
    </div>

    <el-dialog v-model="configVisible" title="编辑配置" width="480px" destroy-on-close>
      <template v-if="configTarget">
        <div class="cell-title mono">{{ configTarget.cfgKey }}</div>
        <div class="cell-sub mb-12">{{ configTarget.remark || '—' }}</div>
        <el-form label-position="top">
          <el-form-item label="配置值">
            <el-input
              v-model="configValue"
              type="textarea"
              :rows="3"
              placeholder="请输入新的配置值"
            />
          </el-form-item>
        </el-form>
        <div class="review-hint" style="margin-bottom: 0">保存后立即生效，并记录到审计日志（CONFIG_UPDATE）。</div>
      </template>
      <template #footer>
        <el-button @click="configVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveConfig">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import {
  ageRange,
  STANDARD_GENDER,
  STANDARD_INDICATOR,
  STANDARD_STATUS,
  statusMeta
} from '../utils'

const standards = ref([])
const standardLoading = ref(false)
const configs = ref([])
const configLoading = ref(false)

const enabledCount = computed(() => standards.value.filter((item) => item.status === 'ENABLED').length)
const pendingCount = computed(() => standards.value.filter((item) => item.status === 'PENDING').length)

const configVisible = ref(false)
const configTarget = ref(null)
const configValue = ref('')
const saving = ref(false)

async function loadStandards() {
  standardLoading.value = true
  try {
    standards.value = (await api.standards()) || []
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    standardLoading.value = false
  }
}

async function loadConfigs() {
  configLoading.value = true
  try {
    configs.value = (await api.configs()) || []
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    configLoading.value = false
  }
}

async function changeStandard(row, status) {
  const label = status === 'ENABLED' ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(
      `确认${label}标准 ${row.code}（${row.version}）？${status === 'ENABLED' ? '启用后将参与百分位计算。' : '停用后不再参与新的百分位计算。'}`,
      `${label}生长标准`,
      { type: 'warning', confirmButtonText: `确认${label}`, cancelButtonText: '取消' }
    )
    await api.updateStandardStatus(row.id, status)
    ElMessage.success(`标准已${label}`)
    loadStandards()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || `${label}失败`)
    }
  }
}

function openConfig(row) {
  configTarget.value = row
  configValue.value = row.cfgValue || ''
  configVisible.value = true
}

async function saveConfig() {
  if (!configTarget.value) return
  saving.value = true
  try {
    await api.updateConfig(configTarget.value.cfgKey, configValue.value)
    ElMessage.success('配置已更新')
    configVisible.value = false
    loadConfigs()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadStandards()
  loadConfigs()
})
</script>
