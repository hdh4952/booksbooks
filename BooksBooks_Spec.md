# BooksBooks - 독서 기록 앱 구현 명세서

## 0. 프로젝트 개요

- **앱 이름**: BooksBooks
- **플랫폼**: Android (Kotlin)
- **최소 SDK**: 26 (Android 8.0)
- **타겟 SDK**: 34
- **빌드 도구**: Gradle (Kotlin DSL), Android Studio
- **목적**: 사용자가 보유한 책을 바코드(ISBN) 스캔으로 등록하고, 독서 진행률·메모·별점을 기록하며, 읽는중/완독/위시리스트로 관리하는 개인용 독서 기록 앱.

---

## 1. 기술 스택 (필수)

다음은 평가 기준 충족을 위해 **반드시** 사용해야 함.

| 항목         | 사용 라이브러리 / 기술                                              |
| ------------ | ------------------------------------------------------------------- |
| 언어         | Kotlin                                                              |
| 비동기       | Kotlin Coroutines + Flow                                            |
| 네트워크     | Retrofit2 + OkHttp + Gson                                           |
| 이미지 로딩  | Glide                                                               |
| DB           | Room (내부)                                                         |
| ML           | ML Kit Barcode Scanning                                             |
| UI           | RecyclerView, Fragment, ViewPager2, DrawerLayout (Jetpack 4종 필수) |
| 외부 API     | Google Books API, OpenWeatherMap API, ZenQuotes API (총 3개)        |
| 외부 앱 연동 | Share Intent (카카오톡/메시지 등으로 책 정보 공유)                  |

---

## 2. Activity 구성 (3개 - intent 데이터 전달 필수)

### 2.1 MainActivity

- 내 책장 화면. DrawerLayout + ViewPager2(3개 탭: 읽는중 / 완독 / 위시리스트) + RecyclerView.
- 우상단 FAB 또는 메뉴로 책 추가 → `AddBookActivity` 실행.
- 책 항목 클릭 → `BookDetailActivity` 실행 (intent로 `bookId: Long` 전달).
- Drawer 메뉴: 전체 통계, 오늘의 명언, 설정.

### 2.2 AddBookActivity

- ML Kit 바코드 스캔 화면 + "수동 검색" 버튼.
- ISBN 인식 시 Google Books API 호출 → 책 정보(제목/저자/표지/설명) 표시.
- 사용자가 "내 책장에 추가" 버튼 누르면 카테고리(읽는중/완독/위시) 선택.
- 저장 후 `setResult(RESULT_OK, intent)`로 `addedBookId: Long`을 MainActivity에 반환 (양방향 intent).

### 2.3 BookDetailActivity

- intent에서 `bookId: Long` 수신 → Room에서 책 조회.
- 표지, 제목, 저자, 별점, 메모, 진행률, 읽기 시작일/완독일 표시 및 편집.
- "공유" 버튼 → Share Intent로 카카오톡/메시지 등으로 책 정보 텍스트 전송.
- "삭제" 버튼.

---

## 3. 데이터 모델 (Room)

### Book Entity

```kotlin
@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isbn: String?,
    val title: String,
    val author: String,
    val publisher: String?,
    val description: String?,
    val coverUrl: String?,
    val pageCount: Int?,
    val status: String,        // "READING", "FINISHED", "WISHLIST"
    val rating: Float = 0f,    // 0.0 ~ 5.0
    val memo: String = "",
    val currentPage: Int = 0,
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
```

### DAO

- `getAllByStatus(status: String): Flow<List<Book>>`
- `getById(id: Long): Book?`
- `insert(book: Book): Long`
- `update(book: Book)`
- `delete(book: Book)`
- `getCountByStatus(status: String): Int`

---

## 4. 외부 API 명세 (3개)

### 4.1 Google Books API

- Endpoint: `https://www.googleapis.com/books/v1/volumes?q=isbn:{ISBN}`
- API 키 불필요 (공개).
- 응답에서 `items[0].volumeInfo.{title, authors, publisher, description, imageLinks.thumbnail, pageCount}` 사용.
- 책 정보 자동 채움에 사용.

### 4.2 OpenWeatherMap API

- Endpoint: `https://api.openweathermap.org/data/2.5/weather?q=Busan&appid={KEY}&units=metric&lang=kr`
- 무료 API 키 발급 필요 (BuildConfig에 보관).
- Drawer 메뉴 "오늘의 독서 추천" 화면에서 현재 날씨 표시 + 날씨별 추천 문구
  (예: 비 → "비 오는 날엔 미스터리 한 권 어떠세요?").

### 4.3 ZenQuotes API

- Endpoint: `https://zenquotes.io/api/today`
- API 키 불필요.
- Drawer "오늘의 명언" 화면에 표시.

