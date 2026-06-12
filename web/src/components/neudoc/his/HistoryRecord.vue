<template>
<el-main style="width:100%;background:#fff;height:700px;overflow-y: auto">
  <el-row style="margin-bottom: 15px;">
    <el-tag size="small" type="info">历史看诊记录</el-tag>
    <span v-if="patientName" style="margin-left: 15px; color: #666;">
      患者：{{ patientName }}（病历号：{{ caseNumber }}）
    </span>
  </el-row>

  <el-row style="margin-bottom: 15px;">
    <el-col :span="24">
      <el-tabs v-model="activeName" type="card">
        <el-tab-pane label="病历记录" name="record">
          <el-timeline>
            <el-timeline-item v-for="r in recordList" :key="r.id" :timestamp="r.visitDate">
              <el-card shadow="hover" size="small">
                <p><strong>主诉：</strong>{{ r.readme || '无' }}</p>
                <p><strong>现病史：</strong>{{ r.present || '无' }}</p>
                <p><strong>诊断：</strong>{{ r.diagnosis || '无' }}</p>
                <p><strong>处理意见：</strong>{{ r.handling || '无' }}</p>
              </el-card>
            </el-timeline-item>
            <div v-if="recordList.length===0" style="text-align:center;color:#999;">暂无历史病历记录</div>
          </el-timeline>
        </el-tab-pane>
        <el-tab-pane label="检查记录" name="check">
          <el-table :data="checkList" style="width:100%" size="small" border>
            <el-table-column prop="name" label="项目名称" />
            <el-table-column prop="deptName" label="执行科室" width="120" />
            <el-table-column prop="checkPart" label="检查部位" width="100" />
            <el-table-column prop="createtime" label="开立时间" width="160" />
            <el-table-column prop="result" label="结果" />
          </el-table>
          <div v-if="checkList.length===0" style="text-align:center;color:#999;">暂无检查记录</div>
        </el-tab-pane>
        <el-tab-pane label="检验记录" name="inspect">
          <el-table :data="inspectList" style="width:100%" size="small" border>
            <el-table-column prop="name" label="项目名称" />
            <el-table-column prop="deptName" label="执行科室" width="120" />
            <el-table-column prop="createtime" label="开立时间" width="160" />
            <el-table-column prop="result" label="结果" />
          </el-table>
          <div v-if="inspectList.length===0" style="text-align:center;color:#999;">暂无检验记录</div>
        </el-tab-pane>
        <el-tab-pane label="处方记录" name="prescription">
          <el-table :data="prescriptionList" style="width:100%" size="small" border>
            <el-table-column prop="name" label="药品名称" />
            <el-table-column prop="amount" label="数量" width="80" />
            <el-table-column prop="price" label="单价" width="80" />
            <el-table-column prop="createtime" label="开立时间" width="160" />
          </el-table>
          <div v-if="prescriptionList.length===0" style="text-align:center;color:#999;">暂无处方记录</div>
        </el-tab-pane>
      </el-tabs>
    </el-col>
  </el-row>
</el-main>
</template>

<script setup>
import { ref, watch } from 'vue'
import { fetchData } from '../../../utils/api'

const props = defineProps({
  registID: { type: Number, default: null },
  caseNumber: { type: String, default: '' },
  patientName: { type: String, default: '' }
})

const patientName = ref('')
const caseNumber = ref('')
const activeName = ref('record')
const recordList = ref([])
const checkList = ref([])
const inspectList = ref([])
const prescriptionList = ref([])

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
  recordList.value = []
  checkList.value = []
  inspectList.value = []
  prescriptionList.value = []
}

async function loadData(rid) {
  try {
    // 优先使用传入的 props
    if (props.patientName) {
      patientName.value = props.patientName
    }
    if (props.caseNumber) {
      caseNumber.value = props.caseNumber
    }
    // 如果 props 未传入，尝试通过 registID 查询
    if (!caseNumber.value && rid) {
      const regResp = await fetchData(`/register/page?count=1&pn=1&id=${rid}`)
      if (regResp && regResp.result && regResp.data.records && regResp.data.records.length > 0) {
        const reg = regResp.data.records[0]
        patientName.value = reg.realName || ''
        caseNumber.value = reg.caseNumber || ''
      }
    }
    if (!caseNumber.value) {
      console.warn('病历号为空，无法查询历史记录')
      return
    }
    // 历史病历
    const recordResp = await fetchData(`/neudoc/history/record?caseNumber=${caseNumber.value}`)
    if (recordResp && recordResp.result) {
      recordList.value = recordResp.data || []
    }
    // 历史检查
    const checkResp = await fetchData(`/neudoc/history/check?caseNumber=${caseNumber.value}`)
    if (checkResp && checkResp.result) {
      checkList.value = checkResp.data || []
    }
    // 历史检验
    const inspectResp = await fetchData(`/neudoc/history/inspect?caseNumber=${caseNumber.value}`)
    if (inspectResp && inspectResp.result) {
      inspectList.value = inspectResp.data || []
    }
    // 历史处方
    const presResp = await fetchData(`/neudoc/history/prescription?caseNumber=${caseNumber.value}`)
    if (presResp && presResp.result) {
      prescriptionList.value = presResp.data || []
    }
  } catch (err) {
    console.error('加载历史记录失败', err)
  }
}
</script>

<style>
</style>
