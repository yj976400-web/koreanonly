package com.koreanonly.mod.manager;

/**
 * 플레이어 한 명에 대한 최근 검사 기록을 담는 클래스입니다.
 */
public class PlayerRecord {

    private String lastChatText = "";
    private String lastVoiceText = "";
    private String lastAiVerdict = "";       // "YES" / "NO" / ""
    private String lastAiSourceType = "";    // "채팅" / "음성"
    private boolean voiceEnabled = false;    // /ko start 로 활성화되었는지 여부

    public String getLastChatText() {
        return lastChatText;
    }

    public void setLastChatText(String lastChatText) {
        this.lastChatText = lastChatText;
    }

    public String getLastVoiceText() {
        return lastVoiceText;
    }

    public void setLastVoiceText(String lastVoiceText) {
        this.lastVoiceText = lastVoiceText;
    }

    public String getLastAiVerdict() {
        return lastAiVerdict;
    }

    public void setLastAiVerdict(String lastAiVerdict) {
        this.lastAiVerdict = lastAiVerdict;
    }

    public String getLastAiSourceType() {
        return lastAiSourceType;
    }

    public void setLastAiSourceType(String lastAiSourceType) {
        this.lastAiSourceType = lastAiSourceType;
    }

    public boolean isVoiceEnabled() {
        return voiceEnabled;
    }

    public void setVoiceEnabled(boolean voiceEnabled) {
        this.voiceEnabled = voiceEnabled;
    }
}
