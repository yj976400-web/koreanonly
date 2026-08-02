package com.koreanonly.mod.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.koreanonly.mod.config.ModConfig;
import com.koreanonly.mod.util.KoLogger;
import com.koreanonly.mod.util.TextUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * OpenRouter AI API와 통신하는 클래스입니다.
 * HTTP POST 로 JSON 요청을 보내고, JSON 응답을 파싱하여
 * 문장에 영어가 포함되어 있는지(YES/NO)를 판정합니다.
 */
public final class OpenRouterClient {

    private static final ScheduledExecutorService EXECUTOR =
            Executors.newScheduledThreadPool(2, r -> {
                Thread t = new Thread(r, "KoreanOnly-OpenRouter");
                t.setDaemon(true);
                return t;
            });

    private static final int MAX_RETRY = 3;

    private OpenRouterClient() {
    }

    /**
     * 결과를 담는 간단한 데이터 클래스입니다.
     */
    public static class AiResult {
        public final boolean success;
        public final boolean isEnglish;
        public final String rawResponse;
        public final long elapsedMs;
        public final String errorMessage;

        private AiResult(boolean success, boolean isEnglish, String rawResponse, long elapsedMs, String errorMessage) {
            this.success = success;
            this.isEnglish = isEnglish;
            this.rawResponse = rawResponse;
            this.elapsedMs = elapsedMs;
            this.errorMessage = errorMessage;
        }

        public static AiResult ok(boolean isEnglish, String raw, long elapsedMs) {
            return new AiResult(true, isEnglish, raw, elapsedMs, null);
        }

        public static AiResult fail(String errorMessage, long elapsedMs) {
            return new AiResult(false, false, null, elapsedMs, errorMessage);
        }
    }

    /**
     * 주어진 문장을 AI에게 보내 영어 포함 여부를 비동기로 판정합니다.
     * 네트워크 작업이므로 반드시 별도 스레드에서 실행되며, 완료되면 CompletableFuture로 결과가 전달됩니다.
     */
    public static CompletableFuture<AiResult> checkEnglish(String sentence) {
        CompletableFuture<AiResult> future = new CompletableFuture<>();
        EXECUTOR.submit(() -> future.complete(checkEnglishBlocking(sentence)));
        return future;
    }

