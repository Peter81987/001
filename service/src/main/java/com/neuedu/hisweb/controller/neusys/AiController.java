package com.neuedu.hisweb.controller.neusys;

import com.alibaba.fastjson2.JSONObject;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.service.IWechatAiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Autowired
    private IWechatAiService wechatAiService;

    /**
     * AI 聊天接口
     * 前端通过 POST /ai/chat 发送消息
     * 请求体示例：{"message": "如何挂号？", "history": {"messages": [...]}}
     * 响应体示例：{"result": true, "data": {"reply": "您好！您可以通过..."}}
     */
    @PostMapping(value = "/chat")
    public JsonResult<Object> chat(@RequestBody JSONObject body) {
        String message = body.getString("message");
        JSONObject history = body.getJSONObject("history");
        return wechatAiService.chat(message, history);
    }
}
