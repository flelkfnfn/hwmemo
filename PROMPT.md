# 마감메모 — Android 앱 기본 틀 제작 프롬프트

아래 내용을 그대로 코딩 에이전트(Claude Code 등)에게 전달하세요.
작업 폴더는 이 파일이 있는 `MagamMemo` 프로젝트 루트입니다.

---

## 역할과 목표

너는 Android 개발자다. 이 폴더에는 빌드만 되는 빈 Kotlin + Jetpack Compose 프로젝트가 있다.
이 프로젝트를 **"마감메모" 앱의 기본 틀**로 만들어라. 기능과 구조는 끝까지 동작해야 하지만,
**디자인 작업은 하지 않는다.** 화면은 Material 3 기본 컴포넌트와 기본 테마만으로 구성한다.
디자인은 나중에 따로 입힐 예정이므로, 디자인을 바꾸기 쉬운 구조로 만드는 것이 이번 작업의 핵심이다.

## 앱 한 줄 설명

대학생이 수업 중 들은 과제(제목·마감·제출 조건)를 즉시 기록하고, 마감 전에 알림으로 다시 확인하는 앱.

## 디자인 관련 금지 사항

- 색상, 글꼴, 모서리, 그림자, 간격을 직접 정의하지 않는다. `MaterialTheme` 기본값만 사용한다.
- 커스텀 아이콘·일러스트·애니메이션을 넣지 않는다. 아이콘은 `material-icons-core` 기본 아이콘만 쓴다.
- 화면 설명 문구, 안내 문구, 빈 화면 문구를 꾸며 쓰지 않는다. 라벨은 짧은 명사형으로 쓴다.
  예: "과제", "마감", "제출 조건", "알림", "다가오는 마감 없음".
- 대신 `ui/theme/Theme.kt`에 `MagamMemoTheme`를 두고 모든 화면을 그 안에서 그려서, 나중에 테마 한 곳만 바꾸면 되게 한다.
- 화면 컴포저블은 상태(State)와 이벤트 콜백만 받는 "상태 없는" 형태로 만들어 UI 교체가 쉽게 한다.

## 기술 스택 (현재 프로젝트 설정과 맞출 것)

- Kotlin 2.0.21, AGP 8.7.3, compileSdk/targetSdk 35, minSdk 26, JDK 17
- Jetpack Compose (BOM 2024.12.01) + Material 3
- Navigation Compose, ViewModel(`lifecycle-viewmodel-compose`)
- Room (KSP 사용, `com.google.devtools.ksp` 2.0.21-1.0.28) — 로컬 저장
- Jetpack Glance (`androidx.glance:glance-appwidget`) — 홈 화면 위젯
- AlarmManager + BroadcastReceiver — 마감 알림
- 의존성은 `gradle/libs.versions.toml`에 추가한다. 서버·로그인·네트워크는 쓰지 않는다.

## 패키지 구조

```
com.magammemo.app
├─ MainActivity.kt
├─ MagamMemoApp.kt              // Application, 간단한 수동 DI(컨테이너)
├─ data/
│  ├─ Task.kt                   // Room 엔티티
│  ├─ TaskDao.kt
│  ├─ AppDatabase.kt
│  └─ TaskRepository.kt
├─ domain/
│  └─ DeadlineRules.kt          // D-day, 남은 시간, 분류, 알림 시각 계산(순수 함수)
├─ alarm/
│  ├─ AlarmScheduler.kt
│  ├─ AlarmReceiver.kt
│  └─ BootReceiver.kt
├─ widget/
│  ├─ DeadlineWidget.kt         // Glance
│  └─ DeadlineWidgetReceiver.kt
└─ ui/
   ├─ theme/Theme.kt
   ├─ navigation/AppNavHost.kt
   ├─ tasks/ (TasksScreen, TasksViewModel, TasksUiState)
   ├─ editor/ (EditorSheet, EditorViewModel, EditorUiState)
   └─ alerts/ (AlertsScreen, AlertsViewModel)
```

## 데이터 모델

`Task`
- `id: Long` (자동 증가)
- `title: String` (필수, 최대 100자)
- `dueAt: Long?` (마감 시각 epoch millis, null이면 "기한 미정")
- `conditions: List<String>` (제출 조건, TypeConverter로 저장)
- `extraReminders: List<Int>` (추가 알림, "마감 몇 분 전" 단위. 기본 알림 1440분(하루 전)은 저장하지 않고 항상 포함)
- `isDone: Boolean`, `doneAt: Long?`
- `createdAt: Long`

