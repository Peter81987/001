<template>
  <!-- 搜索栏 start -->
  <el-row>
    <el-col :span="5">
      <div class="grid-content ep-bg-purple-dark" >
        <el-select v-model="dept" class="m-2" filterable
                   clearable @clear="loadData(1)"
                   placeholder="所属科室"  @change="loadData(1)" >
          <el-option
              v-for="item in depts"
              :key="item.id"
              :label="item.deptCode+item.deptName"
              :value="item.id"/>
        </el-select>
      </div>
    </el-col>
    <el-col :span="5">
      <div class="grid-content ep-bg-purple-dark" >
        <el-input v-model.trim="kw"
                  placeholder="请输入姓名或排班名" class="w-100 m-2"/>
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
    <el-col :span="1">
    </el-col>
    <el-col :span="4">
      <el-button type="danger" @click="addDialogVisible=true">新增排班规则</el-button>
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
        <el-table-column prop="ruleName" label="规则名称"  align="center" />
        <el-table-column prop="deptName" label="所属科室" align="center"/>
        <el-table-column prop="realName" label="姓名" align="center"/>
        <el-table-column prop="week" label="规则"  align="center" />
        <el-table-column prop="num" label="可预约人数"  align="center" />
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
    <el-form :model="editform" :rules="rules" label-width="100">
      <el-form-item label="编号"  prop="id" >
        <el-input v-model="editform.id" readonly autocomplete="off" />
      </el-form-item>
      <el-form-item label="所属科室"  prop="constantTypeCode">
        <el-select v-model="editform.deptID" class="m-2" filterable
                   placeholder="所属科室"  >
          <el-option
              v-for="item in depts"
              :key="item.id"
              :label="item.deptCode+item.deptName"
              :value="item.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="医生"  prop="constantTypeCode">
        <el-select v-model="editform.userID" class="m-2" filterable
                   placeholder="医生" @change="loadUserData"  >
          <el-option
              v-for="item in users"
              :key="item.id"
              :label="item.realName"
              :value="item.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="规则名称"  prop="ruleName">
        <el-input v-model="editform.ruleName" autocomplete="off" />
      </el-form-item>
      <el-form-item label="可预约人数"  prop="num">
        <el-input v-model="editform.num" autocomplete="off" />
      </el-form-item>
      <el-form-item label="排班规则">
        <el-text class="mx-1" style="margin-right:80px;"></el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期一</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期二</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期三</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期四</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期五</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期六</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期天</el-text>
      </el-form-item>
      <el-form-item label="上午">
        <el-text class="mx-1" style="margin-right:60px;"></el-text>
        <template v-for="(item,index) in morning" :key="index">
          <el-checkbox v-model="item.isShow"
                       :checked="editform.week[index*2]==1?true:false"
                       style="margin-right:50px;"></el-checkbox>
        </template>
      </el-form-item>
      <el-form-item label="下午">
        <el-text class="mx-1" style="margin-right:60px;"></el-text>
        <template v-for="(item,index) in afternoon" :key="index">
          <el-checkbox v-model="item.isShow"
                       :checked="editform.week[index*2+1]==1?true:false"
                       style="margin-right:50px;">
          </el-checkbox>
        </template>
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
    <el-form :model="editform" :rules="rules" label-width="100">
      <el-form-item label="编号"  prop="id" >
        <el-input v-model="editform.id" readonly autocomplete="off" />
      </el-form-item>
      <el-form-item label="所属科室"  prop="constantTypeCode">
        <el-select v-model="editform.deptID" class="m-2" filterable
                   placeholder="所属科室"  @change="loadUserData()" >
          <el-option
              v-for="item in depts"
              :key="item.id"
              :label="item.deptCode+item.deptName"
              :value="item.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="医生"  prop="constantTypeCode">
        <el-select v-model="editform.userID" class="m-2" filterable
                   placeholder="医生"  >
          <el-option
              v-for="item in users"
              :key="item.id"
              :label="item.realName"
              :value="item.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="规则名称"  prop="ruleName">
        <el-input v-model="editform.ruleName" autocomplete="off" />
      </el-form-item>
      <el-form-item label="可预约人数"  prop="num">
        <el-input v-model="editform.num" autocomplete="off" />
      </el-form-item>
      <el-form-item label="排班规则">
        <el-text class="mx-1" style="margin-right:80px;"></el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期一</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期二</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期三</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期四</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期五</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期六</el-text>
        <el-text class="mx-1" style="margin-right: 20px;">星期天</el-text>
      </el-form-item>
      <el-form-item label="上午">
        <el-text class="mx-1" style="margin-right:80px;"></el-text>
        <template v-for="(item,index) in morning" :key="index">
          <el-checkbox v-model="item.isShow"
                       :checked="editform.week[index*2]==1?true:false"
                       style="margin-right:50px;"></el-checkbox>
        </template>
      </el-form-item>
      <el-form-item label="下午">
        <el-text class="mx-1" style="margin-right:80px;"></el-text>
        <template v-for="(item,index) in afternoon" :key="index">
          <el-checkbox v-model="item.isShow"
                       :checked="editform.week[index*2+1]==1?true:false"
                       style="margin-right:50px;">
          </el-checkbox>
        </template>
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

  <!--常数据项  start  -->
  <!--常数据项  end  -->
