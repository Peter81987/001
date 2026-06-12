<template>
<!-- 页面正文 -->
<el-main style="width:100%;background:#fff;height:800px;overflow-y: auto">
	<el-form ref="formRef" :model="medicalRecord" :rules="formRules" label-width="100px" label-position="left" size="small" >
		<el-row style="background-color: #EAF1F5;margin-top: -20px">
			<el-col :span="8" style="margin-top: 4px;"></el-col>
			<el-col :span="4" >
				<el-button type="text" size="small" @click="saveTemp" :disabled="isSaved">暂存</el-button>
			</el-col>
			<el-col :span="4" >
				<el-button type="text" size="small" @click="submit" :disabled="isSaved">提交</el-button>
			</el-col>
			<el-col :span="4" >
				<el-button type="text" size="small" @click="clearAll" :disabled="isSaved">清空所有</el-button>
			</el-col>
			<el-col :span="4" >
				<el-button type="text" size="small" @click="refreshData">刷新</el-button>
			</el-col>
		</el-row>
		<el-row>
			<el-col :span="24" align="left" >
				<el-tag>病史内容：</el-tag>
			</el-col>
		</el-row>

		<el-form-item label="主诉" prop="readme">
			<el-input type="textarea" :rows="1" v-model="medicalRecord.readme" 
				:disabled="isSaved" placeholder="请输入主诉"></el-input>
		</el-form-item>
		<el-form-item label="现病史" prop="present">
			<el-input type="textarea" :rows="2" v-model="medicalRecord.present" 
				:disabled="isSaved" placeholder="请输入现病史"></el-input>
		</el-form-item>
		<el-form-item label="现病治疗情况" prop="presentTreat">
			<el-input type="textarea" :rows="2" v-model="medicalRecord.presentTreat" 
				:disabled="isSaved" placeholder="请输入现病治疗情况"></el-input>
		</el-form-item>
		<el-form-item label="既往史" prop="history">
			<el-input type="textarea" :rows="2" v-model="medicalRecord.history" 
				:disabled="isSaved" placeholder="请输入既往史"></el-input>
		</el-form-item>
		<el-form-item label="过敏史" prop="allergy">
			<el-input type="textarea" :rows="2" v-model="medicalRecord.allergy" 
				:disabled="isSaved" placeholder="请输入过敏史"></el-input>
		</el-form-item>
		<el-form-item label="体格检查" prop="physique">
			<el-input type="textarea" :rows="2" v-model="medicalRecord.physique" 
				:disabled="isSaved" placeholder="请输入体格检查"></el-input>
		</el-form-item>
		<el-form-item label="检查建议" prop="proposal">
			<el-input type="textarea" :rows="2" v-model="medicalRecord.proposal" 
				:disabled="isSaved" placeholder="请输入检查建议"></el-input>
		</el-form-item>
		<el-form-item label="注意事项" prop="careful">
			<el-input type="textarea" :rows="2" v-model="medicalRecord.careful" 
				:disabled="isSaved" placeholder="请输入注意事项"></el-input>
		</el-form-item>
		
		<!-- 评估/诊断区域 -->
		<el-row style="margin-top: 15px;">
			<el-col :span="24" align="left">
				<el-tag>评估/诊断：</el-tag>
			</el-col>
		</el-row>
		<el-row style="margin-top: 10px;">
			<el-col :span="24">
				<el-row style="margin-bottom: 5px;">
					<el-col :span="6" style="text-align: left;">
						<el-tag size="small" type="info">西医诊断</el-tag>
					</el-col>
					<el-col :span="18" style="text-align: right;">
						<el-button size="small" type="danger" @click="delDiagnosis" :disabled="isSaved">删除</el-button>
						<el-button size="small" type="primary" @click="showDiseaseDialog" :disabled="isSaved">增加</el-button>
					</el-col>
				</el-row>
				<el-table :data="diseaseList" style="width:100%" @selection-change="handleDiseaseSelection" size="small" border>
					<el-table-column type="selection" width="40" />
					<el-table-column prop="diseaseICD" label="ICD编码" width="120" align="center" />
					<el-table-column prop="diseaseName" label="名称" align="center" />
					<el-table-column prop="getSiskDate" label="发病时间" width="180" align="center" />
				</el-table>
			</el-col>
		</el-row>

		<!-- 中医诊断区域 -->
		<el-row style="margin-top: 10px;">
			<el-col :span="24">
				<el-row style="margin-bottom: 5px;">
					<el-col :span="6" style="text-align: left;">
						<el-tag size="small" type="info">中医诊断</el-tag>
					</el-col>
					<el-col :span="18" style="text-align: right;">
						<el-button size="small" type="danger" @click="delTcmDiagnosis" :disabled="isSaved">删除</el-button>
						<el-button size="small" type="primary" @click="showTcmDiseaseDialog" :disabled="isSaved">增加</el-button>
					</el-col>
				</el-row>
				<el-table :data="tcmDiseaseList" style="width:100%" @selection-change="handleTcmDiseaseSelection" size="small" border>
					<el-table-column type="selection" width="40" />
					<el-table-column prop="diseaseICD" label="ICD编码" width="120" align="center" />
					<el-table-column prop="diseaseName" label="名称" align="center" />
					<el-table-column prop="getSiskDate" label="发病时间" width="180" align="center" />
				</el-table>
			</el-col>
		</el-row>
	</el-form>

	<!-- 疾病搜索弹窗 -->
	<el-dialog title="选择疾病" v-model="diseaseDialogVisible" width="70%">
		<el-row :gutter="10" style="margin-bottom: 10px;">
			<el-col :span="8">
				<el-input v-model="diseaseKeyword" placeholder="输入疾病编码或名称搜索" @keyup.enter="searchDisease" clearable />
			</el-col>
			<el-col :span="4">
				<el-button type="primary" @click="searchDisease">查询</el-button>
			</el-col>
		</el-row>
		<el-table :data="diseaseSearchResult" style="width:100%" size="small" border
			highlight-current-row @row-click="handleDiseaseRowClick">
			<el-table-column prop="diseaseCode" label="疾病编码" width="120" align="center" />
			<el-table-column prop="diseaseName" label="疾病名称" align="center" />
			<el-table-column prop="diseaseICD" label="ICD编码" width="150" align="center" />
			<el-table-column prop="diseCategoryName" label="疾病分类" width="120" align="center" />
		</el-table>
		<div style="margin-top: 10px; text-align: right;">
			<el-button @click="diseaseDialogVisible = false">取消</el-button>
			<el-button type="primary" @click="confirmAddDisease" :disabled="!selectedDisease">确定</el-button>
		</div>
	</el-dialog>

	<!-- 中医诊断搜索弹窗 -->
	<el-dialog title="选择中医疾病" v-model="tcmDiseaseDialogVisible" width="70%">
		<el-row :gutter="10" style="margin-bottom: 10px;">
			<el-col :span="8">
				<el-input v-model="tcmDiseaseKeyword" placeholder="输入疾病编码或名称搜索" @keyup.enter="searchTcmDisease" clearable />
			</el-col>
			<el-col :span="4">
				<el-button type="primary" @click="searchTcmDisease">查询</el-button>
			</el-col>
		</el-row>
		<el-table :data="tcmDiseaseSearchResult" style="width:100%" size="small" border
			highlight-current-row @row-click="handleTcmDiseaseRowClick">
			<el-table-column prop="diseaseCode" label="疾病编码" width="120" align="center" />
			<el-table-column prop="diseaseName" label="疾病名称" align="center" />
			<el-table-column prop="diseaseICD" label="ICD编码" width="150" align="center" />
			<el-table-column prop="diseCategoryName" label="疾病分类" width="120" align="center" />
		</el-table>
		<div style="margin-top: 10px; text-align: right;">
			<el-button @click="tcmDiseaseDialogVisible = false">取消</el-button>
			<el-button type="primary" @click="confirmAddTcmDisease" :disabled="!selectedTcmDisease">确定</el-button>
		</div>
	</el-dialog>
