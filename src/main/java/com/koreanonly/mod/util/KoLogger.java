package com.koreanonly.mod.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.koreanonly.mod.config.ModConfig;

/**
 * 콘솔에 "[KO] ..." 형태로 로그를 출력하는 유틸 클래스입니다.
 * debug=true 일 때만 상세 로그(debug 메서드)가 출력됩니다.
 */
public final class KoLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger("KoreanOnly");
    private static final String PREFIX = "[KO] ";

    private KoLogger() {
    }

    public static void info(String message) {
        LOGGER.info(PREFIX + message);
    }

    public static void warn(String message) {
        LOGGER.warn(PREFIX + message);
    }

    public static void error(String message) {
        LOGGER.error(PREFIX + message);
    }

    public static void error(String message, Throwable t) {
        LOGGER.error(PREFIX + message, t);
    }

    /**
     * config의 debug 옵션이 true일 때만 출력되는 상세 로그입니다.
     */
    public static void debug(String message) {
        try {
            if (ModConfig.getInstance().isDebug()) {
                LOGGER.info(PREFIX + "[DEBUG] " + message);
            }
        } catch (Exception e) {
            // config 초기화 전에 호출된 경우 무시
        }
    }
}
