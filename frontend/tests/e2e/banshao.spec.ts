import { expect, test, type Page } from "@playwright/test";

function uniqueEmail(prefix: string) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 7)}@example.com`;
}

async function register(page: Page, nickname: string) {
  const email = uniqueEmail(nickname === "小半" ? "a" : "b");
  await page.goto("/register");
  await page.getByLabel("怎么称呼你").fill(nickname);
  await page.getByLabel("邮箱").fill(email);
  await page.getByLabel("密码").fill("dessert-pass-123");
  await page.getByRole("button", { name: "创建账号" }).click();
  await expect(page).toHaveURL(/\/onboarding$/);
  return email;
}

async function createFirstSpace(page: Page, name = "我们的厨房") {
  const input = page.getByLabel("我们的空间叫什么");
  await input.fill(name);
  await page.getByRole("button", { name: "开火，开始记菜" }).click();
  await expect(page).toHaveURL(/\/$/);
}

async function createDish(
  page: Page,
  name: string,
  options: { signature?: boolean; score?: number; photo?: boolean } = {}
) {
  await page.goto("/dishes/new");
  await page.getByLabel("菜名", { exact: false }).first().fill(name);
  await page.locator("#change_summary").fill("糖减到 30g，微波炉 700W 3 分钟。");
  if (options.signature) {
    await page.getByRole("button", { name: /已经是招牌/ }).click();
  }
  if (options.photo) {
    await page.locator('input[type="file"]').setInputFiles("public/icons/icon-192.png");
    await expect(page.getByAltText("版本照片")).toBeVisible();
  }
  if (options.score) {
    await page.getByRole("button", { name: `打 ${options.score} 星` }).click();
    await page.getByRole("button", { name: "愿意", exact: true }).click();
  }
  await page.getByRole("button", { name: "存进我们的菜单" }).click();
  await expect(page).toHaveURL(/\/dishes\/[0-9a-f-]+$/);
  await expect(page.getByRole("heading", { name, exact: true }).first()).toBeVisible();
}

test("双人闭环：邀请加入、照片、独立试吃", async ({ browser }) => {
  const aContext = await browser.newContext();
  const a = await aContext.newPage();
  await register(a, "小半");
  await createFirstSpace(a, "半勺实验室");
  await a.goto("/settings/space");
  await a.getByRole("button", { name: "生成一次性邀请" }).click();
  const inviteUrl = (await a.locator("p.break-all").innerText()).trim();
  expect(inviteUrl).toContain("/invite/");
  await createDish(a, "微波炉巧克力蛋糕", { photo: true, score: 5 });

  const bContext = await browser.newContext();
  const b = await bContext.newPage();
  await register(b, "阿勺");
  await b.getByRole("button", { name: "用邀请加入" }).click();
  await b.locator("#invite-code").fill(inviteUrl);
  await b.getByRole("button", { name: "加入这间厨房" }).click();
  await expect(b).toHaveURL(/\/$/);
  await b.getByRole("link", { name: "菜单" }).first().click();
  await b.getByRole("heading", { name: "微波炉巧克力蛋糕" }).click();
  await expect(b).toHaveURL(/\/dishes\//);
  await b.getByRole("button", { name: "打 3 星" }).click();
  await b.getByRole("button", { name: "先不要了" }).click();
  await b.getByLabel("我的试吃备注").fill("我觉得偏甜。");
  await b.getByRole("button", { name: "记下评分" }).click();
  await expect(b.getByText("我觉得偏甜。").first()).toBeVisible();

  await a.reload();
  await expect(a.getByText("阿勺")).toBeVisible();
  await expect(a.getByText("我觉得偏甜。").first()).toBeVisible();
  await expect(a.getByText("小半", { exact: true }).last()).toBeVisible();
  await expect(a.getByText("5", { exact: true }).last()).toBeVisible();
  await expect(a.getByText("3", { exact: true }).last()).toBeVisible();
  await aContext.close();
  await bContext.close();
});

test("版本演化：v2 保留 v1，翻车版本进入博物馆", async ({ page }) => {
  await register(page, "小半");
  await createFirstSpace(page);
  await createDish(page, "减糖布朗尼", { signature: true, score: 4 });

  await page.getByRole("link", { name: /基于这版改良/ }).click();
  await expect(page).toHaveURL(/\/versions\/new/);
  await expect(page.getByLabel("这次改了什么")).toHaveValue("糖减到 30g，微波炉 700W 3 分钟。");
  await page.getByLabel("这次改了什么").fill("黄油也减半，增加 10g 可可粉。");
  await page.getByLabel("给这版起个名字").fill("减油版");
  await page.getByRole("button", { name: "存下这一版并设为当前" }).click();
  await expect(page).toHaveURL(/\/dishes\/[0-9a-f-]+\?version_id=/);
  await expect(page.getByText("黄油也减半，增加 10g 可可粉。").first()).toBeVisible();
  await expect(page.getByText("当前版本").first()).toBeVisible();

  await page.getByRole("button", { name: /v1/ }).click();
  await expect(page.getByText(/你正在翻看历史版本/)).toBeVisible();
  await page.getByRole("button", { name: "把这版设为当前" }).click();
  await expect(page.getByRole("button", { name: /v2/ })).toBeVisible();
  await expect(page.getByText("已经换成当前版本")).toBeVisible();

  await page.getByRole("link", { name: /基于这版改良/ }).click();
  await page.getByLabel("这次改了什么").fill("多转了 90 秒，想试试更干的口感。");
  await page.getByRole("button", { name: /翻车/ }).click();
  await page.getByLabel("结果说明").fill("太干，边缘焦了。下次减 30 秒。");
  await page.getByRole("checkbox").uncheck();
  await page.getByRole("button", { name: "存下这一版（不设为当前）" }).click();
  await expect(page.getByText("翻车版本也收进配方里了。")).toBeVisible();
  await page.goto("/menu?view=failed");
  await expect(page.getByText("减糖布朗尼").first()).toBeVisible();
  await expect(page.getByText(/太干，边缘焦了/)).toBeVisible();
  await page.getByRole("link", { name: /减糖布朗尼/ }).first().click();
  await expect(page.getByText(/你正在翻看历史版本/)).toBeVisible();
});

test("今晚决策与烹饪记录：从候选到最近做过", async ({ page }) => {
  await register(page, "小半");
  await createFirstSpace(page);
  await createDish(page, "番茄鸡蛋面", { score: 5 });
  await page.goto("/tonight");
  await expect(page.getByRole("heading", { name: "番茄鸡蛋面" })).toBeVisible();
  await page.getByRole("button", { name: /就它了/ }).click();
  await expect(page.getByText(/今晚就它了/)).toBeVisible();
  await page.getByLabel("烹饪备注").fill("这次番茄多炒了一会儿。");
  await page.getByRole("button", { name: "我做好了" }).click();
  await expect(page.getByText("这次番茄多炒了一会儿。").first()).toBeVisible();
  await page.goto("/");
  await expect(page.getByText("番茄鸡蛋面").first()).toBeVisible();
  await expect(page.getByText(/小半 做的/).first()).toBeVisible();
});

test("主动退出后立即回到登录页", async ({ page }) => {
  await register(page, "小半");
  await createFirstSpace(page);
  await page.goto("/settings/account");
  await page.getByRole("button", { name: "退出当前账号" }).click();
  await expect(page).toHaveURL(/\/login(?:\?|$)/);
  await expect(page.getByRole("heading", { name: "回到我们的厨房" })).toBeVisible();
  await page.reload();
  await expect(page).toHaveURL(/\/login(?:\?|$)/);
});

test("移动端 390px 核心页面不横向溢出", async ({ browser }) => {
  const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
  const page = await context.newPage();
  await register(page, "小半");
  await createFirstSpace(page);
  await createDish(page, "空气炸锅小蛋糕");
  for (const path of ["/", "/menu", "/tonight", "/dishes/new", `/dishes/${page.url().split("/").pop()}`]) {
    await page.goto(path);
    await page.waitForLoadState("networkidle");
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
    expect(overflow, `${path} should fit 390px`).toBeLessThanOrEqual(1);
  }
  await expect(page.getByRole("navigation", { name: "移动端导航" })).toBeVisible();
  await page.screenshot({ path: "test-results/mobile-dish.png", fullPage: true });
  await context.close();
});
