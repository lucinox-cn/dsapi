package com.dsapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * DSapi 启动类：DeepSeek 代理聊天与对外 OpenAI 风格 API。
 */
@SpringBootApplication
public class DsapiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DsapiApplication.class, args);
    }
}
