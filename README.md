# 초간단운동달력 (Simple Workout Calendar)

쉽고 깔끔한 **운동 기록 달력** 안드로이드 앱입니다. 날짜를 눌러 운동 종목·한 줄 메모·체성분(몸무게·체지방률·근력량)을 기록하고, 그래프로 변화를 확인하고, **월/분기/연 운동별 목표 횟수와 달성률**을 챙기고, SNS 공유용 인증샷 카드와 날짜별 사진 타임랩스 영상(무음 MP4)을 만들어 갤러리에 저장하거나 공유할 수 있습니다.

- 패키지명: `com.jootaanim.myworkout`
- 버전: `1.0.10` (versionCode 11)
- minSdk 26 / targetSdk 36 · Kotlin 2.1.21 · Jetpack Compose (BOM 2025.06.00) · Material 3
- **무료 + 하단 Google AdMob 배너 광고 전용** (인앱 결제 없음) · 계정 없음 · 모든 기록은 기기 내부에만 저장 (광고 게재용 `INTERNET`·`ACCESS_NETWORK_STATE`·`AD_ID` 권한만 사용)
- 10개 언어 지원: 한국어, 영어(기본), 일본어, 중국어 번체, 스페인어, 포르투갈어(브라질), 독일어, 프랑스어, 인도네시아어, 베트남어 (+ 그 외 언어는 영어 폴백)
- Google Play: [개인정보처리방침](https://jootaanim.github.io/my-workout/privacy-policy.html) · [소개 페이지](https://jootaanim.github.io/my-workout/)

## 기능

### 1) 달력 탭
- 상단 포스터 헤더(`YYYY · 월`), `오늘` / `‹` / `›` 이동 버튼
- 월간 달력 그리드: 날짜 셀에 그날 기록한 **운동 종목 이모지 배지**(최대 2개 + `+n`), 오늘 강조
- 하단 **월간 운동 기록 요약 카드**: `N월 운동 기록` / `N일 완료` + 종목별 파스텔 카드(이모지·이름·`N회`)
- 날짜 탭 → 바텀시트: 운동 종목 다중 토글, 한 줄 메모, 몸무게(`kg`/`lb`)·체지방률(`%`)·근력량(`kg`/`lb`), 저장/삭제, **이 날 인증샷 만들기**
- **날짜 바텀시트 종목 추가·편집 (v1.0.10)**: 운동 종목 칩 맨 끝 **`+ 추가`** 칩 → 그 자리에서 이름·이모지(팔레트 28종/직접 입력)·색상을 골라 새 종목을 만들어 공용 종목 목록에 저장하고 **그 날짜 기록에 자동 선택**(시트를 닫지 않아 쓰던 메모·체성분 입력값 유지). 운동 종목 제목 줄 오른쪽의 작은 **`편집`** 글자 버튼 → 날짜 시트를 닫고 `설정 > 운동 종목 관리` 카드로 **바로 스크롤 이동**
- 기본 운동 종목 9종: 철봉🤸 · 필라테스🧘 · 러닝🏃 · 걷기🚶 · 웨이트🏋️ · 수영🏊 · 사이클🚴 · 등산🥾 · 테니스🎾

### 2) 그래프 탭
- 지표 칩: 몸무게 / 체지방률 / 근력량
- 기간 필터: 1개월 / 3개월 / 6개월 / 전체
- Compose `Canvas` 꺾은선 그래프(포인트 도트, 영역 그라디언트, 시작→최근 변화량, 최저·최고·평균)
- 하단 **운동 종목별 횟수 막대 요약**(선택 기간 기준), 기록이 없으면 빈 상태 카드 + `기록하러 가기`

### 3) 목표 탭 (v1.0.5~v1.0.6 — 월 / 분기 / 연 운동 목표)
- 하단 5탭: **달력 · 그래프 · 목표 · 인증샷 · 설정** (목표 탭 아이콘은 과녁)
- **기간 단위 세그먼트**: `월` | `분기` | `연` — 지금 보고 있는 달 / 분기(Q1~Q4) / 연도를 자동 계산하고, `‹` `›` 화살표와 `이번 기간` 버튼으로 이전·다음 기간을 오갑니다.
- **목표 설정 버튼(v1.0.6)**: 목표 탭 상단(기간 이동 줄 바로 아래, 전체 요약 카드 바로 위)에 있어 스크롤하지 않고 바로 목표 설정 바텀시트를 엽니다.
- **전체 요약 카드**: 이번 기간 전체 달성률(`%`)과 진행률 바, `총 수행 N회` · `총 목표 M회` · `달성 K개`(목표를 설정한 운동 기준 합계). 모두 달성하면 `모두 달성 ✓` 배지.
- **운동별 목표 카드 (v1.0.10)**: **목표가 설정된 운동만** 보여 줍니다(`목표 없음` 종목은 목록에서 숨김). 각 행에 `현재 / 목표 회`, 진행률 바, 달성률 `%`, 남은 횟수(`N회 남음`) 또는 달성 시 `달성 ✓` 배지. 목표가 하나도 없으면 목록 대신 짧은 빈 안내(`아직 목표를 설정한 운동이 없어요`)와 `목표 설정` 버튼을 보여 주고, 누르면 바로 목표 설정 바텀시트가 열립니다(설정 시트에는 목표 없는 종목까지 전부 나와서 정할 수 있음).
- **목표 설정 바텀시트**: 운동마다 `−` / 숫자 직접 입력 / `+` 로 목표 횟수(`0~999`)를 정해 저장. `0` 이면 목표 없음. **월·분기·연 단위별로 각각 독립 저장**되어 `월 러닝 12회` · `분기 러닝 36회` · `연 러닝 150회`처럼 따로 쓸 수 있습니다.
- 실제 달력 기록(`DayRecord.typeIds`)을 선택 기간(`월 1일~말일`, `분기 시작일~말일`, `1월 1일~12월 31일`)으로 집계해 `몇 회 했는지`를 계산합니다(운동한 날마다 종목 하나당 1회).
- 목표는 기기 내부 `WorkoutSettings.goals`(SharedPreferences JSON)에만 저장되며 백업/복원 파일에도 함께 담깁니다.

### 4) 인증샷 탭 (SNS 공유용 이미지 메이커 + 타임랩스)
인증샷 탭 안에 **`인증샷 카드` / `타임랩스`** 두 서브 탭이 있습니다 (하단 탭은 달력·그래프·목표·인증샷·설정 5개).

**인증샷 카드**
- Android **Photo Picker**(`ActivityResultContracts.PickVisualMedia`)로 사진 선택 — 권한 불필요, 사진 없이도 파란 카드 단독 생성 가능
- 비율: 피드 `4:5 (1080×1350)` / 스토리 `9:16 (1080×1920)`
- **템플릿 10종 (v1.0.7)**: 기본 3종 **글래스 오버레이** / **폴라로이드 프레임** / **미니멀 뱃지** + 감성·시네마틱·디자이너급 7종 **시네마틱 레터박스** · **아날로그 필름** · **에디토리얼 매거진** · **프로스트 글래스** · **스위스 그리드** · **소프트 무드 페이드** · **골든 아워**
- **템플릿 선택 UI (v1.0.7)**: 실제 렌더링한 **가로 스크롤 썸네일 카드**(신규 7종은 `NEW` 배지)를 한눈에 비교하고 탭 한 번으로 전환 · 마지막 선택은 `WorkoutSettings.shareTemplate`(SharedPreferences)에 저장되어 다음 인증샷에도 유지
- **템플릿 썸네일 샘플 사진 (v1.0.9)**: 사용자가 아직 자기 사진을 고르지 않았으면 **템플릿 10종 썸네일 모두**에 번들 샘플 사진(`res/drawable-nodpi/share_sample_photo.jpg` — 실내에서 덤벨을 들고 서서 운동하는 여성, 600×751 JPEG 약 58KB)을 넣어 보여 줍니다. 인물 사진의 얼굴이 가로로 넓은 사진 영역(스위스 그리드·에디토리얼)에서도 잘리지 않도록 썸네일은 세로 크롭을 위로 당겨(`photoFocusY = 0.2`) 그립니다. 사진을 고르면 그 사진을 기존과 같은 가운데 크롭(0.5)으로 사용합니다(큰 미리보기는 사진을 고르기 전까지 기존처럼 파란 그라디언트 카드).
- **색감(톤) 토글 (v1.0.7)**: `원본` / `시네마틱` / `흑백` — 사진·배경(사진 없는 카드 포함)에 ColorMatrix 색보정 적용, `WorkoutSettings.shareTone`에 저장
- 템플릿별 고유 연출: 시네마틱 레터박스(2.39:1 풍 상하 검은 바·필름 그레인·비네팅·트래킹 자막·좌하단 씬/요일 마커) · 아날로그 필름(따뜻한 필름 톤·라이트 릭·프레임 라인·앰버 도트 날짜 스탬프 `'26 12 27`) · 에디토리얼 매거진(세리프 마스트헤드·`ISSUE`·우측 세로 인덱스 바·헤어라인·3열 스탯 그리드) · 프로스트 글래스(반투명 유리 카드·얇은 화이트 보더·큰 숫자 타이포·운동 칩) · 스위스 그리드(십자·그리드 가이드라인·크롭 마크·고대비 숫자 지표·포인트 컬러) · 소프트 무드 페이드(상하 딥차콜/슬레이트 그라데이션·중앙 정렬 타이포·디바이더) · 골든 아워(햇살 플레어·웜 골드 색보정·좌하단 세리프 타이포)
- 표시 정보 토글: 날짜 · 운동 종목 · 메모 · 이번 달 운동일·연속 스트릭 · 체성분(기본 **OFF**)
- `초간단운동달력` 워터마크
- **갤러리 저장**(`MediaStore.Images`, Android 10+ 무권한 / 9 이하는 저장소 권한) · **공유**(`FileProvider` + `Intent.ACTION_SEND`)

**타임랩스 — 날짜별 사진으로 성장 영상**
- **날짜별 사진 보관**: 앱 내부 저장소(`files/timelapse_photos/yyyy-MM-dd/`)에 날짜별로 보관. 사진 **추가**(Photo Picker) · **지금 찍기**(시스템 카메라 `TakePicture`, CAMERA 권한 불필요) · 같은 날짜 여러 장 · 선택 후 **교체/삭제**. 선택한 날짜의 몸무게·체지방률·근력량·운동 이모지 기록을 함께 표시
- **날짜별 사진 목록**: 날짜 오름차순, 날짜마다 썸네일·사진 수·그날의 체성분·운동 이모지 요약
- **미리보기 플레이어**: 재생/일시정지, 진행 슬라이더, 현재 프레임의 날짜·`DAY n` 표시 (사진 2장 이상 필요, 0~1장이면 친절한 빈 상태)
- **옵션**: 기간 **전체 / 최근 30일 / 최근 90일 / 직접 선택(시작일~종료일)** · 전환 속도 **느리게 1초 / 보통 0.5초 / 빠르게 0.25초** (v1.0.7: 기간 칩 4개와 전환 속도 3개를 같은 폭의 컴팩트 한 줄 컨트롤로 정리해 좁은 화면·긴 번역에서도 줄바꿈 없음) · 비율 **1:1 (720×720) / 9:16 (720×1280)** · 오버레이 토글 **날짜(`2026.12.28`) · D-day(`DAY 1`…) · 체성분·운동 이모지**
- **MP4 내보내기 (기기 안에서 생성, 서버·외부 API 없음)**: Android 표준 `MediaCodec`(H.264/AVC) + `MediaMuxer` + EGL 로 **무음 `.mp4`** 생성. 프레임 렌더(`TimelapseRenderer`)·인코딩 루프(`TimelapseEncoder`)·코덱 백엔드(`TimelapseCodecBackend`)를 분리해 테스트 가능
- **갤러리 저장**(`MediaStore.Video`, `Movies/MyWorkout`, Android 10+ 무권한 / 9 이하는 저장소 권한) · **공유**(`FileProvider` + `Intent.ACTION_SEND`, `video/mp4`)

### 5) 설정 탭
- **앱 공유하기 · 개발자의 다른 앱 보기 (v1.0.8, 설정 탭 최상단 카드)**: `앱 공유하기` — 앱 이름·간단 소개·Play 스토어 링크(`https://play.google.com/store/apps/details?id=com.jootaanim.myworkout`)를 `Intent.ACTION_SEND`(`text/plain`) 시스템 공유 시트로 공유. `개발자의 다른 앱 보기` — `Intent.ACTION_VIEW`로 개발자 페이지(`https://jootaanim.github.io/`) 열기. 두 버튼 모두 처리할 앱이 없을 때(`ActivityNotFoundException`) 안전 처리, 10개 언어 지원
- **운동 알람**: ON/OFF, 시각(기본 `07:00`), 요일 선택(월~일), 알림 제목·문구 변경, `AlarmManager` + `POST_NOTIFICATIONS`(Android 13+ 런타임 요청) + `RECEIVE_BOOT_COMPLETED`, 채널 `workout_reminder`
- **운동 종목 관리**: 기본 종목 숨김/커스텀 종목 추가(이름 + 이모지 팔레트/직접 입력 + 색상), 삭제 — 날짜 바텀시트의 `편집` 버튼으로 들어오면 이 카드가 바로 보이도록 자동 스크롤
- **간결한 설정 화면 (v1.0.10, 가이드 16번)**: 제목만으로 알 수 있는 항목(`운동 알람`·`운동 종목 관리`·`단위`·`앱 공유하기`·`개발자의 다른 앱 보기`)에는 회색 설명 부제를 넣지 않습니다. 기기 내 저장·광고 고지처럼 꼭 필요한 안내만 유지합니다
- **단위**: `kg` / `lb`
- **오프라인 백업/복원(JSON)**, **전체 기록 초기화**, 개인정보처리방침 링크, 버전 표시(`v1.0.10`), 광고 고지
- 모든 데이터는 기기 내부(`SharedPreferences` JSON + 타임랩스 사진은 앱 내부 `files/timelapse_photos/`)에만 저장 — 외부 서버 전송 0건

## 프로젝트 구조

```
app/src/main/java/com/jootaanim/myworkout/
  MainActivity.kt          진입점 (ComponentActivity + Compose)
  WorkoutApp.kt            루트 UI, 5탭 하단 내비게이션(달력·그래프·목표·인증샷·설정), 바텀시트 오버레이
  CalendarScreen.kt        달력 탭
  DateSheet.kt             날짜 바텀시트 (종목·메모·체성분, `+ 추가` 칩·`편집` 버튼)
  AddTypeDialog.kt         새 운동 종목 추가 바텀시트 (설정 > 운동 종목 관리 · 날짜 시트 `+ 추가` 공용)
  GraphScreen.kt           그래프 탭 (Canvas 꺾은선 그래프 + 종목 막대)
  GoalScreen.kt            목표 탭 (월/분기/연 단위·기간 이동·전체 요약·운동별 달성률) + 목표 설정 바텀시트
  GoalCalculator.kt        목표 계산 (월/분기/연 기간 경계·기간별 종목 횟수·달성률·목표 저장)
  ShareScreen.kt           인증샷 탭 (인증샷 카드 / 타임랩스 서브 탭)
  TimelapseSection.kt      타임랩스 UI (날짜별 사진·미리보기 플레이어·날짜별 목록·옵션·저장/공유)
  SettingsScreen.kt        설정 탭 (앱 공유·개발자 앱 보기·알람·종목·단위·데이터·정보)
  AppShare.kt              앱 공유(ACTION_SEND)·개발자의 다른 앱 보기(ACTION_VIEW) 인텐트 도우미
  ShareCardRenderer.kt     인증샷 비트맵 렌더러 (10 템플릿 × 2 비율 × 3 색감, Canvas)
  ShareExport.kt           갤러리 저장·공유 Intent·Photo Picker 로더·카드 문구
  TimelapseModels.kt       타임랩스 모델 (기간·속도·비율·옵션·프레임·오버레이 문구)
  TimelapseStore.kt        날짜별 사진 보관소 (filesDir/timelapse_photos/yyyy-MM-dd/)
  TimelapseCalculator.kt   기간 필터·날짜순 정렬·DAY 번호·기록 연결
  TimelapseRenderer.kt     타임랩스 프레임 렌더러 (720×720 / 720×1280, 사진 + 오버레이)
  TimelapseEncoder.kt      MP4 인코딩 계획·루프 + MediaCodec/MediaMuxer/EGL 백엔드
  TimelapseExport.kt       오버레이 문구·MP4 생성·Movies/MyWorkout 저장·video/mp4 공유
  WorkoutModels.kt         데이터 모델 (DayRecord, WorkoutSettings, WorkoutType, GoalUnit, Units)
  WorkoutStore.kt          SharedPreferences + JSON 직렬화/백업 코덱
  WorkoutCalculator.kt     월간 집계·스트릭·기간 필터·지표 통계·다음 알람 시각
  WorkoutReminder.kt       알람 예약/수신/부팅 재예약, 알림 채널
  AppLocale.kt             로케일별 날짜·요일 포맷 (리소스 패턴)
  AdBanner.kt              하단 Google AdMob 배너 슬롯 (Compose AndroidView + 생명주기 처리, initialize 직전 G 등급 전용 RequestConfiguration 적용)
  Theme.kt / Ui.kt         파란 팔레트·공용 컴포넌트
app/src/main/res/
  values*/strings.xml      10개 언어 문자열 (en 기본 + ko·ja·zh-TW·es·pt-BR·de·fr·in·vi)
  xml/locales_config.xml   Android 13+ 언어 설정
  mipmap-*, mipmap-anydpi-v26  적응형 아이콘 (foreground/monochrome/background)
app/src/test/java/com/jootaanim/myworkout/
  WorkoutCalculatorTest    집계·스트릭·그래프 통계·다음 알람 시각(요일 필터)·달력 그리드·단위
  GoalCalculatorTest       목표 기간 경계(월·분기·연)·기간별 집계·달성률(0 목표·100% 상한)·단위별 저장·요약 합계
  GoalUiTest               목표 탭 5번째 탭·월/분기/연 화면·기간 이동·목표 설정 버튼 상단 배치(스크롤 없이 첫 화면)·목표 설정(±·직접 입력·0 삭제·999 상한)·커스텀 종목·재시작 유지·v1.0.10 운동별 목표 목표 설정 종목만 표시·빈 카드 버튼
  TypeAddEditRule16Test    v1.0.10 날짜 시트 `+ 추가` 칩 위치·인라인 종목 추가(저장·자동 선택·입력값 유지·취소)·`편집` 버튼 → 설정 운동 종목 관리 자동 스크롤·가이드 16번 설정 부제 제거
  BackupCodecTest          JSON 백업/복원 라운드트립·형식 검증·SharedPreferences
  ReminderTest             알람 예약/취소·알림 표시·권한·재부팅 재예약
  ShareCardRenderTest      Bitmap 렌더(전체 템플릿 × 2 비율), 토글·워터마크·사진, 카드 문구, 공유 Intent
  ShareTemplateDesignTest  v1.0.7 신규 7종 템플릿 렌더 품질·서로 구분·토글/워터마크·색감(원본/시네마틱/흑백)·빈 데이터/긴 운동명 안전 렌더·선택/톤 영속 저장·샘플 합성 이미지 저장
  ShareTemplateUiTest      템플릿 가로 썸네일 카드 10종·NEW 배지·신규 템플릿 선택/저장/재시작 유지·색감 토글
  ShareSamplePhotoTest     v1.0.9 템플릿 썸네일 샘플 사진(가벼운 JPEG 번들·10종 렌더·얼굴 크롭 유지·사용자 사진 선택 시 전환)
  AdContentRatingRule13Test 가이드 13번 — MAX_AD_CONTENT_RATING_G 설정이 MobileAds.initialize 직전에 적용되는지 검증
  TimelapseLayoutTest      타임랩스 기간·전환 속도 한 줄 레이아웃(ko/en/de, 360dp·412dp) 검증
  TimelapseTest            타임랩스 사진 보관소·기간 필터·프레임/오버레이 렌더·인코딩 계획/루프·저장/공유·설정
  TimelapseUiTest          타임랩스 서브 탭 UI 흐름(빈 상태·사진 선택/삭제·날짜 이동·옵션 저장·슬라이더)
  LocaleSwitchTest         10개 언어 리소스·locales_config·날짜 포맷
  LocaleUiTest             en/ja/ko 화면 라벨·날짜
  MainActivityTest         5탭 UI 흐름(기록 추가/삭제/이동·그래프·인증샷·알람·종목·단위·초기화)
  AppShareRule14Test       가이드 14번 — 설정 최상단 앱 공유하기·개발자의 다른 앱 보기 버튼 위치·ACTION_SEND/ACTION_VIEW 인텐트·Play 스토어/개발자 페이지 URL·ActivityNotFoundException 안전 처리·10개 언어 문자열
  ScreenshotRenderTest     Robolectric 1080×1920 렌더 → screenshots-robolectric-render/ + 타임랩스 프레임 PNG
tools/
  gen_strings.py           10개 언어 strings.xml 생성기 (200키 × 10언어)
  gen_assets.py            런처 아이콘(mipmap·adaptive·monochrome) 생성
  gen_feature.py           Play Store 기능 그래픽(1024×500) 생성
docs/                      GitHub Pages (index.html, privacy-policy.html)
```

## 빌드·테스트

```bash
export JAVA_HOME=/workspace/tools/jdk-17.0.21.1+2
export ANDROID_HOME=/workspace/tools/android-sdk
export PATH=$JAVA_HOME/bin:$ANDROID_HOME/build-tools/36.0.0:$PATH
export GRADLE_USER_HOME=/workspace/tools/gradle-home

# 테스트 (Robolectric API 35 · debug + release 변형)
./gradlew testDebugUnitTest testReleaseUnitTest --no-daemon --max-workers=1

# 서명 릴리스 빌드 (키는 저장소 밖 downloads/workout-calendar-keystore 에만 존재)
RELEASE_SIGNING_PROPERTIES=/workspace/downloads/workout-calendar-keystore/keystore.properties \
  ./gradlew assembleRelease bundleRelease --no-daemon --max-workers=1
```

- 서명 키: `downloads/workout-calendar-keystore/workout-calendar-upload.jks` (alias `workout-calendar-upload`, SHA-256 `F0:DF:F1:E7:45:92:3C:2B:3F:6F:DB:EE:F9:4E:74:48:76:64:F0:E3:76:EB:D5:9E:70:87:56:42:7C:0C:2F:7E`) — **저장소에 커밋하지 않습니다.** (`*.jks`, `keystore.properties` 는 `.gitignore` 제외)
- 스크린샷 렌더: `ScreenshotRenderTest` 가 `downloads/workout-calendar-store-v1.0.10/` 에 `01_calendar.png` · `02_date_sheet.png` · `02b_date_sheet_add_type.png` · `03_graph.png` · `04_share_card.png` · `04b_share_card_polaroid.png` · `04c_share_templates.png` · `04d_share_card_golden.png` · `04e_share_card_cinematic_mono.png` · `05_settings.png` · `05b_settings_types_from_edit.png` · `06_timelapse_top.png` · `06b_timelapse_preview.png` · `06c_timelapse_options.png` · `06c2_timelapse_range.png` · `06d_timelapse_list.png` · `06e_timelapse_ratio_overlay.png` · `07_goal_month.png` · `07b_goal_month_list.png` · `07c_goal_by_type_empty.png` · `08_goal_quarter.png` · `09_goal_year.png` · `10_goal_setting.png` (1080×1920) 와 `timelapse_frame.png` (720×720) · `timelapse_frame_story.png` (720×1280), 그리고 `samples/` 에 신규 템플릿 합성 샘플 PNG 를 저장합니다. (`SCREENSHOT_OUT_DIR` 환경변수로 위치 변경 가능, `/workspace/downloads` 가 없는 CI 에서는 `app/build/screenshots-robolectric-render/` 에 저장)

## 개인정보

- 개발자 수집하는 개인정보 없음 · 계정 없음 · 분석 SDK 없음 · 인앱 결제 없음 · 하단 배너 광고는 **Google AdMob**이 게재(광고 ID·대략적 위치·앱 상호작용·진단 정보 처리 가능)
- 권한: `POST_NOTIFICATIONS`(Android 13+), `RECEIVE_BOOT_COMPLETED`, `WRITE_EXTERNAL_STORAGE`(Android 9 이하만, 인증샷·타임랩스 영상 갤러리 저장용), `INTERNET` · `ACCESS_NETWORK_STATE` · `com.google.android.gms.permission.AD_ID`(AdMob 배너). 카메라·마이크·사진 보관함 권한은 요청하지 않습니다(사진 선택은 Photo Picker, “지금 찍기”는 시스템 카메라 앱 호출)
- AdMob 앱 ID `ca-app-pub-4656291081553950~5848528249` · 배너 단위 `banner_main` `ca-app-pub-4656291081553950/5656956551` (디버그 빌드는 Google 공식 테스트 ID)
- **성인 광고 제외 (v1.0.9, 가이드 13번)**: `MobileAds.initialize(...)` 직전에 전역 `RequestConfiguration`으로 `setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)`를 적용해 18세 이상·성인·도박·주류·선정적 광고가 요청되지 않게 합니다(`gRatedRequestConfiguration()`).
- 자세한 내용: https://jootaanim.github.io/my-workout/privacy-policy.html

## 라이선스

개인 프로젝트입니다. 앱 아이콘은 이 프로젝트를 위해 생성한 이미지입니다.
