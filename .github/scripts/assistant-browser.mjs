import assert from "node:assert/strict";
import { chromium } from "playwright";

const origin = "https://assistant.example.test";
const dateUrl = origin + "/assistant?from=2026-12-26&to=2026-12-26";
const key = process.env.ASSISTANT_TEST_KEY;
assert.equal(key?.length, 43, "fixture key is missing");
const browser = await chromium.launch({
  headless: true,
  args: ["--host-resolver-rules=MAP assistant.example.test 127.0.0.1", "--no-proxy-server"],
});
const check = (condition, name) => {
  assert.ok(condition, name);
  console.log("PASS: " + name);
};
async function openContext() {
  // Only for the loopback fixture's self-signed certificate. No real site or production traffic.
  return browser.newContext({ ignoreHTTPSErrors: true });
}
async function signIn(page, secret, expected) {
  await page.goto(origin + "/assistant");
  await page.getByLabel("Ключ доступа", { exact: true }).fill(secret);
  const [response] = await Promise.all([
    page.waitForResponse(r => r.url() === origin + "/assistant/login" && r.request().method() === "POST"),
    page.getByRole("button", { name: "Войти", exact: true }).click(),
  ]);
  assert.equal(response.status(), expected, "actual browser form status");
}
try {
  const ctx = await openContext();
  const page = await ctx.newPage();
  await page.goto(dateUrl);
  const before = await page.locator("body").innerText();
  check(before.includes("Ключ доступа") && !before.includes("Тип только A") && !before.includes("Чужой тип B"), "anonymous browser sees login only");
  await signIn(page, "b".repeat(43), 401);
  check((await page.locator("body").innerText()).includes("Вход не выполнен"), "actual wrong-key form denied");
  await signIn(page, key, 303);
  check((await page.locator("h1").innerText()).includes("Расписание"), "actual same-origin login form redirects to schedule");
  const session = (await ctx.cookies(origin + "/assistant")).find(c => c.name === "assistant_session");
  check(session?.httpOnly && session.secure && session.sameSite === "Strict" && session.path === "/assistant" && session.value !== key, "isolated Secure HttpOnly SameSite cookie");

  await page.getByLabel("С", { exact: true }).fill("2026-12-26");
  await page.getByLabel("По", { exact: true }).fill("2026-12-26");
  await Promise.all([page.waitForURL(dateUrl), page.getByRole("button", { name: "Показать", exact: true }).click()]);
  const view = await page.locator("body").innerText();
  check(["09:00", "09:50", "Тип только A", "Общий бассейн", "Отменено", "Последний обмен с сервером", "Asia/Yekaterinburg"].every(s => view.includes(s)), "actual date form shows scoped schedule and freshness");
  check(["12:15", "Чужой тип B", "Чужая локация B", "14:00", "15:00", "Секрет дневника A", "Секрет имени A", "Секрет контакта A", "same-id"].every(s => !view.includes(s)), "foreign trainer, deleted/outside rows and personal fields absent");
  const forbidden = await page.goto(dateUrl + "&coach_id=0193a1b2-0000-7000-8000-00000000000b");
  check(forbidden.status() === 400, "foreign owner selector rejected");
  const push = await ctx.request.post(origin + "/api/v1/sync/push", {
    headers: { Authorization: "Bearer " + session.value },
    data: { schema_version: 30, device_id: "fixture", changes: [] },
  });
  check(push.status() === 401, "assistant browser session cannot write through normal sync API");

  const ctx2 = await openContext();
  const p2 = await ctx2.newPage();
  await signIn(p2, key, 303);
  await page.goto(dateUrl);
  check((await page.locator("body").innerText()).includes("Ключ доступа"), "new browser sign-in revokes old session");
  await p2.goto(dateUrl);
  const [logout] = await Promise.all([
    p2.waitForResponse(r => r.url() === origin + "/assistant/logout" && r.request().method() === "POST"),
    p2.getByRole("button", { name: "Выйти", exact: true }).click(),
  ]);
  check(logout.status() === 303 && (await p2.locator("body").innerText()).includes("Ключ доступа"), "actual CSRF-protected logout form works");
  await p2.goto(dateUrl);
  check(!(await p2.locator("body").innerText()).includes("Тип только A"), "logged-out browser cannot read schedule");
  await ctx2.close();
  await ctx.close();
} finally {
  await browser.close();
}
