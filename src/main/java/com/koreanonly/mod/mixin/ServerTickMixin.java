package com.koreanonly.mod.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.koreanonly.mod.manager.VoiceChatManager;

/**
 * 서버가 매 틱마다 실행될 때 우리 모드의 내부 상태(음성 인식 큐 등)를
 * 함께 정리해주기 위한 Mixin 입니다.
 *
 * Fabric API의 ServerTickEvents 를 사용해도 되지만,
 * 이 프로젝트에서는 "mixin 클래스 분리" 요구사항을 보여주기 위해
 * 직접 MinecraftServer#tick 메서드에 후킹하는 예시를 남겨둡니다.
 */
@Mixin(MinecraftServer.class)
public class ServerTickMixin {

    /**
     * 서버 tick() 메서드가 끝난 직후 호출됩니다.
     * VoiceChatManager 내부의 오래된 임시 데이터(예: 타임아웃된 STT 요청)를 정리합니다.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void koreanonly$onServerTick(java.util.function.BooleanSupplier shouldKeepTicking, CallbackInfo ci) {
        VoiceChatManager.getInstance().onServerTick();
    }
}
