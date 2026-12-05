package com.dsapi;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.IOException;
import java.util.Scanner;

public class ContinueChatDemoOpenAI {

    //private static final String BASE_URL = "http://localhost:10000/v1/provider/chat/completions";
    private static final String BASE_URL = "http://dsapi.comorg.cn/v1/provider/chat/completions";
    private static final String API_KEY = "bAJYU3AWlT";
    //private static final String API_KEY = "nDVKAomsvn";
    private static final HttpClient client = HttpClient.newHttpClient();

    public static void main(String[] args) throws IOException, InterruptedException {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== 连续对话测试 ===");
        System.out.println("输入 'exit' 退出");
        System.out.println("===================\n");

        while (true) {
            System.out.print("你: ");
            String userInput = scanner.nextLine().trim();

            if ("exit".equalsIgnoreCase(userInput)) {
                System.out.println("测试结束。");
                break;
            }

            if (userInput.isEmpty()) {
                continue;
            }

            // 构建请求体
            String json = buildRequestBody(userInput);

            // 发送请求并获取回复
            String response = sendMessage(json);

            // 打印回复
            System.out.println("AI: " + extractContent(response));
            System.out.println(); // 空行分隔
        }

        scanner.close();
    }

    /**
     * 构建请求体 JSON
     */
    private static String buildRequestBody(String message) {
        return String.format("""
          {
            "apiKey": "%s",
            "messages": [{"role": "user", "content": "%s"}],
            "webSearch": false,
            "historyMode": "save"
          }
          """, API_KEY, escapeJson(message));
    }

    /**
     * 转义 JSON 字符串中的特殊字符
     */
    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * 发送消息并返回原始响应
     */
    private static String sendMessage(String json)
            throws IOException, InterruptedException {

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString());

        return resp.body();
    }

    /**
     * 简单提取 AI 回复内容（假设返回格式为 {"reply":"xxx"}）
     * 如果格式不同需要根据实际情况调整
     */
    private static String extractContent(String response) {
        // 尝试提取 "reply" 字段的值
        int startIndex = response.indexOf("\"reply\":\"");
        if (startIndex != -1) {
            startIndex += "\"reply\":\"".length();
            int endIndex = response.indexOf("\"", startIndex);
            if (endIndex != -1) {
                return response.substring(startIndex, endIndex)
                        .replace("\\n", "\n")
                        .replace("\\\"", "\"");
            }
        }

        // 如果上面匹配不到，尝试提取 "content" 字段
        startIndex = response.indexOf("\"content\":\"");
        if (startIndex != -1) {
            startIndex += "\"content\":\"".length();
            int endIndex = response.indexOf("\"", startIndex);
            if (endIndex != -1) {
                return response.substring(startIndex, endIndex)
                        .replace("\\n", "\n")
                        .replace("\\\"", "\"");
            }
        }

        // 都匹配不到则返回原始响应
        return response;
    }
}