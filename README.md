# Korean Only

채팅과 음성으로 영어를 사용하면 즉시 사망시키는 Minecraft 1.20.4 Fabric 모드입니다.

## 프로젝트 구조

```
koreanonly/
├── build.gradle
├── settings.gradle
├── gradle.properties
├── LICENSE
├── README.md
├── config-example/
│   └── koreanonly.properties        # config 예시 파일
└── src/main/
    ├── java/com/koreanonly/mod/
    │   ├── KoreanOnlyMod.java        # 메인 진입점
    │   ├── config/
    │   │   └── ModConfig.java        # config 로드/저장
    │   ├── api/
    │   │   └── OpenRouterClient.java # OpenRouter HTTP 통신
    │   ├── manager/
    │   │   ├── DetectionManager.java       # 검사/사망 처리 핵심 로직
    │   │   ├── VoiceChatManager.java       # 음성 인식 상태/버퍼 관리
    │   │   ├── KoreanOnlyVoicechatPlugin.java # Simple Voice Chat 연동
    │   │   ├── PlayerDataManager.java      # 플레이어별 기록 HashMap 관리
    │   │   └── PlayerRecord.java           # 플레이어 1명의 기록 데이터
    │   ├── listener/
    │   │   ├── ChatListener.java           # 채팅 이벤트 리스너
    │   │   └── PlayerConnectionListener.java # 접속/퇴장 리스너
    │   ├── command/
    │   │   └── KoCommand.java              # /ko 명령어 전체
    │   ├── mixin/
    │   │   └── ServerTickMixin.java        # 서버 틱 후킹 예시
    │   └── util/
    │       ├── KoLogger.java               # [KO] 로그 출력
    │       └── TextUtil.java               # 문자열/YES-NO 파싱 유틸
    └── resources/
        ├── fabric.mod.json
        └── mixins/koreanonly.mixins.json
```

## 명령어

| 명령어 | 설명 |
|---|---|
| `/ko start` | 음성 인식 시작 |
| `/ko stop` | 음성 인식 중지 |
| `/ko reload` | config 다시 불러오기 |
| `/ko status` | 현재 상태 출력 |
| `/ko test` | OpenRouter 연결 테스트 |
| `/ko last` | 최근 검사 결과 출력 |
| `/ko help` | 도움말 출력 |

## config 설정

서버를 처음 실행하면 `config/koreanonly.properties` 파일이 자동 생성됩니다.
`config-example/koreanonly.properties` 를 참고하세요.

