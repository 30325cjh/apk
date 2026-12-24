# GG Gemini Companion (Android)

LDPlayer에서 오프라인 싱글플레이 게임을 대상으로 GameGuardian Lua 작업 파일을 준비하는 Gemini 보조 앱입니다.

## 현재 구현 범위
- Gemini API 키를 앱 내부 설정에 저장합니다. 키는 저장소에 포함되지 않습니다.
- 자연어 요청을 Gemini에 보내고, 모르는 현재 값은 추측하지 않고 다시 질문합니다.
- 현재 값과 변경할 값이 확인되면 GameGuardian Lua 스크립트를 생성합니다.
- 스크립트를 Downloads/GeminiGG 폴더에 저장합니다.
- 설치된 앱 목록에서 GameGuardian을 찾아 실행할 수 있습니다.

## 사용 순서
1. APK를 LDPlayer에 설치하고 실행합니다.
2. Google AI Studio에서 발급한 Gemini API 키를 앱에 입력하고 저장합니다.
3. 대상 오프라인 게임을 실행한 뒤 GameGuardian에서 해당 게임 프로세스를 선택합니다.
4. 앱에 "현재 코인 250000을 10000000으로 바꿔줘"처럼 현재 값과 목표 값을 적어 요청합니다.
5. AI 분석 결과를 확인하고 Lua 파일을 내보냅니다.
6. GameGuardian 검색 탭의 메뉴에서 Execute script를 선택하고 Downloads/GeminiGG에 저장된 파일을 실행합니다.
7. 스크립트가 검색 결과 수와 변경 내용을 보여주면 확인 후 적용합니다.

## 중요한 제한
- 이 앱이 게임 메모리를 직접 읽거나 수정하지는 않습니다. 메모리 검색 및 값 수정은 이미 설치된 GameGuardian의 Lua 엔진이 수행합니다.
- GameGuardian의 스크립트 선택 화면에서 사용자가 직접 파일을 선택해야 합니다.
- 현재 버전은 정확한 숫자 값 검색만 지원합니다. 포인터 탐색, 암호화 값 추적, 화면 자동 인식 기능은 없습니다.
- 정확한 기존 값이 없으면 스크립트를 만들지 않습니다. 검색 결과가 5,000개를 넘으면 스크립트는 변경을 중단합니다.
- 오프라인 개인용 게임만 대상으로 사용하세요. 온라인 게임, 다른 이용자에게 영향을 주는 서비스에서는 사용하지 마세요.
- Gemini API 호출에는 인터넷 연결과 유효한 API 키가 필요합니다.
- API 키는 이 에뮬레이터의 앱 설정에 저장됩니다. APK를 공유하거나 공개할 때 API 키를 코드나 저장소에 넣지 마세요.

## 빌드
GitHub Actions의 Android Debug APK workflow가 push 또는 수동 실행 시 app-debug.apk를 생성하고 GG-Gemini-Companion-debug 아티팩트로 업로드합니다.
