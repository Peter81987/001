<template>
	<view>
		<uni-card>
				<uni-title align="center" type="h1" title="个人信息" color="#027fff"></uni-title>
				<view class="container">
						<view class="example">
							<u-form
									labelPosition="top"
									label-width="200"
											 :model="formData"
											 :rules="formRules"
											 ref="roleForm">
								<u-form-item
										label="姓名"
										prop="realName"
										ref="roleFormItem"
								>
									<u-input v-model="formData.realName"></u-input>
								</u-form-item>
								<u-form-item
										label="身份证号"
										prop="idnumber"
										ref="roleFormItem"
								>
									<u-input v-model="formData.idnumber"></u-input>
								</u-form-item>
								<u-form-item
										label="性别"
										prop="gender"
										borderBottom
										ref="roleFormItem"
										@click="pageData.showGender = true"
								>
									<u-input
											v-model="formData.gender"
											disabled
											disabledColor="#ffffff"
											placeholder="请选择性别"
											border="none"
									></u-input>
									<template #right>
										<u-icon
												name="arrow-right"
										></u-icon>
									</template>
								</u-form-item>
								<u-form-item
										label="电话号码"
										prop="phone"
										ref="roleFormItem"
								>
									<u-input v-model="formData.phone"></u-input>
								</u-form-item>
								<u-form-item
										label="生日"
										prop="birthdate"
										ref="roleFormItem"
										borderBottom
										@click="pageData.showDate = true"
								>
									<u-input
											v-model="formData.birthdate"
											disabled
											disabledColor="#ffffff"
											placeholder="请选择日期"
											border="none"
									></u-input>
									<template #right>
										<u-icon
												name="arrow-right"
										></u-icon>
									</template>
									<u-datetime-picker
											ref="datetimePickerRef"
											:closeOnClickOverlay="true"
											:show="pageData.showDate"
											v-model="pageData.dateTmp"
											@close="pageData.showDate = false"
											@cancel="pageData.showDate =false"
											@confirm="dateSelect"
											mode="date"
									></u-datetime-picker>
								</u-form-item>
								<u-form-item>
									<u-button type="primary" @click="submit">提交</u-button>
								</u-form-item>
								<u-form-item>
									<u-button @click="reset">重置</u-button>
								</u-form-item>
							</u-form>
						</view>
				</view>
		</uni-card>
		<u-picker :closeOnClickOverlay="true"
							@close="pageData.showGender=false"
							@cancel="pageData.showGender=false"
							@confirm="genderSelect"
							:show="pageData.showGender"
							:columns="pageData.genderList">

		</u-picker>
	</view>
</template>

<script setup>
import {onMounted, reactive, ref} from "vue";
import { onLoad, onShow, onReady } from '@dcloudio/uni-app';
import {request} from "@/utils/requst";
import dayjs from "dayjs/esm/index";
import {userLogin} from "@/utils/util";
import {useGlobalStore} from "@/stores";

const roleForm= ref();
const roleFormItem = ref();
const datetimePickerRef = ref();
const pageData = reactive({
	showGender: false,
	showDate: false,
	genderList: [
		['男','女']
	],
	dateTmp: ''
})
const openId = ref('');

const store = useGlobalStore();


const formatter = (type, value) => {
	if (type === 'year') {
		return `${value}年`;
	}
	if (type === 'month') {
		return `${value}月`;
	}
	if (type === 'day') {
		return `${value}日`;
	}
	return value;
};

const formData = reactive({
	id: '',
	realName: '',
	idnumber: '',
	gender: '',
	phone: '',
	birthdate: ''
});

const formRules = reactive({
	'realName': {
		type: 'string',
		required: true,
		message: '请填写姓名',
		trigger: ['blur', 'change']
	},
	'idnumber': {
		type: 'string',
		required: true,
		message: '请填写身份证号',
		trigger: ['blur', 'change']
	},
	'gender': {
		type: 'string',
		max: 1,
		required: true,
		message: '请选择性别',
		trigger: ['blur', 'change']
	},
})
const genderSelect = (e) => {
	formData.gender = pageData.genderList[0][e.indexs[0]];
	pageData.showGender = false;
	roleForm.value.validateField('gender')
}
const dateSelect = (e) => {
	formData.birthdate = dayjs(e.value).format('YYYY-MM-DD')
	pageData.showDate = false;
}

const submit = () => {
	let regFlag = false;
	if (openId.value !== ''){
		// 说明是新注册
		regFlag = true;
	}
	roleForm.value.validate().then(res => {
		let reqUrl = '/customer/update'
		if (regFlag){
			reqUrl = '/wechat/reg/' + openId.value;
		}
		const submitData = {};
		Object.assign(submitData, formData);
		submitData.gender = store.genderDic.find((item) => item.name === submitData.gender).id;
		request(reqUrl, 'POST', submitData).then(res => {
			uni.showToast({
				icon: 'success',
				title: `提交成功`
			});
			if (regFlag){
				// 重新做一次登录
				userLogin();
			}
		})
	}).catch(errors => {
	})
}

const reset = () => {
	roleForm.value.resetFields();
	roleForm.value.clearValidate();
}

const init = async () => {
	if (openId.value !== ''){
		return false;
	}
	const res = await request('/customer/info/' + store.userInfo.id, 'GET', {})
	const initData = {}
	Object.assign(initData, res)
	initData.gender = store.genderDic.find((item) => item.id === initData.gender).name;
	Object.assign(formData, initData)
}

onLoad((options) => {
	if (options.openId){
		openId.value = options.openId;
	}
	init();
});

onReady(() => {
	// 微信小程序需要用此写法
	datetimePickerRef.value.setFormatter(formatter);
})


</script>

<style>
.container{
}
.example {
	 padding: 10px;
	 background-color: #fff;
 }

.segmented-control {
	margin-bottom: 15px;
}

.button-group {
	margin-top: 15px;
	display: flex;
	justify-content: space-around;
}

.form-item {
	display: flex;
	align-items: center;
}
</style>
