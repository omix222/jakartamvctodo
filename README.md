# mvctodo

Jakarta MVC + Thymeleaf で作った TODO アプリです。WildFly の Bootable JAR（UberJar）形式で、単一の JAR ファイルだけで起動できます。

![Java](https://img.shields.io/badge/Java-21%2B-orange)
![Jakarta EE](https://img.shields.io/badge/Jakarta%20EE-11-blue)
![WildFly](https://img.shields.io/badge/WildFly-40.0.0.Final-green)

## 技術スタック

| 分類 | 技術 |
|---|---|
| アプリケーションサーバー | WildFly 40.0.0.Final（Bootable JAR） |
| Web フレームワーク | Jakarta MVC 3.0（Eclipse Krazo 4.0.1） |
| テンプレートエンジン | Thymeleaf（krazo-thymeleaf 拡張） |
| 永続化 | Jakarta Persistence（Hibernate ORM） |
| データベース | H2（ファイル永続化、デフォルト: `~/.mvctodo/todo.mv.db`） |
| ビルド | Maven + wildfly-maven-plugin |

## 必要環境

- JDK 21 以上
- Maven 3.9 以上

## ビルドと起動

```bash
# ビルド（clean を必ず付ける — clean なしでは Bootable JAR が再生成されません）
mvn clean package

# 起動
java -jar target/mvctodo-bootable.jar
```

起動後、ブラウザで http://localhost:8080/app/todos を開いてください。

ポート 8080 / 9990 が使用中の場合はオフセットを付けて起動できます:

```bash
# HTTP: 8180 / 管理: 10090 で起動
java -jar target/mvctodo-bootable.jar -Djboss.socket.binding.port-offset=100
```

## テスト

Playwright（Java）+ JUnit 5 による E2E テストを同梱しています。

```bash
mvn clean verify
```

ビルド → Bootable JAR 起動（ポート 8280）→ Chromium でのブラウザテスト → サーバー停止までを自動で実行します。初回は Playwright がブラウザを自動ダウンロードします。

テストケース: 初期表示（空）/ 日本語タイトルの追加 / 完了切替 / 未完了に戻す / 削除 / CSRF トークンなし POST の 403 拒否

## 機能

- TODO の一覧表示
- TODO の追加
- 完了 / 未完了の切り替え
- TODO の削除
- CSRF 保護（全 POST リクエストでトークン検証）

## プロジェクト構成

```
src/main/
├── java/com/example/mvctodo/
│   ├── TodoApplication.java   # JAX-RS アプリケーション（/app、CSRF 設定）
│   ├── TodoController.java    # Jakarta MVC コントローラー（/app/todos）
│   ├── TodoService.java       # CRUD サービス（@Transactional）
│   └── Todo.java              # JPA エンティティ
├── resources/META-INF/
│   └── persistence.xml        # ExampleDS（H2）を参照
└── webapp/
    ├── index.html             # /app/todos へリダイレクト
    └── WEB-INF/
        ├── beans.xml          # CDI 有効化
        ├── web.xml            # UTF-8 エンコーディング設定
        └── views/
            └── todos.html     # Thymeleaf テンプレート
```

## データベース

H2 のファイルモードで永続化しており、**サーバーを再起動してもデータは保持されます**。

- デフォルトの保存先: `~/.mvctodo/todo.mv.db`
- 保存先の変更: `-Dtodo.db.path` で指定できます

```bash
java -jar target/mvctodo-bootable.jar -Dtodo.db.path=/path/to/data/todo
```

スキーマは初回起動時に自動生成されます（`hibernate.hbm2ddl.auto=update`）。

## 注意事項

- Jakarta MVC は WildFly に標準搭載されていないため、実装の Eclipse Krazo を WAR に同梱しています。
- データソース `TodoDS` は `src/main/scripts/todo-ds.cli` によりパッケージ時にサーバー設定へ組み込まれます。