`domain/DeadlineRules.kt`에 아래 계산을 순수 함수로 두고 단위 테스트를 작성한다.
- 분류: 다가오는 마감 / 마감 지남 / 기한 미정 / 제출 완료
- 정렬: 마감 가까운 순, 마감 지남은 최근 순, 완료는 완료 최근 순
- D-day 문자열: `D-DAY`, `D-n`, `지남`, `미정`
- 남은 시간: `n분`, `n시간 m분`, `n일 m시간`
- 알림 시각 목록: 하루 전 + 추가 알림, 이미 지난 시각 표시 여부

## 화면과 기능

### 1. 과제 (시작 화면)
- 상단: 오늘 날짜, 제목 "과제"
- 가장 가까운 마감 1개를 큰 카드로 표시: 제목, 마감 시각, D-day, 남은 시간(1분마다 갱신), 제출 조건, "제출 완료" 버튼
- 이어서 묶음별 목록: 이후 마감 / 마감 지남 / 기한 미정 / 제출 완료(기본 접힘, 눌러 펼침)
- 각 항목: D-day, 제목, 마감 시각 · 제출 조건, 오른쪽 완료 체크
- 항목을 누르면 수정 시트, 체크를 누르면 완료/완료 취소
- 완료·삭제 후 스낵바에 "되돌리기" 제공
- 하단 고정 "과제 추가" 버튼 → 추가 시트

### 2. 추가·수정 (ModalBottomSheet)
- 제목 입력(필수, 비어 있으면 저장 버튼 비활성). 새 과제일 때 자동 포커스
- 마감: 빠른 선택(오늘 / 내일 / 일주일 뒤 / 날짜 선택 / 기한 미정) + 날짜·시간 선택기, 기본 시간 23:59
- 제출 조건: 자주 쓰는 조건 토글(PDF만, LMS 제출, 파일명 학번_이름, 출력본 지참) + 직접 입력
- 마감 알림: 하루 전(기본, 끌 수 없음) + 3시간 전 / 1시간 전 / 30분 전 토글 + 직접 추가(숫자 + 분/시간/일). 중복 시점은 막는다
- 선택한 알림이 실제로 울리는 시각 목록 표시, 이미 지난 시각은 "지남"
- 수정 모드에서는 삭제 버튼
- 제목만으로도 저장 가능해야 한다 (10초 안에 기록하는 것이 목표)

### 3. 알림
- 앞으로 울릴 알림을 날짜별(오늘 / 내일 / 날짜)로 시간순 표시: 시각, 과제 제목, "마감 n 전 · 마감 시각"
- 하나를 누르면 상단 미리보기에 실제 알림 내용(제목 · 마감 n 전 / 마감 시각 · 제출 조건) 표시
- 하단 탭 아이콘에 오늘 울릴 알림 개수 배지

### 4. 하단 탭
- 과제 / 알림 두 개 (NavigationBar)

### 5. 실제 알림 (시스템)
- 과제 저장·수정·완료·삭제 시 해당 과제의 알림을 다시 예약/취소한다
- AlarmManager `setExactAndAllowWhileIdle`. Android 12+에서 정확한 알람 권한이 없으면 부정확 알람으로 대체
- Android 13+ `POST_NOTIFICATIONS` 권한을 처음 과제를 저장할 때 요청
- 알림 내용: 제목 "과제명 · 마감 n 전", 본문 "마감 시각 · 제출 조건". 누르면 해당 과제 수정 화면으로 이동
- 알림에 "제출 완료" 액션 버튼
- 재부팅 후 알림 재예약(BOOT_COMPLETED)
- 잠금화면에서 내용이 보이도록 `VISIBILITY_PUBLIC`

### 6. 홈 화면 위젯 (Glance)
- 다가오는 과제 최대 3개: D-day, 제목, 마감 시각
- "+" 버튼: 앱을 열고 바로 추가 시트 표시 (딥링크 또는 Intent extra)
- 항목을 누르면 해당 과제 수정 시트
- 과제가 바뀔 때마다 위젯 갱신, 30분마다 주기 갱신

### 7. 앱 바로가기
- 런처 아이콘 길게 누르기 → "과제 추가" 정적 shortcut

## 완료 조건

1. `gradlew.bat assembleDebug`가 성공한다.
2. `gradlew.bat testDebugUnitTest`로 `DeadlineRules` 단위 테스트가 통과한다.
3. 앱을 처음 실행하면 예시 과제 3개(오늘 23:59 마감 / 2일 뒤 18:00 마감 / 기한 미정)가 들어 있다. 예시는 한 번만 넣는다.
4. 디자인 관련 코드는 `ui/theme` 외에 없다.
5. 작업이 끝나면 만든 파일 목록과 각 기능의 동작 확인 방법을 짧게 정리한다.
