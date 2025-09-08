# Reservation System — 予約管理ミニシステム（Spring Boot版）

**予約作成／変更／キャンセル**、**空き時間枠取得**、**スタッフシフト管理**、**管理者ダッシュボード（統計CSV出力含む）**を備えた学習用 Web アプリです。  
フレームワークは **Spring Boot 3（Jakarta名前空間） + Spring Security + Spring Data JPA + Thymeleaf**、DB は **PostgreSQL** を想定しています。

> **注**: この README は同梱ソース構成（`reservation-system-master`）をもとにしています。必要に応じてクラス名・パスを読み替えてください。

---

## 目次
- [機能](#機能)
- [アーキテクチャ](#アーキテクチャ)
- [ディレクトリ構成](#ディレクトリ構成)
- [セットアップと起動](#セットアップと起動)
- [サンプルアカウント](#サンプルアカウント)
- [ユーザーストーリー](#ユーザーストーリー)
- [ユースケース図（Mermaid）](#ユースケース図mermaid)
- [画面遷移図（Mermaid）](#画面遷移図mermaid)
- [ER 図（Mermaid）](#er-図mermaid)
- [クラス図（Mermaid）](#クラス図mermaid)
- [クラス設計表（責務・主要メソッド）](#クラス設計表責務主要メソッド)
- [用語辞書](#用語辞書)
- [ライセンス](#ライセンス)

---

## 機能

**共通**
- ログイン（Spring Security）
- ダッシュボード表示（役割に応じたビュー切替）

**顧客（CUSTOMER）**
- 予約の作成（日時・メニュー・担当スタッフ選択）
- 予約履歴の参照、キャンセル
- 指定スタッフ/日付の**空き時間枠の取得（JSON, AJAX）**

**スタッフ（STAFF）**
- 自分の当日予約の参照
- 自身のシフト（出退勤時刻）の登録・更新

**管理者（ADMIN）**
- 予約一覧・承認運用（※設計上の一覧/更新）
- スタッフのシフト管理
- 統計ダッシュボード（メニュー別/スタッフ別件数）
- **統計CSV出力**

---

## アーキテクチャ

- **言語／ランタイム**: Java 17+
- **Web**: Spring Boot 3 / Spring MVC / Spring Security
- **テンプレート**: Thymeleaf（`src/main/resources/templates/*.html`）
- **永続化**: Spring Data JPA（`*Repository`）
- **DB**: PostgreSQL（`schema.sql` / `data.sql` による初期化）
- **ビルド**: Maven（`pom.xml`）
- **構成**: Entity / Repository / Service / Controller / Config

---

## ディレクトリ構成

```text
reservation-system-master/
├─ pom.xml
├─ src/
│  └─ main/
│     ├─ java/com/example/reservationsystem/
│     │  ├─ ReservationSystemCompleteApplication.java
│     │  ├─ config/
│     │  │  └─ SecurityConfig.java
│     │  ├─ controller/
│     │  │  ├─ AdminController.java
│     │  │  ├─ DashboardController.java
│     │  │  ├─ LoginController.java
│     │  │  ├─ ReservationController.java
│     │  │  └─ StaffController.java
│     │  ├─ entity/
│     │  │  ├─ Reservation.java
│     │  │  ├─ Shift.java
│     │  │  └─ User.java
│     │  ├─ repository/
│     │  │  ├─ ReservationRepository.java
│     │  │  ├─ ShiftRepository.java
│     │  │  └─ UserRepository.java
│     │  └─ service/
│     │     ├─ ReservationService.java
│     │     └─ ShiftService.java
│     └─ resources/
│        ├─ application.properties
│        ├─ schema.sql
│        ├─ data.sql
│        ├─ static/css/style.css
│        └─ templates/
│           ├─ login.html
│           ├─ customer_dashboard.html
│           ├─ admin_dashboard.html
│           ├─ admin_reservations.html
│           ├─ admin_shifts.html
│           ├─ admin_statistics.html
│           └─ reservation_form.html
└─ ...
```

## セットアップと起動
1) 事前準備

- Java 17+
- Maven 3.9+
- PostgreSQL 15+（ローカル接続想定）

2) DB 接続設定
- src/main/resources/application.properties を環境に合わせて調整します（初期値のままでもローカル実行可）。

```text
spring.datasource.url=jdbc:postgresql://localhost:5432/reservationdb
spring.datasource.username=postgres
spring.datasource.password=0001
spring.jpa.hibernate.ddl-auto=none

# SQL初期化: schema.sql / data.sql を自動実行
spring.sql.init.mode=always
spring.sql.init.schema-locations=classpath:/schema.sql
spring.sql.init.data-locations=classpath:/data.sql
```

### メモ: 開発用に NoOpPasswordEncoder を使用しています（平文パスワード）。本番では BCrypt 等に切り替えてください。

3) 初期スキーマとサンプルデータ
- schema.sql と data.sql が自動適用されます。スキーマ抜粋:
```text
CREATE TABLE users (
  id SERIAL PRIMARY KEY,
  name VARCHAR(50) NOT NULL,
  email VARCHAR(255) UNIQUE,
  password VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL,
  line_id VARCHAR(255),
  google_token TEXT
);

CREATE TABLE reservation (
  id SERIAL PRIMARY KEY,
  user_id INT NOT NULL,
  staff_id INT,
  record_date DATE NOT NULL,
  time_slot TIME NOT NULL,
  menu VARCHAR(255),
  status VARCHAR(20) DEFAULT '予約済',
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (staff_id) REFERENCES users(id)
);

CREATE TABLE shift (
  id SERIAL PRIMARY KEY,
  staff_id INT NOT NULL,
  record_date DATE NOT NULL,
  start_time TIME,
  end_time TIME,
  FOREIGN KEY (staff_id) REFERENCES users(id)
);
```

4) 起動
```text
# プロジェクトルートにて
mvn spring-boot:run
# → http://localhost:8080/ へアクセス
```

## サンプルアカウント
- data.sql により、以下のユーザーが投入されます（開発用の平文パスワード）。
| 役割       | メール                     | パスワード        |
| -------- | ----------------------- | ------------ |
| CUSTOMER | `customerA@example.com` | `password`   |
| STAFF    | `staffB@example.com`    | `STAFF_ROLE` |
| ADMIN    | `adminC@example.com`    | `adminpass`  |
ログインページ: /login

## ユーザーストーリー
- 顧客として、空き時間を見て予約し、履歴確認やキャンセルを自分で完結したい。
- スタッフとして、自分の当日予約とシフトを把握・更新したい。
- 管理者として、予約状況の俯瞰、シフト運用、統計のCSV出力まで行いたい。

## ユースケース図
```mermaid
flowchart LR
  classDef actor fill:#eef3ff,stroke:#3355ff,stroke-width:1px,color:#002255,font-weight:bold;

  CUSTOMER["顧客"]:::actor
  STAFF["スタッフ"]:::actor
  ADMIN["管理者"]:::actor

  UC1((予約作成))
  UC2((予約変更/キャンセル))
  UC3((空き枠取得))
  UC4((自分の当日予約閲覧))
  UC5((シフト登録/更新))
  UC6((予約一覧/統計))
  UC7((シフト管理))
  UC8((CSV出力))

  CUSTOMER --> UC1
  CUSTOMER --> UC2
  CUSTOMER --> UC3

  STAFF --> UC4
  STAFF --> UC5

  ADMIN --> UC6
  ADMIN --> UC7
  ADMIN --> UC8
```

## 画面遷移図
```mermaid
flowchart TB
  Login["/login ログイン"] -->|成功| Dashboard["/dashboard 役割別ダッシュボード"]
  Login -->|失敗| LoginErr["エラー表示"]

  Dashboard -->|顧客| ReserveForm["/reservation/new 予約フォーム"]
  Dashboard -->|顧客| MyHistory["/reservation/history 予約履歴"]
  ReserveForm --> Confirm["確認→登録完了"]
  Confirm --> MyHistory

  Dashboard -->|スタッフ| StaffToday["当日担当予約"]
  Dashboard -->|スタッフ| ShiftEdit["/admin/shifts 自身のシフト編集"]

  Dashboard -->|管理者| AdminResv["/admin/reservations 予約一覧"]
  Dashboard -->|管理者| AdminShifts["/admin/shifts シフト管理"]
  Dashboard -->|管理者| AdminStats["/admin/statistics 統計表示"]
  AdminStats --> Csv["/admin/statistics.csv CSV出力"]
```

## ER 図
```mermaid
erDiagram
  USERS {
    int      id
    string   name
    string   email
    string   password
    string   role
    string   line_id
    string   google_token
  }

  RESERVATION {
    int      id
    int      user_id
    int      staff_id
    date     record_date
    time     time_slot
    string   menu
    string   status
  }

  SHIFT {
    int      id
    int      staff_id
    date     record_date
    time     start_time
    time     end_time
  }

  USERS ||--o{ RESERVATION : makes
  USERS ||--o{ RESERVATION : assigned
  USERS ||--o{ SHIFT : works
```

## クラス図
```mermaid
classDiagram
  class User {
    +Long id
    +String name
    +String email
    +String password
    +String role
    +String lineId
    +String googleToken
  }

  class Reservation {
    +Long id
    +User user
    +User staff
    +LocalDate date
    +LocalTime timeSlot
    +String menu
    +String status
  }

  class Shift {
    +Long id
    +User staff
    +LocalDate date
    +LocalTime startTime
    +LocalTime endTime
  }

  class UserRepository {
    <<interface>>
  }
  class ReservationRepository {
    <<interface>>
  }
  class ShiftRepository {
    <<interface>>
  }

  class ReservationService {
    +List~LocalTime~ getAvailableTimeSlots(Long staffId, LocalDate date)
    +void cancelReservation(Long reservationId)
    +Map~String,Long~ getReservationCountByMenu(LocalDate from, LocalDate to)
    +Map~String,Long~ getReservationCountByStaff(LocalDate from, LocalDate to)
  }

  class ShiftService {
    +void upsertShift(Long staffId, LocalDate date, LocalTime start, LocalTime end)
  }

  class LoginController
  class DashboardController
  class ReservationController
  class StaffController
  class AdminController
  class SecurityConfig
  class ReservationSystemCompleteApplication

  Reservation --> User : user
  Reservation --> User : staff
  Shift --> User : staff

  UserRepository --> User
  ReservationRepository --> Reservation
  ShiftRepository --> Shift

  ReservationService --> ReservationRepository
  ShiftService --> ShiftRepository

  ReservationController --> ReservationService
  StaffController --> ShiftService
  AdminController --> ReservationService
  AdminController --> ShiftService
  DashboardController --> ReservationRepository
  LoginController --> SecurityConfig
```

## クラス設計表（責務・主要メソッド）
| クラス                     | 役割（責務）                 | 主要メソッド                                                       | 共同作業相手                                      |
| ----------------------- | ---------------------- | ------------------------------------------------------------ | ------------------------------------------- |
| `User`                  | ユーザー（顧客/スタッフ/管理者）      | getter/setter                                                | `UserRepository`                            |
| `Reservation`           | 予約エンティティ               | getter/setter                                                | `ReservationRepository`, `User`             |
| `Shift`                 | シフトエンティティ              | getter/setter                                                | `ShiftRepository`, `User`                   |
| `UserRepository`        | `users` のCRUD          | `findByEmail` 等                                              | `LoginController`, `SecurityConfig`         |
| `ReservationRepository` | `reservation` のCRUD/検索 | `findByDateBetween`, `findByUserOrderByDateDescTimeSlotDesc` | `ReservationService`, `DashboardController` |
| `ShiftRepository`       | `shift` のCRUD          | 検索系                                                          | `ShiftService`                              |
| `ReservationService`    | 予約ロジック                 | `getAvailableTimeSlots`, `cancelReservation`, 集計系            | `ReservationRepository`                     |
| `ShiftService`          | シフトロジック                | 登録/更新                                                        | `ShiftRepository`                           |
| `LoginController`       | ログイン画面表示               | `GET /login`                                                 | `SecurityConfig`                            |
| `DashboardController`   | 役割別ダッシュボード             | `GET /dashboard`                                             | `ReservationRepository`                     |
| `ReservationController` | 予約作成/履歴/キャンセル/空き枠API   | `GET/POST /reservation/*`                                    | `ReservationService`                        |
| `StaffController`       | スタッフ機能                 | シフト操作                                                        | `ShiftService`                              |
| `AdminController`       | 管理者機能                  | 予約/シフト/統計/CSV                                                | `ReservationService`, `ShiftService`        |
| `SecurityConfig`        | 認証/認可設定                | `SecurityFilterChain`                                        | すべて                                         |


## 用語辞書
| 用語                     | 意味                             |
| ---------------------- | ------------------------------ |
| 空き時間枠（available slots） | 指定スタッフ・日付の予約可能な時刻一覧（30分刻み）     |
| シフト（shift）             | スタッフの勤務開始・終了時刻                 |
| 統計CSV                  | 期間内のメニュー別/スタッフ別予約件数をCSVで出力     |
| 役割（role）               | `CUSTOMER` / `STAFF` / `ADMIN` |


## ライセンス
- 教育目的のサンプル。必要に応じてプロジェクト方針に合わせて追記してください。
