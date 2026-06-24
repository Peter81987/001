package com.neuedu.hisweb.controller.neusys;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.User;
import com.neuedu.hisweb.service.BaiduAiService;
import com.neuedu.hisweb.service.IUserService;
import com.neuedu.hisweb.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 人脸识别接口：录入人脸、人脸登录、删除人脸
 */
@RestController
@RequestMapping("/face")
@CrossOrigin
public class FaceController {

    @Autowired
    private BaiduAiService baiduAiService;

    @Autowired
    private IUserService userService;

    /**
     * 录入/换人脸
     * 安全限制：先搜索该人脸是否已绑定其他账号，防止一脸多账号
     */
    @PostMapping("/register")
    public JsonResult<Object> register(@RequestBody Map<String, String> params) {
        String userId = params.get("userId");
        String imageBase64 = params.get("imageBase64");

        if (userId == null || imageBase64 == null) {
            return new JsonResult<>("参数不完整");
        }

        User user = userService.getById(Integer.parseInt(userId));
        if (user == null) {
            return new JsonResult<>("用户不存在");
        }

        try {
            // 安全检测：先搜索该人脸是否已绑定其他账号
            JSONObject searchResult = baiduAiService.faceSearch(imageBase64);
            int searchCode = searchResult.getIntValue("error_code");
            if ((searchCode == 0 || "SUCCESS".equals(searchResult.getString("error_msg")))
                    && searchResult.getJSONObject("result") != null) {
                JSONArray userList = searchResult.getJSONObject("result").getJSONArray("user_list");
                if (userList != null && !userList.isEmpty()) {
                    JSONObject bestMatch = userList.getJSONObject(0);
                    double score = bestMatch.getDoubleValue("score");
                    String matchedUserId = bestMatch.getString("user_id");
                    if (score >= 80 && !userId.equals(matchedUserId)) {
                        return new JsonResult<>("该人脸已被其他账号绑定，一个人脸只能绑定一个账号");
                    }
                }
            }

            // 如已录入人脸，先删除旧人脸再录入新的（实现"换人脸"）
            if (user.getFaceRegistered() != null && user.getFaceRegistered() == 1) {
                baiduAiService.faceDelete(userId);
            }

            // 调用百度AI注册人脸
            JSONObject result = baiduAiService.faceAdd(userId, imageBase64);
            int errorCode = result.getIntValue("error_code");
            if (errorCode == 0 || "SUCCESS".equals(result.getString("error_msg"))) {
                user.setFaceRegistered(1);
                userService.updateById(user);
                JsonResult<Object> jr = new JsonResult<>();
                jr.setResult(true);
                return jr;
            } else {
                return new JsonResult<>("人脸注册失败: " + result.getString("error_msg"));
            }
        } catch (Exception e) {
            return new JsonResult<>("人脸注册失败: " + e.getMessage());
        }
    }

    /**
     * 人脸登录
     * 通过人脸识别查找匹配用户，成功后返回用户信息和JWT token
     */
    @PostMapping("/login")
    public JsonResult<User> login(HttpServletRequest request, @RequestBody Map<String, String> params) {
        String imageBase64 = params.get("imageBase64");

        if (imageBase64 == null) {
            return new JsonResult<>("请提供人脸图片");
        }

        try {
            JSONObject result = baiduAiService.faceSearch(imageBase64);
            int errorCode = result.getIntValue("error_code");
            if (errorCode != 0 && !"SUCCESS".equals(result.getString("error_msg"))) {
                return new JsonResult<>("人脸识别失败: " + result.getString("error_msg"));
            }

            JSONObject data = result.getJSONObject("result");
            if (data == null) {
                return new JsonResult<>("未识别到已注册的人脸");
            }

            JSONArray userList = data.getJSONArray("user_list");
            if (userList == null || userList.isEmpty()) {
                return new JsonResult<>("未识别到已注册的人脸");
            }

            JSONObject bestMatch = userList.getJSONObject(0);
            double score = bestMatch.getDoubleValue("score");
            if (score < 80) {
                return new JsonResult<>("人脸匹配度不足，请重新尝试");
            }

            String matchedUserId = bestMatch.getString("user_id");
            User user = userService.getById(Integer.parseInt(matchedUserId));
            if (user == null) {
                return new JsonResult<>("用户不存在");
            }

            // 登录成功，与账号密码登录逻辑一致
            request.getSession().setAttribute("user", user);
            return new JsonResult<>(user, JwtUtils.sign(user));
        } catch (Exception e) {
            return new JsonResult<>("人脸登录失败: " + e.getMessage());
        }
    }

    /**
     * 清空人脸
     * 从百度人脸库删除人脸数据，并更新数据库标记
     */
    @PostMapping("/delete")
    public JsonResult<Object> delete(@RequestBody Map<String, String> params) {
        String userId = params.get("userId");

        if (userId == null) {
            return new JsonResult<>("参数不完整");
        }

        try {
            baiduAiService.faceDelete(userId);

            User user = userService.getById(Integer.parseInt(userId));
            if (user != null) {
                user.setFaceRegistered(0);
                userService.updateById(user);
            }
            JsonResult<Object> jr = new JsonResult<>();
            jr.setResult(true);
            return jr;
        } catch (Exception e) {
            return new JsonResult<>("删除人脸失败: " + e.getMessage());
        }
    }
}
