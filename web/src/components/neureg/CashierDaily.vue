<template>
<el-main style="width:100%;background:#fff;min-height:600px;overflow-y:auto">
  <el-card shadow="never" style="margin-bottom:15px;">
    <el-row :gutter="15" align="middle">
      <el-col :span="6">
        <el-date-picker v-model="queryDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD"
          style="width:100%" size="small" />
      </el-col>
      <el-col :span="4">
        <el-button type="primary" size="small" @click="loadData" :loading="loading">查询</el-button>
        <el-button size="small" @click="printDaily">打印日结</el-button>
      </el-col>
    </el-row>
  </el-card>

  <el-row :gutter="15" style="margin-bottom:15px;">
    <el-col :span="6">
      <el-card shadow="never">
        <template #header><span>收费员</span></template>
        <div style="font-size:18px;font-weight:bold;text-align:center;">{{ summary.cashierName || '-' }}</div>
        <div style="text-align:center;color:#999;font-size:13px;">日期：{{ queryDate }}</div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #67c23a;">
        <template #header><span>收费金额</span></template>
        <div style="font-size:24px;font-weight:bold;color:#67c23a;text-align:center;">
          ¥{{ (summary.totalIncome || 0).toFixed(2) }}
        </div>
        <div style="text-align:center;color:#999;font-size:13px;">共 {{ summary.invoiceCount || 0 }} 张发票</div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #f56c6c;">
        <template #header><span>退款金额</span></template>
        <div style="font-size:24px;font-weight:bold;color:#f56c6c;text-align:center;">
          ¥{{ (summary.refundAmount || 0).toFixed(2) }}
        </div>
        <div style="text-align:center;color:#999;font-size:13px;">实收：¥{{ (summary.netIncome || 0).toFixed(2) }}</div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #e6a23c;">
        <template #header><span>作废发票</span></template>
        <div style="font-size:24px;font-weight:bold;color:#e6a23c;text-align:center;">
          {{ summary.voidCount || 0 }} 张
        </div>
        <div style="text-align:center;color:#999;font-size:13px;">金额：¥{{ (summary.voidAmount || 0).toFixed(2) }}</div>
      </el-card>
    </el-col>
  </el-row>

  <el-card shadow="never">
    <template #header><span>收费明细</span></template>
    <el-table :data="invoiceList" style="width:100%" size="small" border stripe v-loading="loading">
      <el-table-column prop="invoiceNum" label="发票号" width="120" />
      <el-table-column prop="caseNumber" label="病历号" width="120" />
      <el-table-column prop="realName" label="患者姓名" width="100" />
      <el-table-column prop="money" label="金额" width="100">
        <template #default="s">
          <span :style="{color: s.row.state===3 ? '#67c23a' : '#f56c6c'}">
            ¥{{ (s.row.money || 0).toFixed(2) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="feeType" label="结算类型" width="100">
        <template #default="s">{{ getFeeTypeName(s.row.feeType) }}</template>
      </el-table-column>
      <el-table-column prop="state" label="状态" width="80">
        <template #default="s">
          <el-tag :type="s.row.state===3 ? 'success' : 'danger'" size="small">
            {{ s.row.state===3 ? '正常' : '作废' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="creationTime" label="收费时间" min-width="140" />
    </el-table>
  </el-card>
</el-main>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { fetchData } from '../../utils/api'
import { ElMessage } from 'element-plus'

const queryDate = ref(getTodayStr())
const loading = ref(false)
const summary = ref({})
const invoiceList = ref([])

function getTodayStr() {
  const d = new Date()
  return d.getFullYear() + '-' + String(d.getMonth()+1).padStart(2,'0') + '-' + String(d.getDate()).padStart(2,'0')
}

function getFeeTypeName(feeType) {
  const map = { 1: '自费', 2: '医保', 3: '公费' }
  return map[feeType] || '其他'
}

async function loadData() {
  loading.value = true
  try {
    const resp = await fetchData(`/cashier/daily?date=${queryDate.value}`)
    if (resp && resp.result) {
      summary.value = resp.data || {}
      invoiceList.value = (resp.data && resp.data.invoiceList) || []
    } else {
      ElMessage.error(resp?.errMsg || '查询失败')
    }
  } catch (e) {
    ElMessage.error('查询异常：' + e.message)
  }
  loading.value = false
}

function printDaily() {
  window.print()
}

onMounted(() => { loadData() })
</script>
