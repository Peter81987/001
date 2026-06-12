<template>
<el-main style="width:100%;background:#fff;height:700px;overflow-y: auto">
  <el-row style="margin-bottom: 10px;">
    <el-button size="small" @click="refreshData">刷新</el-button>
    <el-button type="danger" size="small" @click="delSelected" :disabled="selectedItems.length===0">删除选中</el-button>
  </el-row>

  <el-table
    :data="costList"
    style="width: 100%"
    border
    size="small"
    v-loading="loading"
    @selection-change="handleSelectionChange"
  >
    <el-table-column type="selection" width="45" align="center" />
    <el-table-column prop="name" label="项目名称" min-width="160" />
    <el-table-column label="类型" align="center" width="80">
      <template #default="scope">
        <el-tag size="small" :type="scope.row.itemType === 2 ? 'success' : 'primary'">
          {{ scope.row.itemType === 2 ? '药品' : '诊疗' }}
        </el-tag>
      </template>
    </el-table-column>
    <el-table-column prop="price" label="单价" align="center" width="80">
      <template #default="scope">
        {{ Number(scope.row.price).toFixed(2) }}
      </template>
    </el-table-column>
    <el-table-column prop="amount" label="数量" align="center" width="70" />
    <el-table-column label="小计" align="center" width="90">
      <template #default="scope">
        {{ (scope.row.price * scope.row.amount).toFixed(2) }}
      </template>
    </el-table-column>
    <el-table-column prop="createtime" label="开立时间" align="center" width="160" />
    <el-table-column label="收费状态" align="center" width="100">
      <template #default="scope">
        <el-tag size="small" :type="scope.row.invoiceID > 0 ? 'success' : 'warning'">
          {{ scope.row.invoiceID > 0 ? '已收费' : '未收费' }}
        </el-tag>
      </template>
    </el-table-column>
    <el-table-column prop="payTime" label="收费时间" align="center" width="160">
      <template #default="scope">
        {{ scope.row.payTime || '-' }}
      </template>
    </el-table-column>
  </el-table>

  <el-row style="margin-top: 12px; text-align: right;">
    <el-col :span="24">
      <el-tag type="warning">
        合计：{{ totalAmount.toFixed(2) }} 元 &nbsp;|&nbsp;
        已收：{{ paidAmount.toFixed(2) }} 元 &nbsp;|&nbsp;
        未收：{{ unpaidAmount.toFixed(2) }} 元
      </el-tag>
    </el-col>
  </el-row>
</el-main>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { fetchData, postReq } from '../../../utils/api'
import { ElMessage, ElMessageBox } from 'element-plus'

const props = defineProps({
  registID: {
    type: Number,
    default: null
  }
})

const loading = ref(false)
const costList = ref([])
const selectedItems = ref([])

const totalAmount = computed(() =>
  costList.value.reduce((sum, item) => sum + item.price * item.amount, 0)
)
const paidAmount = computed(() =>
  costList.value.filter(i => i.invoiceID > 0).reduce((sum, item) => sum + item.price * item.amount, 0)
)
const unpaidAmount = computed(() => totalAmount.value - paidAmount.value)

watch(() => props.registID, (newVal) => {
  if (newVal) {
    loadCosts(newVal)
  } else {
    costList.value = []
  }
}, { immediate: true })

async function loadCosts(rid) {
  loading.value = true
  try {
    const resp = await fetchData(`/neudoc/prescription/costquery?registID=${rid}`)
    if (resp && resp.result) {
      costList.value = resp.data || []
    } else {
      costList.value = []
      ElMessage.warning(resp?.errMsg || '查询失败')
    }
  } catch (err) {
    costList.value = []
    console.error('费用查询失败', err)
  }
  loading.value = false
}

function handleSelectionChange(selection) {
  selectedItems.value = selection
}

async function delSelected() {
  if (selectedItems.value.length === 0) {
    ElMessage.warning('请选择要删除的项目')
    return
  }
  const hasPaid = selectedItems.value.some(i => i.invoiceID > 0)
  if (hasPaid) {
    ElMessage.warning('已收费项目不能删除，请取消选择已收费项目')
    return
  }
  ElMessageBox.confirm('确认删除选中的 ' + selectedItems.value.length + ' 条未收费项目？', '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    for (const item of selectedItems.value) {
      try {
        const resp = await postReq('/neudoc/apply/del?id=' + item.id, null)
        if (!resp.data.result) {
          ElMessage.warning('项目【' + item.name + '】删除失败：' + (resp.data.errMsg || '未知错误'))
        }
      } catch (err) {
        console.error('删除失败', err)
      }
    }
    selectedItems.value = []
    ElMessage.success('删除完成')
    refreshData()
  }).catch(() => {})
}

function refreshData() {
  if (props.registID) {
    loadCosts(props.registID)
  } else {
    ElMessage.warning('请先选择患者')
  }
}
</script>

<style scoped>
</style>
