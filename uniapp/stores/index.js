import { defineStore } from 'pinia';
import {request} from "@/utils/requst";

export const useGlobalStore = defineStore('GlobalStore', {
    state: () => ({
        accessToken: '',
        cardCnt: 0,
        userInfo: {},
        genderDic: [
            {id: 71, name: '男'},
            {id: 72, name: '女'}
        ],
        cardTypeDic: [
            {id: 185, name: '普通卡'},
            {id: 186, name: '医保卡'}
        ],
        relTypeDic: [
            {id: 187, name: '本人'},
            {id: 188, name: '配偶'},
            {id: 189, name: '子女'},
            {id: 190, name: '孙子'}
        ],
        regLevelList: [],
        activeRegister:{},
        activeRegisterPrice: '',
        noonList: ['上午','下午']
        }),
    actions: {
        refreshCardCnt(){
            request('/medicalcard/cnt/' + this.userInfo.id).then(res => {
                this.cardCnt = res;
            })
        },
        resetRegister(){
            this.activeRegister = {}
        },
        async initRegLevel(){
            const res = await request('/registlevel/page', 'GET', {
                count: 1000,
                pn: 1
            });
            this.regLevelList = res.records;
        }
    },
});
