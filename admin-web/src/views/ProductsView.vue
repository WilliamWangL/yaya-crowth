<template>
  <div>
    <div class="page-title">
      <h2>商品与推广位</h2>
      <span class="sub">联盟商品维护、佣金率与上下架</span>
    </div>
    <p class="page-desc">维护淘宝 / 京东 / 拼多多的推广商品，佣金率决定预估返利比例；下线后小程序不再展示。</p>

    <div class="mini-stats">
      <div class="mini-stat">
        <div class="k">在推商品</div>
        <div class="v">{{ counts.onShelf }}</div>
        <div class="s">当前在小程序推广位展示</div>
      </div>
      <div class="mini-stat">
        <div class="k">待审核商品</div>
        <div class="v">{{ counts.pending }}</div>
        <div class="s">需要运营确认后上架</div>
      </div>
      <div class="mini-stat">
        <div class="k">已失效商品</div>
        <div class="v">{{ counts.invalid }}</div>
        <div class="s">联盟侧下架或链接失效</div>
      </div>
    </div>

    <div class="filters">
      <el-select v-model="filters.platform" size="small" style="width: 120px" @change="search">
        <el-option label="全部平台" value="ALL" />
        <el-option v-for="item in platforms" :key="item.code" :label="item.name" :value="item.code" />
      </el-select>
      <el-select v-model="filters.status" size="small" style="width: 120px" @change="search">
        <el-option label="全部状态" value="ALL" />
        <el-option label="在推" value="ON_SHELF" />
        <el-option label="待审核" value="PENDING_REVIEW" />
        <el-option label="已下线" value="OFF_SHELF" />
        <el-option label="已失效" value="INVALID" />
      </el-select>
      <el-input
        v-model="filters.q"
        size="small"
        style="width: 210px"
        placeholder="搜索商品标题"
        clearable
        @keyup.enter="search"
        @clear="search"
      />
      <el-button size="small" type="primary" @click="search">查询</el-button>
      <el-button size="small" @click="resetFilters">重置</el-button>
      <span class="spacer"></span>
      <el-button size="small" type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>&nbsp;新建商品
      </el-button>
    </div>

    <div class="table-panel">
      <el-table v-loading="loading" :data="rows" size="small" style="width: 100%">
        <el-table-column label="商品" min-width="200">
          <template #default="{ row }">
            <div class="cell-title">{{ row.title }}</div>
            <div class="cell-sub">{{ row.subtitle || row.category || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="平台" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="PLATFORM_TAG[row.platformCode] || 'info'">
              {{ row.platformName || PLATFORM_LABELS[row.platformCode] || row.platformCode }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="售价" width="96" align="right">
          <template #default="{ row }"><span class="cell-amount">{{ money(row.price) }}</span></template>
        </el-table-column>
        <el-table-column label="原价" width="96" align="right">
          <template #default="{ row }"><span class="cell-muted">{{ money(row.originPrice) }}</span></template>
        </el-table-column>
        <el-table-column label="佣金率" width="86" align="right">
          <template #default="{ row }">{{ percent(row.commissionRatePercent) }}</template>
        </el-table-column>
        <el-table-column label="返利比例" width="90" align="right">
          <template #default="{ row }">
            <span class="money-orange">{{ percent(row.rebateRatePercent) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="标签" min-width="140">
          <template #default="{ row }">
            <div class="tag-gap">
              <el-tag v-for="tag in row.tags" :key="tag" size="small" type="info">{{ tag }}</el-tag>
              <span v-if="!row.tags?.length" class="cell-muted">—</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusMeta(PRODUCT_STATUS, row.status).type">
              {{ statusMeta(PRODUCT_STATUS, row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="126">
          <template #default="{ row }">{{ fmtShort(row.updatedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="128" class-name="col-actions">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button
              v-if="row.status !== 'ON_SHELF'"
              size="small"
              text
              type="success"
              @click="toggleStatus(row, 'ON_SHELF')"
            >
              上架
            </el-button>
            <el-button v-else size="small" text type="warning" @click="toggleStatus(row, 'OFF_SHELF')">
              下架
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-hint">没有符合条件的商品</div>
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑商品' : '新建商品'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-form-item label="联盟平台" prop="platformCode">
          <el-select v-model="form.platformCode" style="width: 100%" placeholder="选择平台">
            <el-option v-for="item in platforms" :key="item.code" :label="`${item.name}（${item.code}）`" :value="item.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="商品标题" prop="title">
          <el-input v-model="form.title" maxlength="60" show-word-limit placeholder="例如：宝宝辅食硅胶软勺 2 支装" />
        </el-form-item>
        <el-form-item label="副标题">
          <el-input v-model="form.subtitle" maxlength="60" placeholder="一句话卖点（可选）" />
        </el-form-item>
        <el-form-item label="售价" prop="price">
          <el-input-number v-model="form.price" :min="0" :precision="2" :step="1" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="原价">
          <el-input-number v-model="form.originPrice" :min="0" :precision="2" :step="1" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="佣金率" prop="commissionRatePercent">
          <el-input-number
            v-model="form.commissionRatePercent"
            :min="0"
            :max="100"
            :precision="2"
            :step="1"
            controls-position="right"
            style="width: 100%"
          />
          <div class="review-hint" style="margin-bottom: 0">佣金率将同步为小程序展示的返利比例，范围 0–100%。</div>
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" filterable allow-create default-first-option style="width: 100%"
                     placeholder="选择或输入分类">
            <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-select
            v-model="form.tags"
            multiple
            filterable
            allow-create
            default-first-option
            style="width: 100%"
            placeholder="输入后回车添加标签"
          />
        </el-form-item>
        <el-form-item label="外部标识">
          <el-input v-model="form.externalId" maxlength="128" placeholder="京东 skuId / 拼多多 goods_sign（真实转链必填）" />
        </el-form-item>
        <el-form-item label="商品链接">
          <el-input v-model="form.externalUrl" maxlength="1024" placeholder="商品或优惠券链接（京东可用链接转链，可选）" />
          <div class="review-hint" style="margin-bottom: 0">live 转链模式下，京东优先 skuId、其次链接；拼多多必须 goods_sign。</div>
        </el-form-item>
        <el-form-item v-if="editingId" label="商品状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="在推" value="ON_SHELF" />
            <el-option label="待审核" value="PENDING_REVIEW" />
            <el-option label="已下线" value="OFF_SHELF" />
            <el-option label="已失效" value="INVALID" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import {
  fmtShort,
  money,
  percent,
  PLATFORM_LABELS,
  PLATFORM_TAG,
  PRODUCT_STATUS,
  statusMeta
} from '../utils'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const platforms = ref([])
const counts = reactive({ onShelf: 0, pending: 0, invalid: 0 })

const filters = reactive({ platform: 'ALL', status: 'ALL', q: '' })

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const submitting = ref(false)
const categories = ['辅食工具', '喂养用品', '营养补充', '出行装备', '清洁护理']

const emptyForm = () => ({
  platformCode: 'TAOBAO',
  title: '',
  subtitle: '',
  price: 39.9,
  originPrice: 59.9,
  commissionRatePercent: 10,
  category: '辅食工具',
  tags: [],
  status: 'ON_SHELF',
  externalId: '',
  externalUrl: ''
})

const form = reactive(emptyForm())

const rules = {
  platformCode: [{ required: true, message: '请选择联盟平台', trigger: 'change' }],
  title: [{ required: true, message: '请输入商品标题', trigger: 'blur' }],
  price: [{ required: true, message: '请输入售价', trigger: 'blur' }],
  commissionRatePercent: [{ required: true, message: '请输入佣金率', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const data = await api.products({
      platform: filters.platform,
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

async function loadMeta() {
  try {
    const [platformList, dashboard, invalidPage] = await Promise.all([
      api.platforms(),
      api.dashboard(),
      api.products({ status: 'INVALID', page: 1, pageSize: 1 })
    ])
    platforms.value = platformList || []
    counts.onShelf = dashboard.stats.onShelfProducts
    counts.pending = dashboard.stats.pendingProducts
    counts.invalid = invalidPage.total || 0
  } catch (e) {
    // 统计信息失败不阻塞列表
  }
}

async function search() {
  page.value = 1
  await Promise.all([load(), loadMeta()])
}

function resetFilters() {
  filters.platform = 'ALL'
  filters.status = 'ALL'
  filters.q = ''
  search()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    platformCode: row.platformCode,
    title: row.title,
    subtitle: row.subtitle || '',
    price: Number(row.price),
    originPrice: row.originPrice === null || row.originPrice === undefined ? undefined : Number(row.originPrice),
    commissionRatePercent: Number(row.commissionRatePercent || 0),
    category: row.category || '',
    tags: [...(row.tags || [])],
    status: row.status,
    externalId: row.externalId || '',
    externalUrl: row.externalUrl || ''
  })
  dialogVisible.value = true
}

function submit() {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    const payload = {
      platformCode: form.platformCode,
      title: form.title,
      subtitle: form.subtitle || null,
      price: form.price,
      originPrice: form.originPrice ?? null,
      commissionRatePercent: form.commissionRatePercent,
      category: form.category || null,
      tags: form.tags,
      status: form.status,
      externalId: form.externalId || null,
      externalUrl: form.externalUrl || null
    }
    try {
      if (editingId.value) {
        await api.updateProduct(editingId.value, payload)
        ElMessage.success('商品已更新')
      } else {
        const created = await api.createProduct(payload)
        ElMessage.success(`商品「${created.title}」已创建并上架`)
      }
      dialogVisible.value = false
      search()
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      submitting.value = false
    }
  })
}

async function toggleStatus(row, status) {
  const label = status === 'ON_SHELF' ? '上架' : '下架'
  try {
    await ElMessageBox.confirm(
      `确认${label}「${row.title}」？${status === 'OFF_SHELF' ? '下线后小程序将不再展示该商品。' : ''}`,
      `${label}商品`,
      { type: 'warning', confirmButtonText: `确认${label}`, cancelButtonText: '取消' }
    )
    await api.updateProductStatus(row.id, status)
    ElMessage.success(`已${label}`)
    search()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || `${label}失败`)
    }
  }
}

onMounted(async () => {
  await Promise.all([load(), loadMeta()])
})
</script>
