<template>
<el-main style="width:100%;background:#fff;height:700px;overflow-y: auto">
	<!-- 顶部诊断信息 -->
	<el-row style="background-color: #EAF1F5;padding: 5px 10px;margin-bottom: 10px;">
		<el-tag size="small">门诊诊断：</el-tag>
		<span style="margin-left: 10px;" v-for="d in diseaseList" :key="d.id">
			【西医诊断】{{ d.diseaseName }}
		</span>
		<span v-if="diseaseList.length === 0" style="color: #999; margin-left: 10px;">暂无诊断</span>
	</el-row>

	<!-- 操作按钮区 -->
	<el-row style="margin-bottom: 10px;">
		<el-button type="primary" size="small" @click="addPrescription" :disabled="!registID">增方</el-button>
		<el-button type="danger" size="small" @click="delPrescription" :disabled="!currentPrescription">删方</el-button>
		<el-button type="success" size="small" @click="submitPrescription" :disabled="!currentPrescription || prescriptionItems.length === 0">开立</el-button>
		<el-button type="warning" size="small" @click="voidPrescription" :disabled="savedPrescriptions.length === 0">作废</el-button>
		<el-button size="small" @click="refreshData">刷新</el-button>
		<el-button type="primary" size="small" @click="showMedicineDialog" :disabled="!currentPrescription">增药</el-button>
		<el-button type="danger" size="small" @click="delMedicine" :disabled="!currentPrescription">删药</el-button>
	</el-row>

	<el-row :gutter="15">
		<!-- 左侧：处方模板+常用药品 -->
		<el-col :span="8">
			<el-tabs v-model="leftTab" type="border-card">
				<!-- 处方模板标签页 -->
				<el-tab-pane label="处方模板" name="template">
					<el-table :data="templateList" style="width:100%" size="mini" border
						highlight-current-row @row-click="handleTemplateClick" max-height="400">
						<el-table-column prop="Name" label="模板名称" />
						<el-table-column prop="ScopeName" label="范围" width="60" />
					</el-table>
					<!-- 模板明细弹窗 -->
					<div v-if="selectedTemplate" style="margin-top:10px;border:1px solid #ddd;padding:8px;border-radius:4px;">
						<el-row style="margin-bottom:5px;">
							<el-tag size="small">{{ selectedTemplate.Name }} - 模板明细</el-tag>
							<el-button type="primary" size="mini" style="float:right" @click="useTemplate">使用该模板</el-button>
						</el-row>
						<el-table :data="templateDetails" style="width:100%" size="mini" border max-height="200">
							<el-table-column prop="DrugsName" label="药品名称" />
							<el-table-column prop="DrugsFormat" label="规格" width="80" />
							<el-table-column prop="DrugsUsage" label="用法" width="60" />
							<el-table-column prop="Dosage" label="用量" width="60" />
							<el-table-column prop="Frequency" label="频次" width="60" />
						</el-table>
						<div style="margin-top:5px;text-align:right;">
							<el-tag size="small" type="warning">金额合计：{{ templateTotalAmount.toFixed(2) }}元</el-tag>
						</div>
					</div>
				</el-tab-pane>
				<!-- 常用药品标签页 -->
				<el-tab-pane label="常用药品" name="common">
					<el-row style="margin-bottom: 5px;">
						<el-input v-model="medicineKeyword" placeholder="输入药品名称/助记码" size="mini" @keyup.enter="searchMedicine">
							<template #append><el-button @click="searchMedicine" size="mini">查询</el-button></template>
						</el-input>
					</el-row>
					<el-table :data="displayMedicines" style="width:100%" size="mini" border
						highlight-current-row @row-click="handleMedicineClick" max-height="400">
						<el-table-column prop="DrugsName" label="药品名称" />
						<el-table-column prop="DrugsFormat" label="规格" width="80" />
						<el-table-column prop="DrugsPrice" label="单价" width="60" />
					</el-table>
				</el-tab-pane>
			</el-tabs>
		</el-col>

		<!-- 右侧：当前处方明细 -->
		<el-col :span="16">
			<el-row v-if="currentPrescription" style="margin-bottom: 5px;">
				<el-tag size="small" type="info">当前处方：{{ currentPrescription.name }}</el-tag>
			</el-row>
			<el-table :data="prescriptionItems" style="width:100%" size="small" border
				@selection-change="handleItemSelection" max-height="350">
				<el-table-column type="selection" width="40" />
				<el-table-column prop="name" label="药品名称" min-width="120" />
				<el-table-column prop="format" label="规格" width="80" />
				<el-table-column prop="usage" label="用法" width="90">
					<template #default="scope">
						<el-select v-model="scope.row.usage" size="mini" placeholder="用法" :disabled="!currentPrescription" style="width: 80px;">
							<el-option label="口服" value="口服" />
							<el-option label="注射" value="注射" />
							<el-option label="外用" value="外用" />
							<el-option label="含服" value="含服" />
							<el-option label="静脉注射" value="静脉注射" />
						</el-select>
					</template>
				</el-table-column>
				<el-table-column prop="dosage" label="用量" width="80">
					<template #default="scope">
						<el-input v-model="scope.row.dosage" size="mini" :disabled="!currentPrescription" style="width: 70px;" />
					</template>
				</el-table-column>
				<el-table-column prop="frequency" label="频次" width="90">
					<template #default="scope">
						<el-select v-model="scope.row.frequency" size="mini" placeholder="频次" :disabled="!currentPrescription" style="width: 80px;">
							<el-option label="一日三次" value="一日三次" />
							<el-option label="一日两次" value="一日两次" />
							<el-option label="一日一次" value="一日一次" />
							<el-option label="必要时" value="必要时" />
						</el-select>
					</template>
				</el-table-column>
				<el-table-column prop="amount" label="数量" width="70">
					<template #default="scope">
						<el-input-number v-model="scope.row.amount" size="mini" :min="1" :disabled="!currentPrescription" style="width: 60px;" controls-position="right" />
					</template>
				</el-table-column>
				<el-table-column prop="price" label="单价" width="60" />
				<el-table-column label="小计" width="70">
					<template #default="scope">
						{{ (scope.row.price * scope.row.amount).toFixed(2) }}
					</template>
				</el-table-column>
			</el-table>

			<!-- 已开立处方列表 -->
			<el-row style="margin-top: 15px;">
				<el-tag size="small">已开立处方</el-tag>
			</el-row>
			<el-table :data="savedPrescriptions" style="width:100%" size="small" border max-height="200">
				<el-table-column prop="invoiceID" label="处方号" width="80" />
				<el-table-column prop="name" label="药品" />
				<el-table-column prop="amount" label="数量" width="60" />
				<el-table-column prop="price" label="单价" width="60" />
				<el-table-column prop="state" label="状态" width="80">
					<template #default="scope">
						<el-tag size="mini" :type="scope.row.state == 7 ? 'danger' : 'success'">
							{{ scope.row.state == 7 ? '已作废' : '暂存' }}
						</el-tag>
					</template>
				</el-table-column>
			</el-table>

			<!-- 金额合计 -->
			<el-row style="margin-top: 10px; text-align: right;">
				<el-tag size="small" type="warning">本处方金额合计：{{ totalAmount.toFixed(2) }}元</el-tag>
			</el-row>
		</el-col>
	</el-row>

	<!-- 药品搜索弹窗 -->
	<el-dialog title="选择药品" v-model="medicineDialogVisible" width="60%">
		<el-row :gutter="10" style="margin-bottom: 10px;">
			<el-col :span="8">
				<el-input v-model="dialogKeyword" placeholder="输入药品名称或助记码" @keyup.enter="searchMedicineInDialog" clearable />
			</el-col>
			<el-col :span="4">
				<el-button type="primary" @click="searchMedicineInDialog">查询</el-button>
			</el-col>
		</el-row>
		<el-table :data="dialogMedicineList" style="width:100%" size="small" border
			highlight-current-row @row-click="handleDialogMedicineClick">
			<el-table-column prop="DrugsCode" label="编码" width="100" />
			<el-table-column prop="DrugsName" label="药品名称" />
			<el-table-column prop="DrugsFormat" label="规格" width="100" />
			<el-table-column prop="DrugsPrice" label="单价" width="80" />
		</el-table>
		<div style="margin-top: 10px; text-align: right;">
			<el-button @click="medicineDialogVisible = false">取消</el-button>
			<el-button type="primary" @click="confirmAddMedicine" :disabled="!selectedMedicine">确定</el-button>
		</div>
	</el-dialog>
