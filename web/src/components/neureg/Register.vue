<template>
  <!-- 搜索栏 start -->
  <el-row>
    <el-col :span="6" style="padding-right: 20px;">
      <el-input v-model.trim="kw"
                placeholder="请输入姓名或身份证号码" class="w-100 m-2"/>
    </el-col>
    <el-col :span="2" class="m-2">
      <el-button type="primary" @click="loadData(1)" >查询</el-button>
    </el-col>
    <el-col :span="4"></el-col>

    <el-col :span="6"  style="padding-right: 20px;">
      <el-select v-model="dept" class="m-2" filterable clearable placeholder="科室" @change="loadUserData(1)" >
        <el-option v-for="item in depts"
                   :key="item.id"
                   :label="item.deptCode+item.deptName"
                   :value="item.id"/>
      </el-select>
    </el-col>
    <el-col :span="6">
      <el-select v-model="user" class="m-2" filterable clearable
                 placeholder="医生"  @change="loadSchedulingData(1)" >
        <el-option v-for="item in users"
                   :key="item.id"
                   :label="item.realName"
                   :value="item.id"/>
      </el-select>
    </el-col>
  </el-row>
  <div style="margin-top: 10px;"></div>
  <el-row>
    <el-col :span="4"></el-col>
    <el-col :span="4"></el-col>
    <el-col :span="4"></el-col>
    <el-col :span="6">
      <el-select v-model="regLevel" class="m-2" filterable clearable
                 placeholder="挂号级别"  @change="loadSchedulingData(1)" >
        <el-option v-for="item in regLevels.records"
                   :key="item.id"
                   :label="item.registCode+item.registName"
                   :value="item.id"/>
      </el-select>
    </el-col>
    <el-col :span="4"></el-col>
    <el-col :span="2">
      <el-button type="danger" @click="save">现场挂号</el-button>
    </el-col>
  </el-row>
  <div style="margin-top: 40px;"></div>
  <!-- 搜索栏 end -->

  <!-- 表格栏 start -->
  <el-row class="m-2">
    <el-col :span="24">
      <el-table ref="multipleTableRef" :data="data.records" style="width:100%;"
                @select="handleSelectionReg"
                @selection-change="handleSelectionChangeReg"
                v-loading="loading">
        <el-table-column type="selection" width="30"  align="left"/>
        <el-table-column type="expand">
          <template #default="scope">
            <div m="4" style="padding-left: 50px;">
              <p m="t-0 b-2">关联用户: {{ scope.row.customerName }}</p>
              <p m="t-0 b-2">关&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;系: {{ scope.row.relationshipName }}</p>
              <p m="t-0 b-2">家庭地址: {{ scope.row.addr }}</p>
              <p m="t-0 b-2">注册时间: {{ scope.row.createdate }}</p>
              <p m="t-0 b-2">注册渠道: {{ scope.row.channelName }}</p>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="id" label="序号" width="55" align="center" />
        <el-table-column prop="realname" label="姓名"  width="65" align="center"  />
        <el-table-column prop="gender" label="性别" width="55"  align="center">
          <template #default="scope">
            {{scope.row.gender==71?"男":"女"}}
          </template>
        </el-table-column>
        <el-table-column prop="idnumber" label="身份证"  align="center" />
        <el-table-column prop="birthdate" label="出生日期"  align="center" />
        <el-table-column prop="phone" label="手机号"  align="center" />
        <el-table-column prop="cardtypeName" label="卡类型"  align="center" />
      </el-table>
    </el-col>
  </el-row>
  <div style="margin-top: 40px;"></div>
  <el-row class="m-2">
    <el-col :span="24">
      <el-table ref="multipleTableRef2" :data="plans.records" style="width:100%;"
                v-loading="loading2"
                @select="handleSelectionDoc"
                @selection-change="handleSelectionChangeDoc" >
        <el-table-column type="selection" width="55"  align="left"/>
        <el-table-column prop="realName" label="姓名"  align="center"  />
        <el-table-column prop="schedDate" label="日期" align="center"/>
        <el-table-column prop="noon" label="午别"  align="center" />
        <el-table-column prop="registName" label="号别"  align="center"/>
        <el-table-column prop="registFee" label="挂号费" align="center" />
        <el-table-column prop="regNum" label="余号"  align="center">
          <template #default="scope">
            {{scope.row.registQuota-scope.row.regNum}}
          </template>
        </el-table-column>
      </el-table>
    </el-col>
  </el-row>
  <!-- 表格栏 end -->
  <div style="margin-top: 20px;"></div>

  <!-- 挂号信息表单 start -->
  <el-divider content-position="left">挂号信息</el-divider>
  <el-form :model="regForm" :rules="regRules" ref="regFormRef" label-width="100px" size="small">
    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item label="病历号：" prop="caseNumber">
          <el-input v-model="regForm.caseNumber" placeholder="自动生成" readonly/>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="姓 名：" prop="realName">
          <el-input v-model="regForm.realName" placeholder="请选择就诊卡" disabled/>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="性 别：" prop="gender">
          <el-select v-model="regForm.gender" placeholder="请选择" disabled>
            <el-option label="男" :value="71"/>
            <el-option label="女" :value="72"/>
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item label="出生日期：" prop="birthDate">
          <el-date-picker v-model="regForm.birthDate" type="date" placeholder="选择日期" disabled style="width: 100%;"/>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="身份证号：" prop="idNumber">
          <el-input v-model="regForm.idNumber" placeholder="在此输入身份证号" disabled/>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="家庭住址：" prop="address">
          <el-input v-model="regForm.address" placeholder="在此输入家庭住址"/>
        </el-form-item>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item label="结算类别：" prop="settleCategory">
          <el-select v-model="regForm.settleCategory" placeholder="请选择" @change="handleSettleChange">
            <el-option v-for="item in settleCategories" :key="item.id" :label="item.settleName" :value="item.id"/>
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="看诊日期：" prop="visitDate">
          <el-date-picker v-model="regForm.visitDate" type="date" placeholder="选择日期" disabled style="width: 100%;"/>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="午别：" prop="noon">
          <el-select v-model="regForm.noon" placeholder="请选择" disabled>
            <el-option label="上午" value="上午"/>
            <el-option label="下午" value="下午"/>
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item label="号 别：" prop="registLevel">
          <el-select v-model="regForm.registLevel" placeholder="请选择" disabled>
            <el-option v-for="item in regLevels.records" :key="item.id" :label="item.registName" :value="item.id"/>
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="看诊医生：" prop="doctor">
          <el-select v-model="regForm.doctor" placeholder="请选择" disabled>
            <el-option v-for="item in users" :key="item.id" :label="item.realName" :value="item.id"/>
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="挂号科室：" prop="department">
          <el-select v-model="regForm.department" placeholder="请选择" disabled>
            <el-option v-for="item in depts" :key="item.id" :label="item.deptName" :value="item.id"/>
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item label="应收金额：" prop="fee">
          <el-input-number v-model="regForm.fee" :min="0" :precision="2" disabled style="width: 100%;"/>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="收费方式：" prop="payMethod">
          <el-select v-model="regForm.payMethod" placeholder="请选择">
            <el-option label="现金" value="现金"/>
            <el-option label="微信" value="微信"/>
            <el-option label="支付宝" value="支付宝"/>
            <el-option label="银行卡" value="银行卡"/>
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="病历本：">
          <el-checkbox v-model="regForm.needBook">需要病历本</el-checkbox>
        </el-form-item>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item label="初始号额：" prop="initialNum">
          <el-input-number v-model="regForm.initialNum" :min="0" disabled style="width: 100%;"/>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="已用号额：" prop="usedNum">
          <el-input-number v-model="regForm.usedNum" :min="0" disabled style="width: 100%;"/>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item label="年 龄：" prop="age">
          <el-input v-model="regForm.age" placeholder="自动计算" disabled>
            <template #append>岁</template>
          </el-input>
        </el-form-item>
      </el-col>
    </el-row>
  </el-form>
  <!-- 挂号信息表单 end -->


  <!--常数据项  start  -->
  <!--常数据项  end  -->
