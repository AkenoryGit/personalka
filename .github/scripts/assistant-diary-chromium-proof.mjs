import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { chromium } from "playwright";
const origin="https://assistant.example.test";
const root="/assistant/diary-proof";
const account="/admin/coaches/0193a1b2-0000-7000-8000-00000000000a";
const capture=process.env.ASSISTANT_OTP_CAPTURE;
const adminCapture=path.join(process.env.RUNNER_TEMP,"assistant-diary-browser-admin-code");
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
 check((await dp.goto(origin+root)).status()===403,"anonymous diary denied");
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
 check(!(await ap.locator("#assistant-grant").innerText()).includes("Запись дневника"),"no false production diary-write admin toggle");
 await dp.goto(origin+"/assistant");
 await dp.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
 await clickPost(dp,"/assistant/otp/send",dp.getByRole("button",{name:"Получить код",exact:true}),303);
 await dp.getByLabel("Одноразовый код",{exact:true}).fill(code(capture));
 await clickPost(dp,"/assistant/otp/verify",dp.getByRole("button",{name:"Войти",exact:true}),303);
 await dp.goto(origin+root);
 await dp.getByLabel("Имя и фамилия клиента точно").fill("Тестовый Клиент");
 await dp.getByLabel("Дата проведённой тренировки").fill("2026-12-26");
 await clickPost(dp,root+"/select",dp.getByRole("button",{name:"Найти занятие",exact:true}),200);
 check((await dp.locator('select[name="chosen"] option').count())===1,"exact own completed lesson choice");
 await dp.locator('select[name="chosen"]').selectOption({index:0});
 await dp.getByLabel("Ход тренировки").fill("Synthetic browser fact");
 await dp.getByLabel("Поведение на тренировке").fill("Synthetic browser behavior");
 await dp.getByLabel("План на следующее занятие").fill("Synthetic browser plan");
 await clickPost(dp,root+"/preview",dp.getByRole("button",{name:"Показать дневник",exact:true}),200);
 const preview=await dp.locator("body").innerText();
 check(preview.includes("Тестовый Клиент")&&preview.includes("2026-12-27T13:00")&&preview.includes("Synthetic browser fact")&&preview.includes("Synthetic browser behavior")&&preview.includes("Synthetic browser plan"),"explicit exact three-field and next-plan preview");
 check(!fs.existsSync(path.join(process.env.RUNNER_TEMP,"assistant-diary-browser-done")),"no actual save before confirmation");
 const csrf=await dp.locator('input[name="csrf"]').getAttribute("value");
 const command=await dp.locator('input[name="command"]').getAttribute("value");
 const secret=await dp.locator('input[name="preview"]').getAttribute("value");
 const form={csrf,command,preview:secret};
 check((await device.request.post(origin+root+"/confirm",{headers:{Origin:"https://evil.example.test"},form})).status()===403,"wrong Origin denied");
 await clickPost(dp,root+"/confirm",dp.getByRole("button",{name:"Подтвердить запись дневника",exact:true}),200);
 for(let i=0;i<30;i++){
   if((await dp.locator("body").innerText()).includes("Дневник сохранён и подтверждён телефоном"))break;
   await dp.waitForTimeout(500);
   await clickPost(dp,root+"/confirm",dp.getByRole("button",{name:"Проверить состояние",exact:true}),200);
 }
 check((await dp.locator("body").innerText()).includes("Дневник сохранён и подтверждён телефоном"),"actual mobile Room and server acknowledgement reflected in browser");
 const doneMarker=path.join(process.env.RUNNER_TEMP,"assistant-diary-browser-done");
 for(let i=0;i<20&&!fs.existsSync(doneMarker);i++)await dp.waitForTimeout(100);
 check(fs.readFileSync(doneMarker,"utf8")==="acknowledged","actual synthetic mobile worker confirmed");
 check((await device.request.post(origin+root+"/confirm",{headers:{Origin:origin},form})).status()===200,"duplicate confirmation idempotent");
 await ap.goto(origin+account);
 await clickPost(ap,account+"/assistant",ap.getByRole("button",{name:"Отозвать браузер",exact:true}),303);
 check((await dp.goto(origin+root)).status()===403,"revoked browser denied");
 await admin.close();await device.close();
}finally{await browser.close();}
