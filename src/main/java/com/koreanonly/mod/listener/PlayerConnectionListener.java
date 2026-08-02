package com.koreanonly.mod.listener;

import com.koreanonly.mod.manager.PlayerDataManager;
import com.koreanonly.mod.manager.VoiceChatManager;
import com.koreanonly.mod.util.KoLogger;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

/**
 * 플레이어 접속/퇴장 이벤트를 감지하여 관련 데이터를 정리하는 리스너입니다.
 */
public final class PlayerConnectionListener {

    private PlayerConnectionListener() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            KoLogger.debug(handler.getPlayer().getName().getString() + " 접속함");
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var uuid = handler.getPlayer().getUuid();
            VoiceChatManager.getInstance().onPlayerDisconnect(uuid);
            PlayerDataManager.getInstance().remove(uuid);
            KoLogger.debug(handler.getPlayer().getName().getString() + " 퇴장함 - 데이터 정리 완료");
        });
    }
}
