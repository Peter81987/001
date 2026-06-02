import {useGlobalStore} from "@/stores";
import {request} from "@/utils/requst";

export function checkLogin(){
	if (!isLogin()){
		uni.showModal({
			title: '提示',
			content: '当前功能需登录才能使用，请先登录',
			cancelText: "取消", // 取消按钮的文字
			confirmText: "确认", // 确认按钮的文字
			showCancel: true, // 是否显示取消按钮，默认为 true
			cancelColor: '#f55850',
			success: (res) => {
				if(res.confirm) {
					uni.switchTab({
						url:"/pages/my/index"
					})
				}
			}
		})
	}
	else{
		return true;
	}
}

export function isLogin(){
	try{
		const store = useGlobalStore();
		if(store.accessToken && store.accessToken !== ''){
			return true;
		}
	}
	catch(err){
		return false;
	}
	return false;
}

export async function userLogin(){
	const store = useGlobalStore();
	uni.login({
		provider: 'weixin',
		success: async function (loginRes) {
			const code = loginRes.code;
			const apiRes = await request('/wechat/loginByCode', 'GET', {code: code});
			if (apiRes && apiRes.openId){
				uni.showModal({
					title: '提示',
					content: '检测到您为新用户,请完善用户信息',
					cancelText: "取消", // 取消按钮的文字
					confirmText: "去完善", // 确认按钮的文字
					showCancel: true, // 是否显示取消按钮，默认为 true
					cancelColor: '#f55850',
					success: (res) => {
						if(res.confirm) {
							uni.navigateTo({
								url:"/pages/user/index?openId="+ apiRes.openId,
							})
						}
					}
				})
			}
			else{
				store.accessToken = apiRes.token;
				store.userInfo = apiRes.userInfo;
				await store.refreshCardCnt();
				uni.switchTab({
					url:"/pages/my/index"
				})
			}
		},
	});
}

export function userLogout() {
	const store = useGlobalStore();
	store.accessToken = '';
	store.userInfo = '';
	uni.showToast({
		icon: "success",
		title: "退出登录成功"
	})
}

export function goPage(url, isTabBar = false,isNeedAuth = true){
	if (isNeedAuth && !checkLogin()){
		return false;
	}
	if (isTabBar){
		uni.switchTab({
			url: url,
		})
	}
	else {
		uni.navigateTo({
			url: url,
		})
	}
}

export function getAge(val){
	const date = new Date(Date.parse(val));
	const now=new Date()
	return now.getFullYear()-date.getFullYear();
}

export function getTimeRange(){
	var date=new Date()
	var hours = date.getHours();
	var minutes = date.getMinutes();
	var r=0
	switch(hours){
		case 7:
		case 8:
		case 14:r=1;break;
		case 9:
		case 15:r=3;break;
		case 10:
		case 16:r=5;break;
		case 11:
		case 17:r=8;break;
	}
	if(minutes>=30){
		r+=1;
	}
	return r;
}
