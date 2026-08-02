package com.koreanonly.mod.config;

import com.koreanonly.mod.util.KoLogger;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * config/koreanonly.properties 파일을 읽고 쓰는 클래스입니다.
 * 모드의 모든 설정값은 이 클래스를 통해서만 접근합니다.
 */
public class ModConfig {

    private static final String FILE_NAME = "koreanonly.properties";
    private static ModConfig instance;

    private final Path configPath;
    private final Properties properties = new Properties();

    // ===== 설정 항목 =====
    private String apiKey = "";
    private String baseUrl = "https://openrouter.ai/api/v1";
    private String model = "openrouter/free";
    private boolean chatDetection = true;
    private boolean voiceDetection = true;
    private boolean actionBar = true;
    private boolean deathMessage = true;
    private boolean debug = false;
    private int requestTimeout = 30;
    private String language = "ko";
    private String voskModelPath = "config/koreanonly/vosk-model";

    private ModConfig() {
        this.configPath = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static ModConfig getInstance() {
        if (instance == null) {
            instance = new ModConfig();
        }
        return instance;
    }

    /**
     * config 파일을 불러옵니다. 파일이 없으면 기본값으로 새로 만듭니다.
     */
    public void load() {
        if (!Files.exists(configPath)) {
            KoLogger.info("config 파일이 없어 새로 생성합니다: " + configPath);
            save();
            return;
        }

        try (InputStream in = Files.newInputStream(configPath)) {
            properties.load(in);

            apiKey = properties.getProperty("apiKey", apiKey);
            baseUrl = properties.getProperty("baseUrl", baseUrl);
            model = properties.getProperty("model", model);
            chatDetection = Boolean.parseBoolean(properties.getProperty("chatDetection", String.valueOf(chatDetection)));
            voiceDetection = Boolean.parseBoolean(properties.getProperty("voiceDetection", String.valueOf(voiceDetection)));
            actionBar = Boolean.parseBoolean(properties.getProperty("actionBar", String.valueOf(actionBar)));
            deathMessage = Boolean.parseBoolean(properties.getProperty("deathMessage", String.valueOf(deathMessage)));
            debug = Boolean.parseBoolean(properties.getProperty("debug", String.valueOf(debug)));
            try {
                requestTimeout = Integer.parseInt(properties.getProperty("requestTimeout", String.valueOf(requestTimeout)));
            } catch (NumberFormatException e) {
                KoLogger.error("requestTimeout 값이 올바르지 않아 기본값(30)을 사용합니다.");
                requestTimeout = 30;
            }
            language = properties.getProperty("language", language);
            voskModelPath = properties.getProperty("voskModelPath", voskModelPath);

            KoLogger.info("config 로드 완료 (" + configPath + ")");

            if (apiKey == null || apiKey.isBlank()) {
                KoLogger.error("apiKey 값이 비어있습니다! config/" + FILE_NAME + " 파일에 OpenRouter API 키를 입력해주세요.");
            }
        } catch (IOException e) {
            KoLogger.error("config 파일을 읽는 중 오류가 발생했습니다: " + e.getMessage());
        }
    }

    /**
     * 현재 설정값을 config 파일로 저장합니다.
     */
    public void save() {
        properties.setProperty("apiKey", apiKey == null ? "" : apiKey);
        properties.setProperty("baseUrl", baseUrl);
        properties.setProperty("model", model);
        properties.setProperty("chatDetection", String.valueOf(chatDetection));
        properties.setProperty("voiceDetection", String.valueOf(voiceDetection));
        properties.setProperty("actionBar", String.valueOf(actionBar));
        properties.setProperty("deathMessage", String.valueOf(deathMessage));
        properties.setProperty("debug", String.valueOf(debug));
        properties.setProperty("requestTimeout", String.valueOf(requestTimeout));
        properties.setProperty("language", language);
        properties.setProperty("voskModelPath", voskModelPath);

        try {
            if (!Files.exists(configPath.getParent())) {
                Files.createDirectories(configPath.getParent());
            }
            try (OutputStream out = Files.newOutputStream(configPath)) {
                properties.store(out, "Korean Only Mod Config - apiKey는 절대 다른 사람과 공유하지 마세요.");
            }
        } catch (IOException e) {
            KoLogger.error("config 파일을 저장하는 중 오류가 발생했습니다: " + e.getMessage());
        }
    }

    /**
     * /ko reload 명령어에서 사용됩니다. 파일을 다시 읽어 설정을 갱신합니다.
     */
    public void reload() {
        load();
    }

    // ===== Getter / Setter =====

    public String getApiKey() {
        return apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getModel() {
        return model;
    }

    public boolean isChatDetection() {
        return chatDetection;
    }

    public boolean isVoiceDetection() {
        return voiceDetection;
    }

    public boolean isActionBar() {
        return actionBar;
    }

    public boolean isDeathMessage() {
        return deathMessage;
    }

    public boolean isDebug() {
        return debug;
    }

    public int getRequestTimeout() {
        return requestTimeout;
    }

    public String getLanguage() {
        return language;
    }

    public String getVoskModelPath() {
        return voskModelPath;
    }
}
