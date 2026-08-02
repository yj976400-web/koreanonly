package com.koreanonly.mod.command;

import com.koreanonly.mod.api.OpenRouterClient;
import com.koreanonly.mod.config.ModConfig;
import com.koreanonly.mod.manager.DetectionManager;
import com.koreanonly.mod.manager.PlayerDataManager;
import com.koreanonly.mod.manager.PlayerRecord;
import com.koreanonly.mod.manager.VoiceChatManager;
import com.koreanonly.mod.util.KoLogger;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.literal;

/**
 * /ko 명령어와 모든 하위 명령어(start, stop, reload, status, test, last, help)를 등록하는 클래스입니다.
 */
public final class KoCommand {

    private KoCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            registerCommands(dispatcher);
        });
    }

    private static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal("ko")
                .then(literal("start").executes(KoCommand::start))
                .then(literal("stop").executes(KoCommand::stop))
                .then(literal("reload").executes(KoCommand::reload))
                .then(literal("status").executes(KoCommand::status))
                .then(literal("test").executes(KoCommand::test))
                .then(literal("last").executes(KoCommand::last))
                .then(literal("help").executes(KoCommand::help))
                .executes(KoCommand::help) // /ko 만 입력했을 때도 도움말 출력
        );
    }

    private static ServerPlayerEntity getPlayerOrNull(ServerCommandSource source) {
        try {
            return source.getPlayerOrThrow();
        } catch (Exception e) {
            source.sendError(Text.literal("이 명령어는 플레이어만 사용할 수 있습니다."));
            return null;
        }
    }

    // ===== /ko start =====
    private static int start(com.mojang.brigadier.context.CommandContext<ServerCommandSource> ctx) {
        ServerPlayerEntity player = getPlayerOrNull(ctx.getSource());
        if (player == null) return 0;

        VoiceChatManager.getInstance().startListening(player);
        ctx.getSource().sendFeedback(() -> Text.literal("음성 인식을 시작했습니다."), false);
        return 1;
    }

    // ===== /ko stop =====
    private static int stop(com.mojang.brigadier.context.CommandContext<ServerCommandSource> ctx) {
        ServerPlayerEntity player = getPlayerOrNull(ctx.getSource());
        if (player == null) return 0;

        VoiceChatManager.getInstance().stopListening(player);
        ctx.getSource().sendFeedback(() -> Text.literal("음성 인식을 중지했습니다."), false);
        return 1;
    }

    // ===== /ko reload =====
    private static int reload(com.mojang.brigadier.context.CommandContext<ServerCommandSource> ctx) {
        ModConfig.getInstance().reload();
        ctx.getSource().sendFeedback(() -> Text.literal("config를 다시 불러왔습니다."), true);
        KoLogger.info("config reload 완료 (명령어 실행: " + ctx.getSource().getName() + ")");
        return 1;
    }

    // ===== /ko status =====
    private static int status(com.mojang.brigadier.context.CommandContext<ServerCommandSource> ctx) {
        ModConfig config = ModConfig.getInstance();

        String voiceStatus = config.isVoiceDetection() ? "ON" : "OFF";
        String chatStatus = config.isChatDetection() ? "ON" : "OFF";
        String aiStatus = (config.getApiKey() != null && !config.getApiKey().isBlank()) ? "정상" : "API Key 없음";

        String recent = "기록 없음";
        ServerPlayerEntity player = getPlayerOrNull(ctx.getSource());
        if (player != null) {
            PlayerRecord record = PlayerDataManager.getInstance().get(player.getUuid());
            if (!record.getLastAiVerdict().isEmpty()) {
                recent = record.getLastAiVerdict().equals("YES") ? "위험 감지" : "성공";
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("===== Korean Only =====\n");
        sb.append("음성 인식 : ").append(voiceStatus).append("\n");
        sb.append("채팅 검사 : ").append(chatStatus).append("\n");
        sb.append("AI 연결 : ").append(aiStatus).append("\n");
        sb.append("최근 검사 : ").append(recent);

        String finalMsg = sb.toString();
        ctx.getSource().sendFeedback(() -> Text.literal(finalMsg), false);
        return 1;
    }

    // ===== /ko test =====
    private static int test(com.mojang.brigadier.context.CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        source.sendFeedback(() -> Text.literal("OpenRouter 연결을 테스트하는 중..."), false);

        long start = System.currentTimeMillis();
        OpenRouterClient.checkEnglish("안녕하세요").thenAccept(result -> {
            long elapsed = System.currentTimeMillis() - start;
            if (result.success) {
                source.getServer().execute(() -> source.sendFeedback(
                        () -> Text.literal("OpenRouter 연결 성공\n\n응답 시간\n" + elapsed + "ms"), false));
            } else {
                source.getServer().execute(() -> source.sendError(
                        Text.literal("OpenRouter 연결 실패: " + result.errorMessage)));
            }
        });
        return 1;
    }

    // ===== /ko last =====
    private static int last(com.mojang.brigadier.context.CommandContext<ServerCommandSource> ctx) {
        ServerPlayerEntity player = getPlayerOrNull(ctx.getSource());
        if (player == null) return 0;

        PlayerRecord record = PlayerDataManager.getInstance().get(player.getUuid());

        StringBuilder sb = new StringBuilder();
        sb.append("최근 채팅\n\n").append(record.getLastChatText().isEmpty() ? "(없음)" : record.getLastChatText());
        sb.append("\n\nAI 결과\n\n").append(record.getLastAiVerdict().isEmpty() ? "(없음)" : record.getLastAiVerdict());

        String finalMsg = sb.toString();
        ctx.getSource().sendFeedback(() -> Text.literal(finalMsg), false);
        return 1;
    }

    // ===== /ko help =====
    private static int help(com.mojang.brigadier.context.CommandContext<ServerCommandSource> ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("===== Korean Only 명령어 =====\n");
        sb.append("/ko start  - 음성 인식 시작\n");
        sb.append("/ko stop   - 음성 인식 중지\n");
        sb.append("/ko reload - config 다시 불러오기\n");
        sb.append("/ko status - 현재 상태 출력\n");
        sb.append("/ko test   - AI 연결 테스트\n");
        sb.append("/ko last   - 최근 검사 결과 출력\n");
        sb.append("/ko help   - 도움말 출력");

        String finalMsg = sb.toString();
        ctx.getSource().sendFeedback(() -> Text.literal(finalMsg), false);
        return 1;
    }
}
