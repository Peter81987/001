package com.neuedu.hisweb.utils;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Component
public class DeepSeekUtils {

    @Value("${deepseek.api-key}")
    private String apiKey;

    @Value("${deepseek.base-url}")
    private String baseUrl;

    @Value("${deepseek.model}")
    private String model;

    private static final String SYSTEM_PROMPT =
            "你是东软云医院的AI智能客服助手。你的职责是回答患者关于医院服务的问题，" +
            "包括但不限于：挂号流程、科室介绍、就诊须知、医保政策等。请用友好、专业的语气回答。";

    /**
     * 调用 DeepSeek API 进行对话
     * @param userMessage 用户当前输入的消息内容
     * @param history 历史对话消息列表
     * @return AI 的回复文本；如果出错则返回错误提示语
     */
    public String chat(String userMessage, List<Map<String, Object>> history) {
        try {
            URL url = new URL(baseUrl + "/v1/chat/completions");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(60000);

            JSONObject body = new JSONObject();
            body.put("model", model);

            JSONArray messages = new JSONArray();

            JSONObject sysMsg = new JSONObject();
            sysMsg.put("role", "system");
            sysMsg.put("content", SYSTEM_PROMPT);
            messages.add(sysMsg);

            if (history != null) {
                for (Map<String, Object> msg : history) {
                    messages.add(new JSONObject(msg));
                }
            }

            JSONObject userMsg = new JSONObject();
            userMsg.put("role", "user");
            userMsg.put("content", userMessage);
            messages.add(userMsg);

            body.put("messages", messages);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = body.toJSONString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            BufferedReader br;
            if (responseCode == 200) {
                br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            } else {
                br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
            }

            StringBuilder response = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line);
            }
            br.close();

            if (responseCode != 200) {
                System.err.println("DeepSeek API error: " + response);
                // 检查是否是余额不足
                if (response.toString().contains("Insufficient Balance")) {
                    return "抱歉，AI服务暂时不可用（API余额不足），请联系管理员。";
                }
                return "抱歉，AI服务暂时不可用，请稍后再试。";
            }

            JSONObject resJson = JSONObject.parseObject(response.toString());
            JSONArray choices = resJson.getJSONArray("choices");
            if (choices != null && choices.size() > 0) {
                return choices.getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");
            }
            return "抱歉，AI服务暂时不可用，请稍后再试。";
        } catch (Exception e) {
            e.printStackTrace();
            return "抱歉，AI服务暂时不可用，请稍后再试。";
        }
    }
}
