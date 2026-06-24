<template>
  <div>
    <el-row class="m-2" align="middle" :gutter="10">
      <el-col :span="6">
        <el-input v-model.trim="keyword" placeholder="请输入病历号或患者姓名" clearable
          @clear="loadData(1)" @keyup.enter="loadData(1)" />
      </el-col>
      <el-col :span="3">
        <el-button type="primary" @click="loadData(1)">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </el-col>
    </el-row>

    <el-table :data="data.records" style="width:100%;" v-loading="loading" border>
      <el-table-column prop="caseNumber" label="病历号" width="130" align="center" />
      <el-table-column prop="realName" label="患者姓名" width="100" align="center" />
      <el-table-column prop="name" label="药品名称" />
      <el-table-column prop="price" label="单价(元)" width="100" align="center">
        <template #default="scope">{{ Number(scope.row.price).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="amount" label="数量" width="80" align="center" />
      <el-table-column label="退款金额" width="110" align="center">
        <template #default="scope">{{ (Number(scope.row.price) * Number(scope.row.amount)).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="createtime" label="开立时间" width="160" align="center" />
      <el-table-column label="操作" width="100" align="center">
        <template #default="scope">
          <el-button type="danger" size="small" @click="confirmRefund(scope.row)">退药</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="mt-2" background layout="prev, pager, next"
      :total="data.total" :page-count="data.pages" @current-change="handleCurrentChange" />
  </div>
</template>

<script setup>
import { ref } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const base = 'http://localhost:8080'
const token = () => localStorage.getItem('token')

const loading = ref(false)
const keyword = ref('')
const data = ref({ records: [], total: 0, pages: 0, current: 1 })

async function loadData(pn) {
  loading.value = true
  let url = `${base}/pharmacy/refund/list?pn=${pn}&count=20`
  if (keyword.value) url += `&keyword=${encodeURIComponent(keyword.value)}`
  try {
    const res = await axios.get(url, { headers: { token: token() } })
    if (res.data && res.data.result) {
      data.value = res.data.data
    } else {
      ElMessage.error(res.data?.errMsg || '查询失败')
    }
  } catch (e) {
    ElMessage.error('请求异常')
  }
  loading.value = false
}

function resetSearch() { keyword.value = ''; loadData(1) }
function handleCurrentChange(n) { loadData(n) }

async function confirmRefund(row) {
  const amount = (Number(row.price) * Number(row.amount)).toFixed(2)
  await ElMessageBox.confirm(
    `确认退药【${row.name}】？退款金额：${amount} 元`, '确认退药', { type: 'warning' }
  )
  try {
    const res = await axios.post(`${base}/pharmacy/refund/confirm`,
      { patientcostsId: row.id },
      { headers: { token: token(), 'Content-Type': 'application/json' } })
    if (res.data && res.data.result) {
      ElMessage.success(res.data.data)
      loadData(1)
    } else {
      ElMessage.error(res.data?.errMsg || '退药失败')
    }
  } catch (e) {
    ElMessage.error('退药请求异常')
  }
}

loadData(1)
</script>

<style scoped>
.m-2 { margin: 10px 0; }
.mt-2 { margin-top: 10px; }
</style>