</el-main>
</template>

<script setup>
import { ref, watch } from 'vue'
import { fetchData, postReq } from '../../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'

const props = defineProps({
	registID: {
		type: Number,
		default: null
	},
	isSaved: {
		type: Boolean,
		default: false
	}
})

const emit = defineEmits(['submitted'])

const formRef = ref(null)
const loading = ref(false)

// 病历数据
const medicalRecord = ref({
	id: null,
	caseNumber: '',
	registID: null,
	readme: '',
	present: '',
	presentTreat: '',
	history: '',
	allergy: '',
	physique: '',
	proposal: '',
	careful: '',
	checkResult: '',
	diagnosis: '',
	handling: '',
	caseState: null
})

// 诊断列表
const diseaseList = ref([])
const selectedDiseases = ref([]) // 表格勾选的诊断行

// 中医诊断列表
const tcmDiseaseList = ref([])
const selectedTcmDiseases = ref([])

// 疾病搜索弹窗
const diseaseDialogVisible = ref(false)
const diseaseKeyword = ref('')
const diseaseSearchResult = ref([])
const selectedDisease = ref(null) // 弹窗中选中的疾病

// 中医诊断弹窗
const tcmDiseaseDialogVisible = ref(false)
const tcmDiseaseKeyword = ref('')
const tcmDiseaseSearchResult = ref([])
const selectedTcmDisease = ref(null)