</template>

<script setup>
import { ref,onMounted, watch } from 'vue'
import { fetchData,postReq } from '../../utils/api'
import { ElMessageBox,ElMessage,ElTable } from 'element-plus'
import { formatDate,getAge,getTimeRange } from '../../utils/utils.js'
import router from '../../router';
//导入用户仓库
import { useUserStore } from '../../store/user.js'
//获取用户仓库对象
const userStore=useUserStore()
//data start
const loading=ref(false)
const loading2=ref(false)
//就诊卡集合
const data = ref({})
const multipleTableRef = ref()
//排班计划
const plans=ref({})
const multipleTableRef2 = ref()
//挂号级别集合
const regLevels=ref({})
//科室集合
const depts=ref({})
//医生集合
const users=ref({})
//结算类别集合
const settleCategories=ref([])
//搜索框
//用户搜索框值
const kw=ref('')
//选中科室
const dept=ref('')
//选中医生
const user=ref('')
//选中挂号级别
const regLevel=ref('')
//每页行数
const ps=ref(10)
const pageSizes=[10,20,30,50]

//挂号人
const reg=([])
//被医生
const doc=([])
//无排班手动挂号模式
const manualMode=ref(false)

//编辑框是否显示
const addDialogVisible = ref(false)
const editDialogVisible = ref(false)