</el-main>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { fetchData, postReq } from '../../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'

const props = defineProps({
	registID: {
		type: Number,
		default: null
	}
})

// 诊断列表（从父组件获取展示用）
const diseaseList = ref([])

// 左侧标签页
const leftTab = ref('template')
// 常用药品（从drugs表加载）
const commonMedicines = ref([])
// 搜索药品
const medicineKeyword = ref('')
const medicineSearchResult = ref([])
// 显示的药品列表（搜索时显示搜索结果，否则显示常用药品）
const displayMedicines = computed(() => {
	if (medicineKeyword.value && medicineSearchResult.value.length > 0) {
		return medicineSearchResult.value
	}
	return commonMedicines.value
})

// 处方模板
const templateList = ref([])
const selectedTemplate = ref(null)
const templateDetails = ref([])
const templateTotalAmount = computed(() => {
	return templateDetails.value.reduce((sum, d) => sum + (Number(d.DrugsPrice) || 0), 0)
})

// 当前处方
const prescriptions = ref([])
const currentPrescriptionIndex = ref(-1)
const currentPrescription = computed(() => {
	return currentPrescriptionIndex.value >= 0 ? prescriptions.value[currentPrescriptionIndex.value] : null
})
const prescriptionItems = computed(() => {
	return currentPrescription.value ? currentPrescription.value.items : []
})
const selectedItems = ref([])