</template>

<script setup>
import { ref,onMounted,computed } from 'vue'
import { fetchData,postReq } from '../../utils/api'
import { ElMessageBox,ElMessage } from 'element-plus'
import router from '../../router';

// ... existing code ...

const loading=ref(false)
const data = ref({})
const kw=ref('')
const ps=ref(10)
const pageSizes=[10,20,30,50]
const dept=ref('')
const depts=ref([])
const users=ref([])
const tableRef = ref(null)
const selectedIds = ref([])

// ... existing code ...

const addDialogVisible = ref(false)
const editDialogVisible = ref(false)
const editform=ref({
  "id": "",
  "ruleName": "",
  "deptID": "",
  "userID": "",
  "week": "00000000000000",
  "num": ""
})

// ... existing code ...

const rules=ref({
  ruleName: [
    { required: true, message: '请输入规则名称', trigger: 'blur' }
  ],
  num: [
    { required: true, message: '请输入可预约人数', trigger: 'blur' },
    { type: 'number', message: '可预约人数为数字' }
  ]
})

const baseURL = 'http://localhost:8080'
const importUrl = baseURL + '/rule/import'
const uploadHeaders = computed(() => ({
  'token': localStorage.getItem("token")
}))

// ... existing code ...

onMounted(async () => {
  loadData(1)
  loadDeptData()
});

// ... existing code ...

async function loadDeptData(){
  let url=`/department/page?&count=200&pn=1`
  const result = await fetchData(url,null);
  if(result.result){
    depts.value=result.data.records
  }else{
    if(result.errMsg=='未登录'){
      router.push('/login')
    }
  }
}

async function loadUserData(){
  let url=`/user/page?&count=200&pn=1&deptId=${editform.value.deptID}`
  const result = await fetchData(url,null);
  if(result.result){
    users.value=result.data.records
  }else{
    if(result.errMsg=='未登录'){
      router.push('/login')
    }
  }
}

// ... existing code ...

async function loadData(pn){
  loading.value=true
  let url=`/rule/page?count=${ps.value}&pn=${pn}`
  if(kw.value!='')
    url+=`&keyword=${kw.value}`
  if(dept.value!='')
    url+=`&deptId=${dept.value}`

  const result = await fetchData(url,null);
  if(result.result){
    data.value = result.data
    loading.value=false
  }else{
    if(result.errMsg=='未登录')
      router.push('/login')
  }
}

// ... existing code ...

function handleCurrentChange (number)  {
  loadData(number)
}

function handleSelectionChange(selection) {
  selectedIds.value = selection.map(item => item.id)
}

function handleBatchDelete() {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请选择要删除的规则')
    return
  }

  ElMessageBox.confirm(
      `确认删除选中的 ${selectedIds.value.length} 条规则吗?`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  )
      .then(() => {
        postReq("/rule/batchDel", selectedIds.value).then(resp => {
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

function handleExport() {
  const token = localStorage.getItem("token")
  if (selectedIds.value.length > 0) {
    const ids = selectedIds.value.join(',')
    window.location.href = `${baseURL}/rule/export?ids=${ids}&token=${token}`
  } else {
    window.location.href = `${baseURL}/rule/export?token=${token}`
  }
}

function handleImportSuccess(response) {
  console.log('===== 导入成功回调 =====')
  console.log('完整response:', JSON.stringify(response))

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

// ... existing code ...

function showEdit(item){
  editDialogVisible.value=true
  editform.value=item
}

// ... existing code ...

function  closeDialog(){
  editform.value={
    "id": "",
    "ruleName": "",
    "deptID": "",
    "userID": "",
    "week": "00000000000000",
    "num": ""
  }
}

// ... existing code ...

function editSave(){
  postReq("/rule/update",editform.value).then(resp=>{
    if(resp.data.result){
      editDialogVisible.value=false
      loadData(data.value.current)
      ElMessageBox.alert('修改成功', '提示',{})
    }else{
      if(resp.data.errMsg=='未登录')
        router.push('/login')
      ElMessageBox.alert(resp.data.errMsg, '提示',{})
    }

  })
}

// ... existing code ...

function save(){
  postReq("/rule/add",editform.value).then(resp=>{
    if(resp.data.result){
      addDialogVisible.value=false
      ElMessageBox.alert('新增成功', '提示',{})

    }else{
      if(resp.data.errMsg=='未登录')
        router.push('/login')
      ElMessageBox.alert(resp.data.errMsg, '提示',{})
    }
  })
}

function del(id){
  ElMessageBox.confirm(
      '确认是否删除?','Warning',
      {
        confirmButtonText: 'OK',
        cancelButtonText: 'Cancel',
        type: 'warning',
      }
  )
      .then(() => {
        var formData = new FormData();
        formData.append("id", id);
        postReq("/rule/del",formData).then(resp=>{
          if(resp.data.result){
            loadData(data.value.current)
            ElMessageBox.alert('删除成功', '提示',{})

          }else{
            if(resp.data.errMsg=='未登录')
              router.push('/login')
            ElMessageBox.alert(resp.data.errMsg, '提示',{})
          }
        })
      })
}

</script>

<style>
</style>
