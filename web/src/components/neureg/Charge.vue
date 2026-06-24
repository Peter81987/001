<template>
  <!-- 患者信息查询 start -->
  <el-row class="m-2" align="middle">
    <el-col :span="24">
      <div style="font-weight: bold; margin-bottom: 10px;">患者信息查询</div>
    </el-col>
    <el-col :span="6">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="病历号：" required>
          <el-input v-model.trim="caseNumber" placeholder="请输入病历号" style="width: 200px;" />
        </el-form-item>
      </el-form>
    </el-col>
    <el-col :span="4">
      <el-button type="primary" @click="searchCosts">搜索</el-button>
    </el-col>
  </el-row>
  <!-- 患者信息查询 end -->

  <el-divider />

  <!-- 患者信息确认 start -->
  <el-row class="m-2" align="middle">
    <el-col :span="24">
      <div style="font-weight: bold; margin-bottom: 10px;">患者信息确认</div>
    </el-col>
    <el-col :span="6">
      <el-form :inline="true">
        <el-form-item label="姓　名：">
          <el-input v-model="patientInfo.realName" placeholder="姓名" disabled style="width: 180px;" />
        </el-form-item>
      </el-form>
    </el-col>
    <el-col :span="8">
      <el-form :inline="true">
        <el-form-item label="身份证号：">
          <el-input v-model="patientInfo.idNumber" placeholder="身份证号" disabled style="width: 220px;" />
        </el-form-item>
      </el-form>
    </el-col>
    <el-col :span="10">
      <el-form :inline="true">
        <el-form-item label="家庭住址：">
          <el-input v-model="patientInfo.addr" placeholder="家庭住址" disabled style="width: 320px;" />
        </el-form-item>
      </el-form>
    </el-col>
  </el-row>
  <!-- 患者信息确认 end -->

  <el-divider />

  <!-- 患者消费信息表格 start -->
  <el-row class="m-2">
    <el-col :span="24">
      <div style="font-weight: bold; margin-bottom: 10px;">患者消费信息</div>
      <el-table
        ref="costsTableRef"
        :data="costsList"
        style="width: 100%;"
        v-loading="loading"
        border
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column prop="caseNumber" label="病历号" align="center" width="100" />
        <el-table-column prop="realName" label="姓名" align="center" width="100" />
        <el-table-column prop="name" label="项目名称" align="center" />
        <el-table-column prop="price" label="单价" align="center" width="100">
          <template #default="scope">
            {{ scope.row.price.toFixed(2) }}
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="数量" align="center" width="80" />
        <el-table-column prop="createtime" label="开立时间" align="center" width="160" />
        <el-table-column label="状态" align="center" width="100">
          <template #default="scope">
            <el-tag type="warning">{{ scope.row.invoiceID > 0 ? '已收费' : '已开立' }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-col>
  </el-row>

  <el-row class="m-2">
    <el-col :span="24">
      <el-button type="primary" :disabled="selectedCosts.length === 0" @click="openChargeDialog">
        收费结算
      </el-button>
    </el-col>
  </el-row>
  <!-- 患者消费信息表格 end -->

  <!-- 发票信息弹窗 start -->
  <el-dialog
    v-model="chargeDialogVisible"
    title="发票信息（交费）"
    width="600px"
    :close-on-click-modal="false"
  >
    <el-form :model="chargeForm" label-width="120px">
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="发票号(可修改)：">
            <el-input v-model="chargeForm.invoiceNum" placeholder="请输入发票号" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="病历号：">
            <el-input v-model="chargeForm.caseNumber" disabled />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="患者姓名：">
            <el-input v-model="chargeForm.realName" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="支付方式：">
            <el-select v-model="chargeForm.feeType" placeholder="请选择" style="width: 100%;">
              <el-option label="现金" :value="1" />
              <el-option label="微信" :value="2" />
              <el-option label="支付宝" :value="3" />
              <el-option label="银行卡" :value="4" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="应收金额：">
            <el-input v-model="chargeForm.totalMoney" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="实收金额：">
            <el-input v-model="chargeForm.realMoney" placeholder="请输入实收金额" @input="calcChange" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="找零金额：">
            <el-input v-model="chargeForm.changeMoney" disabled />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <template #footer>
      <el-button @click="chargeDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="doCharge">收费</el-button>
    </template>
  </el-dialog>
  <!-- 发票信息弹窗 end -->
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { fetchData, postReq } from '../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'


const router = useRouter()

// data start
const loading = ref(false)
const caseNumber = ref('')
const patientInfo = ref({
  realName: '',
  idNumber: '',
  addr: '',
  registID: null
})
const costsList = ref([])
const selectedCosts = ref([])
const costsTableRef = ref(null)

// 收费弹窗
const chargeDialogVisible = ref(false)
const chargeForm = ref({
  invoiceNum: '',
  caseNumber: '',
  realName: '',
  feeType: 1,
  totalMoney: '0.00',
  realMoney: '',
  changeMoney: '0.00'
})
// data end

// 搜索消费信息
async function searchCosts() {
  if (!caseNumber.value || caseNumber.value.trim() === '') {
    ElMessageBox.alert('请输入病历号', '提示', {})
    return
  }

  loading.value = true
  const result = await fetchData(`/patientcosts/unpaid?caseNumber=${encodeURIComponent(caseNumber.value.trim())}`, null)
  loading.value = false

  if (result.result) {
    const data = result.data
    // 患者信息
    if (data.patientInfo) {
      patientInfo.value = {
        caseNumber: caseNumber.value,
        realName: data.patientInfo.realName || '',
        idNumber: data.patientInfo.idNumber || '',
        addr: data.patientInfo.addr || '',
        registID: data.patientInfo.registID || null
      }
    }
    // 消费列表：补充病历号和姓名用于表格显示
    if (data.costsList) {
      costsList.value = data.costsList.map(item => ({
        ...item,
        caseNumber: patientInfo.value.caseNumber || caseNumber.value,
        realName: patientInfo.value.realName || ''
      }))
    } else {
      costsList.value = []
    }

    if (costsList.value.length === 0) {
      ElMessage.info('未查询到未收费项目')
    }

    // 清空选择
    selectedCosts.value = []
    nextTick(() => {
      if (costsTableRef.value) {
        costsTableRef.value.clearSelection()
      }
    })
  } else {
    patientInfo.value = { realName: '', idNumber: '', addr: '', registID: null }
    costsList.value = []
    if (result.errMsg === '未登录') {
      router.push('/login')
    } else {
      ElMessageBox.alert(result.errMsg || '查询失败', '提示', {})
    }
  }
}

// 表格选择变化
function handleSelectionChange(val) {
  selectedCosts.value = val
}

// 打开收费弹窗
function openChargeDialog() {
  if (selectedCosts.value.length === 0) {
    ElMessage.warning('请选择要收费的项目')
    return
  }

  // 计算应收金额
  let total = 0
  selectedCosts.value.forEach(item => {
    total += item.price * item.amount
  })

  chargeForm.value = {
    invoiceNum: generateInvoiceNum(),
    caseNumber: caseNumber.value,
    realName: patientInfo.value.realName,
    feeType: 1,
    totalMoney: total.toFixed(2),
    realMoney: '',
    changeMoney: '0.00'
  }

  chargeDialogVisible.value = true
}

// 生成发票号
function generateInvoiceNum() {
  const chars = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'
  let result = ''
  for (let i = 0; i < 8; i++) {
    result += chars.charAt(Math.floor(Math.random() * chars.length))
  }
  return result
}

// 计算找零
function calcChange() {
  const real = parseFloat(chargeForm.value.realMoney) || 0
  const total = parseFloat(chargeForm.value.totalMoney) || 0
  const change = real - total
  chargeForm.value.changeMoney = change >= 0 ? change.toFixed(2) : '0.00'
}

// 执行收费
async function doCharge() {
  const real = parseFloat(chargeForm.value.realMoney) || 0
  const total = parseFloat(chargeForm.value.totalMoney) || 0

  if (!chargeForm.value.realMoney || real <= 0) {
    ElMessage.warning('请输入实收金额')
    return
  }
  if (real < total) {
    ElMessage.warning('实收金额不能小于应收金额')
    return
  }

  const patientcostsIds = selectedCosts.value.map(item => item.id)

  const param = {
    caseNumber: chargeForm.value.caseNumber,
    invoiceNum: chargeForm.value.invoiceNum,
    feeType: chargeForm.value.feeType,
    realMoney: real,
    patientcostsIds: patientcostsIds
  }

  const resp = await postReq('/patientcosts/charge', param)
  if (resp.data.result) {
    ElMessage.success(resp.data.data || '收费成功')
    chargeDialogVisible.value = false
    // 刷新列表
    searchCosts()
  } else {
    if (resp.data.errMsg === '未登录') {
      router.push('/login')
    } else {
      ElMessageBox.alert(resp.data.errMsg || '收费失败', '提示', {})
    }
  }
}
</script>

<style scoped>
.m-2 {
  margin: 10px 0;
}
</style>
