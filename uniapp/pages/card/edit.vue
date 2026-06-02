<template>
    <view>
            <uni-title align="center" type="h1" :title="pageData.title" color="#027fff"></uni-title>
            <view class="container">
                <view class="example">
                    <u-form
                            labelPosition="top"
                            label-width="200"
                            :model="formData"
                            :rules="formRules"
                            ref="roleForm">
                        <u-form-item
                                label="姓名"
                                prop="realname"
                                ref="roleFormItem"
                        >
                            <u-input v-model="formData.realname"></u-input>
                        </u-form-item>
                        <u-form-item
                                label="身份证号"
                                prop="idnumber"
                                ref="roleFormItem"
                        >
                            <u-input v-model="formData.idnumber"></u-input>
                        </u-form-item>
                        <u-form-item
                                label="性别"
                                prop="gender"
                                borderBottom
                                ref="roleFormItem"
                                @click="pageData.showGender = true"
                        >
                            <u-input
                                    v-model="formData.gender"
                                    disabled
                                    disabledColor="#ffffff"
                                    placeholder="请选择性别"
                                    border="none"
                            ></u-input>
                            <template #right>
                                <u-icon
                                        name="arrow-right"
                                ></u-icon>
                            </template>
                        </u-form-item>
                        <u-form-item
                            label="与本人关系"
                            prop="relationship"
                            borderBottom
                            ref="roleFormItem"
                            @click="pageData.showRelType = true"
                        >
                            <u-input
                                v-model="formData.relationship"
                                disabled
                                disabledColor="#ffffff"
                                placeholder="请选择与本人关系"
                                border="none"
                            ></u-input>
                            <template #right>
                                <u-icon
                                    name="arrow-right"
                                ></u-icon>
                            </template>
                        </u-form-item>
                        <u-form-item
                                label="电话号码"
                                prop="phone"
                                ref="roleFormItem"
                        >
                            <u-input v-model="formData.phone"></u-input>
                        </u-form-item>
                        <u-form-item
                            label="家庭住址"
                            prop="addr"
                            ref="roleFormItem"
                        >
                            <u-input v-model="formData.addr"></u-input>
                        </u-form-item>
                        <u-form-item
                                label="生日"
                                prop="birthdate"
                                ref="roleFormItem"
                                borderBottom
                                @click="pageData.showDate = true"
                        >
                            <u-input
                                    v-model="formData.birthdate"
                                    disabled
                                    disabledColor="#ffffff"
                                    placeholder="请选择日期"
                                    border="none"
                            ></u-input>
                            <template #right>
                                <u-icon
                                        name="arrow-right"
                                ></u-icon>
                            </template>
                            <u-datetime-picker
                                    ref="datetimePickerRef"
                                    :closeOnClickOverlay="true"
                                    :minDate="Date.parse('1900/1/1 00:00')"
                                    :maxDate="Date.now()"
                                    :show="pageData.showDate"
                                    v-model="pageData.dateTmp"
                                    @close="pageData.showDate = false"
                                    @cancel="pageData.showDate =false"
                                    @confirm="dateSelect"
                                    mode="date"
                            ></u-datetime-picker>
                        </u-form-item>
                        <u-form-item
                            label="卡类型"
                            prop="cardtype"
                            borderBottom
                            ref="roleFormItem"
                            @click="pageData.showCardType = true"
                        >
                            <u-input
                                v-model="formData.cardtype"
                                disabled
                                disabledColor="#ffffff"
                                placeholder="请选择卡类型"
                                border="none"
                            ></u-input>
                            <template #right>
                                <u-icon
                                    name="arrow-right"
                                ></u-icon>
                            </template>
                        </u-form-item>
                        <u-form-item>
                            <u-button type="primary" @click="submit">提交</u-button>
                        </u-form-item>
                        <u-form-item>
                            <u-button @click="reset">重置</u-button>
                        </u-form-item>
                    </u-form>
                </view>
            </view>
        <u-picker :closeOnClickOverlay="true"
                  @close="pageData.showGender=false"
                  @cancel="pageData.showGender=false"
                  @confirm="genderSelect"
                  :show="pageData.showGender"
                  :columns="pageData.genderList">
        </u-picker>
        <u-picker :closeOnClickOverlay="true"
                  @close="pageData.showCardType=false"
                  @cancel="pageData.showCardType=false"
                  @confirm="cardTypeSelect"
                  :show="pageData.showCardType"
                  :columns="pageData.cardTypeList">
        </u-picker>
        <u-picker :closeOnClickOverlay="true"
                  @close="pageData.showRelType=false"
                  @cancel="pageData.showRelType=false"
                  @confirm="realTypeSelect"
                  :show="pageData.showRelType"
                  :columns="pageData.relTypeList">
        </u-picker>
    </view>
</template>

<script setup>
import {onMounted, reactive, ref} from "vue";
import { onLoad, onShow, onReady } from '@dcloudio/uni-app';
import {request} from "@/utils/requst";
import dayjs from "dayjs/esm/index";
import {userLogin} from "@/utils/util";
import {useGlobalStore} from "@/stores";

