<template>
  <view>
      <view class="sel_group">
          <view class="text">
              <text>选择挂号日期</text>
          </view>
          <view class="sel">
              <UniDatetimePickerExt
                      type="date"
                      :clear-icon="false"
                      v-model="pageData.selectDate"
                      @change="dateSelect" />
          </view>
      </view>
      <view class="sel_group">
          <view class="text">
              <text>选择挂号级别</text>
          </view>
          <view class="sel">
              <uni-segmented-control :current="pageData.currLevelIdx"
                                     :values="store.regLevelList.map(v => v.registName)"
                                     :active-color="'#007aff'"
                                     @clickItem="clickLevelItem" />
          </view>
      </view>
      <view class="sel_group">
          <view class="text">
              <text>选择时间段</text>
          </view>
          <view class="sel">
              <uni-segmented-control :current="pageData.currNoonIdx"
                                     :values="store.noonList"
                                     :active-color="'#007aff'"
                                     @clickItem="clickNoonItem" />
          </view>
      </view>
      <view class="doc_view">
          <text>医生列表</text>
          <view class="card_list">
              <view class="empty" v-if="pageData.doctorList.length === 0">
                  <text>暂无可挂号源</text>
              </view>
              <view class="card_view"
                    :class="pageData.activeCard === item.id ? 'card_active' : ''"
                    v-for="(item) in pageData.doctorList"
                    :key="item.id">
                  <uni-card
                      thumbnail="https://qiniu-web-assets.dcloud.net.cn/unidoc/zh/unicloudlogo.png"
                      :title="item.realName"
                      :sub-title="'余号:' + (item.registQuota - item.regNum)"
                      :extra="item.registName">
                      <text class="uni-body">
                          挂号费用: ￥{{item.registFee}}.00
                          <text v-if="(item.registQuota - item.regNum) > 0" @click="submitData(item.id)" style="color: blue;float: right">挂号</text>
                          <text v-else style="color: #bbbbbb;float: right">暂无余号</text>
                      </text>
                  </uni-card>
              </view>
          </view>
      </view>
  </view>
</template>

<script setup>
import {reactive, ref} from "vue";
import {onLoad} from '@dcloudio/uni-app';
import {useGlobalStore} from "@/stores";
import UniDatetimePickerExt from "../../uni_modules/uni-datetime-picker-ext/components/uni-datetime-picker/uni-datetime-picker-ext.vue"
import dayjs from "dayjs/esm/index";
import {request} from "@/utils/requst";
import {getTimeRange} from "@/utils/util";

const emit = defineEmits(['nextStep'])

const store = useGlobalStore();

const pageData = reactive({
    currLevel: '',
    currNoon: '',
    currLevelIdx: 1,
    currNoonIdx: 0,
    selectDate: '',
    doctorList: [],
    showDate: false,

})

const clickLevelItem = async (e) => {
  pageData.currLevel = store.regLevelList[e.currentIndex].id
    await refreshDoctorList();
}
const clickNoonItem = async (e) => {
    pageData.currNoon = store.noonList[e.currentIndex]
    await refreshDoctorList();
}
const init = async () => {
    await store.initRegLevel();
    if (store.regLevelList.length > 0){
        pageData.currLevel = store.regLevelList[pageData.currLevelIdx].id;
    }
    if (store.noonList.length > 0){
        pageData.currNoon = store.noonList[pageData.currNoonIdx];
    }
    const dateNow = new Date();
    pageData.selectDate = dayjs(dateNow).format('YYYY-MM-DD')
    await refreshDoctorList();
}
const dateSelect = async (e) => {
    await refreshDoctorList();
}

const refreshDoctorList = async () => {
    const reqParams = {
        start: pageData.selectDate,
        end: pageData.selectDate,
        count:1000,
        pn:1,
        regLevel: pageData.currLevel,
        noon: pageData.currNoon,
        deptId: store.activeRegister.deptID
    }
    const resDocList = await request('/scheduling/page', 'GET', reqParams);
    pageData.doctorList = resDocList.records;
}

const submitData = async (id) => {
    store.activeRegister.visitDate = pageData.selectDate;
    store.activeRegister.noon = pageData.currNoon;
    store.activeRegister.userID = pageData.doctorList.find(v => v.id = id).userID;
    store.activeRegister.realName = pageData.doctorList.find(v => v.id = id).realName;
    store.activeRegister.registLeID = pageData.currLevel;
    store.activeRegister.timeInterval = getTimeRange();
    store.activeRegister.registFee = pageData.doctorList.find(v => v.id = id).registFee;
    store.activeRegister.schedulingId = id;
    emit('nextStep');
}

const confirmRegister = () => {
}

defineExpose({
    init,
});

onLoad(async (options) => {
    await init();
});
</script>

<style lang="scss" scoped>
.sel_group .text{
    margin-bottom: 10rpx;
    text-align: center;
}
.sel_group .sel{
    margin-bottom: 10rpx;
}
.doc_view{
  margin-top: 50rpx;
}
.empty{
   text-align: center;
    margin-top: 100rpx;
    font-weight: bold;
    color: #888888;
    font-size: 30rpx;
}
</style>
