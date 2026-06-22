# BooksBooks — SW 2026 텀프로젝트

> 평가 기준 매핑 중심의 프로젝트 설명서

---

## 1. 앱 개요

**BooksBooks**는 개인 독서 기록·관리용 Android 앱이다.

- **핵심 가치**: 책 표지/바코드 이미지를 갤러리에서 골라 ISBN을 인식 → 외부 도서 API로 메타데이터 자동 등록 → 개인 책장에서 진행도·평점·메모 관리.
- **부가 기능**: 오늘의 명언, 현재 날씨 기반 독서 추천을 사이드 메뉴에서 즉시 확인.
- **타깃 사용자**: "읽는 중 / 완독 / 위시리스트" 3단계로 책을 분류하여 관리하고 싶은 일반 독자.

---

## 2. Activity 구성 및 Intent 데이터 전달

3개의 Activity로 구성되며, 둘 이상의 Activity 간에 양방향·단방향 Intent로 데이터를 주고받는다.

| Activity | 역할 |
|---|---|
| `MainActivity` | 책장 메인 화면 (Drawer + ViewPager2 3탭 + RecyclerView) |
| `AddBookActivity` | 갤러리 이미지에서 바코드 인식 → API 검색 → 책 추가 |
| `BookDetailActivity` | 책 상세/편집 (평점·진행도 슬라이더·메모·공유·삭제) |

### Intent 데이터 전달

- **양방향**: `MainActivity ↔ AddBookActivity`
  - `MainActivity.kt`의 `addBookLauncher`가 `Intent(this, AddBookActivity::class.java)` 실행
  - `AddBookActivity`는 저장 후 `setResult(RESULT_OK, Intent().putExtra(RESULT_BOOK_ID, id))`로 신규 book id를 반환
- **단방향**: `BookListFragment → BookDetailActivity`
  - 책 클릭 시 `Intent(...).putExtra(BookDetailActivity.EXTRA_BOOK_ID, book.id)` 로 도서 id 전달

---

## 3. 평가 기준 매핑

| 평가 항목 | 배점 | 충족 여부 | 구현 근거 |
|---|---|---|---|
| **Coroutine** | 20점 | ✅ | `BookRepository`의 모든 IO 작업이 `suspend fun + withContext(Dispatchers.IO)`. `viewModelScope.launch`로 검색·저장·삭제 처리. `lifecycleScope.launch + repeatOnLifecycle(STARTED)`로 lifecycle-aware StateFlow collect. Retrofit `suspend` 함수로 비동기 통신. |
| **다운로드 매니저** | 20점 | ✅ | **Glide**: 책 표지·갤러리 이미지 로딩 (`AddBookActivity`, `BookDetailActivity`, `BookAdapter`)에 placeholder/error 처리 포함. **Retrofit + OkHttp**: 세 외부 API의 JSON 응답 매핑 (`NetworkModule`). |
| **Jetpack Library (4개)** | 30점 | ✅ | ① **RecyclerView** — 책 목록 (`BookAdapter`, `item_book.xml`)  ② **Fragment** — `BookListFragment`, `QuoteBottomSheet`, `WeatherBottomSheet`  ③ **ViewPager2** — 3개 탭 페이저 (`BookPagerAdapter`)  ④ **DrawerLayout** — 사이드 메뉴 (`activity_main.xml`). 추가로 **Room**, **Lifecycle/ViewModel**, **Fragment KTX** 사용. |
| **외부 앱 연동** | 20점 | ✅ | ① **갤러리 앱 호출**: `ActivityResultContracts.PickVisualMedia`로 갤러리에서 책 바코드 이미지 가져오기 (`AddBookActivity`). ② **공유 시트**: `Intent.ACTION_SEND` + `Intent.createChooser`로 책 정보(제목/저자/별점/메모)를 카카오톡·메시지 등으로 공유 (`BookDetailActivity.shareBook()`). |
| **DB (Room)** | 30점 | ✅ (단, API와 중복 득점 불가) | Room 사용 — `AppDatabase`(싱글턴 + @Volatile + synchronized), `Book` Entity, `BookDao`(Flow 기반 observe + suspend CRUD). 책 추가·평점·진행도·메모·상태가 모두 영속화. |
| **외부 API (3개+)** | **60점** | ✅ | ① **Google Books API** — ISBN/쿼리로 책 메타데이터 검색 (`GoogleBooksApi`) ② **OpenWeatherMap API** — 현재 도시 날씨 → 날씨별 독서 추천 멘트 (`WeatherApi`, `WeatherBottomSheet`) ③ **ZenQuotes API** — 오늘의 명언 (`QuoteApi`, `QuoteBottomSheet`). |
| **안정성** | 최대 30점 (상대평가) | ✅ | 아래 §4 참조. |
| **완성도** | 상대평가 | ✅ | 통일된 디자인 토큰(MUJI/Kindle 톤), 통계 다이얼로그, 빈 상태 일러스트, 평점·진행도·메모·공유·삭제·상태 토글 등 풍부한 사용자 기능. |

> **주의 — DB×API 중복 득점 불가 조항**: 평가 기준상 DB와 API는 중복 인정 불가. API 60점이 DB 30점보다 높으므로 **API 60점으로 계산**된다.

