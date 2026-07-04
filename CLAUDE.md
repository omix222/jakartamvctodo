# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## プロジェクト概要

Jakarta MVC + Thymeleaf の TODO アプリ。WildFly の Bootable JAR（UberJar）として単一 JAR で起動する。DB は H2 のファイルモード（デフォルト `~/.mvctodo/todo`、`-Dtodo.db.path` で変更可）。

## コマンド

```bash
# ビルド（必ず clean を付けること — 下記の注意参照）
mvn clean package

# 起動（http://localhost:8080/app/todos）
java -jar target/mvctodo-bootable.jar

# 8080/9990 が使用中の場合はオフセット起動（HTTP: 8180）
java -jar target/mvctodo-bootable.jar -Djboss.socket.binding.port-offset=100

# E2E テスト（package → JAR 起動(ポート8280) → Playwright → 停止 まで自動実行）
mvn clean verify
```

- **`clean` なしの `mvn package` では Bootable JAR が再生成されない**（WAR だけ更新され、wildfly-maven-plugin が古い JAR を残す）。変更を反映するときは必ず `mvn clean package`。
- E2E テストは `src/test/java` の `TodoAppIT`（Playwright Java + JUnit 5）。failsafe プラグインで `integration-test` フェーズに実行される（`mvn test` では動かない — Bootable JAR が必要なため）。`ServerFixture` がポートオフセット +200（HTTP: 8280）で JAR を起動する。サーバーログは `target/e2e-wildfly.log`。
- テストは `@Order` で状態を引き継ぐ設計（空 → 追加 → 完了 → 戻す → 削除 → CSRF 403）。単体実行より `TodoAppIT` 全体で実行すること。

## バージョン制約（重要）

- **Jakarta MVC 3.0.0 + Eclipse Krazo 4.0.1（EE 11 世代）+ krazo-thymeleaf 3.0.0** の構成。Thymeleaf 拡張（`org.eclipse.krazo.ext:krazo-thymeleaf`）は 4.x が未リリースのため **3.0.0 を流用**しており、pom.xml で旧 `krazo-core` / `jakarta.mvc-api` 2.1 を exclusion している。この exclusion を消すと新旧クラスが混在するので注意。4.x の拡張がリリースされたら移行すること（E2E テストが互換性リグレッションを検知する）。
- WildFly は `pom.xml` の `version.wildfly` で指定（Galleon feature-pack、現在 40.0.0.Final / Hibernate ORM 7）。Jakarta MVC は WildFly 標準非搭載のため、Krazo を WAR に同梱している。
- Maven Central の search.maven.org はインデックスが古いことがある。バージョン存在確認は `mvn dependency:get -Dartifact=G:A:V:pom` が確実。

## アーキテクチャ

```
ブラウザ → /app/todos (JAX-RS + @Controller)
  TodoController … Models に詰めてビュー名 "todos.html" を返す / POST 後は redirect:/todos
  TodoService    … @ApplicationScoped + @Transactional、EntityManager で CRUD
  Todo           … JPA エンティティ（起動時 drop-and-create でスキーマ生成）
  WEB-INF/views/todos.html … Thymeleaf テンプレート（Krazo の ViewEngine が解決）
```

- **データソース**: `persistence.xml` は `java:jboss/datasources/TodoDS` を参照。TodoDS は `src/main/scripts/todo-ds.cli`（wildfly-maven-plugin の `packaging-scripts` でパッケージ時に実行）が定義し、H2 ドライバーは Galleon レイヤー `h2-driver` が提供する。接続 URL は `jdbc:h2:file:${todo.db.path:~/.mvctodo/todo}` — WildFly の式なので実行時に `-Dtodo.db.path` で上書きできる（E2E テストはこれで `target/e2e-db/` に隔離している）。
- **DB ファイルの置き場所**: Bootable JAR は起動ごとに一時ディレクトリへ展開・終了時に削除されるため、`jboss.server.data.dir` に DB を置いてはいけない（データが消える）。スキーマは `hibernate.hbm2ddl.auto=update`（既存データ保持）。`drop-and-create` に戻すと起動ごとに全データが消える。
- **CSRF**: `TodoApplication` で `CsrfOptions.IMPLICIT` を有効化済み。全 POST に hidden フィールド `_csrf`（`${mvc.csrf.name}` / `${mvc.csrf.token}`）が必須。フォームを追加するときは必ずこの hidden を入れること（ないと 403）。
- **文字コード**: `web.xml` の `request-character-encoding` / `response-character-encoding`（UTF-8）は必須。削除すると日本語のフォーム入力が ISO-8859-1 で解釈され文字化けする（実際に発生した既知の問題）。
- WAR は `ROOT.war`（finalName）としてルートコンテキストにデプロイされるため、アプリの URL は `/app/todos`（`@ApplicationPath("/app")` + `@Path("todos")`）。テンプレート内のリンクは `@{/app/...}` で書く。
