import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { chromium } from "playwright";

const origin = "https://assistant.example.test";
const dateUrl = origin + "/assistant?from=2026-12-26&to=2026-12-26";
const owner = "0193a1b2-0000-7000-8000-00000000000a";
const other = "0193a1b2-0000-7000-8000-00000000000b";
const account = "/admin/coaches/" + owner;
const endpoint = account + "/assistant";
const temp = process.env.RUNNER_TEMP;
const capture = process.env.ASSISTANT_OTP_CAPTURE;
const adminCapture = path.join(temp,"assistant-grant-admin-code");
const adminState = path.join(temp,"assistant-grant-admin-state.json");
const deviceState = path.join(temp,"assistant-grant-device-state.json");
const phase = process.argv[2];
assert.ok(["pair","resume"].includes(phase));
const browser = await chromium.launch({headless:true,args:["--host-resolver-rules=MAP assistant.example.test 127.0.0.1","--no-proxy-server"]});
function check(value,name) { assert.ok(value,name); console.log("PASS: "+name); }
async function context(state) { return browser.newContext({ignoreHTTPSErrors:true, ...(state ? {storageState:state} : {})}); }
async function clickPost(page,route,locator,status) {
  const [response] = await Promise.all([
    page.waitForResponse(r=>r.url()===origin+route && r.request().method()==="POST"),
    locator.click(),
  ]);
  if (response.status() !== status) {
    const h = await response.request().allHeaders();
    const form = new URLSearchParams(response.request().postData() || "");
    const failure = await response.text().catch(()=>"");
    console.log("fixture diagnostic: origin matches="+(h.origin===origin)+", origin absent="+(!h.origin)+", origin null="+(h.origin==="null")+", admin cookie present="+Boolean(h.cookie?.includes("adm="))+", csrf present="+form.has("csrf")+", revision="+form.get("revision")+", enabled="+form.has("enabled")+", scope="+form.has("schedule_read")+", policy rejection="+failure.includes("настройки изменились"));
  }
  assert.equal(response.status(),status,"unexpected form response");
}
async function codeFrom(file) {
  const code=fs.readFileSync(file,"utf8").trim(); assert.ok(/^[0-9]{6}$/.test(code)); return code;
}
async function saveState(ctx,file) {
  fs.writeFileSync(file,JSON.stringify(await ctx.storageState()),{mode:0o600});
}
async function read(page) {
  await page.goto(dateUrl);
  return page.locator("body").innerText();
}
try {
  if (phase==="pair") {
    const admin=await context(), ap=await admin.newPage();
    const device=await context(), dp=await device.newPage();
    await dp.goto(dateUrl);
    await dp.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
    await clickPost(dp,"/assistant/otp/send",dp.getByRole("button",{name:"Получить код",exact:true}),401);
    check(!fs.existsSync(capture),"default closed: no fake mail before grant");
    await ap.goto(origin+"/admin");
    await ap.locator('input[name="email"]').fill("a@example.test");
    await ap.locator('input[name="password"]').fill("Fixture-only-password-123");
    await clickPost(ap,"/admin/login",ap.locator('form[action="/admin/login"] button'),200);
    await ap.locator('input[name="code"]').fill(await codeFrom(adminCapture));
    await clickPost(ap,"/admin/code",ap.locator('form[action="/admin/code"] button'),303);
    check((await admin.cookies(origin+"/admin")).some(c=>c.name==="adm"&&c.httpOnly&&c.secure),"real admin password + synthetic email code login");
    await ap.goto(origin+"/admin/coaches/"+other);
    check(!await ap.locator("#assistant-grant").count(),"foreign coach page has no grant controls");
    const accountPage = await ap.goto(origin+account);
    check((await accountPage.allHeaders())["referrer-policy"]==="same-origin" && await ap.locator('meta[name="referrer"]').getAttribute("content")==="same-origin","owner page sends strict same-origin referrer policy in header and HTML");
    const form=ap.locator('#assistant-grant form').first();
    check(await ap.locator("#assistant-grant").isVisible() && !await form.locator('input[name="enabled"]').isChecked(),"owner page default master off");
    const csrf=await form.locator('input[name="csrf"]').getAttribute("value");
    const revision=await form.locator('input[name="revision"]').getAttribute("value");
    const forged={csrf,revision,action:"save",enabled:"on",schedule_read:"on"};
    check((await admin.request.post(origin+"/admin/coaches/"+other+"/assistant",{headers:{Origin:origin},form:forged})).status()===403,"foreign target grant update denied");
    check((await admin.request.post(origin+endpoint,{headers:{Origin:"https://evil.example.test"},form:forged})).status()===403,"cross-origin grant update denied");
    await form.getByLabel("Разрешить доступ ассистента",{exact:true}).check();
    await form.getByLabel("Чтение расписания",{exact:true}).check();
    await clickPost(ap,endpoint,form.getByRole("button",{name:"Сохранить доступ",exact:true}),303);
    check((await admin.request.post(origin+endpoint,{headers:{Origin:origin},form:forged})).status()===403,"stale revision replay denied");
    await dp.goto(dateUrl);
    await dp.getByLabel("Почта аккаунта",{exact:true}).fill("b@example.test");
    await clickPost(dp,"/assistant/otp/send",dp.getByRole("button",{name:"Получить код",exact:true}),401);
    check(!fs.existsSync(capture),"other trainer email cannot trigger pairing");
    await dp.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
    await clickPost(dp,"/assistant/otp/send",dp.getByRole("button",{name:"Получить код",exact:true}),303);
    await dp.getByLabel("Одноразовый код",{exact:true}).fill(await codeFrom(capture));
    await clickPost(dp,"/assistant/otp/verify",dp.getByRole("button",{name:"Войти",exact:true}),303);
    const session=(await device.cookies(origin+"/assistant")).find(c=>c.name==="assistant_device");
    check(session?.httpOnly&&session.secure&&session.sameSite==="Strict"&&session.expires>Date.now()/1000+29*86400,"paired 30-day secure device cookie");
    const view=await read(dp);
    check(view.includes("09:00")&&view.includes("Тип только A")&&!view.includes("12:15")&&!view.includes("Секрет имени A"),"read-only own schedule, no foreign or personal fields");
    const push=await device.request.post(origin+"/api/v1/sync/push",{headers:{Authorization:"Bearer "+session.value},data:{schema_version:30,device_id:"fixture",changes:[]}});
    check(push.status()===401,"device cannot use ordinary sync write API");
    await saveState(device,deviceState);
    await saveState(admin,adminState);
    await admin.close(); await device.close();
  } else {
    const admin=await context(adminState), ap=await admin.newPage();
    const device=await context(deviceState), dp=await device.newPage();
    check((await read(dp)).includes("Тип только A"),"same device survives real server and browser restart without OTP");
    await ap.goto(origin+account);
    check((await ap.locator("#assistant-grant").innerText()).includes("Браузер подтверждён до"),"owner sees active expiry and grant audit");
    await clickPost(ap,endpoint,ap.getByRole("button",{name:"Отозвать браузер",exact:true}),303);
    check(!(await read(dp)).includes("Тип только A"),"admin revoke immediately denies existing device");
    const form=ap.locator('#assistant-grant form').first();
    await form.getByLabel("Разрешить доступ ассистента",{exact:true}).uncheck();
    await clickPost(ap,endpoint,form.getByRole("button",{name:"Сохранить доступ",exact:true}),303);
    await dp.goto(dateUrl);
    await dp.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
    await clickPost(dp,"/assistant/otp/send",dp.getByRole("button",{name:"Получить код",exact:true}),401);
    check((await ap.locator("#assistant-grant").innerText()).includes("Чтение выключено"),"owner switches off grant and audit shows change");
    await admin.close(); await device.close();
  }
} finally { await browser.close(); }
