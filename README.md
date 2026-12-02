# 마감메모 Android

대학생이 과제 마감과 제출 조건을 기록하고 알림을 받는 Android 앱입니다. 기말과제 MVP(모바일 웹앱 HTML)의 PRD·화면 설계를 그대로 따르고, 웹에서는 화면으로만 시연한 시스템 알림과 홈 화면 위젯을 실제로 구현한 확장판입니다. 과제는 기기에 저장됩니다.

색과 화면 구성은 웹 MVP(`05_마감메모_최종_MVP.html`)의 디자인 토큰과 같습니다. 흰 바탕에 진한 녹색 버튼, 연한 민트 카드를 쓰고, 오늘 마감은 머스터드, 지난 마감은 빨강으로 표시합니다. 브랜드가 라이트 테마만 쓰므로 시스템 다크 모드와 관계없이 밝은 화면으로 표시됩니다.

## 다른 컴퓨터에서 이어서 작업하기

1. 저장소를 내려받습니다. 경로에 한글이 없는 폴더를 권장합니다.

   ```powershell
   git clone https://github.com/flelkfnfn/hwmemo.git
   ```

2. 빌드 도구를 준비합니다. 가장 간단한 방법은 Android Studio를 설치하고 이 폴더를 여는 것입니다. JDK와 SDK가 함께 설치되고 `local.properties`가 자동으로 만들어집니다.
   명령줄만 쓸 때는 JDK 17과 Android SDK(Platform 35, Build-Tools 34.0.0)를 설치하고, 프로젝트 루트에 `local.properties`를 직접 만듭니다.

   ```properties
   sdk.dir=C\:\\Users\\내사용자\\AppData\\Local\\Android\\Sdk
   ```

3. `local.properties`, 빌드 결과물, `.android-build` 폴더는 컴퓨터마다 다르므로 Git에 올라가지 않습니다.
4. 작업을 시작하기 전에 `git pull`, 끝나면 `git add -A`, `git commit`, `git push` 순서로 두 컴퓨터를 맞춥니다.

## 빌드와 설치

JDK 17, Android SDK Platform 35, Build-Tools 34.0.0이 필요합니다. JDK 경로는 `JAVA_HOME`에, SDK 경로는 `ANDROID_HOME` 또는 `local.properties`의 `sdk.dir`에 설정합니다.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

APK는 `app/build/outputs/apk/debug/app-debug.apk`에 생성됩니다. Android 8.0 이상 기기로 복사해 설치하거나 USB 디버깅으로 연결한 기기에 아래 명령으로 설치할 수 있습니다.

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

## 구현 파일