// 已开立处方（从后端加载）
const savedPrescriptions = ref([])

// 药品搜索弹窗
const medicineDialogVisible = ref(false)
const dialogKeyword = ref('')
const dialogMedicineList = ref([])
const selectedMedicine = ref(null)

// 处方金额合计
const totalAmount = computed(() => {
	if (!currentPrescription.value) return 0
	return currentPrescription.value.items.reduce((sum, item) => {
		return sum + item.price * item.amount
	}, 0)
})

// 监听 registID 变化
watch(() => props.registID, (newVal) => {
	if (newVal) {
		loadDiseaseList(newVal)
		loadCommonMedicines()
		loadTemplateList()
		loadSavedPrescriptions(newVal)
	} else {
		resetAll()
	}
}, { immediate: true })

// 重置
function resetAll() {
	prescriptions.value = []
	currentPrescriptionIndex.value = -1
	diseaseList.value = []
	savedPrescriptions.value = []
	commonMedicines.value = []
	templateList.value = []
	templateDetails.value = []
	selectedTemplate.value = null
}

// 加载诊断列表
async function loadDiseaseList(rid) {
	try {
		const response = await fetchData(`/neudoc/disease/list?registID=${rid}&type=1`)
		if (response && response.result) {
			diseaseList.value = response.data || []
		}
	} catch (err) {
		console.error('加载诊断失败', err)
	}
}

// 加载常用药品（从drugs表，西药+中成药）
async function loadCommonMedicines() {
	try {
		const response = await fetchData(`/neudoc/drugs/common?limit=20`)
		if (response && response.result) {
			commonMedicines.value = response.data || []
		}
	} catch (err) {
		console.error('加载常用药品失败', err)
	}
}

// 加载处方模板列表
async function loadTemplateList() {
	try {
		const response = await fetchData(`/neudoc/drugs/template/list`)
		if (response && response.result) {
			templateList.value = response.data || []
		}
	} catch (err) {
		console.error('加载处方模板失败', err)
	}
}

// 加载模板明细
async function loadTemplateDetails(templateID) {
	try {
		const response = await fetchData(`/neudoc/drugs/template/detail?templateID=${templateID}`)
		if (response && response.result) {
			templateDetails.value = response.data || []
		}
	} catch (err) {
		console.error('加载模板明细失败', err)
	}
}

