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
      </el-col>
    </el-row>
  </el-card>

  <el-row :gutter="15" style="margin-bottom:15px;" v-if="workload">
    <el-col :span="6">
      <el-card shadow="never">
        <template #header>医生信息</template>
        <div style="text-align:center;">
          <div style="font-size:18px;font-weight:bold;">{{ workload.doctorName }}</div>
          <div style="color:#999;">{{ workload.deptName }}</div>
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #409eff;">
        <template #header>检查执行量</template>
        <div style="font-size:28px;font-weight:bold;color:#409eff;text-align:center;">
          {{ workload.checkCount || 0 }}
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #67c23a;">
        <template #header>检验执行量</template>
        <div style="font-size:28px;font-weight:bold;color:#67c23a;text-align:center;">
          {{ workload.inspectCount || 0 }}
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #e6a23c;">
        <template #header>处置执行量</template>
        <div style="font-size:28px;font-weight:bold;color:#e6a23c;text-align:center;">
          {{ workload.treatCount || 0 }}
        </div>
      </el-card>
    </el-col>
  </el-row>

  <el-empty v-else description="暂无数据" />
</el-main>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { fetchData } from '../../utils/api'
import { ElMessage } from 'element-plus'

const dateRange = ref([getFirstDayOfMonth(), getTodayStr()])
const loading = ref(false)
const workload = ref(null)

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
    const resp = await fetchData(`/neudoc/workload?startDate=${start}&endDate=${end}`)
    if (resp && resp.result && resp.data && resp.data.length > 0) {
      const d = resp.data[0]
      workload.value = {
        doctorName: d.doctorName || '',
        deptName: d.deptName || '',
        checkCount: d.checkCount || 0,
        inspectCount: d.inspectCount || 0,
        treatCount: d.treatCount || 0,
        totalCount: d.totalCount || 0,
        completedCount: d.completedCount || 0
      }
    } else {
      workload.value = null
    }
  } catch (e) {
    ElMessage.error('查询异常：' + e.message)
  }
  loading.value = false
}

onMounted(() => { loadData() })
</script>
