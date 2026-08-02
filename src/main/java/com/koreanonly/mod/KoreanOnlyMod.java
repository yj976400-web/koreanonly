package com.koreanonly.mod;

import com.koreanonly.mod.command.KoCommand;
import com.koreanonly.mod.config.ModConfig;
import com.koreanonly.mod.listener.ChatListener;
import com.koreanonly.mod.listener.PlayerConnectionListener;
import com.koreanonly.mod.util.KoLogger;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

/**
 * Korean Only 모드의 메인 진입점 클래스입니다.
 * fabric.mod.json의 "main" entrypoint로 등록되어 있습니다.
 */
public class KoreanOnlyMod implements ModInitializer {

    public static final String MOD_ID = "koreanonly";

    private static MinecraftServer serverInstance;

    @Override
    public void onInitialize() {
        KoLogger.info("Korean Only 모드를 초기화합니다...");

        // 1. config 로드
        ModConfig.getInstance().load();

        // 2. 서버 시작/종료 시점에 서버 인스턴스를 저장/해제
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            serverInstance = server;
            KoLogger.info("서버가 시작되었습니다. Korean Only 모드가 활성화됩니다.");
            // Vosk STT 모델 로드 (한 번만 수행, 시간이 걸릴 수 있음)
            com.koreanonly.mod.manager.VoskManager.getInstance().load();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            KoLogger.info("서버가 종료됩니다. Korean Only 모드를 정리합니다.");
            serverInstance = null;
        });

        // 3. 리스너 등록
        ChatListener.register();
        PlayerConnectionListener.register();

        // 4. 명령어 등록
        KoCommand.register();

        KoLogger.info("Korean Only 모드 초기화 완료");
    }

    /**
     * VoicechatPlugin 등 서버 인스턴스가 필요한 곳에서 사용합니다.
     */
    public static MinecraftServer getServerInstance() {
        return serverInstance;
    }
}
