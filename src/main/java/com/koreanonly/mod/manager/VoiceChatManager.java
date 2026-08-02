package com.koreanonly.mod.manager;

import com.koreanonly.mod.config.ModConfig;
import com.koreanonly.mod.util.KoLogger;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.vosk.Recognizer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple Voice Chat API 연동을 담당하는 매니저 클래스입니다.
 *
 * 흐름:
 * 1. 플레이어가 /ko start 실행 -> 해당 플레이어용 OpusDecoder + Vosk Recognizer 생성
 * 2. 마이크 패킷(Opus 인코딩) 수신 -> Opus 디코딩(PCM) -> 48000Hz -> 16000Hz로 다운샘플링
 * 3. Vosk Recognizer에 PCM 데이터 주입 -> 문장이 끝났다고 판단되면 최종 텍스트(finalResult) 획득
 * 4. 인식된 텍스트를 DetectionManager로 전달하여 AI(OpenRouter) 판정 및 사망 처리
 */
public final class VoiceChatManager {

    private static final VoiceChatManager INSTANCE = new VoiceChatManager();

    public static VoiceChatManager getInstance() {
        return INSTANCE;
    }

    // Simple Voice Chat 오디오 샘플레이트 (고정값)
    private static final int SVC_SAMPLE_RATE = 48000;
    // Vosk 영어 모델이 기대하는 샘플레이트
    private static final int VOSK_SAMPLE_RATE = 16000;
    // 다운샘플링 비율 (48000 / 16000 = 3)
    private static final int DOWNSAMPLE_RATIO = SVC_SAMPLE_RATE / VOSK_SAMPLE_RATE;

    private final Map<UUID, PlayerVoiceSession> sessions = new ConcurrentHashMap<>();

    private VoicechatServerApi voicechatApi;

    private VoiceChatManager() {
    }

    /**
     * 플레이어 한 명의 음성 인식 세션(디코더 + 인식기)을 담는 내부 클래스입니다.
     */
    private static class PlayerVoiceSession {
        final OpusDecoder decoder;
        final Recognizer recognizer;

        PlayerVoiceSession(OpusDecoder decoder, Recognizer recognizer) {
            this.decoder = decoder;
            this.recognizer = recognizer;
        }
    }

    /**
     * Simple Voice Chat 플러그인 초기화 시 호출됩니다. (KoreanOnlyVoicechatPlugin 에서 호출)
     */
    public void initialize(VoicechatServerApi api) {
        this.voicechatApi = api;
        KoLogger.info("Simple Voice Chat API 연동 완료");
    }

    /**
     * /ko start - 해당 플레이어의 음성 인식을 시작합니다.
     */
    public void startListening(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();

        if (!VoskManager.getInstance().isReady()) {
            player.sendMessage(net.minecraft.text.Text.literal(
                    "Vosk 모델이 로드되지 않아 음성 인식을 시작할 수 없습니다. 서버 콘솔 로그를 확인해주세요."), false);
            return;
        }

        if (voicechatApi == null) {
            player.sendMessage(net.minecraft.text.Text.literal(
                    "Simple Voice Chat이 아직 준비되지 않았습니다."), false);
            return;
        }

        OpusDecoder decoder = voicechatApi.createDecoder();
        Recognizer recognizer;
        try {
            recognizer = new Recognizer(VoskManager.getInstance().getModel(), VOSK_SAMPLE_RATE);
        } catch (Exception e) {
            KoLogger.error("Vosk Recognizer 생성 실패: " + e.getMessage());
            player.sendMessage(net.minecraft.text.Text.literal(
                    "음성 인식기 생성에 실패했습니다. 서버 콘솔 로그를 확인해주세요."), false);
            return;
        }

        sessions.put(uuid, new PlayerVoiceSession(decoder, recognizer));
        PlayerDataManager.getInstance().get(uuid).setVoiceEnabled(true);
        KoLogger.info("음성 인식 시작: " + player.getName().getString());
    }

