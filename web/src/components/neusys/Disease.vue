<template>
  <!-- 搜索栏 start -->
  <el-row>
    <el-col :span="5">
      <div class="grid-content ep-bg-purple-dark" >
        <el-select v-model="ctype" class="m-2" filterable
                   clearable @clear="loadData(1)"
                   placeholder="疾病分类"  @change="loadData(1)" >
          <el-option
              v-for="item in types"
              :key="item.id"
              :label="item.dicaCode+item.dicaName"
              :value="item.id"/>
        </el-select>
      </div>
    </el-col>
    <el-col :span="5">
      <div class="grid-content ep-bg-purple-dark" >
        <el-input v-model.trim="kw"
                  placeholder="请输入疾病编码或名称" class="w-100 m-2"/>
      </div>
    </el-col>
    <el-col :span="1">
    </el-col>
    <el-col :span="4" class="m-2">
      <el-button type="primary" @click="loadData(1)" >查询</el-button>
    </el-col>
    <el-col :span="2"></el-col>
    <el-col :span="3">
      <el-button type="danger" @click="handleBatchDelete">批量删除</el-button>
    </el-col>
    <el-col :span="3">
      <el-button type="success" @click="handleExport">导出Excel</el-button>
    </el-col>
    <el-col :span="3">
      <el-upload :action="importUrl"
                 :headers="uploadHeaders"
                 :on-success="handleImportSuccess"
                 :show-file-list="false"
                 method="post"
                 accept=".xlsx,.xls">
        <el-button type="primary">导入Excel</el-button>
      </el-upload>
    </el-col>
    <el-col :span="1"></el-col>
    <el-col :span="4">
      <el-button type="danger" @click="addDialogVisible=true">新增诊断疾病</el-button>
    </el-col>
  </el-row>
  <div style="margin-top: 40px;"></div>
  <!-- 搜索栏 end -->
  <!-- 表格栏 start -->
  <el-row class="m-2">
    <el-col :span="24">
      <el-table ref="tableRef" :data="data.records" style="width:100%;"
                v-loading="loading" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column fixed prop="id" label="序号" width="80"  align="center" />
        <el-table-column prop="diseaseCode" label="疾病编码"  align="center" />
        <el-table-column prop="diseaseName" label="疾病名称" align="center"/>
        <el-table-column prop="diseaseICD" label="国际ICD编码" align="center"/>
        <el-table-column prop="diseCategoryName" label="疾病分类"  align="center" />
        <el-table-column fixed="right" label="Operations"  align="center" >
          <template #default="scope">
            <el-button link type="primary" @click="showEdit(scope.row)">编辑</el-button>
            <el-button link type="danger" @click="del(scope.row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-col>
  </el-row>
  <!-- 表格栏 end -->
  <div style="margin-top: 20px;"></div>
  <!-- page start -->
  <el-row>
    <el-col :span="20">
      <el-pagination background layout="prev, pager, next"
                     :total="data.total" :page-count="data.pages"
                     @current-change="handleCurrentChange"/>
    </el-col>
    <el-col :span="4">
      <el-select v-model="ps" class="m-2" placeholder="每页行数" @change="loadData(1)" >
        <el-option
            v-for="item in pageSizes"
            :key="item"
            :label="item"
            :value="item"/>
      </el-select>
    </el-col>
  </el-row>
  <!-- page end -->

  <!-- 编辑数据项对话框 start -->
  <el-dialog v-model="editDialogVisible" title="编辑" @close="closeDialog">
    <el-form :model="editform" :rules="rules">
      <el-form-item label="编号" :label-width="formLabelWidth" prop="id" >
        <el-input v-model="editform.id" readonly autocomplete="off" />
      </el-form-item>
      <el-form-item label="疾病分类" :label-width="formLabelWidth" prop="constantTypeCode">
        <el-select v-model="editform.diseCategoryID" class="m-2" filterable
                   placeholder="疾病分类"  >
          <el-option
              v-for="item in types"
              :key="item.id"
              :label="item.dicaCode+item.dicaName"
              :value="item.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="疾病编码" :label-width="formLabelWidth" prop="constantTypeCode">
        <el-input v-model="editform.diseaseCode" autocomplete="off" />
      </el-form-item>
      <el-form-item label="疾病名称" :label-width="formLabelWidth" prop="constantTypeName">
        <el-input v-model="editform.diseaseName" autocomplete="off" />
      </el-form-item>
      <el-form-item label="国际ICD编码" :label-width="formLabelWidth" prop="constantTypeName">
        <el-input v-model="editform.diseaseICD" autocomplete="off" />
      </el-form-item>
    </el-form>
    <template #footer>
	      <span class="dialog-footer">
	        <el-button @click="editDialogVisible = false">取消</el-button>
	        <el-button type="primary" @click="editSave">
	          保存
	        </el-button>
	      </span>
    </template>
  </el-dialog>
  <!-- 编辑数据项对话框  end-->

  <!-- 新增常数据项对话框 start -->
  <el-dialog v-model="addDialogVisible" title="新增" @close="closeDialog">
    <el-form :model="editform" :rules="rules">
      <el-form-item label="编号" :label-width="formLabelWidth" prop="id" >
        <el-input v-model="editform.id" readonly autocomplete="off" />
      </el-form-item>
      <el-form-item label="疾病分类" :label-width="formLabelWidth" prop="constantTypeCode">
        <el-select v-model="editform.diseCategoryID" class="m-2" filterable
                   placeholder="疾病分类"  >
          <el-option
              v-for="item in types"
              :key="item.id"
              :label="item.dicaCode+item.dicaName"
              :value="item.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="疾病编码" :label-width="formLabelWidth" prop="constantTypeCode">
        <el-input v-model="editform.diseaseCode" autocomplete="off" />
      </el-form-item>
      <el-form-item label="疾病名称" :label-width="formLabelWidth" prop="constantTypeName">
        <el-input v-model="editform.diseaseName" autocomplete="off" />
      </el-form-item>
      <el-form-item label="国际ICD编码" :label-width="formLabelWidth" prop="constantTypeName">
        <el-input v-model="editform.diseaseICD" autocomplete="off" />
      </el-form-item>
    </el-form>
    <template #footer>
	      <span class="dialog-footer">
	        <el-button @click="addDialogVisible = false">取消</el-button>
	        <el-button type="primary" @click="save">
	          新增
	        </el-button>
	      </span>
    </template>
  </el-dialog>
  <!-- 新增常数据类别对话框  end-->
