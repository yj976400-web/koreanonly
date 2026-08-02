package com.koreanonly.mod.manager;

import com.koreanonly.mod.api.OpenRouterClient;
import com.koreanonly.mod.config.ModConfig;
import com.koreanonly.mod.util.KoLogger;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.UUID;

/**
 * 채팅/음성 문장을 받아서 AI에게 검사를 요청하고,
 * 영어가 감지되면 플레이어를 죽이는 핵심 로직을 담당하는 클래스입니다.
 */
public final class DetectionManager {

    private static final DetectionManager INSTANCE = new DetectionManager();

    public static DetectionManager getInstance() {
        return INSTANCE;
    }

    private DetectionManager() {
    }

    /**
     * 채팅 메시지를 검사합니다.
     */
    public void handleChatMessage(ServerPlayerEntity player, String message) {
        ModConfig config = ModConfig.getInstance();
        UUID uuid = player.getUuid();
        PlayerRecord record = PlayerDataManager.getInstance().get(uuid);

        // 1. 마지막 입력 문장 저장
        record.setLastChatText(message);

        // 2. ActionBar에 표시
        if (config.isActionBar()) {
            player.sendMessage(Text.literal("마지막 입력 : " + message), true);
        }

        if (!config.isChatDetection()) {
            return;
        }

        KoLogger.info("채팅 검사 시작 (플레이어: " + player.getName().getString() + ")");

        checkAndKill(player, message, "채팅", record);
    }

    /**
     * 음성 인식 결과(STT 텍스트)를 검사합니다.
     */
    public void handleVoiceMessage(ServerPlayerEntity player, String recognizedText) {
        ModConfig config = ModConfig.getInstance();
        UUID uuid = player.getUuid();
        PlayerRecord record = PlayerDataManager.getInstance().get(uuid);

        record.setLastVoiceText(recognizedText);

        // 음성 인식 결과도 ActionBar에 표시
        if (config.isActionBar()) {
            player.sendMessage(Text.literal("음성 인식 : " + recognizedText), true);
        }

        if (!config.isVoiceDetection()) {
            return;
        }

        KoLogger.info("음성 검사 시작 (플레이어: " + player.getName().getString() + ")");

        checkAndKill(player, recognizedText, "음성", record);
    }

    /**
     * 공통 로직: AI에게 검사를 요청하고 결과에 따라 플레이어를 죽입니다.
     */
    private void checkAndKill(ServerPlayerEntity player, String text, String sourceType, PlayerRecord record) {
        if (text == null || text.isBlank()) {
            return;
        }

        OpenRouterClient.checkEnglish(text).thenAccept(result -> {
            if (!result.success) {
                KoLogger.error("AI 판정 실패: " + result.errorMessage);
                return;
            }

            record.setLastAiSourceType(sourceType);
            record.setLastAiVerdict(result.isEnglish ? "YES" : "NO");

            if (result.isEnglish) {
                KoLogger.info("AI 응답 YES (" + sourceType + ") - 플레이어: " + player.getName().getString());
                // 플레이어 처치는 서버 메인 스레드에서 실행되어야 하므로 execute로 스케줄링
                player.getServer().execute(() -> killPlayer(player, sourceType, text, record));
            } else {
                KoLogger.debug("AI 응답 NO (" + sourceType + ")");
            }
        }).exceptionally(ex -> {
            KoLogger.error("AI 검사 중 예외 발생: " + ex.getMessage());
            return null;
        });
    }

    /**
     * 플레이어를 죽이고, config에 따라 사망 메시지를 채팅에 출력합니다.
     */
    private void killPlayer(ServerPlayerEntity player, String sourceType, String detectedText, PlayerRecord record) {
        if (!player.isAlive()) {
            return;
        }

        // 즉시 사망시키기 (체력을 0 이하로 만듦)
        player.setHealth(0.0f);
        // 확실한 사망 처리를 위해 killedByDamage 대신 damage 호출도 함께 시도
        try {
            player.damage(player.getDamageSources().generic(), Float.MAX_VALUE);
        } catch (Exception ignored) {
            // 이미 죽었거나 damage 처리가 막힌 경우 무시
        }

        KoLogger.info("플레이어 사망: " + player.getName().getString() + " (사유: " + sourceType + ")");

        if (ModConfig.getInstance().isDeathMessage()) {
            broadcastDeathMessage(player, sourceType, detectedText, record);
        }
    }

    /**
     * 요청하신 형식의 사망 메시지를 서버 전체 채팅에 출력합니다.
     *
     * OOO님은 영어 사용으로 사망했습니다.
     *
     * 원인 : 음성
     *
     * 인식된 문장 :
     * hello
     *
     * 최근 채팅 :
     * 안녕하세요
     */
    private void broadcastDeathMessage(ServerPlayerEntity player, String sourceType, String detectedText, PlayerRecord record) {
        String playerName = player.getName().getString();

        StringBuilder sb = new StringBuilder();
        sb.append(playerName).append("님은 영어 사용으로 사망했습니다.\n\n");
        sb.append("원인 : ").append(sourceType).append("\n\n");

        if (sourceType.equals("음성")) {
            sb.append("인식된 문장 :\n").append(detectedText).append("\n\n");
            sb.append("최근 채팅 :\n").append(emptyToDash(record.getLastChatText()));
        } else {
            sb.append("입력한 문장 :\n").append(detectedText).append("\n\n");
            sb.append("최근 음성 :\n").append(emptyToDash(record.getLastVoiceText()));
        }

        Text message = Text.literal(sb.toString());

        if (player.getServer() != null) {
            player.getServer().getPlayerManager().broadcast(message, false);
        }
    }

    private String emptyToDash(String text) {
        return (text == null || text.isBlank()) ? "(없음)" : text;
    }
}