**`apiKey` 값은 반드시 직접 입력해야 합니다.** (OpenRouter: https://openrouter.ai)
코드에는 API Key가 절대 하드코딩되어 있지 않습니다.

## Windows에서 빌드하기

1. JDK 17 설치 (https://adoptium.net)
2. 프로젝트 폴더에서 `gradlew.bat build` 실행
   (gradlew.bat / gradle-wrapper.jar 가 없다면 `gradle wrapper --gradle-version 8.5` 로 먼저 생성하세요)
3. 빌드가 끝나면 `build/libs/koreanonly-1.0.0.jar` 파일이 생성됩니다.

## Termux(Android)에서 빌드하기

Termux에서 처음부터 끝까지 빌드하는 전체 과정입니다. 순서대로 입력하세요.

```bash
# 1. 패키지 목록 갱신
pkg update

# 2. Java 17 설치
pkg install openjdk-17

# 3. 필수 도구 설치
pkg install wget
pkg install unzip
pkg install git

# 4. 자바 버전 확인 (17이 나오는지 확인)
java -version

# 5. 프로젝트 폴더로 이동 (git으로 받았거나 직접 옮긴 경우)
cd koreanonly

# 6. gradlew(Gradle Wrapper)가 없는 경우에만 실행 (gradlew, gradlew.bat, gradle/wrapper/* 생성)
pkg install gradle
gradle wrapper --gradle-version 8.5

# 7. gradlew 실행 권한 부여
chmod +x gradlew

# 8. 빌드 실행
./gradlew build
```

빌드가 성공하면 아래 경로에 jar 파일이 생성됩니다.

```
build/libs/
├── koreanonly-1.0.0.jar          # 서버/클라이언트에 넣을 최종 파일
└── koreanonly-1.0.0-sources.jar  # 소스 jar (넣지 않아도 됨)
```

이 `koreanonly-1.0.0.jar` 파일을 서버의 `mods/` 폴더에 넣으면 됩니다.

> Termux는 메모리가 부족한 기기에서 빌드가 느리거나 실패할 수 있습니다.
> 이 경우 `gradle.properties` 의 `org.gradle.jvmargs=-Xmx2G` 값을 `-Xmx1G` 로 줄여보세요.

## Vosk 모델 설치 (실제 음성 인식을 위해 필수)

이 모드는 Vosk라는 무료 오프라인 음성 인식(STT) 엔진으로 실제 음성을 텍스트로 변환합니다.
동작하려면 영어 인식 모델 파일을 서버에 직접 받아서 넣어야 합니다.

1. https://alphacephei.com/vosk/models 접속
2. **vosk-model-small-en-us-0.15** (약 40MB, 가벼운 영어 모델) 다운로드
   - 더 정확한 인식을 원하면 **vosk-model-en-us-0.22** (약 1.8GB) 사용 가능
3. 압축을 풀면 `vosk-model-small-en-us-0.15` 라는 폴더가 나옵니다
4. 서버 폴더 기준으로 아래 경로에 그 폴더의 내용물을 넣으세요:
   ```
   config/koreanonly/vosk-model/
   ```
   즉, `config/koreanonly/vosk-model/am/`, `config/koreanonly/vosk-model/conf/` 등이 보여야 합니다.
   (config의 `voskModelPath` 값과 폴더 위치가 일치해야 합니다. 다른 위치에 두고 싶다면 `config/koreanonly.properties`의 `voskModelPath` 값을 그 경로로 바꾸세요.)
5. 서버를 재시작하면 콘솔에 `[KO] Vosk STT 모델 로드 완료` 로그가 뜹니다.

> 참고: Vosk의 영어 모델은 "영어처럼 들리는 소리"를 텍스트로 바꾸는 데 최적화되어 있어서,
> 한국어를 말하면 대부분 인식이 안 되거나 이상한 텍스트가 나옵니다(정상입니다).
> 반대로 영어를 말하면 정상적으로 텍스트가 인식되어 AI 판정 -> 사망 처리로 이어집니다.

## 필수 설치물 (서버)

- Fabric Loader (1.20.4용)
- Fabric API
- Simple Voice Chat (음성 인식 기능을 쓰려면 필수)

## 오류 해결

### Fabric API 오류 (`Missing or unsupported mandatory dependency`)
- Fabric API가 mods 폴더에 없거나 버전이 다른 경우입니다.
- `gradle.properties`의 `fabric_version`과 실제 설치한 Fabric API 버전을 맞추세요.

### Gradle 오류 (`Could not resolve dependency`)
- 인터넷 연결을 확인하세요. Termux/방화벽 환경에서는 `pkg install ca-certificates`로 인증서 문제를 해결할 수 있습니다.
- `./gradlew build --refresh-dependencies` 로 캐시를 새로고침해보세요.

### Java 오류 (`UnsupportedClassVersionError`)
- Java 17이 아닌 다른 버전으로 실행 중입니다. `java -version`으로 확인 후 JDK 17을 사용하세요.

### OpenRouter 오류 (`HTTP 401`)
- apiKey가 비어있거나 잘못되었습니다. `config/koreanonly.properties`의 apiKey를 확인하세요.

### OpenRouter 오류 (`HTTP 429`)
- 무료 모델의 요청 한도를 초과했습니다. 잠시 후 다시 시도하거나 requestTimeout 값을 늘려보세요.

### Simple Voice Chat 오류 (`voicechat entrypoint 로드 실패`)
- Simple Voice Chat이 설치되어 있지 않거나 버전이 맞지 않습니다.
- `gradle.properties`의 `voicechat_version`과 서버에 설치한 버전을 맞추세요.

### Termux 오류 (`gradlew: Permission denied`)
- `chmod +x gradlew` 명령어를 실행하지 않은 경우입니다.

### Termux 오류 (`OutOfMemoryError`)
- 기기 메모리가 부족합니다. `gradle.properties`에서 `-Xmx2G`를 `-Xmx1G`로 낮추세요.

## 음성 인식 관련 참고사항

Simple Voice Chat에서 전달되는 음성은 Opus로 인코딩되어 있으며, 모드 내부에서
Opus -> PCM 디코딩 -> 16kHz 다운샘플링 -> Vosk STT 순서로 처리되어 실제 텍스트로 변환됩니다.
다운샘플링은 간단한 방식(3개 샘플 중 1개 선택)을 사용하므로 완벽한 음질은 아니지만
음성 인식 용도로는 충분합니다. 더 정확한 인식이 필요하면 위 "Vosk 모델 설치"에서
더 큰 모델(vosk-model-en-us-0.22)로 교체하세요.