---

## 5. ML Kit Barcode Scanning

- 라이브러리: `com.google.mlkit:barcode-scanning:17.2.0`
- CameraX와 함께 사용.
- `Barcode.FORMAT_EAN_13`, `Barcode.FORMAT_EAN_8`만 인식 (도서 ISBN).
- 인식된 문자열을 ISBN으로 간주하고 Google Books API 호출.
- 권한: `CAMERA` (런타임 요청).

---

## 6. 화면 / 와이어프레임

### 6.1 MainActivity (DrawerLayout + ViewPager2)

```
+--------------------------------------+
| [≡]  내 책장              [통계]    |
+--------------------------------------+
| [읽는중] [완독] [위시리스트]         | ← ViewPager2 탭
+--------------------------------------+
|  [표지]  책 제목                    |
|         저자 · ★★★★☆              |
|         진행률 120/300p             |
+--------------------------------------+
|  [표지]  책 제목                    |
|         ...                          |
+--------------------------------------+
                              [ + ]    ← FAB
```

### 6.2 AddBookActivity

```
+--------------------------------------+
| ←  책 추가                           |
+--------------------------------------+
|                                      |
|     [ 카메라 프리뷰 영역 ]           |
|     바코드를 비춰주세요               |
|                                      |
+--------------------------------------+
| [ 수동으로 제목 검색 ]               |
+--------------------------------------+
| 인식 결과 (인식 시 표시):            |
| [표지] 제목 / 저자 / 출판사          |
| 설명...                              |
| [읽는중] [완독] [위시] 선택         |
| [ 내 책장에 추가 ]                   |
+--------------------------------------+
```

### 6.3 BookDetailActivity

```
+--------------------------------------+
| ←  상세              [공유] [삭제]  |
+--------------------------------------+
|   [    책 표지 큰 이미지    ]        |
|   제목                              |
|   저자 · 출판사 · 페이지수           |
|                                      |
|   별점: ★★★★☆ (탭하여 변경)         |
|   상태: [읽는중 ▼]                  |
|   진행률: [____120____] / 300p      |
|   메모:                              |
|   [ 텍스트 영역 ]                    |
|                                      |
|   [ 저장 ]                           |
+--------------------------------------+
```

---

## 7. 평가 기준 매핑 (반드시 모두 충족)

| 평가 항목                         | 구현 위치                                                           | 예상 점수          |
| --------------------------------- | ------------------------------------------------------------------- | ------------------ |
| Activity 3개 + intent 데이터 전달 | Main ↔ Add ↔ Detail                                                 | 필수               |
| Coroutine                         | API 호출, DB 접근 전부 suspend / Flow                               | 20                 |
| 다운로드 매니저(Glide)            | 책 표지 로딩 (목록, 상세)                                           | 20                 |
| Jetpack 4개                       | RecyclerView + Fragment(탭) + ViewPager2 + DrawerLayout             | 30                 |
| 외부 APP 연동                     | Share Intent (책 정보 공유)                                         | 20                 |
| DB                                | Room                                                                | 30                 |
| API 3개                           | Google Books + OpenWeatherMap + ZenQuotes                           | 60                 |
| 머신러닝                          | ML Kit Barcode Scanning                                             | 50                 |
| 안정성                            | 네트워크 예외, 빈 상태 UI, 권한 거부 처리, 카메라 사용 불가 시 폴백 | 30                 |
| **합계**                          |                                                                     | **260점 + 완성도** |

---

## 8. 안정성 요구사항 (평가용)

다음을 **모두** 구현해야 함:

1. **네트워크 예외 처리**: API 호출 실패 시 Snackbar/Toast로 사용자에게 알림. 앱 크래시 금지.
2. **빈 상태 UI**: 책장에 책이 없을 때 "아직 등록된 책이 없습니다. + 버튼을 눌러 추가하세요" 안내.
3. **로딩 상태**: API 호출 중 ProgressBar 표시.
4. **권한 거부 처리**: 카메라 권한 거부 시 "수동 검색" 버튼으로 폴백.
5. **바코드 인식 실패**: 일정 시간 인식 안 되면 "수동 검색" 안내.
6. **API 응답 없음 처리**: Google Books가 결과 0건일 때 "해당 ISBN의 책을 찾을 수 없습니다" 표시.
7. **DB 작업은 모두 background**: Dispatchers.IO 사용.
8. **Configuration change 대응**: ViewModel + StateFlow로 상태 보존.

---

## 9. 프로젝트 구조

