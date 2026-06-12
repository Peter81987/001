<template>
<el-main style="width:100%;background:#fff;height:700px;overflow-y: auto">
  <el-row style="margin-bottom: 10px;">
    <el-col :span="12">
      <el-input v-model="kw" placeholder="输入模板名称" style="width:200px;margin-right:10px;" size="small" clearable />
      <el-select v-model="scopeFilter" placeholder="范围" style="width:120px;margin-right:10px;" size="small" clearable>
        <el-option label="个人" value="1" />
        <el-option label="科室" value="2" />
        <el-option label="全院" value="3" />
      </el-select>
      <el-button type="primary" size="small" @click="loadTemplates">查询</el-button>
    </el-col>
    <el-col :span="12" style="text-align: right;">
      <el-button type="primary" size="small" @click="showAddDialog">新增模板</el-button>
    </el-col>
  </el-row>

  <el-row :gutter="15">
    <!-- 左侧模板列表 -->
    <el-col :span="10">
      <el-table :data="templateList" style="width:100%" size="small" border highlight-current-row @row-click="handleRowClick" v-loading="loading">
        <el-table-column prop="Name" label="模板名称" />
        <el-table-column prop="ScopeName" label="范围" width="80" />
        <el-table-column prop="CreateTime" label="创建时间" width="140" />
        <el-table-column label="操作" width="120" align="center">
          <template #default="scope">
            <el-button type="text" size="mini" @click.stop="editTemplate(scope.row)">修改</el-button>
            <el-button type="text" size="mini" style="color:#f56c6c" @click.stop="delTemplate(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-col>

    <!-- 右侧模板明细 -->
    <el-col :span="14">
      <el-card shadow="never" v-if="currentTemplate" size="small">
        <template #header>
          <span>模板明细：{{ currentTemplate.Name }}</span>
          <el-button type="primary" size="mini" style="float:right" @click="showAddItemDialog">增加药品</el-button>
        </template>
        <el-form label-width="100px" size="small" style="margin-bottom:15px;">
          <el-form-item label="模板名称">
            <el-input v-model="editForm.Name" style="width:200px;" />
          </el-form-item>
          <el-form-item label="模板范围">
            <el-select v-model="editForm.Scope" style="width:120px;">
              <el-option label="个人" :value="1" />
              <el-option label="科室" :value="2" />
              <el-option label="全院" :value="3" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="small" @click="saveTemplate">保存修改</el-button>
          </el-form-item>
        </el-form>
        <el-table :data="itemList" style="width:100%" size="small" border>
          <el-table-column prop="DrugsName" label="药品名称" />
          <el-table-column prop="DrugsFormat" label="规格" width="100" />
          <el-table-column prop="DrugsUsage" label="用法" width="80" />
          <el-table-column prop="Dosage" label="用量" width="80" />
          <el-table-column prop="Frequency" label="频次" width="80" />
          <el-table-column label="操作" width="80" align="center">
            <template #default="scope">
              <el-button type="text" size="mini" style="color:#f56c6c" @click="delItem(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
      <div v-else style="text-align:center;color:#999;padding-top:50px;">请选择左侧模板查看明细</div>
    </el-col>
  </el-row>

  <!-- 新增模板弹窗 -->
  <el-dialog title="新增模板" v-model="addDialogVisible" width="500px">
    <el-form :model="addForm" label-width="100px" size="small">
      <el-form-item label="模板名称" required>
        <el-input v-model="addForm.Name" placeholder="请输入模板名称" />
      </el-form-item>
      <el-form-item label="适用范围" required>
        <el-select v-model="addForm.Scope" placeholder="请选择">
          <el-option label="个人" :value="1" />
          <el-option label="科室" :value="2" />
          <el-option label="全院" :value="3" />
        </el-select>
      </el-form-item>
    </el-form>
    <div style="text-align: right;">
      <el-button @click="addDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="confirmAddTemplate">保存</el-button>
    </div>
  </el-dialog>

  <!-- 新增药品弹窗 -->
  <el-dialog title="增加药品" v-model="addItemDialogVisible" width="70%">
    <el-row :gutter="10" style="margin-bottom: 10px;">
      <el-col :span="8">
        <el-input v-model="itemKeyword" placeholder="输入药品名称或助记码" @keyup.enter="searchItem" clearable />
      </el-col>
      <el-col :span="4">
        <el-button type="primary" @click="searchItem">查询</el-button>
      </el-col>
    </el-row>
    <el-table :data="itemSearchResult" style="width:100%" size="small" border
      highlight-current-row @row-click="handleItemRowClick">
      <el-table-column prop="DrugsCode" label="编码" width="100" />
      <el-table-column prop="DrugsName" label="药品名称" />
      <el-table-column prop="DrugsFormat" label="规格" width="100" />
      <el-table-column prop="DrugsPrice" label="单价" width="80" />
    </el-table>
    <el-form v-if="selectedItem" style="margin-top:15px;" label-width="100px" size="small">
      <el-form-item label="用法">
        <el-select v-model="formUsage" style="width:120px;">
          <el-option label="口服" value="口服" />
          <el-option label="注射" value="注射" />
          <el-option label="外用" value="外用" />
          <el-option label="静脉注射" value="静脉注射" />
        </el-select>
      </el-form-item>
      <el-form-item label="用量">
        <el-input v-model="formDosage" style="width:120px;" />
      </el-form-item>
      <el-form-item label="频次">
        <el-select v-model="formFrequency" style="width:120px;">
          <el-option label="一日三次" value="一日三次" />
          <el-option label="一日两次" value="一日两次" />
          <el-option label="一日一次" value="一日一次" />
        </el-select>
      </el-form-item>
    </el-form>
    <div style="margin-top: 10px; text-align: right;">
      <el-button @click="addItemDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="confirmAddItem" :disabled="!selectedItem">添加</el-button>
    </div>
  </el-dialog>
