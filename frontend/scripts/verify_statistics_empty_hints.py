from playwright.sync_api import sync_playwright


LOGIN_URL = "http://localhost:15173/#/login"
PROJECT_HINT = "暂无项目数据，当前按全部项目展示。"
ORG_HINT = "暂无区域数据，当前按全区域展示。"


def main() -> None:
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(headless=True)
        page = browser.new_page()
        page.goto(LOGIN_URL, wait_until="networkidle")

        page.locator("input[type='text'], input").nth(0).fill("admin")
        page.locator("input[type='password'], input").nth(1).fill("admin123")

        slider = page.locator("input[type='range']")
        slider.evaluate(
            """
            el => {
              el.value = '100';
              el.dispatchEvent(new Event('input', { bubbles: true }));
              el.dispatchEvent(new Event('change', { bubbles: true }));
            }
            """
        )

        page.get_by_role("button", name="登录").click()
        page.wait_for_url("**/#/")

        page.get_by_role("link", name="📊 统计").click()
        page.wait_for_url("**/#/statistics")
        page.wait_for_load_state("networkidle")
        page.get_by_role("heading", name="数据统计").wait_for()
        page.get_by_text(PROJECT_HINT).wait_for()
        page.get_by_text(ORG_HINT).wait_for()

        project_hint_visible = page.get_by_text(PROJECT_HINT).is_visible()
        org_hint_visible = page.get_by_text(ORG_HINT).is_visible()

        project_select = page.locator("label:has-text('项目') + select")
        org_select = page.locator("label:has-text('区域') + select")

        project_select_disabled = project_select.is_disabled()
        org_select_disabled = org_select.is_disabled()

        print(
            {
                "project_hint_visible": project_hint_visible,
                "org_hint_visible": org_hint_visible,
                "project_select_disabled": project_select_disabled,
                "org_select_disabled": org_select_disabled,
            }
        )

        if not all(
            [
                project_hint_visible,
                org_hint_visible,
                project_select_disabled,
                org_select_disabled,
            ]
        ):
            raise SystemExit(1)

        browser.close()


if __name__ == "__main__":
    main()