```
app/
├── build.gradle.kts
└── src/main/
    ├── AndroidManifest.xml
    ├── java/com/example/booksbooks/
    │   ├── MainActivity.kt
    │   ├── AddBookActivity.kt
    │   ├── BookDetailActivity.kt
    │   ├── data/
    │   │   ├── local/
    │   │   │   ├── AppDatabase.kt
    │   │   │   ├── Book.kt
    │   │   │   └── BookDao.kt
    │   │   ├── remote/
    │   │   │   ├── GoogleBooksApi.kt
    │   │   │   ├── WeatherApi.kt
    │   │   │   ├── QuoteApi.kt
    │   │   │   └── dto/  (응답 DTO들)
    │   │   └── repository/
    │   │       └── BookRepository.kt
    │   ├── ui/
    │   │   ├── main/
    │   │   │   ├── BookListFragment.kt
    │   │   │   ├── BookAdapter.kt
    │   │   │   ├── BookPagerAdapter.kt
    │   │   │   └── MainViewModel.kt
    │   │   ├── add/
    │   │   │   ├── BarcodeScanner.kt
    │   │   │   └── AddBookViewModel.kt
    │   │   ├── detail/
    │   │   │   └── BookDetailViewModel.kt
    │   │   └── drawer/
    │   │       ├── QuoteFragment.kt
    │   │       └── WeatherFragment.kt
    │   └── util/
    │       └── Result.kt
    └── res/
        ├── layout/  (위 화면 XML들)
        ├── menu/    (drawer_menu.xml)
        ├── values/  (strings.xml, colors.xml, themes.xml)
        └── drawable/
```

---

## 10. 필수 Gradle 의존성

```kotlin
// app/build.gradle.kts dependencies
implementation("androidx.core:core-ktx:1.13.1")
implementation("androidx.appcompat:appcompat:1.7.0")
implementation("com.google.android.material:material:1.12.0")
implementation("androidx.constraintlayout:constraintlayout:2.1.4")
implementation("androidx.drawerlayout:drawerlayout:1.2.0")
implementation("androidx.recyclerview:recyclerview:1.3.2")
implementation("androidx.viewpager2:viewpager2:1.1.0")
implementation("androidx.fragment:fragment-ktx:1.8.2")

// Lifecycle / ViewModel
implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.4")
implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")

// Coroutines
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

// Room
implementation("androidx.room:room-runtime:2.6.1")
implementation("androidx.room:room-ktx:2.6.1")
ksp("androidx.room:room-compiler:2.6.1")

// Retrofit + OkHttp + Gson
implementation("com.squareup.retrofit2:retrofit:2.11.0")
implementation("com.squareup.retrofit2:converter-gson:2.11.0")
implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

// Glide
implementation("com.github.bumptech.glide:glide:4.16.0")

// ML Kit Barcode
implementation("com.google.mlkit:barcode-scanning:17.3.0")

// CameraX
implementation("androidx.camera:camera-core:1.3.4")
implementation("androidx.camera:camera-camera2:1.3.4")
implementation("androidx.camera:camera-lifecycle:1.3.4")
implementation("androidx.camera:camera-view:1.3.4")
```

`plugins` 블록에 `id("com.google.devtools.ksp")` 추가.

---

## 11. AndroidManifest 필수 항목

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
```

3개 Activity 모두 등록. `MainActivity`는 LAUNCHER.

---

## 12. 구현 순서 (Claude Code에게 이 순서대로 요청 권장)

1. 프로젝트 생성 + Gradle 의존성 + Manifest 권한
2. Room (Entity, DAO, Database)
3. Retrofit 인터페이스 3개 + DTO
4. Repository
5. MainActivity + ViewPager2 + Fragment + RecyclerView + Adapter
6. AddBookActivity + CameraX + ML Kit 바코드 + Google Books 연동
7. BookDetailActivity + Share Intent
8. Drawer 메뉴 (날씨 / 명언 화면)
9. 안정성 항목 (예외 처리, 빈 상태 UI, 로딩 표시 등) 일괄 점검
10. 빌드 및 실행 확인

---

## 13. API 키 처리

OpenWeatherMap 키는 `local.properties`에 `WEATHER_API_KEY=xxx`로 저장하고 `build.gradle.kts`에서 BuildConfig로 노출:

```kotlin
android {
    defaultConfig {
        val weatherKey = gradleLocalProperties(rootDir, providers).getProperty("WEATHER_API_KEY") ?: ""
        buildConfigField("String", "WEATHER_API_KEY", "\"$weatherKey\"")
    }
    buildFeatures { buildConfig = true }
}
```

코드에서는 `BuildConfig.WEATHER_API_KEY`로 접근. 키 없을 때도 앱이 죽지 않게 처리.

---

## 14. 끝.

이 명세대로 전체 프로젝트를 생성해 줘.
모든 파일을 작성하고, 빌드 가능한 상태로 만들어 줘.
불명확한 부분은 위 명세를 만족하는 가장 단순한 방향으로 결정해도 됨.
