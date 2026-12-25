# 予約管理システム（後期審査会・Spring Boot基礎サンプル）

テーマが決まらないチームが、動作するサンプルを読み解き、自分たちで要件を考え、機能を追加するための出発点です。完成品をそのまま提出する課題ではありません。

## 1. 実装済み機能

- 架空の顧客選択（顧客A・B）
- スタッフ（A・B）と予約日を選択し、空き時間を検索
- 予約登録（時間とメニュー）、顧客別予約履歴、全予約一覧
- 予約キャンセル（状態変更。記録は削除しない）
- スタッフ・顧客それぞれの同一時間の二重予約防止
- 営業時間外・過去日時の予約禁止
- PostgreSQLへの永続化（再起動しても記録は保持）

**注意：ログイン・認証・権限管理はありません。** 顧客選択は本人確認ではなく、誰でも架空の顧客を選択できます。ローカルPC（127.0.0.1）専用の教材です。実データを入力したり、外部公開したりしないでください。

### サンプルの業務ルール

- 全スタッフ共通で毎日9:00〜17:00、予約は30分固定（最終開始16:30）。
- 予約開始時刻は現在より後とし、30分刻みの枠だけ予約できる。
- 同一スタッフ・同一顧客それぞれで、同じ日時の有効な予約は1件まで。
- キャンセル済みの予約は履歴に残るが、同じ枠を再予約できる。
- 開始済みの予約はキャンセル不可。
- メニューは1〜100文字の自由入力。休業日・シフト・メニューごとの所要時間・日時変更・認証は未実装（追加課題）。
- 時刻判定はアプリを起動するPCのローカル時刻を使用する。

## 2. 使用技術

| 項目 | 技術 |
| --- | --- |
| 言語 | Java 21 |
| ビルド | Gradle 8.14.3（Groovy DSL・Wrapper） |
| フレームワーク | Spring Boot 3.5.8 / Spring MVC |
| DB | PostgreSQL 15以上 / Spring Data JPA |
| 画面 | HTML / CSS / Thymeleaf |

Lombok、Spring Security、REST API、AJAX、Stream API、ラムダ式はメインコードで使用しません。GET・POSTのURLを明示し、getter / setter・コンストラクタは通常のJavaで記述しています。

## 3. 起動手順

### 事前準備

Java 21とPostgreSQLをインストールして起動してください。Gradleの個別インストールは不要です。初回はGradleと依存ライブラリの取得にインターネット接続が必要です。

### DB作成（初回のみ）

旧版のデータに影響しないよう、新しいデータベースを作成します。pgAdminのQuery Toolまたは管理権限を持つユーザーでpsqlを開き、以下のSQLを個別に実行してください。同名のDBやロールが既にあれば再作成せず接続情報を確認してください。

```sql
CREATE ROLE reservation_app WITH LOGIN PASSWORD '自分で決めた学習用パスワード';
CREATE DATABASE reservation_kouki_db OWNER reservation_app;
```

`src/main/resources/application.properties` の初期設定は、localhost:5432、DB名 reservation_kouki_db、ユーザー reservation_app です。必要に応じて変更してください。パスワードは環境変数 DB_PASSWORD で渡し、GitHubにコミットしないこと。

macOS / Linux:
```bash
git clone https://github.com/yoshiayu/reservation-system-kouki.git
cd reservation-system-kouki
export DB_PASSWORD='自分で決めた学習用パスワード'
./gradlew bootRun
```

Windows PowerShell:
```powershell
git clone https://github.com/yoshiayu/reservation-system-kouki.git
cd reservation-system-kouki
$env:DB_PASSWORD = '自分で決めた学習用パスワード'
.\gradlew.bat bootRun
```

ブラウザで http://127.0.0.1:8080 を開きます。停止は Ctrl+C です。

`schema.sql` と `data.sql` でテーブルと架空データを初期化します。起動のたびに既存データを削除しません。勤怠サンプル等を同時に起動する場合はポート8080が競合するため、いずれかの server.port を変更してください。

