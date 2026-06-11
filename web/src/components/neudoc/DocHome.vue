<template>
<el-container>
	<el-aside  v-show="isShowMenu"  width="250px">
		<el-row>
			<el-col :span="12" style="text-align: left">
			  <el-tag size="mini" style="width: 100%;">患者选择：</el-tag>
			</el-col>
			<el-col :span="12" style="text-align: right">
				<el-button type="primary" :icon="Refresh" size="small"  
					style="margin-right: 5px" @click="refreshData"></el-button>
			</el-col>
		</el-row>
		<!--挂号信息 start -->
		<el-row>
			<el-col :span="24" >
				<el-input v-model="kw" placeholder="请输入内容" class="input-with-select" @keyup.enter="searchPatient">
					<template #prepend>患者名:</template>
					<template #append><el-button :icon="Search" @click="searchPatient" /></template>
				</el-input>	
			</el-col>
		</el-row>
		<!--挂号信息 end -->
		
		<!-- 本人/科室切换 -->
		<el-row style="margin-top: 10px;">
			<el-col :span="24">
				<el-radio-group v-model="patientViewMode" size="small" @change="onViewModeChange">
					<el-radio-button label="self">本人</el-radio-button>
					<el-radio-button label="dept">科室</el-radio-button>
				</el-radio-group>
			</el-col>
		</el-row>

		<!-- 未诊患者列表 start -->
		<el-row>
			<el-col :span="24" style="margin-top: 20px;">
				<el-tag size="mini" style="width: 100%">未诊患者：</el-tag>
				<el-table :data="filteredPendingList" style="width:100%;"
					v-loading="loading" @row-click="handleRowClick"
					highlight-current-row ref="pendingTableRef">
					<el-table-column prop="caseNumber" label="病历号" align="center"/>
					<el-table-column prop="realName" label="姓名"  align="center" />
					<el-table-column prop="gender" label="性别"   width="70" align="center">
						<template #default="scope">
							{{scope.row.gender==71?"男":"女"}}
						</template>
					</el-table-column>
					<el-table-column prop="age" label="年龄"   align="center"/>
				</el-table> 
			</el-col>
		</el-row>
		<!-- 未诊患者列表 end -->
		
		<!-- 已诊患者列表 start -->
		<el-row>
			<el-col :span="24" style="margin-top: 20px;">
				<el-tag size="mini" style="width: 100%">已诊患者：</el-tag>
				<el-table :data="filteredCompletedList" style="width:100%;"
					v-loading="loading2" @row-click="handleCompletedRowClick"
					highlight-current-row>
					<el-table-column prop="caseNumber" label="病历号" align="center"/>
					<el-table-column prop="realName" label="姓名"  align="center" />
					<el-table-column prop="gender" label="性别"   width="70" align="center">
						<template #default="scope">
							{{scope.row.gender==71?"男":"女"}}
						</template>
					</el-table-column>
					<el-table-column prop="age" label="年龄"   align="center"/>
				</el-table> 
			</el-col>
		</el-row>
		<!-- 已诊患者列表 end -->
		
	</el-aside>
	<el-main style="padding-top: 0px;">
		<el-row>
			<el-button type="primary" plain @click="isShowMenu=!isShowMenu" :span="2" size="small">
			    {{isShowMenu?"隐藏患者栏":"显示患者栏"}}
			</el-button>
			<el-tag :span="20" style="margin-left: 20px; margin-right: 20px;">
				{{patientInfo}}
			</el-tag>
			<el-button type="primary" size="small" v-if="selectedPatient && selectedPatient.visitState == 1" :span="2" @click="completeVisit">
				诊毕
			</el-button>
			<el-button type="info" size="small" v-if="selectedPatient" :span="2" @click="showHistory">
				历史病历
			</el-button>
		</el-row>
		<el-row>
			<el-tabs v-model="activeName" type="card" class="demo-tabs"
			     @tab-click="handleClick">
			    <el-tab-pane label="病历首页" name="first">
					<Doc01 :registID="selectedPatient?.id" :isSaved="isSaved" ref="doc01Ref" @submitted="onRecordSubmitted"/>
				</el-tab-pane>
			    <el-tab-pane label="检查申请" name="second">
					<CheckApply :registID="selectedPatient?.id" />
				</el-tab-pane>
			    <el-tab-pane label="检验申请" name="third">
					<InspectApply :registID="selectedPatient?.id" />
				</el-tab-pane>
				<el-tab-pane label="门诊确诊" name="fourth">
					<DiagnosisConfirm :registID="selectedPatient?.id" :patientName="selectedPatient?.realName" :caseNumber="selectedPatient?.caseNumber" />
				</el-tab-pane>
				<el-tab-pane label="处置申请" name="fifth">
					<DisposeApply :registID="selectedPatient?.id" />
				</el-tab-pane>
				<el-tab-pane label="成药处方" name="sixth">
					<Prescription :registID="selectedPatient?.id" />
				</el-tab-pane>
				<el-tab-pane label="草药处方" name="herbal">
					<HerbalPrescription :registID="selectedPatient?.id" />
				</el-tab-pane>
				<el-tab-pane label="费用查询" name="seventh">
					<CostQuery :registID="selectedPatient?.id" />
				</el-tab-pane>
				<el-tab-pane label="医技模板" name="techTemplate">
					<TechTemplate />
				</el-tab-pane>
				<el-tab-pane label="西药模板" name="drugsTemplate">
					<DrugsTemplateManage />
				</el-tab-pane>
				<el-tab-pane label="中药模板" name="herbalTemplate">
					<HerbalTemplateManage />
				</el-tab-pane>
				<el-tab-pane label="工作量统计" name="workload">
					<Workload />
				</el-tab-pane>
			</el-tabs>
		</el-row>
	</el-main>