// 表单验证规则
const formRules = {
	readme: [{ required: true, message: '请输入主诉', trigger: 'blur' }],
	present: [{ required: true, message: '请输入现病史', trigger: 'blur' }]
}

// 监听 registID 变化，加载病历数据
watch(() => props.registID, (newVal) => {
	if (newVal) {
		loadMedicalRecord(newVal)
		loadDiseaseList(newVal)
		loadTcmDiseaseList(newVal)
	} else {
		resetForm()
		diseaseList.value = []
		tcmDiseaseList.value = []
	}
}, { immediate: true })

// 获取病人病历首页信息
async function loadMedicalRecord(rid) {
	loading.value = true
	try {
		const response = await fetchData(`/neudoc/getMedicalRecord?rid=${rid}`)
		if (response && response.result && response.data) {
			medicalRecord.value = response.data
		} else {
			resetForm()
			medicalRecord.value.registID = rid
		}
	} catch (err) {
		console.error('加载病历失败', err)
		resetForm()
		medicalRecord.value.registID = rid
	}
	loading.value = false
}

// 加载诊断列表
async function loadDiseaseList(rid) {
	try {
		const response = await fetchData(`/neudoc/disease/list?registID=${rid}&type=1`)
		if (response && response.result) {
			diseaseList.value = response.data || []
		} else {
			diseaseList.value = []
		}
	} catch (err) {
		console.error('加载诊断列表失败', err)
		diseaseList.value = []
	}
}

// 加载中医诊断列表
async function loadTcmDiseaseList(rid) {
	try {
		const response = await fetchData(`/neudoc/disease/list?registID=${rid}&type=2`)
		if (response && response.result) {
			tcmDiseaseList.value = response.data || []
		} else {
			tcmDiseaseList.value = []
		}
	} catch (err) {
		console.error('加载中医诊断列表失败', err)
		tcmDiseaseList.value = []
	}
}

// 诊断表格勾选
function handleDiseaseSelection(selection) {
	selectedDiseases.value = selection
}

// 中医诊断表格勾选
function handleTcmDiseaseSelection(selection) {
	selectedTcmDiseases.value = selection
}

// 打开疾病搜索弹窗
function showDiseaseDialog() {
	diseaseKeyword.value = ''
	diseaseSearchResult.value = []
	selectedDisease.value = null
	diseaseDialogVisible.value = true
}

// 搜索疾病
async function searchDisease() {
	if (!diseaseKeyword.value) {
		ElMessage.warning('请输入搜索关键词')
		return
	}
	try {
		const response = await fetchData(`/disease/page?count=50&pn=1&keyword=${diseaseKeyword.value}`)
		if (response && response.result) {
			diseaseSearchResult.value = response.data.records || []
		}
	} catch (err) {
		console.error('搜索疾病失败', err)
	}
}

// 弹窗中点击疾病行
function handleDiseaseRowClick(row) {
	selectedDisease.value = row
}