</template>

<script setup>
import { ref,onMounted, computed } from 'vue'
import { fetchData,postReq } from '../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()

//基础URL
const baseURL = 'http://localhost:8080'

//加载页码
const loading=ref(false)
//分页信息
const data = ref({})
//表格引用
const tableRef = ref(null)
//选中的行ID
const selectedIds = ref([])
//搜索栏 下拉框数据集
const types=ref([])
//搜索栏 文本框
const kw=ref('')
//搜索栏 下拉框选中值
const ctype=ref('')
//每页行数
const ps=ref(10)
//行数集
const pageSizes=[10,20,30,50]

//新增对话框是否显示
const addDialogVisible = ref(false)
//编辑对话框是否显示
const editDialogVisible = ref(false)
//表单对象
const editform=ref({
  "id": "",
  "diseaseCode": "",
  "diseaseName": "",
  "diseaseICD": "",
  "diseCategoryID": "",
  "diseCategoryName": ""
})
//表单验证
const rules=ref({
  constantCode: [
    { required: true, message: '请输入项编码', trigger: 'blur' }
  ],
  constantName: [
    { required: true, message: '请输入项名称', trigger: 'blur' }
  ]
})

//上传URL和请求头
const importUrl = baseURL + '/disease/import'
const uploadHeaders = computed(() => ({
  'token': localStorage.getItem("token")
}))

//组件挂载后事件
onMounted(async() => {
  loadData(1)
  loadTypeData()
});

