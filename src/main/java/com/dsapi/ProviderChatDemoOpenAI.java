package com.dsapi;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.IOException;

public class ProviderChatDemoOpenAI {
    public static void main(String[] args) throws IOException, InterruptedException {
        String json = """
          {
            "apiKey": "QDhkjvpoxF",
            "messages": [{"role": "user", "content": "用一句话解释什么是 API"}],
            "webSearch": false,
            "historyMode": "none"
          }
          """;

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/v1/provider/chat/completions"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> resp = HttpClient.newHttpClient()
                .send(req, HttpResponse.BodyHandlers.ofString());

        System.out.println(resp.body());
    }
}