起動できない場合:
- `java -version` でJava 21を確認
- PostgreSQLの起動状況、DB名・ロール名・パスワードを確認
- IDEではMavenではなくGradleプロジェクトとしてインポート
- 初回のGradleダウンロードに必要なインターネット接続を確認

## 4. ディレクトリ構成

```text
reservation-system-kouki/
├── build.gradle
├── settings.gradle
├── gradlew / gradlew.bat
├── gradle/wrapper/
├── docs/
│   ├── development-task.md
│   └── test-checklist.md
└── src/
    ├── main/
    │   ├── java/com/example/reservationsystem/
    │   │   ├── ReservationSystemCompleteApplication.java
    │   │   ├── controller/ReservationController.java
    │   │   ├── service/ReservationService.java
    │   │   ├── repository/
    │   │   │   ├── ReservationRepository.java
    │   │   │   └── UserRepository.java
    │   │   └── entity/
    │   │       ├── Reservation.java
    │   │       └── User.java
    │   └── resources/
    │       ├── application.properties
    │       ├── schema.sql / data.sql
    │       ├── static/css/style.css
    │       └── templates/
    │           ├── index.html
    │           ├── reservation_form.html
    │           ├── reservation_history.html
    │           └── reservation_list.html
    └── test/java/...
```

## 5. 処理の流れを理解する

```mermaid
flowchart LR
    B[ブラウザ] --> C[Controller]
    C --> S[Service]
    S --> R[Repository]
    R --> DB[(PostgreSQL)]
    DB --> R
    R --> S
    S --> C
    C --> V[Thymeleaf]
    V --> B
```

| 層 | 役割 |
| --- | --- |
| Controller | GET/POSTを受け取り、Serviceを呼び、画面を返す |
| Service | 空き枠や予約可否、キャンセル条件を判定する |
| Repository | DBへの検索・登録・更新 |
| Entity | DBの行をJavaのオブジェクトで表す |
| Thymeleaf | Modelの値からHTMLを表示する |

| HTTP | URL | 内容 |
| --- | --- | --- |
| GET | / | 顧客選択 |
| GET | /reservation/history?customerId=1 | 顧客別の予約履歴 |
| GET | /reservation/new?customerId=1 | 予約画面 |
| GET | /reservation/new?customerId=1&staffId=3&date=2027-01-15 | スタッフ・日付の空き枠検索（ID・日付は例） |
| POST | /reservation/new | customerId・staffId・date・timeSlot・menu を受け取り登録 |
| POST | /reservation/cancel | customerId・reservationId を受け取り状態変更 |
| GET | /reservation/list | 全予約一覧 |

GETでスタッフと日付を検索し、Thymeleafで空き時間を表示します。POSTで入力内容を再検証して保存します。予約成功後はリダイレクトしてGETの履歴画面を表示します。

### ER図

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar name
        varchar role
    }
    RESERVATION {
        bigint id PK
        bigint user_id FK
        bigint staff_id FK
        date record_date
        time time_slot
        varchar menu
        varchar status
    }
    USERS ||--o{ RESERVATION : books
    USERS ||--o{ RESERVATION : handles
```

users.id は予約の user_id（顧客）と staff_id（スタッフ）の両方に対応します。role は選択候補の分類であり、認証・認可ではありません。

同一枠の重複はServiceで確認し、DB側でも「予約済」の行だけを対象にした一意インデックスで防ぎます。条件付き一意インデックスはデータの整合性のための講師提供設定です。メインのJavaコードではJPAの基本的な検索メソッドとif文・for文・while文で処理を記述しています。

## 6. 学生への課題

まず基本機能を動作確認し、対象業種や利用者の課題をチームで決めてください。「予約管理システムのコピー」ではなく、課題を解決するための独自機能を設計・開発します。

- [追加開発の進め方・機能候補](docs/development-task.md)
- [基本機能の手動テスト項目](docs/test-checklist.md)

講師向けService単体テストは `./gradlew test`（Windows: `.\gradlew.bat test`）で実行できます。DB不要です。テストコードのMockitoはメイン機能の学習対象外です。
