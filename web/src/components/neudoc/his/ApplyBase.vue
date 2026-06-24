<template>
<el-main style="width:100%;background:#fff;height:700px;overflow-y: auto">
  <!-- 顶部诊断信息 -->
  <el-row style="background-color: #EAF1F5;padding: 5px 10px;margin-bottom: 10px;">
    <el-tag size="small">门诊诊断：</el-tag>
    <span style="margin-left: 10px;" v-for="d in diseaseList" :key="d.id">
      【{{d.diagnoseType===2?'中医诊断':'西医诊断'}}】{{ d.diseaseName }}
    </span>
    <span v-if="diseaseList.length === 0" style="color: #999; margin-left: 10px;">暂无诊断</span>
  </el-row>

  <!-- 操作按钮区 -->
  <el-row style="margin-bottom: 10px;">
    <el-button type="primary" size="small" @click="showAddDialog" :disabled="!registID">新增项目</el-button>
    <el-button type="danger" size="small" @click="delItem" :disabled="selectedItems.length===0">删除项目</el-button>
    <el-button type="success" size="small" @click="submitApply" :disabled="pendingItems.length===0">开立项目</el-button>
    <el-button type="warning" size="small" @click="voidItem" :disabled="submittedItems.length===0">作废项目</el-button>
    <el-button size="small" @click="refreshData">刷新</el-button>
  </el-row>

  <el-row :gutter="15">
    <!-- 左侧：常用模板 -->
    <el-col :span="6">
      <el-tabs v-model="leftTab" type="border-card">
        <el-tab-pane label="常用模板" name="template">
          <el-table :data="templateList" style="width:100%" size="mini" border
            highlight-current-row @row-click="handleTemplateClick" max-height="400">
            <el-table-column prop="Name" label="模板名称" />
            <el-table-column prop="ScopeName" label="范围" width="60" />
          </el-table>
          <div v-if="selectedTemplate" style="margin-top:10px;border:1px solid #ddd;padding:8px;border-radius:4px;">
            <el-row style="margin-bottom:5px;">
              <el-tag size="small">{{ selectedTemplate.Name }} - 模板明细</el-tag>
              <el-button type="primary" size="mini" style="float:right" @click="useTemplate">使用该模板</el-button>
            </el-row>
            <el-table :data="templateDetails" style="width:100%" size="mini" border max-height="200">
              <el-table-column prop="ItemName" label="项目名称" />
              <el-table-column prop="ItemCode" label="编码" width="80" />
              <el-table-column prop="CheckPart" label="检查部位" width="80" />
            </el-table>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-col>

    <!-- 右侧：项目明细 -->
    <el-col :span="18">
      <el-tag size="small" type="info" style="margin-bottom:5px;">{{title}}列表</el-tag>
      <el-table :data="allItems" style="width:100%" size="small" border
        @selection-change="handleItemSelection" max-height="400">
        <el-table-column type="selection" width="40" />
        <el-table-column prop="name" label="申请名称" min-width="120" />
        <el-table-column prop="itemName" label="项目名称" min-width="120" />
        <el-table-column prop="deptName" label="执行科室" width="100" align="center" />
        <el-table-column prop="status" label="执行状态" width="90" align="center">
          <template #default="scope">
            <el-tag size="mini" :type="scope.row.status===1?'warning':(scope.row.status===2?'success':'info')">
              {{ scope.row.status===1?'暂存':(scope.row.status===2?'已开立':'已作废') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="price" label="单价" width="80" align="center">
          <template #default="scope">{{ Number(scope.row.price).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="checkPart" label="检查部位" width="100" align="center" />
        <el-table-column prop="urgent" label="是否加急" width="80" align="center">
          <template #default="scope">{{ scope.row.urgent?'是':'否' }}</template>
        </el-table-column>
        <el-table-column label="检查结果" width="100" align="center">
          <template #default="scope">
            <el-button v-if="scope.row.result" type="text" size="mini" @click="showResult(scope.row)">查看结果</el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
      <el-row style="margin-top: 10px; text-align: right;">
        <el-tag size="small" type="warning">本项目金额合计：{{ totalAmount.toFixed(2) }}元</el-tag>
      </el-row>
    </el-col>
  </el-row>

  <!-- 新增项目弹窗 -->
  <el-dialog :title="'新增' + title + '项目'" v-model="addDialogVisible" width="70%">
    <el-row :gutter="10" style="margin-bottom: 10px;">
      <el-col :span="8">
        <el-input v-model="itemKeyword" placeholder="输入项目助记码或名称" @keyup.enter="searchItem" clearable />
      </el-col>
      <el-col :span="4">
        <el-button type="primary" @click="searchItem">查询</el-button>
      </el-col>
    </el-row>
    <el-table :data="itemSearchResult" style="width:100%" size="small" border
      highlight-current-row @row-click="handleItemRowClick">
      <el-table-column prop="itemCode" label="项目编码" width="120" />
      <el-table-column prop="itemName" label="项目名称" />
      <el-table-column prop="format" label="规格" width="100" />
      <el-table-column prop="price" label="单价" width="80" />
      <el-table-column prop="deptName" label="执行科室" width="100" />
    </el-table>
    <el-form v-if="selectedItem" style="margin-top:15px;" label-width="100px" size="small">
      <el-form-item label="申请名称">
        <el-input v-model="formApplyName" placeholder="申请名称" />
      </el-form-item>
      <el-form-item label="目的要求">
        <el-input v-model="formPurpose" type="textarea" :rows="2" placeholder="目的要求" />
      </el-form-item>
      <el-form-item label="检查部位">
        <el-input v-model="formCheckPart" placeholder="检查部位" />
      </el-form-item>
      <el-form-item label="是否加急">
        <el-switch v-model="formUrgent" />
      </el-form-item>
    </el-form>
    <div style="margin-top: 10px; text-align: right;">
      <el-button @click="addDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="confirmAddItem" :disabled="!selectedItem">添加</el-button>
    </div>
  </el-dialog>

  <!-- 查看结果弹窗 -->
  <el-dialog title="检查结果" v-model="resultDialogVisible" width="60%">
    <el-form label-width="100px" size="small">
      <el-form-item label="项目名称">
        <el-input v-model="resultRow.itemName" disabled />
      </el-form-item>
      <el-form-item label="检查结果">
        <el-input v-model="resultRow.result" type="textarea" :rows="4" disabled />
      </el-form-item>
      <el-form-item label="检查时间">
        <el-input v-model="resultRow.resultTime" disabled />
      </el-form-item>
    </el-form>
    <div style="text-align: right;">
      <el-button @click="resultDialogVisible = false">关闭</el-button>
    </div>
  </el-dialog>
</el-main>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { fetchData, postReq } from '../../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'

const props = defineProps({
  registID: { type: Number, default: null },
  title: { type: String, default: '检查申请' },
  applyType: { type: Number, default: 1 } // 1-检查 2-检验 3-处置
})

const diseaseList = ref([])
const allItems = ref([])
const selectedItems = ref([])
const pendingItems = computed(() => allItems.value.filter(i => i.status === 1))
const submittedItems = computed(() => allItems.value.filter(i => i.status === 2))

const leftTab = ref('template')
const templateList = ref([])
const selectedTemplate = ref(null)
const templateDetails = ref([])

const addDialogVisible = ref(false)
const itemKeyword = ref('')
const itemSearchResult = ref([])
const selectedItem = ref(null)
const formApplyName = ref('')
const formPurpose = ref('')
const formCheckPart = ref('')
const formUrgent = ref(false)

const resultDialogVisible = ref(false)
const resultRow = ref({})

const totalAmount = computed(() => {
  return allItems.value.reduce((sum, item) => sum + (Number(item.price) || 0), 0)
})

watch(() => props.registID, (newVal) => {
  if (newVal) {
    loadDiseaseList(newVal)
    loadItems(newVal)
    loadTemplateList()
  } else {
    resetAll()
  }
}, { immediate: true })

function resetAll() {
  allItems.value = []
  diseaseList.value = []
  templateList.value = []
  templateDetails.value = []
  selectedTemplate.value = null
}

async function loadDiseaseList(rid) {
  try {
    const response = await fetchData(`/neudoc/disease/list?registID=${rid}`)
    if (response && response.result) {
      diseaseList.value = response.data || []
    }
  } catch (err) {
    console.error('加载诊断失败', err)
  }
}

async function loadItems(rid) {
  try {
    const response = await fetchData(`/neudoc/apply/list?registID=${rid}&applyType=${props.applyType}`)
    console.log('检验/检查申请接口返回:', response)
    if (response && response.result) {
      allItems.value = response.data || []
    } else {
      allItems.value = []
    }
  } catch (err) {
    console.error('加载项目列表失败', err)
    allItems.value = []
  }
}

async function loadTemplateList() {
  try {
    const response = await fetchData(`/neudoc/apply/template/list?type=${props.applyType}`)
    if (response && response.result) {
      templateList.value = response.data || []
    }
  } catch (err) {
    console.error('加载模板失败', err)
  }
}

async function loadTemplateDetails(templateID) {
  try {
    const response = await fetchData(`/neudoc/apply/template/detail?templateID=${templateID}`)
    if (response && response.result) {
      templateDetails.value = response.data || []
    }
  } catch (err) {
    console.error('加载模板明细失败', err)
  }
}

function handleTemplateClick(row) {
  selectedTemplate.value = row
  loadTemplateDetails(row.ID)
}

function useTemplate() {
  if (!props.registID) {
    ElMessage.warning('请先选择患者')
    return
  }
  if (!templateDetails.value || templateDetails.value.length === 0) {
    ElMessage.warning('该模板没有项目')
    return
  }
  templateDetails.value.forEach(d => {
    const exists = allItems.value.find(i => i.itemID === d.itemID && i.status === 1)
    if (!exists) {
      allItems.value.push({
        id: null,
        registID: props.registID,
        itemID: d.itemID,
        itemName: d.itemName || '',
        name: d.itemName || '',
        price: Number(d.price) || 0,
        deptName: d.deptName || '',
        checkPart: d.checkPart || '',
        urgent: false,
        status: 1,
        result: '',
        purpose: ''
      })
    }
  })
  ElMessage.success('已将模板项目添加到申请')
}

function showAddDialog() {
  if (!props.registID) {
    ElMessage.warning('请先选择患者')
    return
  }
  itemKeyword.value = ''
  itemSearchResult.value = []
  selectedItem.value = null
  formApplyName.value = ''
  formPurpose.value = ''
  formCheckPart.value = ''
  formUrgent.value = false
  addDialogVisible.value = true
}

async function searchItem() {
  if (!itemKeyword.value) {
    ElMessage.warning('请输入搜索关键词')
    return
  }
  // applyType 1=检查→178, 2=检验→179, 3=处置→180
  const recordTypeMap = { 1: 178, 2: 179, 3: 180 }
  const ctype = recordTypeMap[props.applyType] || ''
  try {
    const response = await fetchData(`/fmeditem/page?count=50&pn=1&keyword=${itemKeyword.value}&ctype=${ctype}`)
    if (response && response.result) {
      itemSearchResult.value = response.data.records || []
    }
  } catch (err) {
    console.error('搜索项目失败', err)
  }
}

function handleItemRowClick(row) {
  selectedItem.value = row
  formApplyName.value = row.itemName || ''
}

function confirmAddItem() {
  if (!selectedItem.value) return
  const exists = allItems.value.find(i => i.itemID === selectedItem.value.id && i.status === 1)
  if (exists) {
    ElMessage.warning('该项目已在申请中')
    return
  }
  allItems.value.push({
    id: null,
    registID: props.registID,
    itemID: selectedItem.value.id,
    itemName: selectedItem.value.itemName || '',
    name: formApplyName.value || selectedItem.value.itemName,
    price: Number(selectedItem.value.price) || 0,
    deptName: selectedItem.value.deptName || '',
    checkPart: formCheckPart.value || '',
    purpose: formPurpose.value || '',
    urgent: formUrgent.value,
    status: 1,
    result: '',
    applyType: props.applyType
  })
  addDialogVisible.value = false
  ElMessage.success('添加成功')
}

function handleItemSelection(selection) {
  selectedItems.value = selection
}

async function delItem() {
  if (selectedItems.value.length === 0) {
    ElMessage.warning('请选择要删除的项目')
    return
  }
  const hasSubmitted = selectedItems.value.some(i => i.status !== 1)
  if (hasSubmitted) {
    ElMessage.warning('只能删除暂存状态的项目')
    return
  }
  ElMessageBox.confirm('确认删除选中的项目？', '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    // 区分已保存到数据库的项目（id!=null）和前端新增的项目（id==null）
    const savedItems = selectedItems.value.filter(i => i.id != null)
    const newItems = selectedItems.value.filter(i => i.id == null)

    // 对已保存项目调用后端删除接口
    if (savedItems.length > 0) {
      for (const item of savedItems) {
        try {
          const resp = await postReq('/neudoc/apply/del?id=' + item.id, null)
          if (!resp.data.result) {
            ElMessage.warning('项目 ' + item.name + ' 删除失败：' + (resp.data.errMsg || '未知错误'))
          }
        } catch (err) {
          console.error('删除失败', err)
        }
      }
    }

    // 前端移除所有选中的项目
    newItems.forEach(item => {
      const idx = allItems.value.indexOf(item)
      if (idx > -1) allItems.value.splice(idx, 1)
    })
    savedItems.forEach(item => {
      const idx = allItems.value.indexOf(item)
      if (idx > -1) allItems.value.splice(idx, 1)
    })

    selectedItems.value = []
    ElMessage.success('删除成功')
    // 刷新列表，同步数据库状态
    loadItems(props.registID)
  }).catch(() => {})
}

async function submitApply() {
  if (pendingItems.value.length === 0) {
    ElMessage.warning('没有可开立的项目')
    return
  }
  ElMessageBox.confirm('确认开立这些项目？开立后收费员可进行收费', '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    try {
      // 只提交新增的项目（id为null），避免重复保存已开立的项目
      const items = pendingItems.value
        .filter(item => item.id == null)
        .map(item => ({
          itemID: item.itemID,
          name: item.name,
          price: item.price,
          amount: 1,
          deptID: null,
          checkPart: item.checkPart,
          purpose: item.purpose,
          urgent: item.urgent
        }))
      if (items.length === 0) {
        ElMessage.warning('没有新增的项目需要开立')
        return
      }
      const resp = await postReq('/neudoc/apply/save', {
        registID: props.registID,
        applyType: props.applyType,
        items: items
      })
      if (resp.data.result) {
        ElMessage.success('开立成功')
        loadItems(props.registID)
      } else {
        ElMessageBox.alert(resp.data.errMsg || '开立失败', '提示', {})
      }
    } catch (err) {
      ElMessageBox.alert('开立失败，请检查网络', '提示', {})
    }
  }).catch(() => {})
}

async function voidItem() {
  if (submittedItems.value.length === 0) {
    ElMessage.warning('没有可作废的项目')
    return
  }
  ElMessageBox.prompt('请输入要作废的项目ID', '作废项目', {
    confirmButtonText: '确定', cancelButtonText: '取消',
    inputPattern: /\d+/, inputErrorMessage: '请输入有效的项目ID'
  }).then(async ({ value }) => {
    try {
      const resp = await postReq('/neudoc/apply/void?id=' + value, null)
      if (resp.data.result) {
        ElMessage.success('项目已作废')
        loadItems(props.registID)
      } else {
        ElMessageBox.alert(resp.data.errMsg || '作废失败', '提示', {})
      }
    } catch (err) {
      ElMessageBox.alert('作废失败，请检查网络', '提示', {})
    }
  }).catch(() => {})
}

function showResult(row) {
  resultRow.value = row
  resultDialogVisible.value = true
}

function refreshData() {
  if (props.registID) {
    loadItems(props.registID)
    loadTemplateList()
  }
}
</script>

<style>
</style>
