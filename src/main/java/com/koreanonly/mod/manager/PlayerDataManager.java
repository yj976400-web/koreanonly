package com.koreanonly.mod.manager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 모든 플레이어의 PlayerRecord를 UUID 기준 HashMap으로 관리하는 싱글턴 클래스입니다.
 */
public final class PlayerDataManager {

    private static final PlayerDataManager INSTANCE = new PlayerDataManager();

    private final Map<UUID, PlayerRecord> records = new HashMap<>();

    private PlayerDataManager() {
    }

    public static PlayerDataManager getInstance() {
        return INSTANCE;
    }

    /**
     * 해당 플레이어의 기록을 가져옵니다. 없으면 새로 만들어 반환합니다.
     */
    public PlayerRecord get(UUID playerUuid) {
        return records.computeIfAbsent(playerUuid, id -> new PlayerRecord());
    }

    public void remove(UUID playerUuid) {
        records.remove(playerUuid);
    }
}
