package com.koreanonly.mod.listener;

import com.koreanonly.mod.manager.DetectionManager;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;

/**
 * 서버에 전송되는 채팅 메시지를 감지하는 리스너입니다.
 * Fabric API의 ServerMessageEvents를 사용합니다.
 */
public final class ChatListener {

    private ChatListener() {
    }

    /**
     * 모드 초기화 시 한 번 호출하여 이벤트를 등록합니다.
     */
    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            if (sender == null) {
                return;
            }
            String content = message.getContent().getString();
            DetectionManager.getInstance().handleChatMessage(sender, content);
        });
    }
}
