# Gemini Floating Assistant (Android)

LDPlayer와 Android에서 사용할 수 있는 일반 Gemini 채팅 플로팅 앱입니다.

## 기능
- Google AI Studio에서 발급한 Gemini API 키를 앱 내부 설정에 저장합니다.
- 화면 위에 이동 가능한 AI 아이콘을 표시합니다.
- 아이콘을 눌러 채팅 패널을 열고 Gemini와 대화합니다.
- 대화 기록을 유지해 연속 질문을 지원합니다.
- 기본 모델 응답에 일시적인 서버 오류가 발생하면 다른 모델로 전환해 재시도합니다.
- 연결 테스트 버튼으로 API 키와 Gemini 응답을 확인합니다.

## 설정 및 실행
1. GitHub Actions에서 최신 debug APK를 내려받아 Android 또는 LDPlayer에 설치합니다.
2. Google AI Studio에서 발급한 Gemini API 키를 앱에 입력하고 저장합니다.
3. Gemini 연결 테스트를 눌러 API 응답을 확인합니다.
4. 화면 위 Gemini 아이콘 켜기를 누릅니다.
5. 다른 앱 위에 표시 권한을 허용합니다.
6. 화면 위 AI 아이콘을 눌러 채팅을 시작합니다.

## 연결 오류 안내
- HTTP 401/403: API 키 인증 또는 권한 문제를 확인합니다.
- HTTP 429: API 사용량 또는 요청 한도에 도달했을 수 있습니다.
- HTTP 503/5xx: 모델 서비스가 일시적으로 요청을 처리하지 못한 경우입니다. 앱은 다른 모델로 전환하고 제한적으로 재시도합니다.
- 앱이 실제로 Gemini 서버에서 답변을 받았는지는 Gemini 연결 테스트로 확인할 수 있습니다.

## 개인정보 및 네트워크
- API 키는 앱의 비공개 SharedPreferences에 저장되며 소스 저장소에 포함되지 않습니다.
- Gemini API 호출에는 인터넷 연결이 필요합니다.
- 이 버전은 독립형 Gemini 채팅 비서입니다.

## 빌드
GitHub Actions의 Android Debug APK workflow가 push 또는 수동 실행 시 app-debug.apk를 생성하고 Gemini-Floating-Assistant-debug 아티팩트로 업로드합니다.
