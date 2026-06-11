<template>
  <!-- 患者信息查询 start -->
  <el-row class="m-2" align="middle">
    <el-col :span="24">
      <div style="font-weight: bold; margin-bottom: 10px;">患者信息查询</div>
    </el-col>
    <el-col :span="6">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="病历号：" required>
          <el-input v-model.trim="caseNumber" placeholder="请输入病历号" style="width: 200px;" />
        </el-form-item>
      </el-form>
    </el-col>
    <el-col :span="4">
      <el-button type="primary" @click="searchRegister(1)">搜索</el-button>
    </el-col>
  </el-row>
  <!-- 患者信息查询 end -->

  <el-divider />

  <!-- 患者信息确认 start -->
  <el-row class="m-2" align="middle">
    <el-col :span="24">
      <div style="font-weight: bold; margin-bottom: 10px;">患者信息确认</div>
    </el-col>
    <el-col :span="6">
      <el-form :inline="true">
        <el-form-item label="姓　名：">
          <el-input v-model="patientInfo.realName" placeholder="姓名" disabled style="width: 180px;" />
        </el-form-item>
      </el-form>
    </el-col>
    <el-col :span="8">
      <el-form :inline="true">
        <el-form-item label="身份证号：">
          <el-input v-model="patientInfo.idNumber" placeholder="身份证号" disabled style="width: 220px;" />
        </el-form-item>
      </el-form>
    </el-col>
    <el-col :span="10">
      <el-form :inline="true">
        <el-form-item label="家庭住址：">
          <el-input v-model="patientInfo.addr" placeholder="家庭住址" disabled style="width: 320px;" />
        </el-form-item>
      </el-form>
    </el-col>
  </el-row>
  <!-- 患者信息确认 end -->

  <el-divider />

  <!-- 患者挂号信息表格 start -->
  <el-row class="m-2">
    <el-col :span="24">
      <div style="font-weight: bold; margin-bottom: 10px;">患者挂号信息</div>
      <el-table :data="data.records" style="width: 100%;" v-loading="loading" border>
        <el-table-column prop="caseNumber" label="病历号" align="center" width="100" />
        <el-table-column prop="realName" label="姓名" align="center" width="100" />
        <el-table-column prop="idNumber" label="身份证号" align="center" />
        <el-table-column prop="visitDate" label="挂号日期" align="center" width="120" />
        <el-table-column prop="noon" label="挂号午别" align="center" width="100" />
        <el-table-column prop="deptName" label="看诊科室" align="center" width="120" />
        <el-table-column prop="visitState" label="看诊状态" align="center" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.visitState === 1" type="success">已挂号</el-tag>
            <el-tag v-else-if="scope.row.visitState === 2" type="warning">已看诊</el-tag>
            <el-tag v-else-if="scope.row.visitState === 4" type="info">已退号</el-tag>
            <el-tag v-else type="info">未知</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="120" fixed="right">
          <template #default="scope">
            <el-button
              v-if="scope.row.visitState === 1"
              type="primary"
              size="small"
              @click="refund(scope.row)"
            >
              退号
            </el-button>
            <el-button
              v-else
              type="primary"
              size="small"
              disabled
            >
              退号
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-col>
  </el-row>
  <!-- 患者挂号信息表格 end -->

  <div style="margin-top: 20px;"></div>

  <!-- 分页 start -->
  <el-row>
    <el-col :span="20">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="data.total"
        :page-count="data.pages"
        :current-page="data.current"
        @current-change="handleCurrentChange"
      />
    </el-col>
    <el-col :span="4">
      <el-select v-model="ps" class="w-20 m-2" placeholder="每页行数" @change="searchRegister(1)">
        <el-option v-for="item in pageSizes" :key="item" :label="item" :value="item" />
      </el-select>
    </el-col>
  </el-row>
  <!-- 分页 end -->
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { fetchData, postReq } from '../../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { formatDate } from '../../utils/utils.js'
import { useUserStore } from '../../store/user.js'

const router = useRouter()
const userStore = useUserStore()

// data start
const loading = ref(false)
const data = ref({})
const caseNumber = ref('')
const patientInfo = ref({
  realName: '',
  idNumber: '',
  addr: ''
})

// 每页行数
const ps = ref(10)
const pageSizes = [10, 20, 30, 50]
// data end

onMounted(() => {
  // 页面加载时可根据需要自动查询，图中为空状态
})

// 搜索挂号信息
async function searchRegister(pn = 1) {
  if (!caseNumber.value || caseNumber.value.trim() === '') {
    ElMessageBox.alert('请输入病历号', '提示', {})
    return
  }

  loading.value = true
  const date = formatDate(new Date())
  let url = `/register/page?count=${ps.value}&pn=${pn}&regDate=${date}&keyword=${encodeURIComponent(caseNumber.value.trim())}`

  const result = await fetchData(url, null)
  if (result.result) {
    data.value = result.data
    loading.value = false

    // 从结果中提取患者信息（取第一条）
    if (result.data.records && result.data.records.length > 0) {
      const first = result.data.records[0]
      patientInfo.value = {
        realName: first.realName || '',
        idNumber: first.idNumber || '',
        addr: first.addr || ''
      }
    } else {
      patientInfo.value = { realName: '', idNumber: '', addr: '' }
      ElMessage.info('未查询到该病历号今日的挂号信息')
    }
  } else {
    loading.value = false
    if (result.errMsg === '未登录') {
      router.push('/login')
    } else {
      ElMessageBox.alert(result.errMsg || '查询失败', '提示', {})
    }
  }
}

// 分页切换
function handleCurrentChange(number) {
  searchRegister(number)
}

// 退号
function refund(item) {
  // 前端二次校验
  if (item.visitState === 2) {
    ElMessageBox.alert('已看诊，不能退号', '提示', {})
    return
  }
  if (item.visitState === 4) {
    ElMessageBox.alert('已退号，不能二次退号', '提示', {})
    return
  }

  ElMessageBox.confirm('确认是否退号?', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      const param = {
        registerVo: item,
        userVo: userStore.getUserInfo.value
      }
      postReq('/register/backOff', param).then(resp => {
        if (resp.data.result) {
          // 刷新当前页
          searchRegister(data.value.current || 1)
          ElMessageBox.alert('退号成功', '提示', {})
        } else {
          if (resp.data.errMsg === '未登录') {
            router.push('/login')
          }
          ElMessageBox.alert(resp.data.errMsg || '退号失败', '提示', {})
        }
      })
    })
    .catch(() => {
      // 用户取消，不做操作
    })
}
</script>

<style scoped>
.m-2 {
  margin: 10px 0;
}
</style>
