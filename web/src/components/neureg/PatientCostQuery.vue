<template>
<el-main style="width:100%;background:#fff;min-height:600px;overflow-y:auto">
  <el-card shadow="never" style="margin-bottom:15px;">
    <el-row :gutter="15" align="middle">
      <el-col :span="5">
        <el-input v-model="queryForm.caseNumber" placeholder="输入病历号" size="small" clearable
          @keyup.enter="loadData" />
      </el-col>
      <el-col :span="5">
        <el-input v-model="queryForm.realName" placeholder="输入患者姓名" size="small" clearable
          @keyup.enter="loadData" />
      </el-col>
      <el-col :span="4">
        <el-button type="primary" size="small" @click="loadData" :loading="loading">查询</el-button>
        <el-button size="small" @click="resetForm">重置</el-button>
      </el-col>
    </el-row>
  </el-card>

  <div v-if="patientInfo.caseNumber">
    <el-descriptions title="患者信息" :column="4" size="small" border style="margin-bottom:15px;">
      <el-descriptions-item label="病历号">{{ patientInfo.caseNumber }}</el-descriptions-item>
      <el-descriptions-item label="姓名">{{ patientInfo.realName }}</el-descriptions-item>
      <el-descriptions-item label="性别">{{ patientInfo.gender }}</el-descriptions-item>
      <el-descriptions-item label="年龄">{{ patientInfo.age }}</el-descriptions-item>
      <el-descriptions-item label="就诊日期">{{ patientInfo.visitDate }}</el-descriptions-item>
    </el-descriptions>

    <el-row :gutter="15" style="margin-bottom:15px;">
      <el-col :span="6">
        <el-card shadow="never" style="border-top:3px solid #67c23a;">
          <template #header>已付费用</template>
          <div style="font-size:22px;font-weight:bold;color:#67c23a;text-align:center;">
            ¥{{ (costSummary.totalPaid || 0).toFixed(2) }}
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" style="border-top:3px solid #f56c6c;">
          <template #header>退款金额</template>
          <div style="font-size:22px;font-weight:bold;color:#f56c6c;text-align:center;">
            ¥{{ (costSummary.totalRefund || 0).toFixed(2) }}
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" style="border-top:3px solid #409eff;">
          <template #header>实付金额</template>
          <div style="font-size:22px;font-weight:bold;color:#409eff;text-align:center;">
            ¥{{ (costSummary.netAmount || 0).toFixed(2) }}
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <template #header><span>费用明细</span></template>
      <el-table :data="costsList" style="width:100%" size="small" border stripe>
        <el-table-column prop="name" label="项目名称" min-width="150" />
        <el-table-column prop="price" label="单价" width="90">
          <template #default="s">¥{{ (s.row.price || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="amount" label="数量" width="70" />
        <el-table-column label="金额" width="100">
          <template #default="s">
            <span :style="{color: s.row.backID ? '#f56c6c' : '#303133'}">
              ¥{{ ((s.row.price || 0) * (s.row.amount || 0)).toFixed(2) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="itemType" label="类型" width="80">
          <template #default="s">
            <el-tag size="small" :type="s.row.itemType===2 ? 'success' : 'primary'">
              {{ s.row.itemType===2 ? '药品' : '非药品' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="收费状态" width="90">
          <template #default="s">
            <el-tag size="small" :type="s.row.invoiceID && s.row.invoiceID > 0 ? 'success' : 'info'">
              {{ s.row.invoiceID && s.row.invoiceID > 0 ? '已收费' : '未收费' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="退费" width="70">
          <template #default="s">
            <el-tag v-if="s.row.backID" size="small" type="danger">已退</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createtime" label="开立时间" min-width="140" />
      </el-table>
    </el-card>
  </div>

  <el-empty v-else description="请输入病历号或患者姓名查询" />
</el-main>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { fetchData } from '../../utils/api'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ caseNumber: '', realName: '' })
const loading = ref(false)
const patientInfo = ref({})
const costsList = ref([])
const costSummary = ref({})

async function loadData() {
  if (!queryForm.caseNumber && !queryForm.realName) {
    ElMessage.warning('请输入病历号或患者姓名')
    return
  }
  loading.value = true
  try {
    let url = '/cashier/patient/costs?'
    if (queryForm.caseNumber) url += `caseNumber=${queryForm.caseNumber}&`
    if (queryForm.realName) url += `realName=${queryForm.realName}&`
    const resp = await fetchData(url)
    if (resp && resp.result) {
      patientInfo.value = resp.data.patientInfo || {}
      costsList.value = resp.data.costsList || []
      costSummary.value = {
        totalPaid: resp.data.totalPaid || 0,
        totalRefund: resp.data.totalRefund || 0,
        netAmount: resp.data.netAmount || 0
      }
    } else {
      ElMessage.warning(resp?.errMsg || '未找到相关记录')
      patientInfo.value = {}
      costsList.value = []
    }
  } catch (e) {
    ElMessage.error('查询异常：' + e.message)
  }
  loading.value = false
}

function resetForm() {
  queryForm.caseNumber = ''
  queryForm.realName = ''
  patientInfo.value = {}
  costsList.value = []
  costSummary.value = {}
}
</script>
