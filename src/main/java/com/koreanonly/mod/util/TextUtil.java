package com.koreanonly.mod.util;

import java.util.regex.Pattern;

/**
 * 문자열 검사에 사용되는 유틸 클래스입니다.
 */
public final class TextUtil {

    // 알파벳 A~Z, a~z 가 하나라도 포함되어 있는지 검사하는 정규식
    private static final Pattern ENGLISH_PATTERN = Pattern.compile("[a-zA-Z]");

    private TextUtil() {
    }

    /**
     * 빠른 사전 검사용 메서드입니다.
     * AI에게 굳이 물어보지 않아도 되는 "영어가 전혀 없는 문장"을 걸러내는 용도로 사용할 수 있습니다.
     * (현재 로직에서는 AI 판정을 기본으로 사용하지만, 이 메서드는 보조 수단으로 남겨둡니다.)
     */
    public static boolean containsAlphabet(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return ENGLISH_PATTERN.matcher(text).find();
    }

    /**
     * AI 응답 문자열에서 YES 또는 NO만 추출합니다.
     * AI가 "YES." 나 "결과: YES" 처럼 다른 말을 덧붙이더라도
     * 문자열 안에 YES가 포함되어 있으면 YES로 판정합니다. (NO보다 우선순위 높음에 주의)
     */
    public static boolean parseYesNo(String aiResponse) {
        if (aiResponse == null) {
            return false;
        }
        String upper = aiResponse.trim().toUpperCase();

        // "NO"만 있는 경우를 먼저 확인 (YES 안에 포함되지 않도록)
        if (upper.equals("NO")) {
            return false;
        }
        if (upper.equals("YES")) {
            return true;
        }

        // 여러 단어가 섞여 있는 경우: YES 단어가 먼저 등장하는지 확인
        int yesIndex = upper.indexOf("YES");
        int noIndex = upper.indexOf("NO");

        if (yesIndex == -1 && noIndex == -1) {
            // 둘 다 없으면 안전하게 "판정 불가 = 죽이지 않음" 처리
            return false;
        }
        if (yesIndex == -1) {
            return false;
        }
        if (noIndex == -1) {
            return true;
        }
        return yesIndex < noIndex;
    }
}
