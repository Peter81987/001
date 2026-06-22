package com.neuedu.hisweb.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 百度AI人脸识别配置类
 * 存放API Key、Secret Key和人脸库分组ID
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "baidu.ai")
public class BaiduAiConfig {

    /** 百度AI应用API Key */
    private String apiKey = "3kNR2wMnAjDC3gvHmKkRrukq";

    /** 百度AI应用Secret Key */
    private String secretKey = "2lqEWhE15cgaroF1lWHcxQggE31FH1Fy";

    /** 人脸库用户组ID，所有用户人脸存在同一组内 */
    private String faceGroupId = "his_users";
}
