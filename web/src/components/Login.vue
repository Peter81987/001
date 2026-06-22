<template>
  <div class="login-page">
    <!-- 左侧品牌展示区 -->
    <div class="login-left">
      <div class="brand-content">
        <div class="brand-logo">
          <img src="../assets/logo.png" alt="logo" />
        </div>
        <h1 class="brand-title">东软云医院HIS系统</h1>
        <p class="brand-subtitle">智慧医疗 · 高效服务 · 守护健康</p>
        <div class="brand-features">
          <div class="feature-item">
            <el-icon class="feature-icon"><FirstAidKit /></el-icon>
            <span>门诊医生工作站</span>
          </div>
          <div class="feature-item">
            <el-icon class="feature-icon"><Wallet /></el-icon>
            <span>挂号收费管理</span>
          </div>
          <div class="feature-item">
            <el-icon class="feature-icon"><Collection /></el-icon>
            <span>医技检查检验</span>
          </div>
        </div>
      </div>
      <!-- 装饰圆圈 -->
      <div class="decor-circle circle-1"></div>
      <div class="decor-circle circle-2"></div>
      <div class="decor-circle circle-3"></div>
    </div>

    <!-- 右侧登录表单区 -->
    <div class="login-right">
      <div class="login-card">
        <div class="login-header">
          <img src="../assets/logo.png" alt="logo" class="login-logo" />
          <h2 class="login-title">欢迎登录</h2>
          <p class="login-desc">请使用您的账号密码登录系统</p>
        </div>

        <el-form
          :model="loginForm"
          :rules="rules"
          ref="ruleForm"
          class="login-form"
          status-icon
          @keyup.enter="submitClick"
        >
          <el-form-item prop="userName">
            <el-input
              v-model="loginForm.userName"
              placeholder="请输入用户名"
              size="large"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              type="password"
              v-model="loginForm.password"
              placeholder="请输入密码"
              size="large"
              :prefix-icon="Lock"
              show-password
              clearable
            />
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              class="login-btn"
              :loading="loading"
              @click="submitClick"
            >
              登 录
            </el-button>
          </el-form-item>
          <el-form-item>
            <el-button
              size="large"
              class="login-btn face-login-btn"
              :loading="faceLoading"
              @click="faceLoginVisible = true"
            >
              人脸登录
            </el-button>
          </el-form-item>
        </el-form>
        <FaceCamera v-model:visible="faceLoginVisible" :loading="faceLoading" @capture="handleFaceLogin" />

        <div class="login-footer">
          <p> 东软云医院信息管理系统</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { useRouter } from 'vue-router'
import { postReq } from '../utils/api'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useUserStore } from '../store/user.js'
import { User, Lock, FirstAidKit, Wallet, Collection } from '@element-plus/icons-vue'
import FaceCamera from './FaceCamera.vue'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const faceLoginVisible = ref(false)
const faceLoading = ref(false)

const loginForm = ref({
  userName: 'admin',
  password: 'admin123'
})

const rules = ref({
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '长度在 3 到 20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 16, message: '长度在 6 到 16 个字符', trigger: 'blur' }
  ]
})

const handleFaceLogin = (imageBase64) => {
  faceLoading.value = true
  postReq('/face/login', { imageBase64 })
    .then(resp => {
      if (resp.data.result) {
        let u = resp.data.data
        u.token = resp.data.token
        u.isAuth = true
        userStore.setAuthenticated(u)
        faceLoginVisible.value = false
        ElMessage.success('人脸登录成功')
        router.push('/home')
      } else {
        ElMessage.error(resp.data.errMsg || '人脸识别失败')
      }
    })
    .catch(() => {
      ElMessage.error('人脸登录请求失败')
    })
    .finally(() => {
      faceLoading.value = false
    })
}