| 파일 | 역할 |
| --- | --- |
| `MainActivity.kt`, `MagamMemoApp.kt`, `TaskLinks.kt` | 앱 진입, 수동 DI, 알림 권한, 바로가기 연결 |
| `data/Task.kt`, `TaskDao.kt`, `AppDatabase.kt`, `TaskRepository.kt` | Room 모델, 예시 과제, 저장 및 되돌리기 |
| `domain/DeadlineRules.kt`, `DeadlineRulesTest.kt` | 마감 분류·정렬·표시·알림 계산 및 단위 테스트 |
| `ui/navigation/AppNavHost.kt`, `ui/MinuteClock.kt` | 탭, 과제 추가 버튼, 스낵바, 분 단위 갱신 |
| `ui/theme/Theme.kt`, `ui/components/Components.kt` | 브랜드 색(웹 MVP 토큰)·간격, D-day 배지·칩 등 공통 화면 요소 |
| `ui/tasks/TasksScreen.kt`, `TasksViewModel.kt`, `TasksUiState.kt` | 과제 목록, 완료 처리, 되돌리기 |
| `ui/editor/EditorSheet.kt`, `EditorViewModel.kt`, `EditorUiState.kt` | 과제 추가·수정 시트, 날짜·시간, 제출 조건과 알림 |
| `ui/alerts/AlertsScreen.kt`, `AlertsViewModel.kt` | 예정 알림, 미리보기, 오늘 알림 배지 |
| `alarm/AlarmScheduler.kt`, `AlarmReceiver.kt`, `BootReceiver.kt` | 알림 예약, 시스템 알림과 완료 액션, 재부팅 복구 |
| `widget/DeadlineWidget.kt`, `DeadlineWidgetReceiver.kt` | Glance 홈 화면 위젯 |
| `quickadd/QuickAddActivity.kt`, `QuickAddNotifier.kt`, `QuickAddTileService.kt` | 잠금화면에서 잠금을 풀지 않고 새 과제를 적는 창, 상시 알림, 빠른 설정 타일 |
| `capture/CaptureActivity.kt`, `CapturedText.kt` | 카톡 등에서 공유하거나 글자를 선택해 "마감메모에 추가"를 누르면 첫 줄은 제목, 나머지는 조건 칸에 채워 입력창을 연다 |
| `AndroidManifest.xml`, `res/xml/shortcuts.xml`, `res/xml/deadline_widget_info.xml`, `res/values/strings.xml` | 앱 구성과 바로가기·위젯 리소스 |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/`, `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts` | Gradle Wrapper와 의존성 |

## 기능 확인

1. 새로 설치해 실행하면 오늘 23:59, 이틀 뒤 18:00, 기한 미정 예시가 표시됩니다. 오늘 마감 카드는 머스터드색으로 맨 위에 보입니다. 예시 하나를 삭제한 뒤 앱을 다시 열어 다시 추가되지 않는지 확인합니다.
2. **과제 추가**를 눌러 제목만 입력하고 저장합니다. 마감을 오늘로 고르면 "하루 전"이 이미 지나 편집창 알림 목록에 "자동 추가" 알림(3시간 전 등)이 보이는지 확인합니다. 해당 과제를 열어 날짜와 시간, 제출 조건, 추가 알림을 설정합니다. 같은 시점의 알림을 추가할 수 없는지, 지난 알림이 **지남**으로 표시되는지 확인합니다.
3. 과제 체크와 삭제 각각에서 **되돌리기**를 눌러 목록과 예정 알림이 복구되는지 확인합니다. 완료된 과제는 접힌 **제출 완료** 묶음을 열어 확인합니다.
4. 마감을 현재부터 3분 뒤로 설정하고 **1분 전** 알림을 직접 추가합니다. **알림** 탭에서 오늘 배지와 미리보기를 확인합니다. Android 13 이상에서는 첫 저장 시 알림 권한을 허용합니다. 정확한 시각에 확인하려면 시스템 설정에서 **알람 및 리마인더** 권한을 허용합니다.
5. 알림이 도착하면 알림을 눌러 과제 수정 시트로 이동하는지 확인합니다. 다른 알림에서 **제출 완료** 액션을 누르고 목록에서 결과를 확인합니다. 미래 알림을 만든 뒤 기기를 재부팅해 다시 예약되는지 확인합니다.
6. 홈 화면에 **마감메모** 위젯을 추가해 다가오는 과제가 최대 3개까지 표시되는지 확인합니다. 위젯의 **+**, 과제 행, 런처 아이콘을 길게 눌렀을 때 보이는 **과제 추가**를 각각 눌러 해당 시트가 열리는지 확인합니다.
7. 알림 탭에서 **잠금화면에 항상 표시**를 켭니다(기본 꺼짐). 화면을 잠그고 상시 알림의 **과제 추가**를 눌러 잠금을 풀지 않고 입력창이 뜨는지, 저장 뒤 상시 알림의 다음 마감이 바뀌는지 확인합니다. 빠른 설정 편집에서 **과제 추가** 타일을 넣고 잠금 상태에서 눌러 봅니다. 삼성 기기는 설정 > 잠금화면 > 바로가기에서 **과제 추가** 앱을 고른 뒤 잠금화면 아래 모서리에서 열어 봅니다.