const roleForm= ref();
const roleFormItem = ref();
const datetimePickerRef = ref();

const pageData = reactive({
    title: '新增就诊卡',
    showGender: false,
    showDate: false,
    showCardType: false,
    showRelType: false,
    genderList: [
        ['男','女']
    ],
    cardTypeList: [
        ['普通卡', '医保卡']
    ],
    relTypeList: [
        ['本人', '配偶', '子女', '孙子']
    ],
    dateTmp: dayjs(Date.now()).format('YYYY-MM-DD')
})

const store = useGlobalStore();

const emit = defineEmits(['refreshData'])

const formData = reactive({
    id: '',
    realname: '',
    cardtype: '',
    cardNo: '',
    idnumber: '',
    gender: '',
    phone: '',
    addr: '',
    birthdate: '',
    relationship: '',
    channel: '182',
    customerId: ''
});

const formRules = reactive({
    'realname': {
        type: 'string',
        required: true,
        message: '请填写姓名',
        trigger: ['blur', 'change']
    },
    'idnumber': {
        type: 'string',
        required: true,
        message: '请填写身份证号',
        trigger: ['blur', 'change']
    },
    'addr': {
        type: 'string',
        required: true,
        message: '请填写家庭住址',
        trigger: ['blur', 'change']
    },
    'gender': {
        type: 'string',
        max: 1,
        required: true,
        message: '请选择性别',
        trigger: ['blur', 'change']
    },
    'cardtype': {
        type: 'string',
        max: 3,
        required: true,
        message: '请选择卡类型',
        trigger: ['blur', 'change']
    },
    'birthdate': {
        type: 'string',
        max: 20,
        required: true,
        message: '请选择日期',
        trigger: ['blur', 'change']
    },
    'relationship': {
        type: 'string',
        max: 3,
        required: true,
        message: '请选择与本人关系',
        trigger: ['blur', 'change']
    },
})
const genderSelect = (e) => {
    formData.gender = pageData.genderList[0][e.indexs[0]];
    pageData.showGender = false;
    roleForm.value.validateField('gender')
}
const cardTypeSelect = (e) => {
    formData.cardtype = pageData.cardTypeList[0][e.indexs[0]];
    pageData.showCardType = false;
    roleForm.value.validateField('cardtype')
}
const realTypeSelect = (e) => {
    formData.relationship = pageData.relTypeList[0][e.indexs[0]];
    pageData.showRelType = false;
    roleForm.value.validateField('relationship')
}
const dateSelect = (e) => {
    formData.birthdate = dayjs(e.value).format('YYYY-MM-DD')
    pageData.showDate = false;
    roleForm.value.validateField('birthdate')
}

const submit = () => {
    let reqUrl = '/medicalcard/add'
    if (formData.id !== ''){
        // 说明是修改
        reqUrl = '/medicalcard/update';
    }
    roleForm.value.validate().then(res => {
        console.log('success', res);
        const submitData = {};
        Object.assign(submitData, formData);
        submitData.gender = store.genderDic.find((item) => item.name === submitData.gender).id;
        submitData.cardtype = store.cardTypeDic.find((item) => item.name === submitData.cardtype).id;
        submitData.relationship = store.relTypeDic.find((item) => item.name === submitData.relationship).id;
        request(reqUrl, 'POST', submitData).then(res => {
            uni.showToast({
                icon: 'success',
                title: `提交成功`
            });
        })
        emit('refreshData');
    }).catch(errors => {
    })
}

const reset = () => {
    const empty = {
        id: '',
        realname: '',
        cardtype: '',
        cardNo: '',
        idnumber: '',
        gender: '',
        phone: '',
        addr: '',
        birthdate: '',
        relationship: '',
        channel: '182',
        customerId: ''
    }
    Object.assign(formData, empty)
    roleForm.value.resetFields();
    roleForm.value.clearValidate();
}

const init = async (id) => {
    reset();
    if (id){
        pageData.title = '编辑就诊卡'
        const res = await request('/medicalcard/info/' + id, 'GET', {})
        const initData = {}
        Object.assign(initData, res)
        initData.gender = store.genderDic.find((item) => item.id === initData.gender).name;
        initData.cardtype = store.cardTypeDic.find((item) => item.id === initData.cardtype).name;
        initData.relationship = store.relTypeDic.find((item) => item.id === initData.relationship).name;
        Object.assign(formData, initData)
    }
    else{
        pageData.title = '新增就诊卡'
    }
    formData.customerId =store.userInfo.id;
}

defineExpose({
    init,
});
</script>

<style>
.container{
    height: 1100rpx;
    overflow: auto;
}
.example {
    padding: 10px;
    background-color: #fff;
}

.segmented-control {
    margin-bottom: 15px;
}

.button-group {
    margin-top: 15px;
    display: flex;
    justify-content: space-around;
}

.form-item {
    display: flex;
    align-items: center;
}
</style>
