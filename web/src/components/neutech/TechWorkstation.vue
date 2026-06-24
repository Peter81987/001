<template>
  <!-- 搜索栏 -->
  <el-row class="m-2" align="middle">
    <el-col :span="4">
      <el-select v-model="queryState" placeholder="状态筛选" clearable @change="loadData(1)">
        <el-option label="待执行（已缴费）" :value="2" />
        <el-option label="已执行（已登记）" :value="3" />
        <el-option label="已完成（已录入结果）" :value="4" />
        <el-option label="已取消" :value="5" />
      </el-select>
    </el-col>
    <el-col :span="5" style="padding-left: 10px;">
      <el-input v-model.trim="keyword" placeholder="病历号或姓名" clearable @clear="loadData(1)" />
    </el-col>
    <el-col :span="3" style="padding-left: 10px;">
      <el-button type="primary" @click="loadData(1)">查询</el-button>
    </el-col>
    <el-col :span="3" style="padding-left: 10px;">
      <el-button type="success" @click="handleExecute" :disabled="selectedRows.length === 0">执行确认</el-button>
    </el-col>
    <el-col :span="3" style="padding-left: 10px;">
      <el-button type="warning" @click="handleCancel" :disabled="selectedRows.length === 0">取消执行</el-button>
    </el-col>
    <el-col :span="3" style="padding-left: 10px;">
      <el-button type="primary" @click="openResultDialog" :disabled="!canResult">检查结束</el-button>
    </el-col>
  </el-row>

  <div style="margin-top: 20px;"></div>

  <!-- 数据表格 -->
  <el-row class="m-2">
    <el-col :span="24">
      <el-table ref="tableRef" :data="data.records" style="width:100%;" v-loading="loading"
                @selection-change="handleSelectionChange" @row-click="handleRowClick" highlight-current-row>
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column prop="caseNumber" label="病历号" width="120" align="center" />
        <el-table-column prop="realName" label="姓名" width="100" align="center" />
        <el-table-column prop="name" label="项目名称" align="center" />
        <el-table-column prop="position" label="检查部位" width="100" align="center" />
        <el-table-column prop="objective" label="目的要求" align="center" />
        <el-table-column prop="isUrgent" label="加急" width="60" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.isUrgent === 1 ? 'danger' : 'info'" size="small">
              {{ scope.row.isUrgent === 1 ? '加急' : '普通' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="creationTime" label="开立时间" width="160" align="center" />
        <el-table-column prop="state" label="状态" width="100" align="center">
          <template #default="scope">
            <el-tag :type="stateTagType(scope.row.state)" size="small">
              {{ stateText(scope.row.state) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-col>
  </el-row>

  <div style="margin-top: 20px;"></div>

  <!-- 分页 -->
  <el-row>
    <el-col :span="20">
      <el-pagination background layout="prev, pager, next"
                     :total="data.total" :page-count="data.pages"
                     @current-change="handleCurrentChange" />
    </el-col>
    <el-col :span="4">
      <el-select v-model="ps" class="m-2" placeholder="每页行数" @change="loadData(1)">
        <el-option v-for="item in pageSizes" :key="item" :label="item" :value="item" />
      </el-select>
    </el-col>
  </el-row>

  <!-- 检查结束弹窗 -->
  <el-dialog v-model="resultDialogVisible" title="检查结束" width="500px">
    <el-form label-width="100px">
      <el-form-item label="项目名称：">
        <el-input :value="currentRow?.name" disabled />
      </el-form-item>
      <el-form-item label="患者姓名：">
        <el-input :value="currentRow?.realName" disabled />
      </el-form-item>
      <el-form-item label="检查结果：">
        <el-input v-model="resultText" type="textarea" :rows="4" placeholder="请输入检查/检验/处置结果" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="resultDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitResult">提交结果</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchData, postReq } from '../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useUserStore } from '../../store/user.js'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 获取当前路由的 recordType
const recordType = computed(() => {
  return route.meta?.recordType || 1
})

// 修复：切换检查/检验/处置标签时重新加载数据（同一组件复用不会触发 onMounted）
watch(recordType, () => {
  queryState.value = 2
  keyword.value = ''
  selectedRows.value = []
  currentRow.value = null
  if (tableRef.value) {
    tableRef.value.clearSelection()
  }
  loadData(1)
})

// 用户信息中的 deptID
const deptID = computed(() => {
  return userStore.getUserInfo.value.deptID || ''
})

const loading = ref(false)
const data = ref({ records: [], total: 0, pages: 0, current: 1 })
const queryState = ref(2) // 默认查待执行
const keyword = ref('')
const ps = ref(10)
const pageSizes = [10, 20, 30, 50]
const tableRef = ref(null)
const selectedRows = ref([])
const currentRow = ref(null)
const resultDialogVisible = ref(false)
const resultText = ref('')

// 是否可以录入结果：选中且状态为已执行(3)
const canResult = computed(() => {
  return selectedRows.value.length === 1 && selectedRows.value[0].state === 3
})

// 状态文本
function stateText(state) {
  const map = { 1: '待缴费', 2: '待执行', 3: '已执行', 4: '已完成', 5: '已取消' }
  return map[state] || '未知'
}

// 状态标签颜色
function stateTagType(state) {
  const map = { 1: 'info', 2: 'warning', 3: 'primary', 4: 'success', 5: 'danger' }
  return map[state] || 'info'
}

// 加载数据
async function loadData(pn) {
  loading.value = true
  let url = `/tech/list?count=${ps.value}&pn=${pn}&recordType=${recordType.value}`
  // 只有在有有效科室ID时才传deptID，否则查询所有科室
  if (deptID.value && deptID.value > 0) {
    url += `&deptID=${deptID.value}`
  }
  if (queryState.value) url += `&state=${queryState.value}`
  if (keyword.value) url += `&keyword=${encodeURIComponent(keyword.value)}`

  const result = await fetchData(url, null)
  if (result && result.result) {
    data.value = result.data
    loading.value = false
  } else {
    loading.value = false
    if (result && result.errMsg === '未登录') {
      router.push('/login')
    } else {
      ElMessage.error(result?.errMsg || '查询失败')
    }
  }
}

// 分页切换
function handleCurrentChange(number) {
  loadData(number)
}

// 选择变化
function handleSelectionChange(selection) {
  selectedRows.value = selection
}

// 行点击
function handleRowClick(row) {
  currentRow.value = row
}

// 执行确认
async function handleExecute() {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择要执行确认的项目')
    return
  }

  // 检查状态
  const notPaid = selectedRows.value.filter(r => r.state !== 2)
  if (notPaid.length > 0) {
    ElMessage.warning('只有已缴费（待执行）的项目才能执行确认')
    return
  }

  ElMessageBox.confirm(`确认对选中的 ${selectedRows.value.length} 个项目进行执行确认？`, '执行确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    let successCount = 0
    let failCount = 0
    for (const row of selectedRows.value) {
      const formData = new FormData()
      formData.append('id', row.id)
      const resp = await postReq('/tech/execute', formData)
      if (resp.data.result) {
        successCount++
      } else {
        failCount++
      }
    }
    if (successCount > 0) {
      ElMessage.success(`执行确认成功 ${successCount} 条`)
      loadData(data.value.current)
    }
    if (failCount > 0) {
      ElMessage.error(`执行确认失败 ${failCount} 条`)
    }
  }).catch(() => {})
}

// 取消执行
async function handleCancel() {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择要取消执行的项目')
    return
  }

  // 检查状态
  const completed = selectedRows.value.filter(r => r.state === 4)
  if (completed.length > 0) {
    ElMessage.warning('已录入结果的项目不能取消')
    return
  }

  ElMessageBox.confirm(`确认取消选中的 ${selectedRows.value.length} 个项目？`, '取消执行', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    let successCount = 0
    let failCount = 0
    for (const row of selectedRows.value) {
      const formData = new FormData()
      formData.append('id', row.id)
      const resp = await postReq('/tech/cancel', formData)
      if (resp.data.result) {
        successCount++
      } else {
        failCount++
      }
    }
    if (successCount > 0) {
      ElMessage.success(`取消执行成功 ${successCount} 条`)
      loadData(data.value.current)
    }
    if (failCount > 0) {
      ElMessage.error(`取消执行失败 ${failCount} 条`)
    }
  }).catch(() => {})
}

// 打开检查结束弹窗
function openResultDialog() {
  if (!canResult.value) {
    ElMessage.warning('请选择一条已执行的项目进行检查结束')
    return
  }
  currentRow.value = selectedRows.value[0]
  resultText.value = currentRow.value.result || ''
  resultDialogVisible.value = true
}

// 提交检查结果
async function submitResult() {
  if (!resultText.value.trim()) {
    ElMessage.warning('请输入检查结果')
    return
  }

  const formData = new FormData()
  formData.append('id', currentRow.value.id)
  formData.append('resultText', resultText.value)

  const resp = await postReq('/tech/result', formData)
  if (resp.data.result) {
    ElMessage.success('检查结束成功')
    resultDialogVisible.value = false
    loadData(data.value.current)
  } else {
    if (resp.data.errMsg === '未登录') {
      router.push('/login')
    } else {
      ElMessage.error(resp.data.errMsg || '检查结束失败')
    }
  }
}

onMounted(() => {
  loadData(1)
})
</script>

<style scoped>
.m-2 {
  margin: 10px 0;
}
</style>