package com.neuedu.hisweb.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.neuedu.hisweb.config.BaiduAiConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 百度AI人脸识别服务类
 * 封装Token获取、人脸注册、搜索、删除接口
 */
@Service
public class BaiduAiService {

    @Autowired
    private BaiduAiConfig config;

    /** 缓存的access_token */
    private String cachedToken;

    /** token过期时间戳（毫秒） */
    private long tokenExpireTime;

    /**
     * 获取百度AI访问令牌（有缓存，过期前5分钟刷新）
     */
    public synchronized String getAccessToken() {
        if (cachedToken != null && System.currentTimeMillis() < tokenExpireTime) {
            return cachedToken;
        }
        try {
            String url = "https://aip.baidubce.com/oauth/2.0/token?grant_type=client_credentials"
                    + "&client_id=" + config.getApiKey()
                    + "&client_secret=" + config.getSecretKey();
            String result = httpGet(url);
            JSONObject json = JSON.parseObject(result);
            cachedToken = json.getString("access_token");
            tokenExpireTime = System.currentTimeMillis() + (json.getLongValue("expires_in") - 300) * 1000L;
            return cachedToken;
        } catch (Exception e) {
            throw new RuntimeException("获取百度AI令牌失败: " + e.getMessage());
        }
    }

    /**
     * 人脸注册 — 将人脸添加到百度人脸库
     * @param userId      用户ID（作为人脸库中的唯一标识）
     * @param imageBase64 人脸图片Base64编码
     */
    public JSONObject faceAdd(String userId, String imageBase64) {
        String url = "https://aip.baidubce.com/rest/2.0/face/v3/faceset/user/add?access_token=" + getAccessToken();
        Map<String, Object> params = new HashMap<>();
        params.put("image", imageBase64);
        params.put("image_type", "BASE64");
        params.put("group_id", config.getFaceGroupId());
        params.put("user_id", userId);
        params.put("user_info", userId);
        String result = httpPost(url, JSON.toJSONString(params));
        return JSON.parseObject(result);
    }

    /**
     * 人脸搜索 — 在人脸库中查找匹配的用户
     * @param imageBase64 待识别的人脸图片Base64编码
     */
    public JSONObject faceSearch(String imageBase64) {
        String url = "https://aip.baidubce.com/rest/2.0/face/v3/search?access_token=" + getAccessToken();
        Map<String, Object> params = new HashMap<>();
        params.put("image", imageBase64);
        params.put("image_type", "BASE64");
        params.put("group_id_list", config.getFaceGroupId());
        params.put("match_threshold", 80);
        String result = httpPost(url, JSON.toJSONString(params));
        return JSON.parseObject(result);
    }

    /**
     * 人脸删除 — 从百度人脸库中删除指定用户的人脸
     * @param userId 要删除的用户ID
     */
    public JSONObject faceDelete(String userId) {
        String url = "https://aip.baidubce.com/rest/2.0/face/v3/faceset/user/delete?access_token=" + getAccessToken();
        Map<String, Object> params = new HashMap<>();
        params.put("group_id", config.getFaceGroupId());
        params.put("user_id", userId);
        String result = httpPost(url, JSON.toJSONString(params));
        return JSON.parseObject(result);
    }

    /** 发送HTTP GET请求 */
    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(10000);
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close();
        return sb.toString();
    }

    /** 发送HTTP POST请求（JSON格式请求体） */
    private String httpPost(String urlStr, String body) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("百度AI接口调用失败: " + e.getMessage());
        }
    }
}
