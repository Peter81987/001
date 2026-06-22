<template>
  <div>
    <!-- 搜索栏 -->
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

    <!-- 待发药列表 -->
    <el-table :data="groupedRecords" style="width:100%;" v-loading="loading" border>
      <el-table-column prop="caseNumber" label="病历号" width="130" align="center" />
      <el-table-column prop="realName" label="患者姓名" width="100" align="center" />
      <el-table-column prop="gender" label="性别" width="60" align="center">
        <template #default="scope">{{ scope.row.gender == 1 ? '男' : '女' }}</template>
      </el-table-column>
      <el-table-column prop="age" label="年龄" width="60" align="center" />
      <el-table-column prop="drugCount" label="药品种数" width="100" align="center" />
      <el-table-column prop="totalAmount" label="应发药品总额" width="130" align="center">
        <template #default="scope">{{ Number(scope.row.totalAmount).toFixed(2) }} 元</template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="180">
        <template #default="scope">
          <el-button type="primary" size="small" @click="showDispenseDetail(scope.row)">查看处方</el-button>
          <el-button type="success" size="small" @click="confirmAll(scope.row)">确认发药</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="mt-2" background layout="prev, pager, next"
      :total="data.total" :page-count="data.pages" @current-change="handleCurrentChange" />

    <!-- 发药详情弹窗 -->
    <el-dialog v-model="detailVisible" title="处方明细" width="800px">
      <el-descriptions :column="4" size="small" border class="mb-2">
        <el-descriptions-item label="病历号">{{ currentPatient.caseNumber }}</el-descriptions-item>
        <el-descriptions-item label="姓名">{{ currentPatient.realName }}</el-descriptions-item>
        <el-descriptions-item label="性别">{{ currentPatient.gender == 1 ? '男' : '女' }}</el-descriptions-item>
        <el-descriptions-item label="年龄">{{ currentPatient.age }}</el-descriptions-item>
      </el-descriptions>

      <el-table :data="detailDrugs" border size="small">
        <el-table-column type="selection" width="45" />
        <el-table-column prop="name" label="药品名称" />
        <el-table-column prop="price" label="单价(元)" width="100" align="center">
          <template #default="scope">{{ Number(scope.row.price).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="amount" label="数量" width="80" align="center" />
        <el-table-column label="小计(元)" width="100" align="center">
          <template #default="scope">{{ (Number(scope.row.price) * Number(scope.row.amount)).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="createtime" label="开立时间" width="160" align="center" />
      </el-table>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="success" @click="confirmDispense">确认发药</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const base = 'http://localhost:8080'
const token = () => localStorage.getItem('token')

const loading = ref(false)
const keyword = ref('')
const data = ref({ records: [], total: 0, pages: 0, current: 1 })
const detailVisible = ref(false)
const currentPatient = ref({})
const detailDrugs = ref([])

// 按挂号ID分组
const groupedRecords = computed(() => {
  const map = {}
  for (const r of data.value.records) {
    if (!map[r.registID]) {
      map[r.registID] = {
        registID: r.registID,
        caseNumber: r.caseNumber,
        realName: r.realName,
        gender: r.gender,
        age: r.age,
        drugCount: 0,
        totalAmount: 0,
        items: []
      }
    }
    map[r.registID].drugCount++
    map[r.registID].totalAmount += Number(r.price) * Number(r.amount)
    map[r.registID].items.push(r)
  }
  return Object.values(map)
})

async function loadData(pn) {
  loading.value = true
  let url = `${base}/pharmacy/dispensing/list?pn=${pn}&count=100`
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

function resetSearch() {
  keyword.value = ''
  loadData(1)
}

function handleCurrentChange(n) { loadData(n) }

async function showDispenseDetail(row) {
  try {
    const res = await axios.get(`${base}/pharmacy/dispensing/detail?registID=${row.registID}`,
      { headers: { token: token() } })
    if (res.data && res.data.result) {
      currentPatient.value = res.data.data.patientInfo
      detailDrugs.value = res.data.data.drugsList
      detailVisible.value = true
    }
  } catch (e) {
    ElMessage.error('获取详情失败')
  }
}

async function confirmAll(row) {
  await ElMessageBox.confirm(`确认对患者【${row.realName}】的 ${row.drugCount} 种药品全部发药？`, '确认发药', { type: 'warning' })
  const ids = row.items.map(i => i.id)
  await doConfirmDispense(row.registID, ids)
}

async function confirmDispense() {
  const ids = detailDrugs.value.map(d => d.id)
  if (ids.length === 0) return ElMessage.warning('没有药品可发')
  await doConfirmDispense(currentPatient.value.registID || detailDrugs.value[0]?.registID, ids)
  detailVisible.value = false
}

async function doConfirmDispense(registID, ids) {
  try {
    const res = await axios.post(`${base}/pharmacy/dispensing/confirm`,
      { registID, patientcostsIds: ids },
      { headers: { token: token(), 'Content-Type': 'application/json' } })
    if (res.data && res.data.result) {
      ElMessage.success(res.data.data)
      loadData(1)
    } else {
      ElMessage.error(res.data?.errMsg || '发药失败')
    }
  } catch (e) {
    ElMessage.error('发药请求异常')
  }
}

loadData(1)
</script>

<style scoped>
.m-2 { margin: 10px 0; }
.mt-2 { margin-top: 10px; }
.mb-2 { margin-bottom: 10px; }
</style>