    /**
     * 실제 HTTP 요청을 수행하는 블로킹 메서드입니다. (내부적으로 재시도 포함)
     */
    private static AiResult checkEnglishBlocking(String sentence) {
        ModConfig config = ModConfig.getInstance();
        long start = System.currentTimeMillis();

        if (config.getApiKey() == null || config.getApiKey().isBlank()) {
            return AiResult.fail("apiKey가 설정되지 않았습니다. config를 확인해주세요.", 0);
        }

        String prompt = "다음 문장에 영어(A~Z)가 포함되어 있으면 YES\n"
                + "없으면 NO만 출력해라.\n\n"
                + "문장:\n" + sentence;

        IOException lastError = null;

        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            try {
                KoLogger.debug("OpenRouter 요청 시도 " + attempt + "/" + MAX_RETRY);
                String raw = sendRequest(prompt, config);
                boolean isEnglish = TextUtil.parseYesNo(raw);
                long elapsed = System.currentTimeMillis() - start;
                KoLogger.debug("AI 응답: " + raw + " -> " + (isEnglish ? "YES" : "NO"));
                return AiResult.ok(isEnglish, raw, elapsed);
            } catch (IOException e) {
                lastError = e;
                KoLogger.error("OpenRouter 요청 실패 (시도 " + attempt + "/" + MAX_RETRY + "): " + e.getMessage());
                try {
                    // 재시도 전 잠깐 대기 (지수 백오프 느낌으로 1초, 2초, 3초)
                    Thread.sleep(1000L * attempt);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        long elapsed = System.currentTimeMillis() - start;
        String msg = lastError != null ? lastError.getMessage() : "알 수 없는 오류";
        return AiResult.fail("OpenRouter 요청이 " + MAX_RETRY + "회 모두 실패했습니다: " + msg, elapsed);
    }

    /**
     * 실제 HTTP POST 요청 1회를 수행합니다.
     */
    private static String sendRequest(String prompt, ModConfig config) throws IOException {
        URL url = new URL(config.getBaseUrl() + "/chat/completions");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        try {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; utf-8");
            conn.setRequestProperty("Authorization", "Bearer " + config.getApiKey());
            // OpenRouter는 아래 두 헤더를 권장합니다 (없어도 동작하지만 있으면 더 안정적)
            conn.setRequestProperty("HTTP-Referer", "https://github.com/koreanonly/koreanonly");
            conn.setRequestProperty("X-Title", "Korean Only Minecraft Mod");
            conn.setDoOutput(true);

            int timeoutMs = Math.max(1, config.getRequestTimeout()) * 1000;
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);

            JsonObject body = new JsonObject();
            body.addProperty("model", config.getModel());

            JsonArray messages = new JsonArray();
            JsonObject userMessage = new JsonObject();
            userMessage.addProperty("role", "user");
            userMessage.addProperty("content", prompt);
            messages.add(userMessage);
            body.add("messages", messages);

            // 응답을 짧고 단순하게 받기 위한 옵션
            // 일부 무료 모델은 답변 전에 내부적으로 "생각(reasoning)" 토큰을 먼저 소모하므로
            // max_tokens를 너무 작게 주면 실제 답(YES/NO)이 나오기 전에 잘려버립니다.
            body.addProperty("max_tokens", 100);
            body.addProperty("temperature", 0.0);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = body.toString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int statusCode = conn.getResponseCode();

            if (statusCode != 200) {
                String errorBody = readStream(conn.getErrorStream());
                throw new IOException("HTTP " + statusCode + " - " + errorBody);
            }

            String responseBody = readStream(conn.getInputStream());
            return extractContent(responseBody);

        } finally {
            conn.disconnect();
        }
    }

    /**
     * InputStream을 문자열로 읽어옵니다.
     */
    private static String readStream(java.io.InputStream inputStream) throws IOException {
        if (inputStream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    /**
     * OpenRouter의 JSON 응답에서 실제 AI가 생성한 텍스트(content)만 추출합니다.
     *
     * 응답 형태 예시:
     * {
     *   "choices": [
     *     { "message": { "role": "assistant", "content": "YES" } }
     *   ]
     * }
     */
    private static String extractContent(String jsonResponse) throws IOException {
        try {
            JsonObject root = JsonParser.parseString(jsonResponse).getAsJsonObject();

            if (root.has("error")) {
                throw new IOException("OpenRouter 오류 응답: " + root.get("error").toString());
            }

            JsonArray choices = root.getAsJsonArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new IOException("choices 배열이 비어있습니다: " + jsonResponse);
            }

            JsonObject firstChoice = choices.get(0).getAsJsonObject();
            JsonObject message = firstChoice.getAsJsonObject("message");
            if (message == null) {
                throw new IOException("응답에 message 필드가 없습니다: " + jsonResponse);
            }

            // 일부 reasoning 모델은 content가 null이고 reasoning 필드에만 텍스트가 있는 경우가 있습니다.
            if (message.has("content") && !message.get("content").isJsonNull()) {
                return message.get("content").getAsString();
            }

            if (message.has("reasoning") && !message.get("reasoning").isJsonNull()) {
                KoLogger.debug("content가 비어있어 reasoning 필드를 대신 사용합니다.");
                return message.get("reasoning").getAsString();
            }

            throw new IOException("응답에 유효한 content/reasoning 필드가 없습니다: " + jsonResponse);
        } catch (Exception e) {
            throw new IOException("JSON 파싱 실패: " + e.getMessage() + " / 원본: " + jsonResponse);
        }
    }

    public static void shutdown() {
        EXECUTOR.shutdown();
    }
}
