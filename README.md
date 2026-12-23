# 🚗 파주 드라이브 핫플 (Android)

파주 출발 요즘 핫한 드라이브·나들이 명소 14곳을 한 화면에서 보는 Android 앱입니다.
개인정보는 전혀 담지 않았으며, 공개된 장소·지도 정보만 사용합니다.

## 다운로드 (APK)

- 최신 APK: [paju-drive-hotspots.apk](https://github.com/blissjun2-lab/paju-drive-hotspots/releases/latest/download/paju-drive-hotspots.apk)
- 릴리스 페이지: <https://github.com/blissjun2-lab/paju-drive-hotspots/releases/latest>
- GitHub Actions 빌드 기록: <https://github.com/blissjun2-lab/paju-drive-hotspots/actions>

> 설치 시 Android 설정에서 "출처를 알 수 없는 앱 설치 허용"이 필요합니다. (이 앱은 디버그 서명 APK입니다.)

## 아이폰 웹앱 (GitHub Pages)

- 주소: <https://blissjun2-lab.github.io/paju-drive-hotspots/>
- 아이폰 **Safari**에서 열고 **공유 → 홈 화면에 추가**를 누르면 네이티브 앱처럼 전체 화면으로 실행됩니다.
- GitHub Pages는 `docs/` 폴더를 그대로 서빙합니다. 앱과 같은 UI이며, 새로고침 시 같은 출처의 `docs/hotspots.json` → GitHub raw `data/hotspots.json` 순서로 최신 데이터를 받아옵니다.

## 기능

- **핫플 14곳 (2026년 12월 겨울 기준)**: 파주·고양·양평·포천·가평·춘천·강릉·속초
- **이동시간 필터 (파주시청 출발 자동차 기준)**:
  - `전체` / `30분 이내` / `1시간 이내` / `1시간반 이내` / `2시간 이상`
  - TMAP 경로 조회 · 주말 낮(토 10:30) 교통 예측 기준 (2026-12-23 조회)
- **카테고리 필터**: `전체` / `뷰 카페` / `맛집` / `자연·드라이브` / `야경·산책` / `전시·체험`
- **검색**: 장소명 · 지역 · 주소 · 태그 · 키워드 (예: 호수, 바다, 갈비)
- **정렬**: 가까운순 / 핫한순 / 평점순 / 리뷰많은순 (Google·Kakao 지도 리뷰·댓글 수 기준, 실시간 방문자 수 아님)
- **찜(♥)**: 카드의 하트를 눌러 기기에 저장 (`localStorage`, 앱을 다시 열어도 유지)
- **카드 상세**: 핫한 이유 · 주소 · 영업시간 · 주차 · 평점 · 리뷰·댓글 수 · 확인일, **🧭 티맵 길안내**와 **📝 네이버 블로그 후기**(‘장소명 후기’ 블로그 검색) 버튼
  - **🧭 티맵 길안내** (`v1.2.1~`, 카카오내비 딥링크에서 전환): 장소 좌표(WGS84 위도·경도)와 이름으로 티맵 앱에 목적지를 바로 넘깁니다. Android 앱은 `tmap://route?goalname={이름}&goalx={경도}&goaly={위도}` 딥링크를 MainActivity가 가로채 티맵 앱(`com.skt.tmap.ku`)을 실행하고, 티맵이 설치되어 있지 않거나 실행할 수 없으면 카카오맵 공식 길찾기(`https://map.kakao.com/link/to/이름,위도,경도`)로 자동 폴백합니다. Android 모바일 브라우저(`docs/`)는 `intent://` + `browser_fallback_url`로, 아이폰 웹앱·PC에서는 카카오맵 공식 길찾기 링크로 연결됩니다.
  - **주소 자동 복사**: 길안내 버튼을 누르면 `주소(없으면 장소명)`를 클립보드에 함께 복사하고 `목적지 주소 복사됨` 토스트를 잠깐 보여줍니다. (티맵이 목적지를 못 잡을 때도 주소를 붙여넣어 검색할 수 있는 백업)
  - **📝 네이버 블로그 후기**: 기본 브라우저로 네이버 블로그 검색을 엽니다.
- **배지**: `🔥 HOT`, 카테고리 색상 배지, `💬 리뷰 X,XXX건`(없으면 `리뷰 미확인`), 주차 가능 여부, 영업시간
- **새로고침**: GitHub raw의 `data/hotspots.json`을 내려받아 앱 재설치 없이 최신 데이터 표시.
  네트워크가 없거나 실패하면 앱에 내장된 `assets/hotspots.json` 데이터로 자동 대체됩니다.

## 데이터 업데이트

핫플 데이터는 이 저장소의 [`data/hotspots.json`](data/hotspots.json) 하나로 관리합니다.

1. `data/hotspots.json`을 최신 값으로 수정 (앱의 **새로고침** 버튼이 이 파일을 바로 읽습니다)
2. `main`에 커밋·푸시하면 GitHub Actions가 APK를 다시 빌드하고 `latest` 릴리스의 APK를 자동으로 갱신합니다.

APK에 내장될 데이터와 아이폰 웹앱(`docs/`) 데이터를 함께 맞추려면:

```bash
python3 tools/sync_assets.py
```

이 명령은 `data/hotspots.json`을 `app/src/main/assets/`와 `docs/`에 동기화하고, `docs/index.html`(iOS PWA 메타 태그 포함)과 `docs/.nojekyll`도 다시 만듭니다.

## 프로젝트 구조

```
data/hotspots.json                       # 단일 데이터 원본 (앱 새로고침 시 내려받는 파일)
app/src/main/
  AndroidManifest.xml
  java/kr/paju/drive/hotspots/MainActivity.kt   # WebView 호스트 (티맵 딥링크 실행·카카오맵 폴백, 외부 링크는 기본 브라우저로)
  assets/index.html                      # 앱 UI (단일 HTML/CSS/JS)
  assets/hotspots.json                   # 내장 데이터 사본 (sync_assets.py로 생성)
  assets/hotspots.js                     # 내장 데이터 (script 태그로 로드)
docs/index.html                          # GitHub Pages 아이폰 웹앱 UI (앱 index.html + iOS PWA 메타)
docs/hotspots.json, docs/hotspots.js     # 아이폰 웹앱 데이터 사본 (sync_assets.py로 생성)
docs/.nojekyll                           # GitHub Pages Jekyll 건너뛰기
docs/apple-touch-icon.png                # 홈 화면 아이콘
tools/sync_assets.py                     # data/hotspots.json -> assets + docs 동기화
.github/workflows/build-apk.yml          # APK 빌드 + Release 자동 게시 (GitHub 웹에서 추가)
```

빌드 설정: Java 17 · Gradle 8.7 · Android Gradle Plugin 8.5.2 · Kotlin 1.9.24 · compileSdk/targetSdk 34 · minSdk 24 · 버전 1.2.1 (versionCode 4)

## 데이터 출처·기준

- 장소 정보·평점·리뷰·댓글 수·영업시간: Google Maps · Kakao Map (2026-12-23 조회), 파주시 관광 안내 등 공식 페이지 확인값
- 이동시간: 파주시청(경기도 파주시 시청로 50) 출발 · 자동차 · TMAP 경로 조회 · 주말 낮(2026-12-26 토 10:30) 교통 예측
- 데이터 기준: 2026-12-23
- ※ 영업시간·주차·휴무는 현장 사정에 따라 바뀔 수 있으니 방문 전 지도에서 확인하세요.
