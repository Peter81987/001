<template>
  <view>
      <view>
          <view class="card_view"
                :class="pageData.activeCard === item.id ? 'card_active' : ''"
                v-for="(item) in pageData.cardList"
                :key="item.id">
              <uni-card
                      @click="pageData.activeCard = item.id"
                      thumbnail="https://qiniu-web-assets.dcloud.net.cn/unidoc/zh/unicloudlogo.png"
                      :title="item.realname"
                      :sub-title="store.cardTypeDic.find((v) => v.id === item.cardtype).name"
                      :extra="item.cardNo">
                  <text class="uni-body">
                      {{store.relTypeDic.find((v) => v.id === item.relationship).name}} - {{item.idnumber}}
                  </text>
              </uni-card>
          </view>
          <u-button @click="init">刷新</u-button>
          <u-button :custom-style="{'margin-top': '20rpx'}" type="primary" @click="submit">下一步</u-button>
      </view>
  </view>
</template>

<script setup>
import {reactive} from "vue";
import {useGlobalStore} from "@/stores";
import {onLoad} from '@dcloudio/uni-app';
import {request} from "@/utils/requst";
import {getAge} from "@/utils/util";

const emit = defineEmits(['nextStep'])

const store = useGlobalStore();
const pageData = reactive({
    cardList: [],
    activeCard: '',
})
const submit = () => {
    if (pageData.activeCard === ''){
        uni.showToast({
            icon: 'error',
            title: '请选择就诊卡'
        })
        return;
    }
    store.activeRegister.medicalCardId = pageData.activeCard;
    store.activeRegister.cardNo = pageData.cardList.find(v => v.id = pageData.activeCard).cardNo;
    store.activeRegister.cardGender = store.genderDic.find((item) => item.id === pageData.cardList.find(v => v.id = pageData.activeCard).gender).name;;
    store.activeRegister.cardName = pageData.cardList.find(v => v.id = pageData.activeCard).realname;
    store.activeRegister.cardIdnumber = pageData.cardList.find(v => v.id = pageData.activeCard).idnumber;
    store.activeRegister.age = getAge(pageData.cardList.find(v => v.id = pageData.activeCard).birthdate)
    store.activeRegister.ageType = '岁'
    store.activeRegister.settleID = pageData.cardList.find(v => v.id = pageData.activeCard).cardtype;
    pageData.activeCard = '';
    emit('nextStep');
}

const init = async () => {
    pageData.cardList = await request('/medicalcard/list/' + store.userInfo.id, 'GET');
}

defineExpose({
    init,
});

onLoad((options) => {
    init();
});
</script>

<style scoped>
.card_view{
    margin-bottom: 10rpx;
}
.card_active{
    border: 1px blue solid;
}
</style>
