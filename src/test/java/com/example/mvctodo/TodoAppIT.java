package com.example.mvctodo;

import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.api.TestMethodOrder;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * TODO アプリの E2E テスト。
 * Bootable JAR を起動し、Playwright (Chromium) で一連のユーザーフローを検証する。
 * インメモリ H2 のため起動直後は必ず空 — テストは @Order の順で状態を引き継ぐ。
 */
@TestInstance(Lifecycle.PER_CLASS)
@TestMethodOrder(OrderAnnotation.class)
class TodoAppIT {

    private static final String TODO_TITLE = "牛乳を買う";

    private final ServerFixture server = new ServerFixture();
    private Playwright playwright;
    private Browser browser;
    private Page page;

    @BeforeAll
    void setUp() throws Exception {
        server.start();
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
        page = browser.newPage();
    }

    @AfterAll
    void tearDown() throws Exception {
        if (playwright != null) {
            playwright.close();
        }
        server.stop();
    }

    @Test
    @Order(1)
    void 初期表示は空メッセージが出る() {
        page.navigate(ServerFixture.BASE_URL + "/app/todos");
        assertThat(page.locator("h1")).hasText("TODOアプリ");
        assertThat(page.locator(".empty")).hasText("TODOはまだありません。");
        assertThat(page.locator("li")).hasCount(0);
    }

    @Test
    @Order(2)
    void 日本語タイトルのTODOを追加できる() {
        page.navigate(ServerFixture.BASE_URL + "/app/todos");
        page.fill("input[name=title]", TODO_TITLE);
        page.click("form.add button");

        Locator item = page.locator("li");
        assertThat(item).hasCount(1);
        assertThat(item.locator(".title")).hasText(TODO_TITLE);
        assertThat(page.locator(".empty")).hasCount(0);
    }

    @Test
    @Order(3)
    void 完了に切り替えると打ち消し線スタイルになる() {
        page.navigate(ServerFixture.BASE_URL + "/app/todos");
        page.click("li >> text=完了");

        Locator item = page.locator("li");
        assertThat(item).hasClass("done");
        assertThat(item.locator("button").first()).hasText("戻す");
    }

    @Test
    @Order(4)
    void 未完了に戻せる() {
        page.navigate(ServerFixture.BASE_URL + "/app/todos");
        page.click("li >> text=戻す");

        Locator item = page.locator("li");
        assertThat(item).not().hasClass("done");
        assertThat(item.locator("button").first()).hasText("完了");
    }

    @Test
    @Order(5)
    void 削除すると一覧から消える() {
        page.navigate(ServerFixture.BASE_URL + "/app/todos");
        page.click("li >> text=削除");

        assertThat(page.locator("li")).hasCount(0);
        assertThat(page.locator(".empty")).hasText("TODOはまだありません。");
    }

    @Test
    @Order(6)
    void CSRFトークンなしのPOSTは403で拒否される() {
        APIRequestContext request = playwright.request().newContext();
        try {
            APIResponse response = request.post(
                    ServerFixture.BASE_URL + "/app/todos/add",
                    RequestOptions.create().setForm(FormData.create().set("title", "不正リクエスト")));
            assertEquals(403, response.status());
        } finally {
            request.dispose();
        }
    }
}
