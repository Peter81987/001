<template>
<el-main style="width:100%;background:#fff;min-height:600px;overflow-y:auto">
  <el-card shadow="never" style="margin-bottom:15px;">
    <el-row :gutter="15" align="middle">
      <el-col :span="5">
        <el-date-picker v-model="dateRange" type="daterange" range-separator="至"
          start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD"
          style="width:100%" size="small" />
      </el-col>
      <el-col :span="4">
        <el-button type="primary" size="small" @click="loadData" :loading="loading">查询</el-button>
        <el-button size="small" @click="exportData">导出</el-button>
      </el-col>
    </el-row>
  </el-card>

  <el-table :data="workloadList" style="width:100%" size="small" border stripe v-loading="loading"
    show-summary :summary-method="getSummary">
    <el-table-column type="index" label="序号" width="60" />
    <el-table-column prop="deptName" label="科室名称" min-width="150" />
    <el-table-column prop="registCount" label="挂号人次" width="100" align="center" />
    <el-table-column prop="completedCount" label="完成就诊" width="100" align="center" />
    <el-table-column label="就诊率" width="100" align="center">
      <template #default="s">
        {{ s.row.registCount > 0 ? ((s.row.completedCount / s.row.registCount * 100).toFixed(1) + '%') : '-' }}
      </template>
    </el-table-column>
    <el-table-column prop="totalAmount" label="收费金额(元)" width="130" align="right">
      <template #default="s">¥{{ (s.row.totalAmount || 0).toFixed(2) }}</template>
    </el-table-column>
  </el-table>
</el-main>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { fetchData } from '../../utils/api'
import { ElMessage } from 'element-plus'

const dateRange = ref([getFirstDayOfMonth(), getTodayStr()])
const loading = ref(false)
const workloadList = ref([])

function getTodayStr() {
  const d = new Date()
  return d.getFullYear() + '-' + String(d.getMonth()+1).padStart(2,'0') + '-' + String(d.getDate()).padStart(2,'0')
}

function getFirstDayOfMonth() {
  const d = new Date()
  return d.getFullYear() + '-' + String(d.getMonth()+1).padStart(2,'0') + '-01'
}

async function loadData() {
  loading.value = true
  try {
    const [start, end] = dateRange.value || [getFirstDayOfMonth(), getTodayStr()]
    const resp = await fetchData(`/neufinance/dept/workload?startDate=${start}&endDate=${end}`)
    if (resp && resp.result) {
      workloadList.value = resp.data || []
    } else {
      ElMessage.error(resp?.errMsg || '查询失败')
    }
  } catch (e) {
    ElMessage.error('查询异常：' + e.message)
  }
  loading.value = false
}

function getSummary({ columns, data }) {
  const sums = []
  columns.forEach((col, idx) => {
    if (idx === 0) { sums[idx] = '合计'; return }
    if (col.property === 'registCount') {
      sums[idx] = data.reduce((a, b) => a + (b.registCount || 0), 0)
    } else if (col.property === 'completedCount') {
      sums[idx] = data.reduce((a, b) => a + (b.completedCount || 0), 0)
    } else if (col.property === 'totalAmount') {
      const total = data.reduce((a, b) => a + (b.totalAmount || 0), 0)
      sums[idx] = '¥' + total.toFixed(2)
    } else {
      sums[idx] = ''
    }
  })
  return sums
}

function exportData() {
  ElMessage.info('导出功能待实现')
}

onMounted(() => { loadData() })
</script>
