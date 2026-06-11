<template>
<el-main style="width:100%;background:#fff;height:700px;overflow-y: auto">
  <el-row style="margin-bottom: 15px;">
    <el-tag size="small" type="info">门诊确诊</el-tag>
    <span v-if="patientName" style="margin-left: 15px; color: #666;">
      患者：{{ patientName }}（病历号：{{ caseNumber }}）
    </span>
  </el-row>

  <!-- 初步诊断展示 -->
  <el-row style="margin-bottom: 15px;">
    <el-col :span="24">
      <el-card shadow="never" size="small">
        <template #header>
          <span>初步诊断结果（来自病历首页）</span>
        </template>
        <div>
          <el-tag v-for="d in preliminaryList" :key="d.id" style="margin-right: 8px; margin-bottom: 5px;">
            {{ d.diagnoseType===2?'中医':'西医' }}：{{ d.diseaseName }}
          </el-tag>
          <span v-if="preliminaryList.length===0" style="color: #999;">暂无初步诊断</span>
        </div>
      </el-card>
    </el-col>
  </el-row>

  <!-- 检查检验结果 -->
  <el-row style="margin-bottom: 15px;">
    <el-col :span="24">
      <el-card shadow="never" size="small">
        <template #header>
          <span>检查/检验结果</span>
        </template>
        <el-table :data="checkResultList" style="width:100%" size="small" border max-height="200">
          <el-table-column prop="name" label="项目名称" />
          <el-table-column prop="result" label="结果" />
          <el-table-column prop="resultTime" label="时间" width="160" />
        </el-table>
        <span v-if="checkResultList.length===0" style="color: #999;">暂无检查/检验结果</span>
      </el-card>
    </el-col>
  </el-row>

  <!-- 最终诊断 -->
  <el-row style="margin-bottom: 15px;">
    <el-col :span="24">
      <el-card shadow="never" size="small">
        <template #header>
          <span>最终诊断</span>
        </template>
        <el-form :model="form" label-width="100px" size="small">
          <el-form-item label="最终诊断">
            <el-input v-model="form.finalDiagnosis" type="textarea" :rows="3" placeholder="请输入最终诊断结果" />
          </el-form-item>
          <el-form-item label="诊断依据">
            <el-input v-model="form.diagnosisBasis" type="textarea" :rows="2" placeholder="请输入诊断依据" />
          </el-form-item>
          <el-form-item label="处理意见">
            <el-input v-model="form.handling" type="textarea" :rows="2" placeholder="请输入处理意见" />
          </el-form-item>
        </el-form>
      </el-card>
    </el-col>
  </el-row>

  <el-row style="text-align: center;">
    <el-button type="primary" size="small" @click="saveConfirm" :disabled="!registID">确诊保存</el-button>
    <el-button size="small" @click="refreshData">刷新</el-button>
  </el-row>
</el-main>
</template>

<script setup>
import { ref, watch } from 'vue'
import { fetchData, postReq } from '../../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'

const props = defineProps({
  registID: { type: Number, default: null },
  patientName: { type: String, default: '' },
  caseNumber: { type: String, default: '' }
})

const patientName = ref('')
const caseNumber = ref('')
const preliminaryList = ref([])
const checkResultList = ref([])
const form = ref({
  finalDiagnosis: '',
  diagnosisBasis: '',
  handling: ''
})

watch(() => props.registID, (newVal) => {
  if (newVal) {
    loadData(newVal)
  } else {
    resetData()
  }
}, { immediate: true })

function resetData() {
  patientName.value = ''
  caseNumber.value = ''
  preliminaryList.value = []
  checkResultList.value = []
  form.value = { finalDiagnosis: '', diagnosisBasis: '', handling: '' }
}

async function loadData(rid) {
  try {
    // 优先使用传入的 props
    if (props.patientName) patientName.value = props.patientName
    if (props.caseNumber) caseNumber.value = props.caseNumber
    // 加载诊断列表
    const diseaseResp = await fetchData(`/neudoc/disease/list?registID=${rid}`)
    if (diseaseResp && diseaseResp.result) {
      preliminaryList.value = diseaseResp.data || []
    }
    // 加载已有确诊信息
    const confirmResp = await fetchData(`/neudoc/diagnosis/get?registID=${rid}`)
    if (confirmResp && confirmResp.result && confirmResp.data) {
      form.value.finalDiagnosis = confirmResp.data.finalDiagnosis || ''
      form.value.diagnosisBasis = confirmResp.data.diagnosisBasis || ''
      form.value.handling = confirmResp.data.handling || ''
    }
    // 加载检查检验结果
    const resultResp = await fetchData(`/neudoc/apply/results?registID=${rid}`)
    if (resultResp && resultResp.result) {
      checkResultList.value = resultResp.data || []
    }
  } catch (err) {
    console.error('加载确诊数据失败', err)
  }
}

async function saveConfirm() {
  if (!props.registID) {
    ElMessage.warning('请先选择患者')
    return
  }
  if (!form.value.finalDiagnosis) {
    ElMessage.warning('请填写最终诊断')
    return
  }
  try {
    const resp = await postReq('/neudoc/diagnosis/save', {
      registID: props.registID,
      ...form.value
    })
    if (resp.data.result) {
      ElMessage.success('确诊保存成功')
    } else {
      ElMessageBox.alert(resp.data.errMsg || '保存失败', '提示', {})
    }
  } catch (err) {
    ElMessageBox.alert('保存失败，请检查网络', '提示', {})
  }
}

function refreshData() {
  if (props.registID) loadData(props.registID)
}
</script>

<style>
</style>
