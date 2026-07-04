package com.example.mvctodo;

import java.io.File;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * E2E テスト用に Bootable JAR を起動・停止するフィクスチャ。
 * 開発中のサーバー (8080/8180) と衝突しないようポートオフセット +200 で起動する。
 */
final class ServerFixture {

    static final String BASE_URL = "http://localhost:8280";

    private static final int PORT_OFFSET = 200;
    private static final Duration STARTUP_TIMEOUT = Duration.ofSeconds(180);
    private static final Path DB_DIR = Path.of("target", "e2e-db");

    private Process process;

    void start() throws Exception {
        Path jar = Path.of("target", "mvctodo-bootable.jar");
        if (!Files.exists(jar)) {
            throw new IllegalStateException(
                    "Bootable JAR がありません。mvn verify で package フェーズから実行してください: " + jar);
        }
        deleteDbDir();
        process = new ProcessBuilder(
                "java", "-jar", jar.toString(),
                "-Djboss.socket.binding.port-offset=" + PORT_OFFSET,
                "-Dtodo.db.path=" + DB_DIR.toAbsolutePath().resolve("todo"))
                .redirectErrorStream(true)
                .redirectOutput(new File("target/e2e-wildfly.log"))
                .start();
        waitUntilReady();
    }

    /** テストごとに空の DB で始められるよう、前回の DB ファイルを削除する。 */
    private void deleteDbDir() throws Exception {
        if (!Files.exists(DB_DIR)) {
            return;
        }
        try (var paths = Files.walk(DB_DIR)) {
            for (Path p : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }

    void stop() throws Exception {
        if (process == null) {
            return;
        }
        process.destroy();
        if (!process.waitFor(15, TimeUnit.SECONDS)) {
            process.destroyForcibly();
        }
    }

    private void waitUntilReady() throws Exception {
        Instant deadline = Instant.now().plus(STARTUP_TIMEOUT);
        while (Instant.now().isBefore(deadline)) {
            if (!process.isAlive()) {
                throw new IllegalStateException(
                        "サーバープロセスが異常終了しました。target/e2e-wildfly.log を確認してください");
            }
            if (isReady()) {
                return;
            }
            Thread.sleep(1000);
        }
        stop();
        throw new IllegalStateException("サーバーが " + STARTUP_TIMEOUT + " 以内に起動しませんでした");
    }

    private boolean isReady() {
        try {
            HttpURLConnection con = (HttpURLConnection) URI.create(BASE_URL + "/app/todos")
                    .toURL().openConnection();
            con.setConnectTimeout(1000);
            con.setReadTimeout(2000);
            try {
                return con.getResponseCode() == 200;
            } finally {
                con.disconnect();
            }
        } catch (Exception e) {
            return false;
        }
    }
}