// 确认添加诊断
async function confirmAddDisease() {
	if (!selectedDisease.value) {
		ElMessage.warning('请先选择一个疾病')
		return
	}
	if (!props.registID) {
		ElMessage.warning('请先选择待诊患者')
		return
	}
	try {
		// 如果病历还没保存，先自动暂存获取病历ID
		if (!medicalRecord.value.id) {
			if (!medicalRecord.value.readme) {
				medicalRecord.value.readme = '待补充'
			}
			medicalRecord.value.registID = props.registID
			medicalRecord.value.caseState = 1
			const saveResp = await postReq('/neudoc/saveTemp', medicalRecord.value)
			if (saveResp.data.result && saveResp.data.data && saveResp.data.data.id) {
				medicalRecord.value.id = saveResp.data.data.id
			} else {
				ElMessageBox.alert('添加诊断前需要先保存病历，但暂存失败：' + (saveResp.data.errMsg || ''), '提示', {})
				return
			}
		}

		const param = {
			medicalID: medicalRecord.value.id,
			registID: props.registID,
			diseaseID: selectedDisease.value.id,
			diagnoseType: 1, // 西医
			diagnoseCate: 1 // 初诊
		}
		const resp = await postReq('/neudoc/disease/add', param)
		if (resp.data.result) {
			ElMessage.success('添加诊断成功')
			diseaseDialogVisible.value = false
			loadDiseaseList(props.registID)
		} else {
			ElMessageBox.alert(resp.data.errMsg || '添加诊断失败', '提示', {})
		}
	} catch (err) {
		console.error('添加诊断异常', err)
		ElMessageBox.alert('添加诊断失败：' + (err.response?.data?.errMsg || err.message || '请检查后端是否已重启'), '提示', {})
	}
}

// 删除诊断
async function delDiagnosis() {
	if (selectedDiseases.value.length === 0) {
		ElMessage.warning('请先选择要删除的诊断')
		return
	}
	ElMessageBox.confirm('确认删除选中的诊断？', '提示', {
		confirmButtonText: '确定',
		cancelButtonText: '取消',
		type: 'warning'
	}).then(async () => {
		try {
			for (const d of selectedDiseases.value) {
				await postReq('/neudoc/disease/del?id=' + d.id, null)
			}
			ElMessage.success('删除成功')
			loadDiseaseList(props.registID)
		} catch (err) {
			ElMessageBox.alert('删除诊断失败', '提示', {})
		}
	}).catch(() => {})
}

// 打开中医诊断搜索弹窗
function showTcmDiseaseDialog() {
	tcmDiseaseKeyword.value = ''
	tcmDiseaseSearchResult.value = []
	selectedTcmDisease.value = null
	tcmDiseaseDialogVisible.value = true
}

// 搜索中医疾病
async function searchTcmDisease() {
	if (!tcmDiseaseKeyword.value) {
		ElMessage.warning('请输入搜索关键词')
		return
	}
	try {
		const response = await fetchData(`/disease/page?count=50&pn=1&keyword=${tcmDiseaseKeyword.value}`)
		if (response && response.result) {
			tcmDiseaseSearchResult.value = response.data.records || []
		}
	} catch (err) {
		console.error('搜索疾病失败', err)
	}
}

// 弹窗中点击中医疾病行
function handleTcmDiseaseRowClick(row) {
	selectedTcmDisease.value = row
}

// 确认添加中医诊断
async function confirmAddTcmDisease() {
	if (!selectedTcmDisease.value) {
		ElMessage.warning('请先选择一个疾病')
		return
	}
	if (!props.registID) {
		ElMessage.warning('请先选择待诊患者')
		return
	}
	try {
		if (!medicalRecord.value.id) {
			if (!medicalRecord.value.readme) {
				medicalRecord.value.readme = '待补充'
			}
			medicalRecord.value.registID = props.registID
			medicalRecord.value.caseState = 1
			const saveResp = await postReq('/neudoc/saveTemp', medicalRecord.value)
			if (saveResp.data.result && saveResp.data.data && saveResp.data.data.id) {
				medicalRecord.value.id = saveResp.data.data.id
			} else {
				ElMessageBox.alert('添加诊断前需要先保存病历，但暂存失败：' + (saveResp.data.errMsg || ''), '提示', {})
				return
			}
		}
		const param = {
			medicalID: medicalRecord.value.id,
			registID: props.registID,
			diseaseID: selectedTcmDisease.value.id,
			diagnoseType: 2, // 中医
			diagnoseCate: 1 // 初诊
		}
		const resp = await postReq('/neudoc/disease/add', param)
		if (resp.data.result) {
			ElMessage.success('添加中医诊断成功')
			tcmDiseaseDialogVisible.value = false
			loadTcmDiseaseList(props.registID)
		} else {
			ElMessageBox.alert(resp.data.errMsg || '添加中医诊断失败', '提示', {})
		}
	} catch (err) {
		console.error('添加中医诊断异常', err)
		ElMessageBox.alert('添加中医诊断失败：' + (err.response?.data?.errMsg || err.message || '请检查后端是否已重启'), '提示', {})
	}
}

