<template>
  <!-- 搜索栏 start -->
  <el-row>
    <el-col :span="3"  style="padding-right: 20px;">
      <el-select v-model="dept" class="m-2" filterable
                 clearable @clear="loadData(1)"
                 placeholder="所属科室"  @change="loadData(1)" >
        <el-option
            v-for="item in depts"
            :key="item.id"
            :label="item.deptCode+item.deptName"
            :value="item.id"/>
      </el-select>
    </el-col>
    <el-col :span="8"  style="padding-right: 20px;">
      <el-date-picker
          v-model="sdate"
          type="daterange"
          range-separator="To"
          start-placeholder="Start date"
          end-placeholder="End date"
          :size="size"
          format="YYYY/MM/DD"
          value-format="YYYY-MM-DD"/>
    </el-col>
    <el-col :span="4" style="padding-right: 20px;">
      <el-input v-model.trim="kw"
                placeholder="请输入姓名或排班名" class="w-100 m-2"/>
    </el-col>
    <el-col :span="2">
      <el-button type="primary" @click="loadData(1)" >查询</el-button>
    </el-col>
    <el-col :span="2">
      <el-button type="danger" @click="handleBatchDelete">批量删除</el-button>
    </el-col>
    <el-col :span="2">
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
    <el-col :span="3">
      <el-button type="danger" @click="addDialogVisible=true">新增排班计划</el-button>
    </el-col>
  </el-row>
  <div style="margin-top: 40px;"></div>
  <!-- 搜索栏 end -->
  <!-- 表格栏 start -->
  <el-row class="m-2">
    <el-col :span="24">
      <el-table ref="tableRef" :data="data.records" style="width:100%;"
                v-loading="loading" @selection-change="handleTableSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column fixed prop="id" label="序号" width="80"  align="center" />
        <el-table-column prop="schedDate" label="日期"  align="center" />
        <el-table-column prop="deptName" label="所属科室" align="center"/>
        <el-table-column prop="realName" label="姓名" align="center"/>
        <el-table-column prop="noon" label="午别"  align="center" />
        <el-table-column prop="registName" label="挂号级别"  align="center" />
        <el-table-column prop="registQuota" label="挂号限额"  align="center" />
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




  <!-- 新增常数据项对话框 start -->
  <el-dialog v-model="addDialogVisible" title="新增" @close="closeDialog">
    <el-form :model="plans" :rules="rules" label-width="100">
      <el-form-item label="所属科室"  prop="deptID">
        <el-select v-model="plans.deptId" class="m-2" filterable
                   clearable placeholder="所属科室"  @change="loadRules(1)"  >
          <el-option
              v-for="item in depts"
              :key="item.id"
              :label="item.deptCode+item.deptName"
              :value="item.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="排班规则"  prop="">
        <el-table :data="rules" style="width:100%;"  v-loading="loading"
                  @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="50"  align="left"/>
          <el-table-column prop="ruleName" label="规则名称"  align="center" />
          <el-table-column prop="deptName" label="所属科室" align="center"/>
          <el-table-column prop="realName" label="姓名" align="center"/>
          <el-table-column prop="week" label="规则" width="150"  align="center" />
        </el-table>
      </el-form-item>
      <el-form-item label="日期"  prop="newDate">
        <el-date-picker v-model="plans.ndate"
                        type="daterange"
                        range-separator="To"
                        start-placeholder="Start date"
                        end-placeholder="End date"
                        :size="size"
                        format="YYYY/MM/DD"
                        value-format="YYYY-MM-DD"/>
      </el-form-item>
    </el-form>
    <template #footer>
	      <span class="dialog-footer">
	        <el-button @click="addDialogVisible = false">取消</el-button>
	        <el-button type="primary" :disabled="plans.ruleSelection.length==0" @click="save">
	          新增排班计划
	        </el-button>
	      </span>
    </template>
  </el-dialog>
  <!-- 新增常数据类别对话框  end-->