const submitClick = () => {
  loading.value = true
  postReq("/user/login", loginForm.value).then(resp => {
    loading.value = false
    if (resp.data.result) {
      let u = resp.data.data
      u.token = resp.data.token
      u.isAuth = true
      userStore.setAuthenticated(u)
      router.push('/home')
    } else {
      ElMessageBox.alert(resp.data.errMsg, '提示', {})
    }
  }).catch(() => {
    loading.value = false
  })
}
</script>

<style scoped>
.login-page {
  display: flex;
  width: 100vw;
  height: 100vh;
  min-height: 600px;
  overflow: hidden;
}

/* 左侧品牌区 */
.login-left {
  position: relative;
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1a6fc4 0%, #0d4a8a 50%, #062a52 100%);
  overflow: hidden;
}

.brand-content {
  position: relative;
  z-index: 2;
  text-align: center;
  color: #fff;
  padding: 40px;
}

.brand-logo img {
  width: 90px;
  height: 90px;
  object-fit: contain;
  margin-bottom: 24px;
  filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.2));
}

.brand-title {
  font-size: 36px;
  font-weight: 700;
  margin-bottom: 12px;
  letter-spacing: 2px;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
}

.brand-subtitle {
  font-size: 18px;
  color: rgba(255, 255, 255, 0.85);
  margin-bottom: 60px;
  letter-spacing: 6px;
}

.brand-features {
  display: flex;
  justify-content: center;
  gap: 40px;
  margin-top: 20px;
}

.feature-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.8);
}

.feature-icon {
  font-size: 32px;
  color: rgba(255, 255, 255, 0.95);
}

/* 装饰圆圈 */
.decor-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.06);
  z-index: 1;
}

.circle-1 {
  width: 500px;
  height: 500px;
  top: -120px;
  right: -120px;
}

.circle-2 {
  width: 350px;
  height: 350px;
  bottom: -80px;
  left: -80px;
}

.circle-3 {
  width: 200px;
  height: 200px;
  top: 40%;
  right: 15%;
  background: rgba(255, 255, 255, 0.04);
}

/* 右侧登录区 */
.login-right {
  width: 480px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  padding: 40px;
}

.login-card {
  width: 100%;
  max-width: 400px;
  background: #fff;
  border-radius: 20px;
  padding: 48px 40px 32px;
  box-shadow: 0 8px 32px rgba(13, 74, 138, 0.12);
}

.login-header {
  text-align: center;
  margin-bottom: 32px;
}

.login-logo {
  width: 64px;
  height: 64px;
  object-fit: contain;
  margin-bottom: 16px;
}

.login-title {
  font-size: 26px;
  font-weight: 600;
  color: #1a1a2e;
  margin-bottom: 8px;
}

.login-desc {
  font-size: 14px;
  color: #8c8c8c;
}

.login-form :deep(.el-input__inner) {
  height: 46px;
  border-radius: 10px;
}

.login-form :deep(.el-input__wrapper) {
  border-radius: 10px;
  box-shadow: 0 0 0 1px #dcdfe6 inset;
  transition: box-shadow 0.3s;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px #1a6fc4 inset;
}

.login-btn {
  width: 100%;
  height: 46px;
  border-radius: 10px;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 4px;
  background: linear-gradient(135deg, #1a6fc4, #0d4a8a);
  border: none;
  transition: all 0.3s ease;
}

.login-btn:hover {
  background: linear-gradient(135deg, #2183e6, #1158a8);
  transform: translateY(-1px);
  box-shadow: 0 6px 20px rgba(26, 111, 196, 0.35);
}

.face-login-btn {
  background: #f0f6ff;
  border-color: #409eff;
  color: #409eff;
}
.face-login-btn:hover {
  background: #409eff !important;
  color: #fff !important;
  transform: translateY(-1px);
  box-shadow: 0 6px 20px rgba(64, 158, 255, 0.35);
}

.login-footer {
  text-align: center;
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
}

.login-footer p {
  font-size: 12px;
  color: #bfbfbf;
}

/* 响应式：小屏幕隐藏左侧 */
@media (max-width: 900px) {
  .login-left {
    display: none;
  }
  .login-right {
    width: 100%;
    padding: 20px;
  }
}
</style>