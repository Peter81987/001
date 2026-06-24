package com.neuedu.hisweb.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.service.IWechatAiService;
import com.neuedu.hisweb.utils.DeepSeekUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class WechatAiServiceImpl implements IWechatAiService {

    @Autowired
    private DeepSeekUtils deepSeekUtils;

    @Override
    public JsonResult<Object> chat(String message, JSONObject history) {
        if (message == null || message.trim().isEmpty()) {
            return new JsonResult<>("消息不能为空");
        }

        List<Map<String, Object>> historyList = null;
        if (history != null) {
            Object msgs = history.get("messages");
            if (msgs instanceof List) {
                historyList = (List<Map<String, Object>>) msgs;
            }
        }

        String reply = deepSeekUtils.chat(message.trim(), historyList);

        JSONObject data = new JSONObject();
        data.put("reply", reply);

        return new JsonResult<>(data);
    }
}
