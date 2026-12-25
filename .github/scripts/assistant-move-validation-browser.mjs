import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { chromium } from "playwright";
const origin="https://assistant.example.test";
const root="/assistant/move-validation";
const account="/admin/coaches/0193a1b2-0000-7000-8000-00000000000a";
const capture=process.env.ASSISTANT_OTP_CAPTURE;
const adminCapture=path.join(process.env.RUNNER_TEMP,"assistant-move-validation-admin-code");
const browser=await chromium.launch({headless:true,args:["--host-resolver-rules=MAP assistant.example.test 127.0.0.1","--no-proxy-server"]});
function check(b,name){assert.ok(b,name);console.log("PASS: "+name);}
async function clickPost(page,route,locator,status){
 const [response]=await Promise.all([page.waitForResponse(r=>r.url()===origin+route&&r.request().method()==="POST"),locator.click()]);
 assert.equal(response.status(),status,"unexpected form response");
}
function code(file){const x=fs.readFileSync(file,"utf8").trim();assert.ok(/^[0-9]{6}$/.test(x));return x;}
try{
 const admin=await browser.newContext({ignoreHTTPSErrors:true}),ap=await admin.newPage();
 const device=await browser.newContext({ignoreHTTPSErrors:true}),dp=await device.newPage();
 check((await dp.goto(origin+root)).status()===403,"anonymous validation page denied");
 await ap.goto(origin+"/admin");
 await ap.locator('input[name="email"]').fill("a@example.test");
 await ap.locator('input[name="password"]').fill("Fixture-only-password-123");
 await clickPost(ap,"/admin/login",ap.locator('form[action="/admin/login"] button'),200);
 await ap.locator('input[name="code"]').fill(code(adminCapture));
 await clickPost(ap,"/admin/code",ap.locator('form[action="/admin/code"] button'),303);
 await ap.goto(origin+account);
 const grant=ap.locator("#assistant-grant form").first();
 await grant.getByLabel("Разрешить доступ ассистента",{exact:true}).check();
 await grant.getByLabel("Чтение расписания",{exact:true}).check();
 await clickPost(ap,account+"/assistant",grant.getByRole("button",{name:"Сохранить доступ",exact:true}),303);
 check(!(await ap.locator("#assistant-grant").innerText()).includes("Изменение расписания"),"no false production write switch in admin");
 await dp.goto(origin+"/assistant");
 await dp.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
 await clickPost(dp,"/assistant/otp/send",dp.getByRole("button",{name:"Получить код",exact:true}),303);
 await dp.getByLabel("Одноразовый код",{exact:true}).fill(code(capture));
 await clickPost(dp,"/assistant/otp/verify",dp.getByRole("button",{name:"Войти",exact:true}),303);
 await dp.goto(origin+root);
 check((await dp.locator("body").innerText()).includes("Расписание не изменяется"),"authenticated synthetic validation UI clear non-effect promise");
 await dp.locator('select[name="training"]').selectOption("stage-training");
 await dp.locator('input[name="new_start"]').fill("2026-12-26T17:00");
 await clickPost(dp,root+"/preview",dp.getByRole("button",{name:"Проверить",exact:true}),200);
 const preview=await dp.locator("body").innerText();
 check(preview.includes("16:00")&&preview.includes("17:00")&&preview.includes("Это ещё не перенос"),"exact before/after preview without schedule change");
 const csrf=await dp.locator('input[name="csrf"]').getAttribute("value");
 const command=await dp.locator('input[name="command"]').getAttribute("value");
 const secret=await dp.locator('input[name="preview"]').getAttribute("value");
 const forged={csrf,command,preview:secret};
 check((await device.request.post(origin+root+"/confirm",{headers:{Origin:"https://evil.example.test"},form:forged})).status()===403,"wrong Origin confirmation denied");
 await clickPost(dp,root+"/confirm",dp.getByRole("button",{name:"Отправить на проверку",exact:true}),200);
 check((await dp.locator("body").innerText()).includes("Ожидает проверки телефоном"),"explicit confirmation queues validation only");
 check((await device.request.post(origin+root+"/confirm",{headers:{Origin:origin},form:forged})).status()===200,"same confirmation is idempotent");
 await dp.goto(origin+"/assistant?from=2026-12-26&to=2026-12-26");
 const view=await dp.locator("body").innerText();
 check(view.includes("16:00")&&!view.includes("17:00"),"own schedule unchanged after queue");
 await ap.goto(origin+account);
 await clickPost(ap,account+"/assistant",ap.getByRole("button",{name:"Отозвать браузер",exact:true}),303);
 check((await dp.goto(origin+root)).status()===403,"revoked browser cannot access validation");
 await admin.close();await device.close();
}finally{await browser.close();}