</el-container>

<!-- 历史病历弹窗 -->
<el-dialog title="历史看诊记录" v-model="historyVisible" width="80%">
	<HistoryRecord :registID="selectedPatient?.id" :caseNumber="selectedPatient?.caseNumber" :patientName="selectedPatient?.realName" />
	<div style="text-align: right; margin-top: 10px;">
		<el-button @click="historyVisible = false">关闭</el-button>
	</div>
</el-dialog>
</template>

<script setup>
import Doc01 from '../neudoc/his/Doc01.vue'
import Prescription from '../neudoc/his/Prescription.vue'
import CostQuery from '../neudoc/his/CostQuery.vue'
import CheckApply from '../neudoc/his/CheckApply.vue'
import InspectApply from '../neudoc/his/InspectApply.vue'
import DiagnosisConfirm from '../neudoc/his/DiagnosisConfirm.vue'
import DisposeApply from '../neudoc/his/DisposeApply.vue'
import HerbalPrescription from '../neudoc/his/HerbalPrescription.vue'
import TechTemplate from '../neudoc/his/TechTemplate.vue'
import DrugsTemplateManage from '../neudoc/his/DrugsTemplateManage.vue'
import HerbalTemplateManage from '../neudoc/his/HerbalTemplateManage.vue'
import Workload from '../neudoc/his/Workload.vue'
import HistoryRecord from '../neudoc/his/HistoryRecord.vue'

import { ref, computed, onMounted, watch } from 'vue'
import { fetchData, postReq } from '../../utils/api'
import router from '../../router';
import { formatDate } from '../../utils/utils.js'
import { Search, Refresh } from '@element-plus/icons-vue'	
import { useUserStore } from '../../store/user.js'
import { ElMessageBox, ElMessage } from 'element-plus'

//获取用户仓库对象
const userStore = useUserStore()

//data start
const loading = ref(false)
const loading2 = ref(false)
const data = ref({ records: [] })
const data2 = ref({ records: [] })
//搜索框
const kw = ref('')
//是否显示患者列表
const isShowMenu = ref(true)
//看诊人信息
const patientInfo = ref('')
//选中的患者
const selectedPatient = ref(null)
//是否已保存
const isSaved = ref(false)
//病历子组件引用
const doc01Ref = ref(null)
//待诊表格引用
const pendingTableRef = ref(null)
//患者列表视图模式 self=本人 dept=科室
const patientViewMode = ref('self')
//历史病历弹窗
const historyVisible = ref(false)

// 过滤已退号的患者（visitState != 4）
const filteredPendingList = computed(() => {
	const records = data.value.records || []
	return records.filter(r => r.visitState !== 4)
})