    /**
     * /ko stop - 해당 플레이어의 음성 인식을 중지합니다.
     */
    public void stopListening(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        PlayerVoiceSession session = sessions.remove(uuid);

        if (session != null) {
            try {
                session.recognizer.close();
            } catch (Exception e) {
                KoLogger.error("Recognizer 종료 중 오류: " + e.getMessage());
            }
        }

        PlayerDataManager.getInstance().get(uuid).setVoiceEnabled(false);
        KoLogger.info("음성 인식 중지: " + player.getName().getString());
    }

    public boolean isListening(UUID uuid) {
        return sessions.containsKey(uuid);
    }

    /**
     * 마이크 패킷 이벤트에서 호출됩니다. (KoreanOnlyVoicechatPlugin 에서 등록)
     * Opus -> PCM 디코딩 -> 다운샘플링 -> Vosk에 주입 -> 문장이 끝났으면 검사합니다.
     */
    public void onMicrophonePacket(UUID playerUuid, byte[] opusData, MinecraftServer server) {
        if (!ModConfig.getInstance().isVoiceDetection()) {
            return;
        }

        PlayerVoiceSession session = sessions.get(playerUuid);
        if (session == null) {
            return; // /ko start 하지 않은 플레이어는 무시
        }

        short[] pcm48k;
        try {
            pcm48k = session.decoder.decode(opusData);
        } catch (Exception e) {
            KoLogger.error("Opus 디코딩 실패: " + e.getMessage());
            return;
        }

        if (pcm48k == null || pcm48k.length == 0) {
            return;
        }

        short[] pcm16k = downsample(pcm48k);
        byte[] pcmBytes = shortsToBytesLE(pcm16k);

        boolean sentenceEnded;
        try {
            sentenceEnded = session.recognizer.acceptWaveForm(pcmBytes, pcmBytes.length);
        } catch (Exception e) {
            KoLogger.error("Vosk 인식 중 오류: " + e.getMessage());
            return;
        }

        if (sentenceEnded) {
            String resultJson = session.recognizer.getResult();
            String text = extractTextFromVoskJson(resultJson);

            if (text != null && !text.isBlank()) {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerUuid);
                if (player != null) {
                    server.execute(() -> DetectionManager.getInstance().handleVoiceMessage(player, text));
                }
            }
        }
    }

    /**
     * 48000Hz PCM 샘플을 16000Hz로 단순 다운샘플링합니다. (3개 중 1개만 취함)
     * 고급 리샘플링(필터 적용 등)은 아니지만, 음성 인식 용도로는 충분히 동작합니다.
     */
    private short[] downsample(short[] input) {
        int outLength = input.length / DOWNSAMPLE_RATIO;
        short[] output = new short[outLength];
        for (int i = 0; i < outLength; i++) {
            output[i] = input[i * DOWNSAMPLE_RATIO];
        }
        return output;
    }

    /**
     * short 배열(PCM)을 리틀엔디안 byte 배열로 변환합니다. (Vosk의 acceptWaveForm(byte[])이 요구하는 형식)
     */
    private byte[] shortsToBytesLE(short[] samples) {
        byte[] bytes = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            bytes[i * 2] = (byte) (samples[i] & 0xFF);
            bytes[i * 2 + 1] = (byte) ((samples[i] >> 8) & 0xFF);
        }
        return bytes;
    }

    /**
     * Vosk의 결과는 JSON 형식입니다: {"text" : "hello everyone"}
     * 별도 JSON 라이브러리 없이 간단히 text 필드만 뽑아냅니다.
     */
    private String extractTextFromVoskJson(String json) {
        if (json == null) {
            return null;
        }
        try {
            com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            if (obj.has("text")) {
                return obj.get("text").getAsString();
            }
        } catch (Exception e) {
            KoLogger.error("Vosk 결과 JSON 파싱 실패: " + e.getMessage());
        }
        return null;
    }

    /**
     * ServerTickMixin에서 매 틱 호출됩니다. 현재는 별도 정리 작업이 없습니다.
     */
    public void onServerTick() {
    }

    public void onPlayerDisconnect(UUID uuid) {
        PlayerVoiceSession session = sessions.remove(uuid);
        if (session != null) {
            try {
                session.recognizer.close();
            } catch (Exception ignored) {
            }
        }
    }
}