// 加载已开立处方
async function loadSavedPrescriptions(rid) {
	try {
		const response = await fetchData(`/neudoc/prescription/list?registID=${rid}&itemType=2`)
		if (response && response.result) {
			const items = response.data || []
			const grouped = {}
			items.forEach(item => {
				if (!grouped[item.invoiceID]) {
					grouped[item.invoiceID] = []
				}
				grouped[item.invoiceID].push(item)
			})
			const flatList = []
			Object.keys(grouped).forEach(invoiceId => {
				grouped[invoiceId].forEach(item => {
					flatList.push({
						invoiceID: item.invoiceID,
						name: item.name,
						amount: item.amount,
						price: item.price,
						state: 3
					})
				})
			})
			savedPrescriptions.value = flatList
		}
	} catch (err) {
		console.error('加载处方列表失败', err)
	}
}

// 搜索药品（左侧栏）
async function searchMedicine() {
	if (!medicineKeyword.value) {
		medicineSearchResult.value = []
		return
	}
	try {
		const response = await fetchData(`/neudoc/drugs/search?keyword=${medicineKeyword.value}&limit=50`)
		if (response && response.result) {
			medicineSearchResult.value = response.data || []
		}
	} catch (err) {
		console.error('搜索药品失败', err)
	}
}

// 点击处方模板行
function handleTemplateClick(row) {
	selectedTemplate.value = row
	loadTemplateDetails(row.ID)
}

// 使用该模板：将模板药品添加到当前处方
function useTemplate() {
	if (!currentPrescription.value) {
		ElMessage.warning('请先增方')
		return
	}
	if (!templateDetails.value || templateDetails.value.length === 0) {
		ElMessage.warning('该模板没有药品')
		return
	}
	templateDetails.value.forEach(d => {
		const exists = currentPrescription.value.items.find(i => i.itemID === d.DrugsID)
		if (!exists) {
			currentPrescription.value.items.push({
				itemID: d.DrugsID,
				name: d.DrugsName || '',
				format: d.DrugsFormat || '',
				price: Number(d.DrugsPrice) || 0,
				usage: d.DrugsUsage || '口服',
				dosage: d.Dosage || '1',
				frequency: d.Frequency || '一日三次',
				amount: 1,
				deptID: null
			})
		}
	})
	ElMessage.success('已将模板药品添加到处方')
}

// 左侧药品行点击直接添加到当前处方
function handleMedicineClick(row) {
	if (!currentPrescription.value) {
		ElMessage.warning('请先增方')
		return
	}
	addMedicineToPrescription(row)
}

// 增方
function addPrescription() {
	const index = prescriptions.value.length
	prescriptions.value.push({
		name: `处方${index + 1}`,
		items: [],
		saved: false
	})
	currentPrescriptionIndex.value = index
}

// 删方
function delPrescription() {
	if (prescriptions.value.length === 0) return
	ElMessageBox.confirm('确认删除当前处方？', '提示', {
		confirmButtonText: '确定',
		cancelButtonText: '取消',
		type: 'warning'
	}).then(() => {
		prescriptions.value.splice(currentPrescriptionIndex.value, 1)
		currentPrescriptionIndex.value = prescriptions.value.length > 0 ? 0 : -1
	}).catch(() => {})
}

// 添加药品到处方（drugs表格式）
function addMedicineToPrescription(drug) {
	if (!currentPrescription.value) return
	const exists = currentPrescription.value.items.find(i => i.itemID === drug.ID)
	if (exists) {
		ElMessage.warning('该药品已在处方中')
		return
	}
	currentPrescription.value.items.push({
		itemID: drug.ID,
		name: drug.DrugsName || drug.itemName || '',
		format: drug.DrugsFormat || drug.format || '',
		price: Number(drug.DrugsPrice || drug.price) || 0,
		usage: '口服',
		dosage: '1',
		frequency: '一日三次',
		amount: 1,
		deptID: null
	})
}

