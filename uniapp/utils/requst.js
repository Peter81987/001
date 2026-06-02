import {useGlobalStore} from "@/stores";

const BASE_URL = "http://10.88.127.7:8080"

export const request = async (url, method, data = {}, loading = true) =>{
    let header = {}
    const store = useGlobalStore();
    if(store.accessToken && store.accessToken !== ''){
        header['token'] = store.accessToken;
    }
    return new Promise((reslove, reject) => {
        if (loading){
            uni.showLoading({
                title: '加载中'
            })
        }
        uni.request({
            url: BASE_URL + url,
            method: method || 'GET',
            header: header,
            timeout: 10000,
            data: data || {},
            success: (successData) => {
                if (loading){
                    uni.hideLoading();
                }
                const res = successData.data
                if(res.result === true){
                    reslove(res.data);
                }
                else{
                    uni.showToast({
                        title: res.errMsg && res.errMsg !== '' ? res.errMsg : '系统异常',
                        icon: 'error'
                    })
                    reject(res)
                }
            },
            fail: (msg) => {
                if (loading){
                    uni.hideLoading();
                }
                uni.showToast({
                    title: '网络连接失败',
                    icon: 'error'
                })
                reject(msg)
            }
        })
    })
}