//挂号表单
const regFormRef = ref(null)
const regForm = ref({
  caseNumber: '',
  realName: '',
  gender: null,
  birthDate: '',
  idNumber: '',
  address: '',
  settleCategory: null,
  visitDate: '',
  noon: '',
  registLevel: null,
  doctor: null,
  department: null,
  fee: 0,
  baseFee: 0, // 基础挂号费（不含病历本）
  payMethod: '现金',
  needBook: false,
  initialNum: 0,
  usedNum: 0,
  age: ''
})

//表单验证规则
const regRules = {
  caseNumber: [{ required: false, message: '病历号不能为空', trigger: 'blur' }],
  realName: [{ required: true, message: '姓名不能为空', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  birthDate: [{ required: true, message: '请选择出生日期', trigger: 'change' }],
  settleCategory: [{ required: true, message: '请选择结算类别', trigger: 'change' }],
  visitDate: [{ required: true, message: '请选择看诊日期', trigger: 'change' }],
  noon: [{ required: true, message: '请选择午别', trigger: 'change' }],
  registLevel: [{ required: true, message: '请选择号别', trigger: 'change' }],
  doctor: [{ required: true, message: '请选择看诊医生', trigger: 'change' }],
  department: [{ required: true, message: '请选择挂号科室', trigger: 'change' }],
  fee: [{ required: true, message: '应收金额不能为空', trigger: 'blur' }],
  payMethod: [{ required: true, message: '请选择收费方式', trigger: 'change' }]
}

//data end


onMounted(async () => {
  loadDeptData(1)
  loadRegLevelData();
  loadSettleCategories();

});

//加载数据
async function loadData(pn){
  loading.value=true
  let url=`/medicalcard/page?count=${ps.value}&pn=${pn}`
  if(kw!='')
    url+=`&keyword=${kw.value}`

  const result = await fetchData(url,null);
  if(result.result){
    data.value = result.data
    loading.value=false
  }else{
    if(result.errMsg=='未登录')
      router.push('/login')
  }
}


//加载挂号级别数据
async function loadRegLevelData(){
  let url=`/registlevel/page?count=100&pn=1`
  const result = await fetchData(url,null);
  if(result.result){
    regLevels.value = result.data
  }else{
    if(result.errMsg=='未登录')
      router.push('/login')
  }
}

//加载科室数据
async function loadDeptData(){
  let url=`/department/page?&count=200&pn=1`
  const result = await fetchData(url,null);
  if(result.result){
    depts.value=result.data.records
  }else{
    if(result.errMsg=='未登录')
      router.push('/login')
  }
}

//加载科室医生数据
async function loadUserData(){
  let url=`/user/page?&dept=${dept.value}&userType=172&count=200&pn=1`
  const result = await fetchData(url,null);
  if(result.result){
    users.value=result.data.records
  }else{
    if(result.errMsg=='未登录')
      router.push('/login')
  }
}

async function loadSchedulingData(pn){
  loading2.value=true
  var date=new Date()
  var sdate=formatDate(date)

  // 根据号别切换诊费预览
  if (regLevel.value && regLevels.value && regLevels.value.records) {
    const level = regLevels.value.records.find(item => item.id === regLevel.value)
    if (level) {
      const baseFee = level.registFee || 0
      regForm.value.baseFee = baseFee
      regForm.value.fee = baseFee + (regForm.value.needBook ? 1 : 0)
    }
  } else if (!regLevel.value) {
    regForm.value.baseFee = 0
    regForm.value.fee = 0
  }

  let url=`/scheduling/page?count=100&pn=${pn}&start=${sdate}&end=${sdate}`
  if(user.value!='')
    url+=`&userId=${user.value}`
  if(regLevel.value!='')
    url+=`&regLevel=${regLevel.value}`
  if(dept.value!='')
    url+=`&deptId=${dept.value}`
  const result = await fetchData(url,null);
  if(result.result){
    plans.value = result.data
    loading2.value=false
    manualMode.value = false

    // 如果排班为空，但顶部已选了医生/科室/号别，启用无排班挂号模式
    if ((!plans.value.records || plans.value.records.length === 0) && user.value && dept.value && regLevel.value) {
      manualMode.value = true
      const now = new Date()
      const noonStr = now.getHours() > 12 ? '下午' : '上午'
      const selectedLevel = regLevels.value.records ? regLevels.value.records.find(item => item.id === regLevel.value) : null
      const selectedUser = users.value ? users.value.find(u => u.id === user.value) : null

      // 自动填充表单
      regForm.value.visitDate = now
      regForm.value.noon = noonStr
      regForm.value.registLevel = regLevel.value
      regForm.value.doctor = user.value
      regForm.value.department = dept.value
      regForm.value.fee = selectedLevel ? (selectedLevel.registFee || 0) + (regForm.value.needBook ? 1 : 0) : 0
      regForm.value.baseFee = selectedLevel ? selectedLevel.registFee : 0
      regForm.value.initialNum = selectedLevel ? selectedLevel.registQuota : 0
      regForm.value.usedNum = 0

      // 构造虚拟排班记录用于提交
      doc.value = [{
        schedDate: sdate,
        noon: noonStr,
        deptID: dept.value,
        userID: user.value,
        registlevelId: regLevel.value,
        registFee: selectedLevel ? selectedLevel.registFee : 0,
        registQuota: selectedLevel ? selectedLevel.registQuota : 0,
        regNum: 0,
        realName: selectedUser ? selectedUser.realName : '',
        id: null
      }]

      ElMessage.warning('当前日期该医生暂无排班，已启用无排班挂号模式，可直接点击挂号')
    }
  }else{
    if(result.errMsg=='未登录')
      router.push('/login')
  }
}

//加载结算类别数据
async function loadSettleCategories(){
  let url=`/settlecategory/page?count=100&pn=1`
  const result = await fetchData(url,null);
  if(result.result){
    settleCategories.value = result.data.records || []
  }
}

//结算类别改变时触发
function handleSettleChange(val){
  // 可以根据结算类别调整费用等逻辑
  console.log('结算类别改变:', val)
}

//保存编辑内容
function save(){
  // console.log(reg.value[0].realname)
  if( reg.value==null || reg.value.length==0){
    ElMessageBox.alert('请选择挂号就诊卡', '提示',{})
    return;
  }
  if((doc.value==null || doc.value.length==0) && !manualMode.value){
    ElMessageBox.alert('请选择挂号信息', '提示',{})
    return;
  }

  // 验证表单
  regFormRef.value.validate((valid) => {
    if (!valid) {
      ElMessageBox.alert('请完善挂号信息', '提示',{})
      return false
    }

    console.log(reg.value)
    // var login=JSON.parse(sessionStorage.getItem("user"))
    var param={
      "register":{
        "medicalCardId":reg.value[0].id,
        "RealName":reg.value[0].realname,
        "age":getAge(reg.value[0].birthdate),
        "ageType":"岁",
        "visitDate":doc.value[0].schedDate,
        "noon":doc.value[0].noon,
        "deptID":doc.value[0].deptID,
        "userID":doc.value[0].userID,
        "registLeID":doc.value[0].registlevelId,
        "settleID":regForm.value.settleCategory,
        "isBook":regForm.value.needBook ? "是" : "否",
        "registerID":userStore.getUserInfo.value.id,
        "timeInterval":getTimeRange(),
        "channel":186
      },
      "scheduling":doc.value[0]
    }

    postReq("/register/add",param).then(resp=>{
      if(resp.data.result){
        // 从返回的Register对象中获取病历号
        const caseNumber = resp.data.data?.caseNumber || ''
        regForm.value.caseNumber = caseNumber
        ElMessageBox.alert('挂号成功！病历号：' + caseNumber, '提示',{}).then(() => {
          multipleTableRef.value.clearSelection()
          multipleTableRef2.value.clearSelection()
          loadSchedulingData(1);
          // 清空表单
          resetForm()
        })
      }else{
        if(resp.data.errMsg=='未登录')
          router.push('/login')
        else
          ElMessageBox.alert(resp.data.errMsg || '挂号失败', '提示',{})
      }
    }).catch(err => {
      console.error('挂号请求异常:', err)
      ElMessageBox.alert('挂号请求失败，请检查网络或后端服务', '提示',{})
    })
  })
}

//重置表单
function resetForm(){
  regForm.value = {
    caseNumber: '',
    realName: '',
    gender: null,
    birthDate: '',
    idNumber: '',
    address: '',
    settleCategory: null,
    visitDate: '',
    noon: '',
    registLevel: null,
    doctor: null,
    department: null,
    fee: 0,
    baseFee: 0,
    payMethod: '现金',
    needBook: false,
    initialNum: 0,
    usedNum: 0,
    age: ''
  }
  if(regFormRef.value){
    regFormRef.value.resetFields()
  }
  // 清除就诊卡选择
  if(multipleTableRef.value){
    multipleTableRef.value.clearSelection()
  }
  reg.value = []
}

//新增排班计划 选中
async function handleSelectionChangeReg(val){
  reg.value=[]
  reg.value=val
  console.log(multipleTableRef.value)
  // 自动填充患者信息到表单
  if(val && val.length > 0){
    const patient = val[0]
    regForm.value.realName = patient.realname || ''
    regForm.value.gender = patient.gender
    regForm.value.birthDate = patient.birthdate ? new Date(patient.birthdate) : ''
    regForm.value.idNumber = patient.idnumber || ''
    regForm.value.address = patient.addr || ''
    regForm.value.age = getAge(patient.birthdate)
    // 根据就诊卡查询病历号（老患者复用，新患者预生成）
    const caseResult = await fetchData(`/register/caseNumber/${patient.id}`, null)
    if (caseResult.result && caseResult.data) {
      regForm.value.caseNumber = caseResult.data
    }
    // 默认结算类别为自费（假设cardtype对应结算类别）
    regForm.value.settleCategory = null
  }
}
function handleSelectionReg(selection,row){
  multipleTableRef.value.clearSelection()
  if(selection.length==0) return
  multipleTableRef.value.toggleRowSelection(row,true);
}

function handleSelectionChangeDoc(val){
  doc.value=val
  manualMode.value = false
  // 自动填充医生、科室、时间等信息到表单
  if(val && val.length > 0){
    const schedule = val[0]
    regForm.value.visitDate = schedule.schedDate ? new Date(schedule.schedDate) : ''
    regForm.value.noon = schedule.noon || ''
    regForm.value.registLevel = schedule.registlevelId || null
    regForm.value.doctor = schedule.userID || null
    regForm.value.department = schedule.deptID || null
    regForm.value.fee = (schedule.registFee || 0) + (regForm.value.needBook ? 1 : 0)
    regForm.value.baseFee = schedule.registFee || 0
    regForm.value.initialNum = schedule.registQuota || 0
    regForm.value.usedNum = schedule.regNum || 0
  }
}

// 监听病历本勾选，自动加减1元
watch(() => regForm.value.needBook, (val) => {
  regForm.value.fee = regForm.value.baseFee + (val ? 1 : 0)
})

function handleSelectionDoc(selection,row){
  multipleTableRef2.value.clearSelection()
  if(selection.length==0) return
  multipleTableRef2.value.toggleRowSelection(row,true);
}


</script>

<style>
</style>