const filteredCompletedList = computed(() => {
	const records = data2.value.records || []
	return records.filter(r => r.visitState !== 4)
})

onMounted(async () => {
  loadData(1)
  loadData2(1)
});

//加载当天未就诊患者数据
async function loadData(pn){
	loading.value = true
	var date = formatDate(new Date())
	let url = `/register/page?count=100&pn=${pn}&state=1&regDate=${date}`
	url += `&deptId=${userStore.getUserInfo.value.deptID}`
	if(patientViewMode.value === 'self'){
		url += `&docId=${userStore.getUserInfo.value.id}`
	}
	if(kw.value != '')
		url += `&keyword=${kw.value}`

	const result = await fetchData(url, null);
	if(result && result.result){
		data.value = result.data
		loading.value = false
	}else{
		loading.value = false
		if(result && result.errMsg === '未登录')
			router.push('/login')		
	}	
}

//加载当天已就诊患者数据
async function loadData2(pn){
	loading2.value = true
	var date = formatDate(new Date())
	let url = `/register/page?count=100&pn=${pn}&state=2&regDate=${date}`
	url += `&deptId=${userStore.getUserInfo.value.deptID}`
	if(patientViewMode.value === 'self'){
		url += `&docId=${userStore.getUserInfo.value.id}`
	}
	if(kw.value != '')
		url += `&keyword=${kw.value}`

	const result = await fetchData(url, null);
	if(result && result.result){
		data2.value = result.data
		loading2.value = false
	}else{
		loading2.value = false
		if(result && result.errMsg === '未登录')
			router.push('/login')		
	}	
}

//切换本人/科室视图
function onViewModeChange(){
	loadData(1)
	loadData2(1)
	selectedPatient.value = null
	patientInfo.value = ''
}

//显示历史病历
function showHistory(){
	if(!selectedPatient.value){
		ElMessage.warning('请先选择患者')
		return
	}
	historyVisible.value = true
}

//搜索患者
function searchPatient(){
	loadData(1)
	loadData2(1)
}

//刷新数据
function refreshData(){
	kw.value = ''
	loadData(1)
	loadData2(1)
}

const activeName = ref('first')
//门诊tab切换 
const handleClick = () => {
}

//点击未诊患者行
const handleRowClick = (row) => {
	selectedPatient.value = row
	isSaved.value = false
	patientInfo.value = `患者姓名：${row.realName}    病历号：${row.caseNumber}    年龄：${row.age}    性别：${row.gender==71?"男":"女"}`
}

//点击已诊患者行
const handleCompletedRowClick = (row) => {
	selectedPatient.value = row
	isSaved.value = true  // 已诊患者病历只读
	patientInfo.value = `患者姓名：${row.realName}    病历号：${row.caseNumber}    年龄：${row.age}    性别：${row.gender==71?"男":"女"}`
}

//病历提交后回调：刷新患者列表，将患者从待诊移到已诊
function onRecordSubmitted(){
	loadData(1)
	loadData2(1)
	selectedPatient.value = null
	patientInfo.value = ''
	isSaved.value = true
}

//诊毕
async function completeVisit(){
	if(!selectedPatient.value){
		ElMessage.warning('请先选择待诊患者')
		return
	}
	if(selectedPatient.value.visitState == 2){
		ElMessage.warning('该患者已完成看诊')
		return
	}
	
	ElMessageBox.confirm('确认诊毕？诊毕后将更新患者状态为已看诊，且不可退号', '提示', {
		confirmButtonText: '确定',
		cancelButtonText: '取消',
		type: 'warning'
	}).then(async () => {
		try {
			const resp = await postReq('/register/complete/' + selectedPatient.value.id, null)
			if(resp.data.result){
				ElMessage.success('诊毕成功，患者状态已更新为已看诊')
				// 刷新列表
				loadData(1)
				loadData2(1)
				// 重置选中状态
				selectedPatient.value = null
				patientInfo.value = ''
				isSaved.value = true
			} else {
				ElMessageBox.alert(resp.data.errMsg || '诊毕失败', '提示', {})
			}
		} catch(err) {
			console.error('诊毕请求失败:', err)
			ElMessageBox.alert('诊毕请求失败，请检查网络或登录状态', '提示', {})
		}
	}).catch(() => {})
}

</script>

<style>
</style>