**예상 기본 점수**: Coroutine 20 + 다운로드 매니저 20 + Jetpack 30 + 외부 앱 20 + API 60 = **150점** + 안정성/완성도 상대평가.

---

## 4. 안정성 확보 구현 내용 (평가용 명세)

| 항목 | 구현 위치 | 설명 |
|---|---|---|
| Lifecycle-aware Flow collect | `MainActivity`, `BookDetailActivity`, `AddBookActivity`, `BookListFragment` | `repeatOnLifecycle(STARTED)`로 백그라운드에서 collect 중지 → 메모리 누수·NPE 방지 |
| ViewBinding 메모리 누수 방지 | `BookListFragment`, `QuoteBottomSheet`, `WeatherBottomSheet` | `onDestroyView`에서 `_binding = null`, RecyclerView adapter 해제 |
| HTTP 429 자동 재시도 | `BookRepository.runSearch` | Google Books 호출 한도 초과 시 1.5초 후 1회 재시도 |
| 명시적 에러 채널 | `util/Result.kt` (sealed class) | `Success / Error / Loading`로 분기, UI는 Snackbar로 사용자에게 알림 |
| API 키 누락 가드 | `BookRepository.fetchWeather` | 키가 비어 있으면 즉시 `Result.Error` 반환 (네트워크 호출 X) |
| 입력값 가드 | `AddBookViewModel.searchByIsbn/Query` | 빈 문자열·공백만 입력 시 검색 차단 |
| 싱글턴 동시성 | `AppDatabase.get`, `BookRepository.get` | `@Volatile` + `synchronized` Double-checked locking |
| 백버튼 일관성 | `MainActivity` OnBackPressedCallback | Drawer 열림 → 닫기 우선, 아니면 시스템 백 처리 |
| 이미지 로딩 실패 대비 | Glide `.placeholder(...)` `.error(...)` | 표지 URL 깨졌을 때 placeholder 표시, 앱 크래시 없음 |
| 잘못된 Intent 가드 | `BookDetailActivity` | `bookId <= 0`이면 Snackbar + `finish()` |
| Database 마이그레이션 정책 | `AppDatabase` | `fallbackToDestructiveMigration(dropAllTables = true)`로 스키마 변경 시 크래시 차단 |
| 네트워크 타임아웃 | `NetworkModule` | connect/read 15초 타임아웃 명시 |

---

## 5. 프로젝트 구조

```
app/src/main/java/com/example/booksbooks/
├── MainActivity.kt                    # 메인 (Drawer + ViewPager2)
├── AddBookActivity.kt                 # 책 추가 (갤러리 + 바코드 + 검색)
├── BookDetailActivity.kt              # 책 상세/편집/공유/삭제
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt             # Room DB
│   │   ├── Book.kt                    # Entity
│   │   └── BookDao.kt                 # DAO (Flow + suspend)
│   ├── remote/
│   │   ├── NetworkModule.kt           # Retrofit/OkHttp
│   │   ├── GoogleBooksApi.kt          # 도서 API
│   │   ├── WeatherApi.kt              # 날씨 API
│   │   ├── QuoteApi.kt                # 명언 API
│   │   └── dto/                       # 응답 DTO
│   └── repository/
│       └── BookRepository.kt          # 단일 진입점
├── ui/
│   ├── main/
│   │   ├── MainViewModel.kt
│   │   ├── BookPagerAdapter.kt        # 3탭 ViewPager2
│   │   ├── BookListFragment.kt        # 상태별 책 목록
│   │   └── BookAdapter.kt             # RecyclerView
│   ├── add/
│   │   ├── AddBookViewModel.kt
│   │   └── BarcodeImageScanner.kt     # ML Kit Barcode (이미지 기반)
│   ├── detail/
│   │   └── BookDetailViewModel.kt
│   └── drawer/
│       ├── QuoteBottomSheet.kt        # 오늘의 명언
│       └── WeatherBottomSheet.kt      # 날씨 기반 독서 추천
└── util/
    └── Result.kt
```

---

## 6. 빌드 및 실행 방법

1. `local.properties`에 API 키 추가:
   ```properties
   WEATHER_API_KEY=발급받은_OpenWeatherMap_키
   BOOKS_API_KEY=발급받은_GoogleBooks_키
   ```
2. Android Studio에서 프로젝트 열기 → Gradle Sync.
3. Android 8.0(API 26) 이상 기기/에뮬레이터에서 실행.

---

## 7. 사용 외부 라이브러리

| 카테고리 | 라이브러리 | 버전 |
|---|---|---|
| Async | kotlinx-coroutines-android | 1.8.1 |
| DB | androidx.room (runtime/ktx/compiler) | 2.7.0 |
| Network | Retrofit2 + Gson Converter | 2.11.0 |
| Network | OkHttp Logging Interceptor | 4.12.0 |
| Image | Glide | 4.16.0 |
| ML Kit | com.google.mlkit:barcode-scanning | 17.3.0 |
| UI | Material3, RecyclerView, ViewPager2, DrawerLayout, Fragment KTX | — |
| Lifecycle | ViewModel/Runtime/LiveData KTX | 2.8.4 |
