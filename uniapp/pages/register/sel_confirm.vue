<template>
  <view>
      <view class="confirm_view">
          <view class="head_text">
              <text>信息确认</text>
          </view>
          <view class="confirm_content">
              <view class="content_head"><text>患者信息：</text></view>
            <view class="content_box">
                <view class="content_title">患者姓名：
                    <text class="content_text">{{store.activeRegister.cardName}}</text>
                </view>
            </view>
              <view class="content_box">
                  <view class="content_title">患者性别：
                      <text class="content_text">{{store.activeRegister.cardGender}}</text>
                  </view>
              </view>
              <view class="content_box">
                  <view class="content_title">患者年龄：
                      <text class="content_text">{{store.activeRegister.age + store.activeRegister.ageType}}</text>
                  </view>
              </view>
              <view class="content_box">
                  <view class="content_title">身份证号：
                      <text class="content_text">{{store.activeRegister.cardIdnumber}}</text>
                  </view>
              </view>
              <view class="content_box">
                  <view class="content_title">就诊卡号：
                      <text class="content_text">{{store.activeRegister.cardNo}}</text>
                  </view>
              </view>
              <view class="content_head"><text>医生信息：</text></view>
              <view class="content_box">
                  <view class="content_title">医生姓名：
                      <text class="content_text">{{store.activeRegister.realName}}</text>
                  </view>
              </view>
              <view class="content_box">
                  <view class="content_title">医生科室：
                      <text class="content_text">{{store.activeRegister.deptName}}</text>
                  </view>
              </view>
              <view class="content_box">
                  <view class="content_title">就诊时间：
                      <text class="content_text">{{store.activeRegister.visitDate + ' ' + store.activeRegister.noon}}</text>
                  </view>
              </view>
              <view class="content_box">
                  <view class="content_title">挂号费用：
                      <text class="content_text">￥{{store.activeRegister.registFee}}.00</text>
                  </view>
              </view>
          </view>
          <view class="btn_box">
              <u-button @click="submit" type="primary" text="确认挂号并缴费"></u-button>
              <u-button
                      :custom-style="{'margin-top': '20rpx'}"
                      @click="pageData.modalData.show = true"
                      type="error"
                      text="取消挂号">
              </u-button>
          </view>
      </view>
      <u-modal
              :show="pageData.modalData.show"
              @cancel="pageData.modalData.show = false"
              @close="pageData.modalData.show = false"
              @confirm="reset();pageData.modalData.show = false"
              :showCancelButton="true"
              :title="pageData.modalData.title"
              :content='pageData.modalData.content'
              :closeOnClickOverlay="true">
      </u-modal>
    </view>
</template>

<script setup>

import {useGlobalStore} from "@/stores";
import {reactive} from "vue";
import {rawData} from "@/uni_modules/uni-forms/components/uni-forms/utils";
import {request} from "@/utils/requst";
import {goPage} from "@/utils/util";

const emit = defineEmits(['nextStep'])
const store = useGlobalStore();

const pageData = reactive({
    modalData: {
        show: false,
        title: '系统提示',
        content: '确认要取消挂号吗？'
    }
});

const init = () => {}

const submit = async () => {
    const reqParams = {
        register: {
            medicalCardId: store.activeRegister.medicalCardId,
            age: store.activeRegister.age,
            ageType: store.activeRegister.ageType,
            visitDate: store.activeRegister.visitDate,
            noon: store.activeRegister.noon,
            deptID: store.activeRegister.deptID,
            userID: store.activeRegister.userID,
            registLeID: store.activeRegister.registLeID,
            settleID: store.activeRegister.settleID,
            isBook: 0,
            registerID: store.userInfo.id,
            timeInterval: store.activeRegister.timeInterval,
            channel: 182
        },
        scheduling: {
          id: store.activeRegister.schedulingId,
          registFee: store.activeRegister.registFee
        }
    }
    const apiRes = await request('/register/add', 'POST', reqParams);

    uni.showToast({
        icon: "success",
        title: "挂号成功",
        duration: 2000,
    })
    setTimeout(function() {
        store.activeRegisterPrice = store.activeRegister.registFee
        emit('nextStep');
    }, 1000)

}

const reset = () => {
    uni.showToast({
        icon: "success",
        title: "取消成功",
        duration: 2000,
    })
    setTimeout(function() {
        store.activeRegisterPrice = '';
        emit('nextStep');
    }, 1000)
}

defineExpose({
    init,
});
</script>

<style scoped>
.btn_box{
    margin-top: 50rpx;
}
.head_text{
    margin-top: 20rpx;
    font-size: 40rpx;
    font-weight: bold;
    color: #2979ff;
    text-align: center;
}
.confirm_content{

}
.content_box{
    margin-top: 20rpx;
}
.content_title{
    font-size: 25rpx;
}
.content_text{
    font-size: 30rpx;
    font-weight: bold;
}
.content_head{
    margin-top: 20rpx;
    font-size: 30rpx;
    font-weight: bold;
    color: #2979ff;
}
</style>