//获取常数据类别
async function loadTypeData(){
  let url=`/disecategory/page?count=1000&pn=1`
  const result = await fetchData(url,null);
  if(result.result){
    types.value=result.data.records
  }else{
    if(result.errMsg=='未登录'){
      router.push('/login')
    }
  }
}
//加载数据
async function loadData(pn){
  loading.value=true
  let url=`/disease/page?count=${ps.value}&pn=${pn}`
  if(kw.value!='')
    url+=`&keyword=${kw.value}`

  if(ctype.value!='')
    url+=`&ctype=${ctype.value}`

  const result = await fetchData(url,null);
  if(result.result){
    data.value = result.data
    loading.value=false
  }else{
    if(result.errMsg=='未登录')
      router.push('/login')
  }
}

//分页
function handleCurrentChange (number)  {
  loadData(number)
}

//选择变化
function handleSelectionChange(selection) {
  selectedIds.value = selection.map(item => item.id)
}

//批量删除
function handleBatchDelete() {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请选择要删除的疾病')
    return
  }

  ElMessageBox.confirm(
      `确认删除选中的 ${selectedIds.value.length} 条疾病吗?`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  )
      .then(() => {
        postReq("/disease/batchDel", selectedIds.value).then(resp => {
          if (resp.data.result) {
            tableRef.value.clearSelection()
            loadData(data.value.current)
            ElMessage.success('批量删除成功')
          } else {
            if (resp.data.errMsg == '未登录')
              router.push('/login')
            ElMessage.error(resp.data.errMsg || '批量删除失败')
          }
        }).catch(err => {
          ElMessage.error('请求失败')
        })
      })
}

//导出Excel

function handleExport() {
  const token = localStorage.getItem("token")
  if (selectedIds.value.length > 0) {
    const ids = selectedIds.value.join(',')
    window.location.href = `${baseURL}/disease/export?ids=${ids}&token=${token}`
  } else {
    window.location.href = `${baseURL}/disease/export?token=${token}`
  }
}

//导入成功回调
function handleImportSuccess(response) {
  console.log('===== 导入成功回调 =====')
  console.log('完整response:', JSON.stringify(response))
  console.log('response.result:', response.result)
  console.log('response.data:', response.data)
  console.log('response.errMsg:', response.errMsg)
  console.log('========================')

  if (response.result === true) {
    ElMessage.success(response.data || '导入成功')
    loadData(1)
  } else if (response.errMsg && response.errMsg.includes('成功')) {
    ElMessage.success(response.errMsg)
    loadData(1)
  } else {
    ElMessage.error(response.errMsg || response.data || '导入失败')
  }
}

//显示编辑框
function showEdit(item){
  editDialogVisible.value=true
  editform.value=item
}
function  closeDialog(){
  editform.value={
    "id": "",
    "diseaseCode": "",
    "diseaseName": "",
    "diseaseICD": "",
    "diseCategoryID": "",
    "diseCategoryName": ""
  }
}

//保存编辑内容
function editSave(){
  postReq("/disease/update",editform.value).then(resp=>{
    if(resp.data.result){
      editDialogVisible.value=false
      loadData(data.value.current)
      ElMessage.success('修改成功')

    }else{
      if(resp.data.errMsg=='未登录')
        router.push('/login')
      ElMessage.error(resp.data.errMsg || '修改失败')
    }

  })
}
//保存编辑内容
function save(){
  postReq("/disease/add",editform.value).then(resp=>{
    if(resp.data.result){
      addDialogVisible.value=false
      ElMessage.success('新增成功')
    }else{
      if(resp.data.errMsg=='未登录')
        router.push('/login')
      ElMessage.error(resp.data.errMsg || '新增失败')
    }
  })
}

function del(id){
  ElMessageBox.confirm(
      '确认是否删除?',
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  )
      .then(() => {
        var formData = new FormData();
        formData.append("id", id);
        postReq("/disease/del",formData).then(resp=>{
          if(resp.data.result){
            loadData(data.value.current)
            ElMessage.success('删除成功')

          }else{
            if(resp.data.errMsg=='未登录')
              router.push('/login')
            ElMessage.error(resp.data.errMsg || '删除失败')
          }
        })
      })
}

</script>

<style>
</style>
