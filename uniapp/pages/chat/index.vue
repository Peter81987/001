<template>
	<view class="chat-page">
		<view class="messages" scroll-y="true" :style="{ height: scrollViewHeight }">
			<view v-for="(msg, index) in messages" :key="index"
				:class="['msg-row', msg.role === 'user' ? 'msg-right' : 'msg-left']">
				<view v-if="msg.role === 'assistant'" class="avatar ai-avatar">
					<text class="avatar-text">AI</text>
				</view>
				<view :class="['msg-bubble', msg.role === 'user' ? 'user-bubble' : 'ai-bubble']">
					<text>{{ msg.content }}</text>
				</view>
				<view v-if="msg.role === 'user'" class="avatar user-avatar">
					<text class="avatar-text">我</text>
				</view>
			</view>

			<view v-if="loading" class="msg-row msg-left">
				<view class="avatar ai-avatar">
					<text class="avatar-text">AI</text>
				</view>
				<view class="msg-bubble ai-bubble typing">
					<text>正在思考中...</text>
				</view>
			</view>
		</view>

		<view class="input-bar">
			<input class="chat-input" v-model="inputText" placeholder="请输入您的问题"
				confirm-type="send" @confirm="sendMessage" :disabled="loading" />
			<view class="send-btn" :class="{ disabled: !inputText.trim() || loading }" @click="sendMessage">
				发送
			</view>
		</view>
	</view>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import { request } from '@/utils/requst.js'

const messages = ref([
	{ role: 'assistant', content: '您好！我是东软云医院AI智能客服，有什么可以帮您的吗？' }
])

const inputText = ref('')

const loading = ref(false)

const scrollViewHeight = ref('calc(100vh - 120rpx)')

function scrollToBottom() {
	nextTick(() => {
		uni.pageScrollTo({ scrollTop: 99999, duration: 300 })
	})
}

async function sendMessage() {
	const text = inputText.value.trim()
	if (!text || loading.value) return

	messages.value.push({ role: 'user', content: text })
	inputText.value = ''
	loading.value = true
	scrollToBottom()

	try {
		const historyMessages = messages.value.slice(-10).map(m => ({
			role: m.role,
			content: m.content
		}))
		historyMessages.pop()

		const res = await request('/ai/chat', 'POST', {
			message: text,
			history: historyMessages.length > 0 ? { messages: historyMessages } : null
		}, false)

		messages.value.push({ role: 'assistant', content: res.reply })
	} catch (e) {
		messages.value.push({ role: 'assistant', content: '抱歉，服务暂时不可用，请稍后再试。' })
	} finally {
		loading.value = false
		scrollToBottom()
	}
}

onMounted(() => {
	scrollToBottom()
})
</script>

<style scoped>
.chat-page {
	display: flex;
	flex-direction: column;
	min-height: 100vh;
	background-color: #f5f5f5;
}

.messages {
	flex: 1;
	padding: 20rpx 24rpx;
	overflow-y: auto;
}

.msg-row {
	display: flex;
	align-items: flex-start;
	margin-bottom: 24rpx;
}

.msg-right {
	justify-content: flex-end;
}

.msg-left {
	justify-content: flex-start;
}

.avatar {
	width: 72rpx;
	height: 72rpx;
	border-radius: 50%;
	display: flex;
	align-items: center;
	justify-content: center;
	flex-shrink: 0;
}

.avatar-text {
	font-size: 24rpx;
	color: #fff;
	font-weight: bold;
}

.ai-avatar {
	background-color: #99CCFF;
	margin-right: 16rpx;
}

.user-avatar {
	background-color: #07c160;
	margin-left: 16rpx;
}

.msg-bubble {
	max-width: 65%;
	padding: 20rpx 28rpx;
	border-radius: 16rpx;
	font-size: 28rpx;
	line-height: 1.6;
	word-break: break-all;
}

.ai-bubble {
	background-color: #ffffff;
	color: #333;
	border-top-left-radius: 4rpx;
}

.user-bubble {
	background-color: #99CCFF;
	color: #fff;
	border-top-right-radius: 4rpx;
}

.typing {
	color: #999;
}

.input-bar {
	display: flex;
	align-items: center;
	padding: 16rpx 24rpx;
	background-color: #ffffff;
	border-top: 1rpx solid #e5e5e5;
	position: fixed;
	bottom: 0;
	left: 0;
	right: 0;
	padding-bottom: calc(16rpx + env(safe-area-inset-bottom));
}

.chat-input {
	flex: 1;
	height: 72rpx;
	background-color: #f5f5f5;
	border-radius: 36rpx;
	padding: 0 28rpx;
	font-size: 28rpx;
}

.send-btn {
	margin-left: 16rpx;
	padding: 0 32rpx;
	height: 72rpx;
	line-height: 72rpx;
	background-color: #99CCFF;
	color: #fff;
	border-radius: 36rpx;
	font-size: 28rpx;
	text-align: center;
	flex-shrink: 0;
}

.send-btn.disabled {
	opacity: 0.5;
}
</style>
