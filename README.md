# Gemini Game Debugger (Android)

LDPlayer 또는 Android에서 실행하는 **자체 개발 게임용 변수 디버거**입니다. Gemini가 자연어 요청을 검색 조건으로 바꾸고, 개발자가 게임 코드에서 명시적으로 공개한 변수 레지스트리 안에서만 값을 찾아줍니다.

이 앱은 임의의 다른 앱이나 게임 프로세스에 붙지 않습니다. 메모리 스캔, 임의 프로세스 선택, 값 덮어쓰기는 하지 않습니다.

## 기능

- Gemini API 키 저장 및 실제 연결 테스트
- 화면 위 이동식 디버그 아이콘과 채팅 패널
- 개발자가 명시적으로 공개한 변수의 이름, 자료형, 현재 값 수신
- 자연어 검색: 예) "player.coins 값이 1250인 변수 찾아줘"
- 조건 검색: 같은 이름의 값을 바꾼 뒤 "이전 결과에서 1300 이상인 항목만 좁혀줘"
- 변수 직접 등록, 업데이트, 삭제, 예시 변수 세트
- 로컬호스트 전용 수신 서버: 127.0.0.1:18790

## 설치 및 시작

1. GitHub Actions의 최신 APK를 LDPlayer/Android에 설치합니다.
2. 앱에서 Google AI Studio API 키를 저장합니다.
3. **Gemini 연결 테스트**를 눌러 HTTP 응답이 성공하는지 확인합니다.
4. **플로팅 디버거 켜기**를 누르고 화면 위 표시 권한을 허용합니다.
5. 먼저 **예시 변수 7개 추가**를 눌러 테스트할 수 있습니다.
6. 화면 위 DBG 아이콘을 눌러 Gemini에게 변수 검색을 요청합니다.

## 내 게임과 연결하기

앱에서 플로팅 디버거를 켜면 로컬 수신 서버가 시작됩니다. 개발 중인 본인 게임이 아래 형식으로 명시적 디버그 변수만 보내면 됩니다.

- URL: `http://127.0.0.1:18790/variables`
- Method: `POST`
- Header: `Content-Type: application/json`
- Header: `X-Debug-Key: 앱 화면에 표시된 디버그 키`
- JSON body:

```json
{
  "variables": [
    {"name": "player.coins", "type": "number", "value": 1250},
    {"name": "player.level", "type": "number", "value": 12},
    {"name": "player.nickname", "type": "text", "value": "Aris"},
    {"name": "player.quest_done", "type": "boolean", "value": false}
  ]
}
```

자료형은 `number`, `text`, `boolean` 중 하나입니다. 데이터는 최대 2,000개까지 받을 수 있습니다. 서버는 `127.0.0.1`에만 바인딩하므로 다른 기기나 LAN에서 접속할 수 없습니다.

### Unity C# 전송 예시

개발 중인 본인 Unity 게임의 디버그 빌드에서 아래와 같이 필요한 변수를 직접 골라 전송할 수 있습니다. 배포 빌드에서는 이 디버그 전송 코드를 제외하세요.

```csharp
using System.Collections;
using System.Text;
using UnityEngine;
using UnityEngine.Networking;

public class OwnGameDebugPublisher : MonoBehaviour
{
    // 앱 화면의 디버그 키를 입력하세요.
    [SerializeField] private string debugKey = "PASTE_DEBUG_KEY_HERE";

    [SerializeField] private int coins = 1250;
    [SerializeField] private int level = 12;

    [System.Serializable]
    private class Variable
    {
        public string name;
        public string type;
        public string value;
    }

    [System.Serializable]
    private class Payload
    {
        public Variable[] variables;
    }

    public void PublishDebugValues()
    {
        var payload = new Payload
        {
            variables = new[]
            {
                new Variable { name = "player.coins", type = "number", value = coins.ToString() },
                new Variable { name = "player.level", type = "number", value = level.ToString() }
            }
        };

        StartCoroutine(Send(payload));
    }

    private IEnumerator Send(Payload payload)
    {
        string json = JsonUtility.ToJson(payload);
        using (var request = new UnityWebRequest(
            "http://127.0.0.1:18790/variables", "POST"))
        {
            request.uploadHandler = new UploadHandlerRaw(Encoding.UTF8.GetBytes(json));
            request.downloadHandler = new DownloadHandlerBuffer();
            request.SetRequestHeader("Content-Type", "application/json");
            request.SetRequestHeader("X-Debug-Key", debugKey);
            yield return request.SendWebRequest();

            if (request.result != UnityWebRequest.Result.Success)
                Debug.LogWarning("Debugger publish failed: " + request.error);
            else
                Debug.Log("Debugger publish: " + request.downloadHandler.text);
        }
    }
}
```

예시의 `PublishDebugValues()`는 게임 내 값이 바뀌었을 때 호출하면 됩니다. 이 코드는 Unity 게임이 명시적으로 선택한 변수만 전송합니다.

## 검색 사용 예시

- "player.coins가 1250인 변수를 찾아줘"
- "level 이름이 들어간 변수 전부 보여줘"
- "이전 검색 결과에서 값이 1300 이상인 것만 좁혀줘"
- "현재 등록된 변수를 모두 보여줘"

검색 결과는 읽기 전용입니다. 값을 바꾸려면 개발 중인 본인 게임에서 테스트 값을 변경하고 새 변수 목록을 전송하세요. 이후 Gemini에 좁혀 달라고 요청할 수 있습니다.

## 연결 문제

- HTTP 401/403: API 키 인증, 접근 권한, 디버그 키를 확인합니다.
- HTTP 429: Gemini 사용량/요청 한도를 확인합니다.
- HTTP 503 또는 5xx: 모델 서버의 일시적인 과부하일 수 있습니다. 앱이 대체 모델과 제한 재시도를 시도합니다.
- 플로팅 채팅은 되지만 변수가 안 보이면: 게임 쪽 POST 주소, 포트, JSON 형식, 디버그 키가 맞는지 확인합니다.
- 로컬 포트가 이미 사용 중이면: 서버가 시작되지 않을 수 있습니다. 앱을 재실행하고 확인합니다.

## 개인정보와 안전

- Gemini API 키와 로컬 디버그 키는 앱의 비공개 SharedPreferences에 저장합니다.
- 로컬 수신 서버는 loopback 주소 127.0.0.1에만 바인딩합니다.
- 게임이 전송하는 것은 개발자가 명시적으로 골라 보낸 변수 레코드뿐입니다.
- 이 앱은 다른 앱의 메모리나 내부 데이터에 접근하지 않습니다.

## 빌드

GitHub Actions workflow가 push 또는 수동 실행 시 debug APK를 빌드하고 `Gemini-Game-Debugger-debug` artifact로 업로드합니다.
