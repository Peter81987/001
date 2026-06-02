<template>
  <view>
      <view class="main_container">
          <uni-card>
              <uni-title align="center" type="h1" title="我的缴费" color="#027fff"></uni-title>
              <view class="search_box">
                  <u-search
                          :clearabled="true"
                          shape="square"
                          height="55"
                          :show-action="false"
                          @change="init"
                  ></u-search>
              </view>
              <view class="status_box">
                  <uni-segmented-control :current="pageData.currStatus"
                                         :values="pageData.statusList"
                                         style-type="text"
                                         active-color="#007aff"
                                         @clickItem="onClickItem" />
              </view>
              <view class="list_box">
                  <u-list>
                      <u-list-item v-for="(item, index) in pageData.dataList">
                          <u-cell :title="item.cnt">
                              <template #icon>
                                  <u-icon name="tags"></u-icon>
                              </template>
                              费用
                          </u-cell>
                      </u-list-item>
                  </u-list>
              </view>
          </uni-card>
      </view>
  </view>
</template>

<script setup>

import {reactive} from "vue";

const pageData = reactive({
    statusList: ['待缴费', '已缴费'],
    currStatus: 0,
    dataList: [
        {id: 1, cnt: '测试数据'},
        {id: 1, cnt: '测试数据'},
        {id: 1, cnt: '测试数据'},
        {id: 1, cnt: '测试数据'},
    ]
})

const onClickItem = (e) => {
    pageData.currStatus = e.currentIndex;
    init();
}
const init = () => {
    uni.showToast({
        icon: "success",
        title: '搜索'
    })
}
</script>

<style scoped>
.main_container{
    height: 600rpx;
}
.status_box{
    margin-top: 20rpx;
}
.search_box{
    margin-top: 20rpx;
}
.list_box{
    margin-top: 20rpx;
}
</style>
