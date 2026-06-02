<template>
  <view>
      <ccTwoCateNew colors="#2979ff" :current="pageData.currentTwo"
                    :classList="pageData.categoryList"
                    :dataList="pageData.dataList"
                     :hideShow="true"
                    @cateClick="cateClick" @itemClick="itemClick">
      </ccTwoCateNew>
  </view>
</template>

<script setup>
import ccTwoCateNew from "@/pages/common/cc-two-cate/components/cc-twoCateNew/cc-twoCateNew.vue";
import {reactive} from "vue";
import {request} from "@/utils/requst";
import {onLoad} from '@dcloudio/uni-app';
import {useGlobalStore} from "@/stores";

const emit = defineEmits(['nextStep'])

const store = useGlobalStore();
const pageData = reactive({//分类列表
    categoryList: [],
    // 选中序列
    currentTwo: 0,
    // 右边列表数据
    dataList: []
})

const cateClick = (item, index) => {
  pageData.currentTwo = index;
  initDeptList(item.id);
}

const itemClick = (e) => {
    store.activeRegister.deptID = e.id;
    store.activeRegister.deptName = e.deptName;
    emit('nextStep');
}

const init = async () => {
    const constantRes = await request('/constantitem/page', 'GET', {
        ctype: 1,
        count: 1000,
        pn: 1
    })
    pageData.categoryList = constantRes.records;
    if (pageData.categoryList.length > 0){
        const firstId = pageData.categoryList[0].id;
        await initDeptList(firstId);
    }
}

const initDeptList = async (id) => {
    const deptRes = await request('/department/page', 'GET', {
        ctype: id,
        count: 1000,
        pn: 1
    });
    pageData.dataList = deptRes.records;
}

defineExpose({
    init,
});

onLoad((options) => {
    init();
});
</script>

<style scoped>
.btn_box{
    float: left;
    position: absolute;

}
</style>
