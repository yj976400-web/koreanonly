package com.koreanonly.mod.manager;

import com.koreanonly.mod.util.KoLogger;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;

import java.util.UUID;

/**
 * Simple Voice Chat 모드에 우리 플러그인을 등록하는 클래스입니다.
 * Simple Voice Chat이 설치되어 있어야만 동작합니다. (fabric.mod.json의 suggests에 등록됨)
 */
public class KoreanOnlyVoicechatPlugin implements VoicechatPlugin {

    @Override
    public String getPluginId() {
        return "koreanonly";
    }

    @Override
    public void initialize(VoicechatApi api) {
        KoLogger.info("Simple Voice Chat 플러그인 초기화 중...");
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, this::onServerStarted);
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
    }

    private void onServerStarted(VoicechatServerStartedEvent event) {
        VoicechatServerApi api = event.getVoicechat();
        VoiceChatManager.getInstance().initialize(api);
        KoLogger.info("Simple Voice Chat 서버 시작 감지 완료");
    }

    private void onMicrophonePacket(MicrophonePacketEvent event) {
        if (event.getSenderConnection() == null) {
            return;
        }

        UUID playerUuid = event.getSenderConnection().getPlayer().getUuid();
        byte[] audioData = event.getPacket().getOpusEncodedData();

        if (audioData == null || playerUuid == null) {
            return;
        }

        // 실제 서버 인스턴스는 net.minecraft.server.MinecraftServer 를 통해 접근해야 하므로
        // KoreanOnlyMod에 보관된 서버 참조를 사용합니다.
        var server = com.koreanonly.mod.KoreanOnlyMod.getServerInstance();
        if (server != null) {
            VoiceChatManager.getInstance().onMicrophonePacket(playerUuid, audioData, server);
        }
    }
}
