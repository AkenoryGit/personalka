import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { chromium } from "playwright";
const origin="https://assistant.example.test";
const fixture=JSON.parse(fs.readFileSync(path.join(process.env.RUNNER_TEMP,"assistant-runtime-active"),"utf8"));
const capture=path.join(process.env.RUNNER_TEMP,"assistant-runtime-code");
const phase=process.argv[2];assert.ok(["move","diary"].includes(phase));
const stateFile=path.join(process.env.RUNNER_TEMP,"assistant-runtime-browser-state");
const browser=await chromium.launch({headless:true,args:["--host-resolver-rules=MAP assistant.example.test 127.0.0.1","--no-proxy-server"]});
try{
 const context=await browser.newContext({ignoreHTTPSErrors:true,...(phase==="diary"?{storageState:stateFile}:{})}),page=await context.newPage();
 async function clickPost(route,locator,status){
    const [response]=await Promise.all([page.waitForResponse(r=>r.url()===origin+route&&r.request().method()==="POST"),locator.click()]);
    assert.equal(response.status(),status,"fixture form response");
 }
 if(phase==="move"){
 await page.goto(origin+"/assistant");
 await page.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
 await clickPost("/assistant/otp/send",page.getByRole("button",{name:"Получить код",exact:true}),303);
 const code=fs.readFileSync(capture,"utf8").trim();assert.ok(/^[0-9]{6}$/.test(code));
 await page.getByLabel("Одноразовый код",{exact:true}).fill(code);
 await clickPost("/assistant/otp/verify",page.getByRole("button",{name:"Войти",exact:true}),303);
 // Reuse the same synthetic durable browser session, never defeat OTP cooldown.
 fs.writeFileSync(stateFile,JSON.stringify(await context.storageState()),{mode:0o600});
 }
 if(phase==="move"){
    const root="/assistant/move-write-proof";assert.equal((await page.goto(origin+root)).status(),200);
    const option=page.locator('select[name="training"] option').filter({hasText:fixture.moveOld});
    assert.equal(await option.count(),1);
    await page.locator('select[name="training"]').selectOption(await option.getAttribute("value"));
    await page.locator('input[name="new_start"]').fill(fixture.moveNew);
    await clickPost(root+"/preview",page.getByRole("button",{name:"Показать перенос",exact:true}),200);
    const text=await page.locator("body").innerText();assert.ok(text.includes(fixture.moveOld)&&text.includes(fixture.moveNew));
    await clickPost(root+"/confirm",page.locator('form[action="'+root+'/confirm"] button'),200);
    assert.ok((await page.locator("body").innerText()).includes("Ожидает телефон"));
 }else{
    const root="/assistant/diary-proof";assert.equal((await page.goto(origin+root)).status(),200);
    await page.getByLabel("Имя и фамилия клиента точно").fill("Runtime Diary");
    await page.getByLabel("Дата проведённой тренировки").fill(fixture.diaryDate);
    await clickPost(root+"/select",page.getByRole("button",{name:"Найти занятие",exact:true}),200);
    assert.equal(await page.locator('select[name="chosen"] option').count(),2);
    await page.locator('select[name="chosen"]').selectOption({index:1});
    await page.getByLabel("Ход тренировки").fill("Synthetic online fact");
    await page.getByLabel("Поведение на тренировке").fill("Synthetic online behavior");
    await page.getByLabel("План на следующее занятие").fill("Synthetic online next plan");
    await clickPost(root+"/preview",page.getByRole("button",{name:"Показать дневник",exact:true}),200);
    const text=await page.locator("body").innerText();assert.ok(text.includes("Synthetic online fact")&&text.includes(fixture.diaryNext));
    await clickPost(root+"/confirm",page.getByRole("button",{name:"Подтвердить запись дневника",exact:true}),200);
 }
 console.log("PASS: browser exact typed "+phase+" preview and confirmation");
 await context.close();
}finally{await browser.close();}
