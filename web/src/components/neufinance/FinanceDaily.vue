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
        <el-button size="small" @click="printReport">打印报表</el-button>
      </el-col>
    </el-row>
  </el-card>

  <el-row :gutter="15" style="margin-bottom:15px;">
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #67c23a;">
        <template #header>总收入</template>
        <div style="font-size:24px;font-weight:bold;color:#67c23a;text-align:center;">
          ¥{{ (summary.totalIncome || 0).toFixed(2) }}
        </div>
        <div style="text-align:center;color:#999;font-size:13px;">共 {{ summary.invoiceCount || 0 }} 张发票</div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #f56c6c;">
        <template #header>退款金额</template>
        <div style="font-size:24px;font-weight:bold;color:#f56c6c;text-align:center;">
          ¥{{ (summary.totalRefund || 0).toFixed(2) }}
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card shadow="never" style="border-top:3px solid #409eff;">
        <template #header>实收金额</template>
        <div style="font-size:24px;font-weight:bold;color:#409eff;text-align:center;">
          ¥{{ (summary.netIncome || 0).toFixed(2) }}
        </div>
      </el-card>
    </el-col>
  </el-row>

  <el-card shadow="never">
    <template #header><span>收费明细列表</span></template>
    <el-table :data="invoiceList" style="width:100%" size="small" border stripe v-loading="loading">
      <el-table-column type="index" label="序号" width="60" />
      <el-table-column prop="invoiceNum" label="发票号" width="130" />
      <el-table-column prop="caseNumber" label="病历号" width="120" />
      <el-table-column prop="realName" label="患者姓名" width="100" />
      <el-table-column prop="money" label="金额(元)" width="100">
        <template #default="s">¥{{ (s.row.money || 0).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="feeType" label="结算类型" width="90">
        <template #default="s">{{ getFeeTypeName(s.row.feeType) }}</template>
      </el-table-column>
      <el-table-column prop="creationTime" label="收费时间" min-width="150" />
    </el-table>
  </el-card>
</el-main>
</template>

<script setup>
import { ref } from 'vue'
import { fetchData } from '../../utils/api'
import { ElMessage } from 'element-plus'

const dateRange = ref([getTodayStr(), getTodayStr()])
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
    const [start, end] = dateRange.value || [getTodayStr(), getTodayStr()]
    const resp = await fetchData(`/neufinance/daily?startDate=${start}&endDate=${end}`)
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

function printReport() {
  window.print()
}
</script>
