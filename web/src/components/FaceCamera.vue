<template>
  <el-dialog
    :model-value="visible"
    @update:model-value="$emit('update:visible', $event)"
    title="人脸采集"
    width="500px"
    :close-on-click-modal="false"
    @open="startCamera"
    @close="stopCamera"
  >
    <div style="text-align:center;padding:0 10px;">
      <!-- 实时视频预览 -->
      <video
        ref="videoRef"
        autoplay
        playsinline
        style="width:420px;height:315px;border:2px solid #dcdfe6;border-radius:10px;object-fit:cover;background:#1a1a2e;display:block;margin:0 auto;"
      />
      <!-- 隐藏Canvas用于截图 -->
      <canvas ref="canvasRef" style="display:none" />

      <div style="margin-top:12px;height:22px;">
        <p v-if="cameraError" style="color:#f56c6c;margin:0;font-size:13px;">
          {{ cameraError }}
        </p>
        <p v-else-if="!captured" style="color:#909399;margin:0;font-size:13px;">
          请正对摄像头，确保光线充足
        </p>
        <p v-else style="color:#67c23a;margin:0;font-size:13px;">
          拍照成功，请确认或重拍
        </p>
      </div>
    </div>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">取消</el-button>
      <template v-if="!captured">
        <el-button type="primary" @click="capture" :disabled="!stream || !!cameraError">
          拍照
        </el-button>
      </template>
      <template v-else>
        <el-button @click="retake">重拍</el-button>
        <el-button type="primary" @click="confirm" :loading="loading">确认提交</el-button>
      </template>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, onUnmounted } from 'vue'

const props = defineProps({
  visible: Boolean,
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['update:visible', 'capture'])

const videoRef = ref(null)
const canvasRef = ref(null)
const stream = ref(null)
const captured = ref(false)
const cameraError = ref('')

/** 打开对话框时启动摄像头 */
async function startCamera() {
  captured.value = false
  cameraError.value = ''
  try {
    stream.value = await navigator.mediaDevices.getUserMedia({
      video: { width: 640, height: 480, facingMode: 'user' }
    })
    if (videoRef.value) {
      videoRef.value.srcObject = stream.value
      videoRef.value.poster = ''
    }
  } catch (e) {
    cameraError.value = '无法访问摄像头，请检查浏览器权限设置（需在 localhost 或 HTTPS 下使用）'
  }
}

/** 关闭对话框时停止摄像头 */
function stopCamera() {
  if (stream.value) {
    stream.value.getTracks().forEach(t => t.stop())
    stream.value = null
  }
  captured.value = false
  if (videoRef.value) {
    videoRef.value.srcObject = null
    videoRef.value.poster = ''
  }
}

/** 拍照：将视频当前帧绘制到Canvas */
function capture() {
  const video = videoRef.value
  const canvas = canvasRef.value
  if (!video || !canvas) return

  canvas.width = video.videoWidth || 640
  canvas.height = video.videoHeight || 480

  const ctx = canvas.getContext('2d')
  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)

  captured.value = true

  // 停止摄像头并显示截图
  video.srcObject = null
  stream.value.getTracks().forEach(t => t.stop())
  stream.value = null

  // 将截图设为video封面
  const dataUrl = canvas.toDataURL('image/jpeg', 0.85)
  video.poster = dataUrl
}

/** 重拍：重新启动摄像头 */
function retake() {
  captured.value = false
  if (videoRef.value) videoRef.value.poster = ''
  startCamera()
}

/** 确认：将Canvas转为Base64发送给父组件 */
function confirm() {
  const canvas = canvasRef.value
  if (!canvas) return
  const dataUrl = canvas.toDataURL('image/jpeg', 0.85)
  const base64 = dataUrl.split(',')[1]
  emit('capture', base64)
}

onUnmounted(() => {
  stopCamera()
})
</script>
