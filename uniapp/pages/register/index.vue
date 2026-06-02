<template>
  <view>
      <uni-card title="预约挂号"
                :isFull="false">
          <view class="main_container">
              <view @click="backStep" class="back_btn">
                  <image src="../../static/img/back.png" alt="" />
              </view>
              <view class="main_step">
                  <uni-steps :options="pageData.stepList" :active="pageData.stepActive" />
              </view>
              <view class="step_container">
                  <view class="step_view">
                      <Card ref="cardViewRef" v-show="pageData.stepActive === 0" @nextStep="nextStep" />
                      <Dept ref="deptViewRef" v-show="pageData.stepActive === 1" @nextStep="nextStep" />
                      <Doctor ref="doctorViewRef" v-show="pageData.stepActive === 2" @nextStep="nextStep" />
                      <Confirm ref="confirmViewRef" v-show="pageData.stepActive === 3" @nextStep="jumpToPayment"></Confirm>
                  </view>
              </view>
          </view>
      </uni-card>
  </view>
</template>

<script setup>
import Card from './sel_card.vue'
import Dept from './sel_dept.vue'
import Doctor from './sel_doctor.vue'
import Confirm from './sel_confirm.vue'
import {onLoad} from '@dcloudio/uni-app';
import {reactive, ref} from "vue";
import {useGlobalStore} from "@/stores";
import {goPage} from "@/utils/util";

const cardViewRef = ref();
const deptViewRef = ref();
const doctorViewRef = ref();
const confirmViewRef = ref();

const store = useGlobalStore();

const pageData = reactive({
    stepActive: 0,
    stepList: [
        {
            title: '选择就诊卡'
        },
        {
            title: '选择科室'
        },
        {
            title: '选择医生'
        },
        {
            title: '信息确认'
        },

    ]
})

const nextStep = () =>  {
    if (pageData.stepActive !== 3){
        pageData.stepActive = pageData.stepActive + 1;
    }
    initViewByActiveId();
}

const backStep = () => {
    if (pageData.stepActive !== 0){
        pageData.stepActive = pageData.stepActive - 1;
    }
}

const jumpToPayment = () => {
    pageData.stepActive = 0;
    if (store.activeRegisterPrice !== ''){
        goPage('/pages/payment/pay', false, true)
    }
    store.resetRegister();
}

const initViewByActiveId = () => {
    switch (pageData.stepActive){
        case 0:
            cardViewRef.value?.init();
            break;
        case 1:
            deptViewRef.value?.init();
            break;
        case 2:
            doctorViewRef.value?.init();
            break;
        case 3:
            confirmViewRef.value?.init();
            break;
        default:
            console.error('invalid active view');
            break;
    }
}


onLoad((options) => {
    store.resetRegister();
    pageData.stepActive = 0;
    initViewByActiveId();
});
</script>

<style scoped>
.main_container{
    height: 1200rpx;
}
.step_container{
    height: 1000rpx;
    margin-top: 20rpx;
    overflow: auto;
}
.back_btn{
    width: 100rpx;
    position: absolute;
    bottom: 120rpx;
    left: 27rpx;
    background-color: cornflowerblue;
    border: 1rpx black;
    border-radius: 15rpx;
    padding-top: 10rpx;
    z-index: 9999;
    opacity: 0.8;
}
.back_btn image{
    width: 80rpx;
    height: 80rpx;
    margin-left: 8rpx;
}
.main_step{
}
</style>
