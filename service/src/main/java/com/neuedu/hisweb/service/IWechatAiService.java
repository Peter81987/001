package com.neuedu.hisweb.service;

import com.alibaba.fastjson2.JSONObject;
import com.neuedu.hisweb.entity.JsonResult;

/**
 * AI 智能客服服务接口
 */
public interface IWechatAiService {

    /**
     * 与 AI 客服进行对话
     * @param message 用户输入的消息
     * @param history 历史对话记录（JSONObject，包含 messages 数组）
     * @return JsonResult，成功时 data 中包含 reply 字段
     */
    JsonResult<Object> chat(String message, JSONObject history);
}
