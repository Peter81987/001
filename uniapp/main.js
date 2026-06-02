import App from './App.vue'

// #ifndef VUE3
import Vue from 'vue'
Vue.config.productionTip = false
App.mpType = 'app'
const app = new Vue({
	...App
})
app.$mount()
// #endif

// #ifdef VUE3
import {
	createSSRApp
} from 'vue'
//导入pinia
import * as Pinia from  'pinia'
import uviewPlus from '@/uni_modules/uview-plus'
export function createApp() {
	const app = createSSRApp(App);
	// 创建Pinia实例  // 将pinia实例挂载到vue实例上
	app.use(Pinia.createPinia());
	app.use(uviewPlus)
	uni.$u.setConfig({
		// 修改$u.config对象的属性
		config: {
			// 修改默认单位为rpx，相当于执行 uni.$u.config.unit = 'rpx'
			unit: 'rpx'
		},
		// 修改$u.props对象的属性
		props: {
			// 修改radio组件的size参数的默认值，相当于执行 uni.$u.props.radio.size = 30
			radio: {
				size: 15
			}
			// 其他组件属性配置
			// ......
		}
	})
	return {
		app,
		Pinia, // 此处必须将 Pinia 返回
	}
}
// #endif
