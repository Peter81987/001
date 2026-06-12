<template>
<el-main style="width:100%;background:#fff;height:700px;overflow-y: auto">
  <el-row style="margin-bottom: 15px;">
    <el-tag size="small" type="info">医生工作量统计</el-tag>
  </el-row>
  <el-row style="margin-bottom: 15px;">
    <el-col :span="12">
      <el-date-picker v-model="dateRange" type="daterange" range-separator="至"
        start-placeholder="开始日期" end-placeholder="结束日期" size="small" style="margin-right:10px;" />
      <el-button type="primary" size="small" @click="loadData">查询</el-button>
    </el-col>
  </el-row>
  <el-row>
    <el-col :span="24">
      <el-card shadow="never" size="small">
        <template #header>
          <span>看诊统计</span>
        </template>
        <el-table :data="statList" style="width:100%" size="small" border v-loading="loading">
          <el-table-column prop="doctorName" label="医生姓名" width="120" align="center" />
          <el-table-column prop="deptName" label="科室" width="120" align="center" />
          <el-table-column prop="totalCount" label="看诊总数" width="100" align="center" />
          <el-table-column prop="completedCount" label="已诊人数" width="100" align="center" />
          <el-table-column prop="pendingCount" label="待诊人数" width="100" align="center" />
          <el-table-column prop="prescriptionCount" label="处方数" width="100" align="center" />
          <el-table-column prop="checkCount" label="检查申请数" width="100" align="center" />
          <el-table-column prop="inspectCount" label="检验申请数" width="100" align="center" />
          <el-table-column prop="amount" label="总金额" width="120" align="center">
            <template #default="scope">{{ Number(scope.row.amount).toFixed(2) }}</template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-col>
  </el-row>
</el-main>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { fetchData } from '../../../utils/api'
import { ElMessage } from 'element-plus'

const dateRange = ref([])
const statList = ref([])
const loading = ref(false)

onMounted(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  try {
    let url = '/neudoc/workload?'
    if (dateRange.value && dateRange.value.length === 2) {
      const start = formatDate(dateRange.value[0])
      const end = formatDate(dateRange.value[1])
      url += `startDate=${start}&endDate=${end}&`
    }
    const response = await fetchData(url)
    if (response && response.result) {
      statList.value = response.data || []
    }
  } catch (err) {
    console.error('加载工作量统计失败', err)
    ElMessage.warning('加载统计失败')
  }
  loading.value = false
}

function formatDate(date) {
  if (!date) return ''
  const d = new Date(date)
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}
</script>

<style>
</style>