</template>

<script setup>
import { ref,onMounted,watchEffect,computed } from 'vue'
import { fetchData,postReq } from '../../utils/api'
import { ElMessageBox,ElMessage } from 'element-plus'
import {nextDay,isBefore,getDay,formatDate} from '../../utils/utils'
import router from '../../router';

// ... existing code ...

const loading=ref(false)
const data = ref({})
const depts=ref([])
const rules=ref([])
const kw=ref('')
const dept=ref('')
const sdate=ref(["",""])
const ps=ref(10)
const pageSizes=[10,20,30,50]
const tableRef = ref(null)
const selectedIds = ref([])

// ... existing code ...

const addDialogVisible = ref(false)
const plans=ref({
  deptId:"",
  start:"",
  end:"",
  ndate:["",""],
  ruleSelection:[]
})
const schedulings=ref([])

const baseURL = 'http://localhost:8080'
const importUrl = baseURL + '/scheduling/import'
const uploadHeaders = computed(() => ({
  'token': localStorage.getItem("token")
}))

// ... existing code ...

function save(){
  var next=new Date(plans.value.ndate[0])
  var end=new Date(plans.value.ndate[1])

  plans.value.ruleSelection.forEach((item,index)=>{
    var next=new Date(plans.value.ndate[0])
    var end=new Date(plans.value.ndate[1])
    while(isBefore(next,end)){
      var day=getDay(next)
      if(item.week[(day-1)*2]==1){
        schedulings.value.push({
          id:0,
          schedDate:formatDate(next),
          deptID:plans.value.deptId,
          ruleID:item.id,
          userID:item.userID,
          noon:"上午"
        })
      }
      if(item.week[(day-1)*2+1]==1){
        schedulings.value.push({
          id:0,
          schedDate:formatDate(next),
          deptID:plans.value.deptId,
          ruleID:item.id,
          userID:item.userID,
          noon:"下午"
        })
      }
      next=new Date(nextDay(next))
    }
  })
  postReq("/scheduling/add",schedulings.value).then(resp=>{
    if(resp.data.result){
      addDialogVisible.value=false
      loadData(data.value.current)
      ElMessageBox.alert('添加成功', '提示',{})

    }else{
      if(resp.data.errMsg=='未登录')
        router.push('/login')

      ElMessageBox.alert(resp.data.errMsg, '提示',{})
    }

  })
}

// ... existing code ...

onMounted(async() => {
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

// ... existing code ...

async function loadData(pn){
  loading.value=true
  let url=`/scheduling/page?count=${ps.value}&pn=${pn}`
  if(kw.value!='')
    url+=`&keyword=${kw.value}`

  if(dept.value!='')
    url+=`&deptId=${dept.value}`

  if(sdate.value[0]!=''&&sdate.value[1]!='')
    url+=`&start=${sdate.value[0]}&end=${sdate.value[1]}`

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

async function loadRules(){
  loading.value=true
  let url=`/rule/page?count=1000&pn=1`
  if(plans.value.deptId!='')
    url+=`&deptId=${plans.value.deptId}`

  const result = await fetchData(url,null);
  if(result.result){
    rules.value=result.data.records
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

function handleTableSelectionChange(val){
  selectedIds.value = val.map(item => item.id)
}

function handleBatchDelete() {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请选择要删除的排班')
    return
  }

  ElMessageBox.confirm(
      `确认删除选中的 ${selectedIds.value.length} 条排班吗?`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  )
      .then(() => {
        postReq("/scheduling/batchDel", selectedIds.value).then(resp => {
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
    window.location.href = `${baseURL}/scheduling/export?ids=${ids}&token=${token}`
  } else {
    window.location.href = `${baseURL}/scheduling/export?token=${token}`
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

function handleSelectionChange(val){
  plans.value.ruleSelection=val
}

</script>

<style>

</style>
