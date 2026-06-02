<template>
  <view>
      <view class="main_container">
          <uni-card>
              <uni-title align="center" type="h1" title="缴费支付" color="#027fff"></uni-title>
              待支付金额：￥{{store.activeRegisterPrice}}.00
              <u-button :custom-style="{'margin-top': '20rpx'}" type="primary" @click="submit">确认支付</u-button>
              <u-button :custom-style="{'margin-top': '20rpx'}" type="error" @click="cancel">取消支付</u-button>
          </uni-card>
      </view>
  </view>
</template>

<script setup>
import {useGlobalStore} from "@/stores";
import {goPage} from "@/utils/util";

const store = useGlobalStore();

const submit = () => {
    uni.showToast({
        icon: "success",
        title: '支付成功',
        duration: 2000,
    });
    setTimeout(function() {
        goPage('/pages/index/index', true, false)
    }, 1000)
}

const cancel = () => {
    uni.showToast({
        icon: "success",
        title: '取消支付'
    });
    goPage('/pages/index/index', true, false)
}
</script>

<style scoped>

</style>
