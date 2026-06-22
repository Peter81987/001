<template>
  <div>
    <el-row class="m-2" align="middle" :gutter="10">
      <el-col :span="5">
        <el-input v-model.trim="keyword" placeholder="药品名称/助记码/编码" clearable
          @clear="loadData(1)" @keyup.enter="loadData(1)" />
      </el-col>
      <el-col :span="4">
        <el-select v-model="drugType" placeholder="药品类型" clearable @change="loadData(1)">
          <el-option label="西药" :value="101" />
          <el-option label="中成药" :value="102" />
          <el-option label="中草药" :value="103" />
        </el-select>
      </el-col>
      <el-col :span="4">
        <el-button type="primary" @click="loadData(1)">查询</el-button>
        <el-button type="success" @click="openAdd">新增药品</el-button>
      </el-col>
    </el-row>

    <el-table :data="data.records" style="width:100%;" v-loading="loading" border>
      <el-table-column prop="drugsCode" label="编码" width="120" align="center" />
      <el-table-column prop="drugsName" label="药品名称" />
      <el-table-column prop="drugsFormat" label="规格" width="120" align="center" />
      <el-table-column prop="drugsUnit" label="单位" width="80" align="center" />
      <el-table-column prop="drugsPrice" label="单价(元)" width="100" align="center">
        <template #default="scope">{{ Number(scope.row.drugsPrice).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="drugsTypeID" label="类型" width="90" align="center">
        <template #default="scope">
          <el-tag size="small" :type="typeTagType(scope.row.drugsTypeID)">{{ typeText(scope.row.drugsTypeID) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="mnemonicCode" label="助记码" width="100" align="center" />
      <el-table-column prop="manufacturer" label="厂商" />
      <el-table-column label="操作" width="140" align="center">
        <template #default="scope">
          <el-button size="small" type="primary" @click="openEdit(scope.row)">编辑</el-button>
          <el-button size="small" type="danger" @click="deleteDrug(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-row class="mt-2" justify="space-between" align="middle">
      <el-pagination background layout="prev, pager, next"
        :total="data.total" :page-count="data.pages" @current-change="handleCurrentChange" />
      <el-select v-model="ps" style="width:100px" @change="loadData(1)">
        <el-option v-for="s in [10,20,50]" :key="s" :label="`${s}条/页`" :value="s" />
      </el-select>
    </el-row>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="formVisible" :title="formMode === 'add' ? '新增药品' : '编辑药品'" width="600px">
      <el-form :model="form" label-width="90px" size="small">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="药品名称" required>
              <el-input v-model="form.drugsName" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="药品编码">
              <el-input v-model="form.drugsCode" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="药品类型" required>
              <el-select v-model="form.drugsTypeID" style="width:100%">
                <el-option label="西药" :value="101" />
                <el-option label="中成药" :value="102" />
                <el-option label="中草药" :value="103" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="规格">
              <el-input v-model="form.drugsFormat" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单位">
              <el-input v-model="form.drugsUnit" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单价(元)" required>
              <el-input-number v-model="form.drugsPrice" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="助记码">
              <el-input v-model="form.mnemonicCode" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="厂商">
              <el-input v-model="form.manufacturer" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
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
const drugType = ref(null)
const ps = ref(10)
const data = ref({ records: [], total: 0, pages: 0, current: 1 })

const formVisible = ref(false)
const formMode = ref('add')
const form = ref({})

function typeText(t) {
  const map = { 101: '西药', 102: '中成药', 103: '中草药' }
  return map[t] || '其他'
}
function typeTagType(t) {
  const map = { 101: 'primary', 102: 'success', 103: 'warning' }
  return map[t] || 'info'
}

async function loadData(pn) {
  loading.value = true
  let url = `${base}/pharmacy/drugs/list?pn=${pn}&count=${ps.value}`
  if (keyword.value) url += `&keyword=${encodeURIComponent(keyword.value)}`
  if (drugType.value) url += `&drugType=${drugType.value}`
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

function handleCurrentChange(n) { loadData(n) }

function openAdd() {
  form.value = { drugsTypeID: 101, drugsPrice: 0 }
  formMode.value = 'add'
  formVisible.value = true
}

function openEdit(row) {
  form.value = { ...row }
  formMode.value = 'edit'
  formVisible.value = true
}

async function submitForm() {
  if (!form.value.drugsName) return ElMessage.warning('请输入药品名称')
  if (!form.value.drugsTypeID) return ElMessage.warning('请选择药品类型')
  const url = formMode.value === 'add' ? `${base}/pharmacy/drugs/add` : `${base}/pharmacy/drugs/update`
  try {
    const res = await axios.post(url, form.value,
      { headers: { token: token(), 'Content-Type': 'application/json' } })
    if (res.data && res.data.result) {
      ElMessage.success(res.data.data)
      formVisible.value = false
      loadData(1)
    } else {
      ElMessage.error(res.data?.errMsg || '保存失败')
    }
  } catch (e) {
    ElMessage.error('请求异常')
  }
}

async function deleteDrug(row) {
  await ElMessageBox.confirm(`确认删除药品【${row.drugsName}】？`, '提示', { type: 'warning' })
  try {
    const res = await axios.post(`${base}/pharmacy/drugs/del?id=${row.id}`, {},
      { headers: { token: token() } })
    if (res.data && res.data.result) {
      ElMessage.success('删除成功')
      loadData(1)
    } else {
      ElMessage.error(res.data?.errMsg || '删除失败')
    }
  } catch (e) {
    ElMessage.error('请求异常')
  }
}

loadData(1)
</script>

<style scoped>
.m-2 { margin: 10px 0; }
.mt-2 { margin-top: 10px; }
</style>
