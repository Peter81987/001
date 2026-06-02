<template>
	<view>
		<uni-card>
			<uni-title align="center" type="h1" title="我的就诊卡" color="#027fff"></uni-title>
			<u-button @click="openPopup()"
								:custom-style="{'margin-top' : '20rpx', 'width': '90%'}"
								icon="plus" type="primary" plain>新增</u-button>
			<uni-card
					v-for="item in pageData.cardList"
					thumbnail="https://qiniu-web-assets.dcloud.net.cn/unidoc/zh/unicloudlogo.png"
					:key="item.id"
					:title="item.realname"
					:sub-title="store.cardTypeDic.find((v) => v.id === item.cardtype).name"
					:extra="item.cardNo">
				<text class="uni-body">
				{{store.relTypeDic.find((v) => v.id === item.relationship).name}} - {{item.phone}}
					<text style="float: right;color: red;" @click="del(item.id)"> 删除</text>
					<text style="float: right;color: blue;margin-right: 10rpx" @click="openPopup(item.id)"> 编辑</text>
				</text>
			</uni-card>
		</uni-card>
		<u-popup
				closeable
				:show="pageData.showPopup"
				@close="closePopup"
				:closeOnClickOverlay="false">
			<view>
				<Edit ref="popupRef" @refreshData="init" />
			</view>
		</u-popup>
		<u-modal
				:show="pageData.modalData.show"
				@cancel="pageData.modalData.show = false"
				@close="pageData.modalData.show = false"
				@confirm="confirmDel();pageData.modalData.show = false"
				:showCancelButton="true"
				:title="pageData.modalData.title"
				:content='pageData.modalData.content'
				:closeOnClickOverlay="true">
		</u-modal>
	</view>
</template>

<script setup>
import {reactive, ref} from "vue";
import Edit from './edit.vue'
import {onLoad} from '@dcloudio/uni-app';
import {request} from "@/utils/requst";
import {useGlobalStore} from "@/stores";
import {userLogout} from "@/utils/util";

const store = useGlobalStore();

const popupRef = ref();

const pageData = reactive({
	cardList: [],
	showPopup: false,
	activeDel: '',
	modalData: {
		show: false,
		title: '系统提示',
		content: '确认要删除数据吗？'
	}
})

const init = async () => {
	pageData.showPopup = false;
	pageData.cardList = await request('/medicalcard/list/' + store.userInfo.id, 'GET');
	await store.refreshCardCnt();
}

const openPopup = (id) => {
	popupRef.value?.init(id);
	pageData.showPopup = true;
}
const closePopup = () => {
	pageData.showPopup = false;
}

const del = (id) => {
	pageData.activeDel = id;
	pageData.modalData.show = true;
}

const confirmDel = async () => {
	await request('/medicalcard/del?id=' + pageData.activeDel, 'POST')
	uni.showToast({
		icon: 'success',
		title: `删除成功`
	});
	pageData.activeDel = ''
	await init();
}
onLoad((options) => {
	init();
});

</script>

<style>

</style>