</el-main>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { fetchData, postReq } from '../../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'

const kw = ref('')
const scopeFilter = ref('')
const templateList = ref([])
const currentTemplate = ref(null)
const itemList = ref([])
const loading = ref(false)

const editForm = ref({ Name: '', Scope: 1 })

const addDialogVisible = ref(false)
const addForm = ref({ Name: '', Scope: 1 })

const addItemDialogVisible = ref(false)
const itemKeyword = ref('')
const itemSearchResult = ref([])
const selectedItem = ref(null)
const formUsage = ref('口服')
const formDosage = ref('1')
const formFrequency = ref('一日三次')

onMounted(() => {
  loadTemplates()
})

async function loadTemplates() {
  loading.value = true
  try {
    let url = '/neudoc/drugs/template/list?prescriptionType=1&'
    if (kw.value) url += `keyword=${kw.value}&`
    if (scopeFilter.value) url += `scope=${scopeFilter.value}&`
    const response = await fetchData(url)
    if (response && response.result) {
      templateList.value = response.data || []
    }
  } catch (err) {
    console.error('加载模板失败', err)
  }
  loading.value = false
}

async function loadItems(templateID) {
  try {
    const response = await fetchData(`/neudoc/drugs/template/detail?templateID=${templateID}`)
    if (response && response.result) {
      itemList.value = response.data || []
    }
  } catch (err) {
    console.error('加载模板明细失败', err)
  }
}

function handleRowClick(row) {
  currentTemplate.value = row
  editForm.value = { Name: row.Name, Scope: row.Scope }
  loadItems(row.ID)
}

function showAddDialog() {
  addForm.value = { Name: '', Scope: 1 }
  addDialogVisible.value = true
}

async function confirmAddTemplate() {
  if (!addForm.value.Name) {
    ElMessage.warning('请输入模板名称')
    return
  }
  try {
    const resp = await postReq('/neudoc/drugs/template/save', { ...addForm.value, prescriptionType: 1 })
    if (resp.data.result) {
      ElMessage.success('新增模板成功')
      addDialogVisible.value = false
      loadTemplates()
    } else {
      ElMessageBox.alert(resp.data.errMsg || '保存失败', '提示', {})
    }
  } catch (err) {
    ElMessageBox.alert('保存失败', '提示', {})
  }
}

async function saveTemplate() {
  if (!currentTemplate.value) return
  try {
    const resp = await postReq('/neudoc/drugs/template/update', {
      ID: currentTemplate.value.ID,
      ...editForm.value
    })
    if (resp.data.result) {
      ElMessage.success('修改成功')
      loadTemplates()
    } else {
      ElMessageBox.alert(resp.data.errMsg || '修改失败', '提示', {})
    }
  } catch (err) {
    ElMessageBox.alert('修改失败', '提示', {})
  }
}

async function delTemplate(row) {
  ElMessageBox.confirm('确认删除该模板？', '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    try {
      const resp = await postReq('/neudoc/drugs/template/del?id=' + row.ID, null)
      if (resp.data.result) {
        ElMessage.success('删除成功')
        currentTemplate.value = null
        loadTemplates()
      } else {
        ElMessageBox.alert(resp.data.errMsg || '删除失败', '提示', {})
      }
    } catch (err) {
      ElMessageBox.alert('删除失败', '提示', {})
    }
  }).catch(() => {})
}

function editTemplate(row) {
  handleRowClick(row)
}

function showAddItemDialog() {
  if (!currentTemplate.value) {
    ElMessage.warning('请先选择模板')
    return
  }
  itemKeyword.value = ''
  itemSearchResult.value = []
  selectedItem.value = null
  formUsage.value = '口服'
  formDosage.value = '1'
  formFrequency.value = '一日三次'
  addItemDialogVisible.value = true
}

async function searchItem() {
  if (!itemKeyword.value) {
    ElMessage.warning('请输入搜索关键词')
    return
  }
  try {
    const response = await fetchData(`/neudoc/drugs/search?keyword=${itemKeyword.value}&limit=50&drugType=1`)
    if (response && response.result) {
      itemSearchResult.value = response.data || []
    }
  } catch (err) {
    console.error('搜索药品失败', err)
  }
}

function handleItemRowClick(row) {
  selectedItem.value = row
}

async function confirmAddItem() {
  if (!selectedItem.value || !currentTemplate.value) return
  try {
    const resp = await postReq('/neudoc/drugs/template/item/add', {
      templateID: currentTemplate.value.ID,
      drugsID: selectedItem.value.ID || selectedItem.value.id,
      drugsUsage: formUsage.value,
      dosage: formDosage.value,
      frequency: formFrequency.value
    })
    if (resp.data.result) {
      ElMessage.success('添加成功')
      addItemDialogVisible.value = false
      loadItems(currentTemplate.value.ID)
    } else {
      ElMessageBox.alert(resp.data.errMsg || '添加失败', '提示', {})
    }
  } catch (err) {
    ElMessageBox.alert('添加失败', '提示', {})
  }
}

async function delItem(row) {
  ElMessageBox.confirm('确认删除该药品？', '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    try {
      const resp = await postReq('/neudoc/drugs/template/item/del?id=' + row.ID, null)
      if (resp.data.result) {
        ElMessage.success('删除成功')
        loadItems(currentTemplate.value.ID)
      } else {
        ElMessageBox.alert(resp.data.errMsg || '删除失败', '提示', {})
      }
    } catch (err) {
      ElMessageBox.alert('删除失败', '提示', {})
    }
  }).catch(() => {})
}
</script>

<style>
</style>
