import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { chromium } from "playwright";
const origin="https://assistant.example.test";
const marker=path.join(process.env.RUNNER_TEMP,"assistant-multi-params");
const fixture=fs.existsSync(marker)?JSON.parse(fs.readFileSync(marker,"utf8")):null;
const capture=path.join(process.env.RUNNER_TEMP,"assistant-multi-browser-code");
const phase=process.argv[2];assert.ok(["review","approve","prepare","activate","pause","assert-no-write","grant","revoke-write","move","diary","move-unresolved","read-only-pair","read-only-verify"].includes(phase));
const stateFile=path.join(process.env.RUNNER_TEMP,"assistant-multi-browser-state");
const browser=await chromium.launch({headless:true,args:["--host-resolver-rules=MAP assistant.example.test 127.0.0.1","--no-proxy-server"]});
try{
 if(["review","approve","prepare","activate","pause","assert-no-write","grant","revoke-write"].includes(phase)){
 const adminFile=path.join(process.env.RUNNER_TEMP,"assistant-multi-admin-state");
 const context=await browser.newContext({ignoreHTTPSErrors:true,...(fs.existsSync(adminFile)?{storageState:adminFile}:{})});const page=await context.newPage();
 if(!fs.existsSync(adminFile)){
   await page.goto(origin+"/admin");
   await page.locator('input[name="email"]').fill("a@example.test");
   await page.locator('input[name="password"]').fill("Fixture-only-password-123");
   await page.locator('form button[type="submit"]').click();
   const code=fs.readFileSync(path.join(process.env.RUNNER_TEMP,"assistant-multi-admin-code"),"utf8").trim();assert.ok(/^[0-9]{6}$/.test(code));
   await page.locator('input[name="code"]').fill(code);await page.locator('form button[type="submit"]').click();
   fs.writeFileSync(adminFile,JSON.stringify(await context.storageState()),{mode:0o600});
 }
 const ownerPath="/admin/coaches/0193a1b2-0000-7000-8000-00000000000a";

 if(["assert-no-write","grant","revoke-write"].includes(phase)){
   assert.equal((await page.goto(origin+ownerPath)).status(),200);
   const more=page.locator("#assistant-options:not([open]) > summary");
   if(await more.count()) await more.click();
   const form=page.locator('form[action="'+ownerPath+'/assistant-write-scopes"]');
   assert.equal(await form.count(),1);
   const move=form.locator('input[name="schedule_move"]'),diary=form.locator('input[name="diary_create"]');
   if(phase==="assert-no-write"){assert.equal(await move.isChecked(),false);assert.equal(await diary.isChecked(),false);}
   if(phase==="revoke-write"){assert.equal(await move.isChecked(),true);assert.equal(await diary.isChecked(),true);await move.uncheck();await diary.uncheck();}
   else {await move.check();await diary.check();}
   const [response]=await Promise.all([page.waitForResponse(r=>r.request().method()==="POST"&&r.url()===origin+ownerPath+"/assistant-write-scopes"),form.getByRole("button",{name:"Сохранить права изменений"}).click()]);
   assert.equal(response.status(),phase==="assert-no-write"?403:303);
   console.log("PASS: real owner scope "+phase);await context.close();
 }else{
 const label=({review:"Это мой запрос",approve:"Подтвердить готовность и привязку",prepare:"Подготовить совместную работу",activate:"Подтвердить защищённую работу",pause:"Остановить новые команды"})[phase];
 for(let i=0;i<(["review","approve"].includes(phase)?2:1);i++){
   assert.equal((await page.goto(origin+ownerPath)).status(),200);
   const more=page.locator("#assistant-options:not([open]) > summary");
   if(await more.count()) await more.click();
   let button=page.getByRole("button",{name:label,exact:true}).first();
   if(phase==="prepare"){assert.ok(fixture.selectedRequest);button=page.locator('#assistant-protected-cohort form').filter({has:page.locator('input[name="request_id"][value="'+fixture.selectedRequest+'"]')}).getByRole("button",{name:label,exact:true});}
   const [response]=await Promise.all([page.waitForResponse(r=>r.request().method()==="POST"&&r.url().startsWith(origin+ownerPath)),button.click()]);
   assert.equal(response.status(),303,"actual admin POST");
 }
 console.log("PASS: real admin browser "+phase);await context.close();
 }
 }else{
 const context=await browser.newContext({ignoreHTTPSErrors:true,...(!["move","read-only-pair"].includes(phase)?{storageState:stateFile}:{})}),page=await context.newPage();
 async function clickPost(route,locator,status){
    const [response]=await Promise.all([page.waitForResponse(r=>r.url()===origin+route&&r.request().method()==="POST"),locator.click()]);
    assert.equal(response.status(),status,"fixture form response");
 }
 if(phase==="move"||phase==="read-only-pair"){
 await page.goto(origin+"/assistant");
 await page.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
 await clickPost("/assistant/otp/send",page.getByRole("button",{name:"Получить код",exact:true}),303);
 const code=fs.readFileSync(capture,"utf8").trim();assert.ok(/^[0-9]{6}$/.test(code));
 await page.getByLabel("Одноразовый код",{exact:true}).fill(code);
 await clickPost("/assistant/otp/verify",page.getByRole("button",{name:"Войти",exact:true}),303);
 // Reuse the same synthetic durable browser session, never defeat OTP cooldown.
 fs.writeFileSync(stateFile,JSON.stringify(await context.storageState()),{mode:0o600});
 assert.equal(await page.getByRole("link",{name:"Перенести тренировку",exact:true}).count(),phase==="move"?1:0);
 assert.equal(await page.getByRole("link",{name:"Записать дневник проведённой тренировки",exact:true}).count(),phase==="move"?1:0);
 }
 if(phase==="read-only-pair"||phase==="read-only-verify"){
    assert.equal((await page.goto(origin+"/assistant")).status(),200);
    assert.equal(await page.getByRole("heading",{name:"Расписание: только чтение",exact:true}).count(),1);
    assert.equal(await page.getByRole("link",{name:"Перенести тренировку",exact:true}).count(),0);
    assert.equal(await page.getByRole("link",{name:"Записать дневник проведённой тренировки",exact:true}).count(),0);
    console.log("PASS: existing durable read-only "+phase);
 }else if(phase==="move"||phase==="move-unresolved"){
    const old=phase==="move"?fixture.moveOld:fixture.moveNew;const target=phase==="move"?fixture.moveNew:fixture.guardTarget;
    const root="/assistant/move-write-proof";assert.equal((await page.goto(origin+root)).status(),200);
    const option=page.locator('select[name="training"] option').filter({hasText:old});
    assert.equal(await option.count(),1);
    await page.locator('select[name="training"]').selectOption(await option.getAttribute("value"));
    await page.locator('input[name="new_start"]').fill(target);
    await clickPost(root+"/preview",page.getByRole("button",{name:"Показать перенос",exact:true}),200);
    const text=await page.locator("body").innerText();assert.ok(text.includes(old)&&text.includes(target));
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
 }
}finally{await browser.close();}