// 增药弹窗
function showMedicineDialog() {
	if (!currentPrescription.value) {
		ElMessage.warning('请先增方')
		return
	}
	dialogKeyword.value = ''
	dialogMedicineList.value = []
	selectedMedicine.value = null
	medicineDialogVisible.value = true
}

// 弹窗搜索药品
async function searchMedicineInDialog() {
	if (!dialogKeyword.value) {
		ElMessage.warning('请输入搜索关键词')
		return
	}
	try {
		const response = await fetchData(`/neudoc/drugs/search?keyword=${dialogKeyword.value}&limit=50`)
		if (response && response.result) {
			dialogMedicineList.value = response.data || []
		}
	} catch (err) {
		console.error('搜索药品失败', err)
	}
}

// 弹窗药品行点击
function handleDialogMedicineClick(row) {
	selectedMedicine.value = row
}

// 确认添加药品
function confirmAddMedicine() {
	if (!selectedMedicine.value) {
		ElMessage.warning('请先选择药品')
		return
	}
	addMedicineToPrescription(selectedMedicine.value)
	medicineDialogVisible.value = false
}

// 删药
function delMedicine() {
	if (selectedItems.value.length === 0) {
		ElMessage.warning('请先选择要删除的药品')
		return
	}
	selectedItems.value.forEach(item => {
		const idx = currentPrescription.value.items.indexOf(item)
		if (idx > -1) {
			currentPrescription.value.items.splice(idx, 1)
		}
	})
	selectedItems.value = []
}

// 药品行勾选
function handleItemSelection(selection) {
	selectedItems.value = selection
}

// 开立处方
async function submitPrescription() {
	if (!currentPrescription.value || prescriptionItems.value.length === 0) {
		ElMessage.warning('请先添加药品')
		return
	}
	if (!props.registID) {
		ElMessage.warning('请先选择患者')
		return
	}

	ElMessageBox.confirm('确认开立处方？', '提示', {
		confirmButtonText: '确定',
		cancelButtonText: '取消',
		type: 'warning'
	}).then(async () => {
		try {
			const items = prescriptionItems.value.map(item => ({
				itemID: item.itemID,
				name: item.name + ' ' + (item.usage || '') + ' ' + (item.dosage || '') + ' ' + (item.frequency || ''),
				price: item.price,
				amount: item.amount,
				deptID: item.deptID
			}))
			const resp = await postReq('/neudoc/prescription/save', {
				registID: props.registID,
				feeType: 1,
				items: items
			})
			if (resp.data.result) {
				ElMessage.success(resp.data.data || '处方开立成功')
				currentPrescription.value.saved = true
				loadSavedPrescriptions(props.registID)
			} else {
				ElMessageBox.alert(resp.data.errMsg || '开立失败', '提示', {})
			}
		} catch (err) {
			ElMessageBox.alert('开立失败，请检查网络', '提示', {})
		}
	}).catch(() => {})
}

// 作废处方
async function voidPrescription() {
	if (savedPrescriptions.value.length === 0) {
		ElMessage.warning('没有可作废的处方')
		return
	}
	ElMessageBox.prompt('请输入要作废的处方号（发票ID）', '作废处方', {
		confirmButtonText: '确定',
		cancelButtonText: '取消',
		inputPattern: /\d+/,
		inputErrorMessage: '请输入有效的处方号'
	}).then(async ({ value }) => {
		try {
			const resp = await postReq('/neudoc/prescription/void?invoiceID=' + value, null)
			if (resp.data.result) {
				ElMessage.success('处方已作废')
				loadSavedPrescriptions(props.registID)
			} else {
				ElMessageBox.alert(resp.data.errMsg || '作废失败', '提示', {})
			}
		} catch (err) {
			ElMessageBox.alert('作废失败，请检查网络', '提示', {})
		}
	}).catch(() => {})
}

// 刷新
function refreshData() {
	if (props.registID) {
		loadDiseaseList(props.registID)
		loadCommonMedicines()
		loadTemplateList()
		loadSavedPrescriptions(props.registID)
	}
}
</script>

<style>
</style>
