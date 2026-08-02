package com.koreanonly.mod.manager;

import com.koreanonly.mod.config.ModConfig;
import com.koreanonly.mod.util.KoLogger;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;

import java.io.File;

/**
 * Vosk STT 모델을 한 번만 로드해서 서버 전체에서 공유하는 클래스입니다.
 * 모델 로딩은 비용이 크기 때문에(수백 MB 파일 파싱) 반드시 1회만 수행합니다.
 */
public final class VoskManager {

    private static final VoskManager INSTANCE = new VoskManager();

    public static VoskManager getInstance() {
        return INSTANCE;
    }

    private Model model;
    private boolean loaded = false;
    private boolean failed = false;

    private VoskManager() {
    }

    /**
     * config의 voskModelPath 경로에서 Vosk 모델을 로드합니다.
     * 서버 시작 시 1회 호출됩니다.
     */
    public synchronized void load() {
        if (loaded || failed) {
            return;
        }

        String path = ModConfig.getInstance().getVoskModelPath();
        File modelDir = new File(path);

        if (!modelDir.exists() || !modelDir.isDirectory()) {
            KoLogger.error("Vosk 모델 폴더를 찾을 수 없습니다: " + modelDir.getAbsolutePath());
            KoLogger.error("음성 인식(STT)이 비활성화됩니다. README의 Vosk 모델 다운로드 안내를 참고해주세요.");
            failed = true;
            return;
        }

        try {
            // Vosk 라이브러리 자체 로그는 너무 많이 찍히므로 WARNINGS 이상만 출력
            LibVosk.setLogLevel(LogLevel.WARNINGS);
            model = new Model(modelDir.getAbsolutePath());
            loaded = true;
            KoLogger.info("Vosk STT 모델 로드 완료: " + modelDir.getAbsolutePath());
        } catch (Throwable e) {
            // Throwable로 잡는 이유: JNA 관련 오류는 Exception이 아니라
            // NoClassDefFoundError/UnsatisfiedLinkError 같은 Error로 발생하기 때문입니다.
            // (예: Android/Termux 환경에서는 JNA가 필요로 하는 glibc가 없어서 이 오류가 납니다)
            // 이걸 못 잡으면 서버 전체가 죽어버리므로 반드시 Throwable로 처리해야 합니다.
            KoLogger.error("Vosk 모델 로드 실패: " + e);
            KoLogger.error("이 환경(OS/아키텍처)에서는 음성 인식(STT)을 사용할 수 없습니다. "
                    + "채팅 감지 기능은 정상적으로 계속 동작합니다.");
            failed = true;
        }
    }

    public boolean isReady() {
        return loaded && model != null;
    }

    public Model getModel() {
        return model;
    }
}
