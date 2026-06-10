<template>
  <!-- 搜索栏 start -->
  <el-row>
    <el-col :span="5" style="padding-right: 20px;">
      <el-input v-model.trim="kw"
                placeholder="请输入公告标题" class="w-100 m-2"/>
    </el-col>
    <el-col :span="3">
      <el-button type="primary" @click="loadData(1)">查询</el-button>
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
    <el-col :span="2"></el-col>
    <el-col :span="3">
      <el-button type="primary" @click="addDialogVisible=true">新增公告</el-button>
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
        <el-table-column fixed prop="id" label="序号" width="80" align="center" />
        <el-table-column prop="title" label="公告标题" align="center" width="300"/>
        <el-table-column prop="content" label="公告内容" align="center" show-overflow-tooltip/>
        <el-table-column prop="createTime" label="创建时间" align="center" width="180"/>
        <el-table-column fixed="right" label="操作" align="center" width="150">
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
  <!-- 分页 start -->
  <el-row>
    <el-col :span="20">
      <el-pagination background layout="prev, pager, next"
                     :total="data.total" :page-count="data.pages"
                     @current-change="handleCurrentChange"/>
    </el-col>
    <el-col :span="4">
      <el-select v-model="ps" class="m-2" placeholder="每页行数" @change="loadData(1)">
        <el-option
            v-for="item in pageSizes"
            :key="item"
            :label="item"
            :value="item"/>
      </el-select>
    </el-col>
  </el-row>
  <!-- 分页 end -->

  <!-- 编辑对话框 start -->
  <el-dialog v-model="editDialogVisible" title="编辑公告" @close="closeDialog">
    <el-form :model="editform" :rules="rules" label-width="100px">
      <el-form-item label="ID" prop="id">
        <el-input v-model="editform.id" readonly autocomplete="off" />
      </el-form-item>
      <el-form-item label="公告标题" prop="title">
        <el-input v-model="editform.title" autocomplete="off" placeholder="请输入公告标题" />
      </el-form-item>
      <el-form-item label="公告内容" prop="content">
        <el-input v-model="editform.content" type="textarea" :rows="6"
                  autocomplete="off" placeholder="请输入公告内容" />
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
  <!-- 编辑对话框 end-->

  <!-- 新增对话框 start -->
  <el-dialog v-model="addDialogVisible" title="新增公告" @close="closeDialog">
    <el-form :model="editform" :rules="rules" label-width="100px">
      <el-form-item label="公告标题" prop="title">
        <el-input v-model="editform.title" autocomplete="off" placeholder="请输入公告标题" />
      </el-form-item>
      <el-form-item label="公告内容" prop="content">
        <el-input v-model="editform.content" type="textarea" :rows="6"
                  autocomplete="off" placeholder="请输入公告内容" />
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
  <!-- 新增对话框 end-->
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { fetchData, postReq } from '../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()

// 基础URL
const baseURL = 'http://localhost:8080'

// 加载状态
const loading = ref(false)
// 分页数据
const data = ref({})
// 表格引用
const tableRef = ref(null)
// 选中的行ID
const selectedIds = ref([])

// 搜索关键词
const kw = ref('')
// 每页行数
const ps = ref(10)
// 行数选项
const pageSizes = [10, 20, 30, 50]

// 对话框显示状态
const addDialogVisible = ref(false)
const editDialogVisible = ref(false)

// 表单数据
const editform = ref({
  "id": '',
  "title": "",
  "content": ""
})

// 表单验证规则
const rules = ref({
  title: [
    { required: true, message: '请输入公告标题', trigger: 'blur' }
  ],
  content: [
    { required: true, message: '请输入公告内容', trigger: 'blur' }
  ]
})

// 上传URL和请求头
const importUrl = baseURL + '/announcement/import'
const uploadHeaders = computed(() => ({
  'token': localStorage.getItem("token")
}))

// 组件挂载
onMounted(() => {
  loadData(1)
})

// 加载数据
async function loadData(pn) {
  loading.value = true
  let url = `/announcement/page?count=${ps.value}&pn=${pn}`
  if (kw.value != '')
    url += `&keyword=${kw.value}`

  const result = await fetchData(url, null);
  if (result.result) {
    data.value = result.data
    loading.value = false
  } else {
    if (result.errMsg == '未登录')
      router.push('/login')
  }
}

// 分页切换
function handleCurrentChange(number) {
  loadData(number)
}

// 选择变化
function handleSelectionChange(selection) {
  selectedIds.value = selection.map(item => item.id)
}

// 批量删除
function handleBatchDelete() {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请选择要删除的公告')
    return
  }

  ElMessageBox.confirm(
      `确认删除选中的 ${selectedIds.value.length} 条公告吗?`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  )
      .then(() => {
        postReq("/announcement/batchDel", selectedIds.value).then(resp => {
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

// 导出Excel

function handleExport() {
  const token = localStorage.getItem("token")
  if (selectedIds.value.length > 0) {
    const ids = selectedIds.value.join(',')
    window.location.href = `${baseURL}/announcement/export?ids=${ids}&token=${token}`
  } else {
    window.location.href = `${baseURL}/announcement/export?token=${token}`
  }
}

// 导入成功回调
function handleImportSuccess(response) {
  console.log('===== 导入成功回调 =====')
  console.log('完整response:', JSON.stringify(response))
  console.log('response.result:', response.result)
  console.log('response.data:', response.data)
  console.log('response.errMsg:', response.errMsg)
  console.log('========================')

  // 根据控制台输出，result是false，但errMsg里有成功信息
  // 说明数据实际上导入成功了，只是result字段没正确设置
  if (response.result === true) {
    ElMessage.success(response.data || '导入成功')
    loadData(1)
  } else if (response.errMsg && response.errMsg.includes('成功')) {
    // 兼容当前后端返回的格式
    ElMessage.success(response.errMsg)
    loadData(1)
  } else {
    ElMessage.error(response.errMsg || response.data || '导入失败')
  }
}

// 显示编辑框
function showEdit(item) {
  editDialogVisible.value = true
  editform.value = { ...item }
}

// 关闭对话框
function closeDialog() {
  editform.value = {
    "id": '',
    "title": "",
    "content": ""
  }
}

// 保存编辑
function editSave() {
  postReq("/announcement/update", editform.value).then(resp => {
    if (resp.data.result) {
      editDialogVisible.value = false
      loadData(data.value.current)
      ElMessage.success('修改成功')
    } else {
      if (resp.data.errMsg == '未登录')
        router.push('/login')
      ElMessage.error(resp.data.errMsg || '修改失败')
    }
  }).catch(err => {
    ElMessage.error('请求失败')
  })
}

// 保存新增
function save() {
  postReq("/announcement/add", editform.value).then(resp => {
    if (resp.data.result) {
      addDialogVisible.value = false
      ElMessage.success('新增成功')
      loadData(1)
    } else {
      if (resp.data.errMsg == '未登录')
        router.push('/login')
      ElMessage.error(resp.data.errMsg || '新增失败')
    }
  }).catch(err => {
    ElMessage.error('请求失败')
  })
}

// 删除单条
function del(id) {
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
        postReq("/announcement/del", formData).then(resp => {
          if (resp.data.result) {
            loadData(data.value.current)
            ElMessage.success('删除成功')
          } else {
            if (resp.data.errMsg == '未登录')
              router.push('/login')
            ElMessage.error(resp.data.errMsg || '删除失败')
          }
        }).catch(err => {
          ElMessage.error('请求失败')
        })
      })
}
</script>

<style>
</style>