// 删除中医诊断
async function delTcmDiagnosis() {
	if (selectedTcmDiseases.value.length === 0) {
		ElMessage.warning('请先选择要删除的中医诊断')
		return
	}
	ElMessageBox.confirm('确认删除选中的中医诊断？', '提示', {
		confirmButtonText: '确定',
		cancelButtonText: '取消',
		type: 'warning'
	}).then(async () => {
		try {
			for (const d of selectedTcmDiseases.value) {
				await postReq('/neudoc/disease/del?id=' + d.id, null)
			}
			ElMessage.success('删除成功')
			loadTcmDiseaseList(props.registID)
		} catch (err) {
			ElMessageBox.alert('删除中医诊断失败', '提示', {})
		}
	}).catch(() => {})
}

// 暂存
async function saveTemp() {
	if (!props.registID) {
		ElMessage.warning('请先选择待诊患者')
		return
	}
	
	// 校验主诉必填
	if (!medicalRecord.value.readme) {
		ElMessage.warning('请填写主诉内容')
		return
	}

	medicalRecord.value.registID = props.registID
	medicalRecord.value.caseState = 1

	try {
		const resp = await postReq('/neudoc/saveTemp', medicalRecord.value)
		if (resp.data.result) {
			ElMessage.success('暂存成功')
			if (resp.data.data && resp.data.data.id) {
				medicalRecord.value.id = resp.data.data.id
			}
		} else {
			ElMessageBox.alert(resp.data.errMsg || '暂存失败', '提示', {})
		}
	} catch (err) {
		ElMessageBox.alert('暂存失败，请检查网络', '提示', {})
	}
}

// 提交
async function submit() {
	if (!props.registID) {
		ElMessage.warning('请先选择待诊患者')
		return
	}

	// 表单验证
	if (!formRef.value) return
	formRef.value.validate(async (valid) => {
		if (!valid) {
			ElMessage.warning('请完善必填信息')
			return false
		}

		medicalRecord.value.registID = props.registID
		medicalRecord.value.caseState = 2

		try {
			const resp = await postReq('/neudoc/submit', medicalRecord.value)
			if (resp.data.result) {
				ElMessage.success('提交成功，患者状态已更新为已看诊')
				emit('submitted')
				if (resp.data.data && resp.data.data.id) {
					medicalRecord.value.id = resp.data.data.id
				}
			} else {
				ElMessageBox.alert(resp.data.errMsg || '提交失败', '提示', {})
			}
		} catch (err) {
			ElMessageBox.alert('提交失败，请检查网络', '提示', {})
		}
	})
}

// 清空所有
function clearAll() {
	if (props.isSaved) return
	ElMessageBox.confirm('确认清空所有病历内容？', '提示', {
		confirmButtonText: '确定',
		cancelButtonText: '取消',
		type: 'warning'
	}).then(() => {
		const rid = medicalRecord.value.registID
		resetForm()
		medicalRecord.value.registID = rid
	}).catch(() => {})
}

// 刷新
function refreshData() {
	if (props.registID) {
		loadMedicalRecord(props.registID)
		loadDiseaseList(props.registID)
		loadTcmDiseaseList(props.registID)
	}
}

// 重置表单
function resetForm() {
	medicalRecord.value = {
		id: null,
		caseNumber: '',
		registID: null,
		readme: '',
		present: '',
		presentTreat: '',
		history: '',
		allergy: '',
		physique: '',
		proposal: '',
		careful: '',
		checkResult: '',
		diagnosis: '',
		handling: '',
		caseState: null
	}
}

defineExpose({
	loadMedicalRecord
})
</script>

<style>
</style>
