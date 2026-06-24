<template>
  <el-row class="m-2" align="middle">
    <el-col :span="6">
      <el-input v-model.trim="keyword" placeholder="请输入病历号或发票号" clearable @clear="loadData(1)" @keyup.enter="loadData(1)" />
    </el-col>
    <el-col :span="3" style="padding-left: 10px;">
      <el-button type="primary" @click="loadData(1)">查询</el-button>
    </el-col>
  </el-row>

  <div style="margin-top: 20px;"></div>

  <el-row class="m-2">
    <el-col :span="24">
      <el-table :data="data.records" style="width:100%;" v-loading="loading" border>
        <el-table-column prop="invoiceNum" label="发票号" width="160" align="center" />
        <el-table-column prop="caseNumber" label="病历号" width="120" align="center" />
        <el-table-column prop="realName" label="患者姓名" width="100" align="center" />
        <el-table-column prop="money" label="金额" width="100" align="center">
          <template #default="scope">{{ Number(scope.row.money).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="feeType" label="收费方式" width="100" align="center">
          <template #default="scope">
            {{ feeTypeText(scope.row.feeType) }}
          </template>
        </el-table-column>
        <el-table-column prop="state" label="状态" width="100" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.state === 3 ? 'success' : (scope.row.state === 7 ? 'danger' : 'info')" size="small">
              {{ scope.row.state === 3 ? '正常' : (scope.row.state === 7 ? '作废' : '其他') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="creationTime" label="收费时间" width="160" align="center" />
        <el-table-column label="操作" width="120" align="center">
          <template #default="scope">
            <el-button type="primary" size="small" @click="showDetail(scope.row)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-col>
  </el-row>

  <div style="margin-top: 20px;"></div>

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

  <!-- 发票详情弹窗 -->
  <el-dialog v-model="detailVisible" title="发票详情" width="700px">
    <el-form label-width="100px" size="small">
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="发票号：">
            <el-input :value="detailData.invoice?.invoiceNum" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="病历号：">
            <el-input :value="detailData.caseNumber" disabled />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="患者姓名：">
            <el-input :value="detailData.realName" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="收费方式：">
            <el-input :value="feeTypeText(detailData.invoice?.feeType)" disabled />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="金额：">
            <el-input :value="Number(detailData.invoice?.money || 0).toFixed(2) + ' 元'" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="收费时间：">
            <el-input :value="detailData.invoice?.creationTime" disabled />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <el-divider content-position="left">收费明细</el-divider>
    <el-table :data="detailData.costsList" size="small" border>
      <el-table-column prop="name" label="项目名称" align="center" />
      <el-table-column prop="price" label="单价" width="100" align="center">
        <template #default="scope">{{ Number(scope.row.price).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="amount" label="数量" width="80" align="center" />
      <el-table-column prop="createtime" label="开立时间" width="160" align="center" />
    </el-table>

    <template #footer>
      <el-button @click="detailVisible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { fetchData } from '../../utils/api'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()

const loading = ref(false)
const data = ref({ records: [], total: 0, pages: 0, current: 1 })
const keyword = ref('')
const ps = ref(10)
const pageSizes = [10, 20, 30, 50]

const detailVisible = ref(false)
const detailData = ref({ invoice: null, caseNumber: '', realName: '', costsList: [] })

function feeTypeText(type) {
  const map = { 1: '现金', 2: '微信', 3: '支付宝', 4: '银行卡' }
  return map[type] || '其他'
}

async function loadData(pn) {
  loading.value = true
  let url = `/invoice/list?count=${ps.value}&pn=${pn}`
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

function handleCurrentChange(number) {
  loadData(number)
}

async function showDetail(row) {
  const result = await fetchData(`/invoice/detail?id=${row.id}`, null)
  if (result && result.result) {
    detailData.value = result.data
    detailVisible.value = true
  } else {
    ElMessage.error(result?.errMsg || '查询详情失败')
  }
}

loadData(1)
</script>

<style scoped>
.m-2 {
  margin: 10px 0;
}
</style>
