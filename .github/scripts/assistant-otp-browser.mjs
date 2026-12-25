import assert from "node:assert/strict";
import fs from "node:fs";
import { chromium } from "playwright";

const origin = "https://assistant.example.test";
const dateUrl = origin + "/assistant?from=2026-12-26&to=2026-12-26";
const capture = process.env.ASSISTANT_OTP_CAPTURE;
assert.ok(capture, "synthetic capture path missing");
const browser = await chromium.launch({
  headless: true,
  args: ["--host-resolver-rules=MAP assistant.example.test 127.0.0.1", "--no-proxy-server"],
});
const check = (condition, name) => {
  assert.ok(condition, name);
  console.log("PASS: " + name);
};
async function openContext() {
  // Exception only for this loopback fixture's self-signed certificate.
  return browser.newContext({ ignoreHTTPSErrors: true });
}
async function press(page, path, button, status) {
  const [response] = await Promise.all([
    page.waitForResponse(r => r.url() === origin + path && r.request().method() === "POST"),
    page.getByRole("button", { name: button, exact: true }).click(),
  ]);
  assert.equal(response.status(), status, "unexpected form response");
}
try {
  const ctx = await openContext();
  const page = await ctx.newPage();
  await page.goto(dateUrl);
  const before = await page.locator("body").innerText();
  check(before.includes("Почта аккаунта") && !before.includes("Тип только A"), "anonymous browser sees OTP login only");
  const preauth = (await ctx.cookies(origin + "/assistant")).find(c => c.name === "assistant_preauth");
  check(preauth?.httpOnly && preauth.secure && preauth.sameSite === "Strict" && preauth.path === "/assistant", "signed preauth Secure HttpOnly SameSite cookie");
  const foreign = await openContext();
  const other = await foreign.newPage();
  await other.goto(origin + "/assistant");
  await other.getByLabel("Почта аккаунта", { exact: true }).fill("b@example.test");
  await press(other, "/assistant/otp/send", "Получить код", 401);
  check(!fs.existsSync(capture), "foreign trainer email cannot trigger fake mail");

  await page.getByLabel("Почта аккаунта", { exact: true }).fill("a@example.test");
  await press(page, "/assistant/otp/send", "Получить код", 303);
  check(await page.getByLabel("Одноразовый код", { exact: true }).isVisible(), "actual same-origin send form opens challenge");
  const code = fs.readFileSync(capture, "utf8").trim();
  assert.ok(/^[0-9]{6}$/.test(code), "fake mail capture invalid");
  const challenge = (await ctx.cookies(origin + "/assistant")).find(c => c.name === "assistant_preauth");
  check(challenge?.value !== preauth.value && challenge.httpOnly && challenge.secure, "separate browser challenge replaces preauth token");
  const challengeCsrf = await page.locator('form[action="/assistant/otp/verify"] input[name="csrf"]').getAttribute("value");
  const foreignCsrf = await other.locator('form[action="/assistant/otp/send"] input[name="csrf"]').getAttribute("value");
  const denied = await foreign.request.post(origin + "/assistant/otp/verify", {
    headers: { Origin: origin }, form: { code, csrf: foreignCsrf },
  });
  check(denied.status() === 401, "code cannot be redeemed from a foreign browser");
  await page.getByLabel("Одноразовый код", { exact: true }).fill(code === "000000" ? "111111" : "000000");
  await press(page, "/assistant/otp/verify", "Войти", 401);
  check((await page.locator("body").innerText()).includes("Неверный код"), "wrong code rejected");
  await page.getByLabel("Одноразовый код", { exact: true }).fill(code);
  await press(page, "/assistant/otp/verify", "Войти", 303);
  check((await page.locator("h1").innerText()).includes("Расписание"), "actual OTP verify form opens read-only schedule");
  const cookies = await ctx.cookies(origin + "/assistant");
  const session = cookies.find(c => c.name === "assistant_session");
  check(session?.httpOnly && session.secure && session.sameSite === "Strict" && !cookies.some(c => c.name === "assistant_preauth"),
    "read-only session cookie issued and challenge cleared");
  await page.getByLabel("С", { exact: true }).fill("2026-12-26");
  await page.getByLabel("По", { exact: true }).fill("2026-12-26");
  await Promise.all([page.waitForURL(dateUrl), page.getByRole("button", { name: "Показать", exact: true }).click()]);
  const view = await page.locator("body").innerText();
  check(["09:00", "09:50", "Тип только A", "Общий бассейн", "Отменено", "Последний обмен с сервером"].every(s => view.includes(s)), "actual schedule and freshness shown");
  check(["12:15", "Чужой тип B", "Чужая локация B", "14:00", "15:00", "Секрет дневника A", "Секрет имени A", "Секрет контакта A"].every(s => !view.includes(s)), "no foreign trainer or personal fields");
  const replay = await openContext();
  await replay.addCookies([challenge]);
  const replayed = await replay.request.post(origin + "/assistant/otp/verify", {
    headers: { Origin: origin }, form: { code, csrf: challengeCsrf },
  });
  check(replayed.status() === 401 && !(await replay.cookies(origin + "/assistant")).some(c => c.name === "assistant_session"), "used code and original challenge cannot be replayed");
  const push = await ctx.request.post(origin + "/api/v1/sync/push", {
    headers: { Authorization: "Bearer " + session.value }, data: { schema_version: 30, device_id: "fixture", changes: [] },
  });
  check(push.status() === 401, "OTP session cannot write through normal sync API");
  await press(page, "/assistant/logout", "Выйти", 303);
  await page.goto(dateUrl);
  check(!(await page.locator("body").innerText()).includes("Тип только A"), "logged-out browser cannot read schedule");
  await replay.close();
  await foreign.close();
  await ctx.close();
} finally {
  await browser.close();
}
