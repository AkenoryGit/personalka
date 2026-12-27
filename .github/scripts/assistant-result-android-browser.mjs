import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { chromium } from "playwright";

// Disposable fixture only: use the same synthetic APK's native vault, fake mail capture and TLS proxy.
const origin="https://assistant.example.test";
const temp=process.env.RUNNER_TEMP;
assert.ok(temp);
const adminState=path.join(temp,"assistant-multi-admin-state");
const adminId="0193a1b2-0000-7000-8000-00000000000a";
const scopeRoot="/admin/coaches/"+adminId+"/assistant-competition-result-scope-proof";
const resultRoot="/assistant/competition-result-proof";
const marker=path.join(temp,"assistant-result-queued");
const phase=process.argv[2];
assert.ok(["assert-default-off","grant-result","create-and-wait"].includes(phase));
const browser=await chromium.launch({headless:true,args:["--host-resolver-rules=MAP assistant.example.test 127.0.0.1","--no-proxy-server"]});
try{
 if(phase==="assert-default-off"||phase==="grant-result"){
   // Admin OTP/session was established through real admin review in the existing browser fixture.
   assert.ok(fs.existsSync(adminState));
   const ctx=await browser.newContext({ignoreHTTPSErrors:true,storageState:adminState});const page=await ctx.newPage();
   assert.equal((await page.goto(origin+scopeRoot)).status(),200);
   const form=page.locator('form[action="'+scopeRoot+'"]');
   if(phase==="assert-default-off"){
      assert.equal(await form.count(),0);
      assert.ok((await page.locator("body").innerText()).includes("Подключение пока недоступно"));
      console.log("PASS: actual result grant unavailable before both device capability reports");
   }else{
      assert.equal(await form.count(),1);
      const checkbox=form.locator('input[name="result_competition_create"]');
      assert.equal(await checkbox.isChecked(),false);
      await checkbox.check();
      const [response]=await Promise.all([page.waitForResponse(r=>r.request().method()==="POST"&&r.url()===origin+scopeRoot),form.getByRole("button",{name:"Сохранить отдельное право",exact:true}).click()]);
      assert.equal(response.status(),303);
      assert.equal((await page.goto(origin+scopeRoot)).status(),200);
      assert.equal(await page.locator('input[name="result_competition_create"]').isChecked(),true);
      console.log("PASS: actual owner admin enabled only standalone result permission");
   }
   await ctx.close();
 }else{
   const ctx=await browser.newContext({ignoreHTTPSErrors:true}),page=await ctx.newPage();
   async function clickPost(route,locator,status){
      const [response]=await Promise.all([page.waitForResponse(r=>r.url()===origin+route&&r.request().method()==="POST"),locator.click()]);
      assert.equal(response.status(),status,"fixture browser form response");
   }
   await page.goto(origin+"/assistant");
   await page.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
   await clickPost("/assistant/otp/send",page.getByRole("button",{name:"Получить код",exact:true}),303);
   const code=fs.readFileSync(path.join(temp,"assistant-multi-browser-code"),"utf8").trim();assert.ok(/^[0-9]{6}$/.test(code));
   await page.getByLabel("Одноразовый код",{exact:true}).fill(code);
   await clickPost("/assistant/otp/verify",page.getByRole("button",{name:"Войти",exact:true}),303);
   // Direct isolated route, not a production link. Move/diary must remain ungranted.
   assert.equal(await page.getByRole("link",{name:"Перенести тренировку",exact:true}).count(),0);
   assert.equal(await page.getByRole("link",{name:"Записать дневник проведённой тренировки",exact:true}).count(),0);
   async function enterDraft(name){
      assert.equal((await page.goto(origin+resultRoot)).status(),200);
      await page.getByLabel("Имя и фамилия клиента точно",{exact:true}).fill(name);
      await page.getByLabel("Дата соревнования",{exact:true}).fill("2025-09-10");
      await page.getByLabel("Стиль",{exact:true}).selectOption("BACKSTROKE");
      await page.getByLabel("Дистанция, м",{exact:true}).selectOption("50");
      await page.getByLabel("Длина бассейна, м",{exact:true}).selectOption("25");
      await page.locator('input[name="time_cs"]').fill("3721");
      await page.getByLabel("Точное название соревнования",{exact:true}).fill("Fixture online result");
   }
   await enterDraft("Runtime");
   await clickPost(resultRoot+"/preview",page.getByRole("button",{name:"Показать результат",exact:true}),409);
   assert.equal(await page.getByRole("heading",{name:"Результат не подготовлен",exact:true}).count(),1);
   await enterDraft("Runtime Diary");
   await clickPost(resultRoot+"/preview",page.getByRole("button",{name:"Показать результат",exact:true}),200);
   const body=await page.locator("body").innerText();
   for(const expected of ["Runtime Diary","2025-09-10","Fixture online result","На спине","50 м","25 м","37,21"])assert.ok(body.includes(expected),expected);
   assert.equal(await page.getByRole("heading",{name:"Подтвердите новый результат",exact:true}).count(),1);
   // Separate readiness marker proves preview alone is not a durable command; workflow checks DB zero.
   fs.writeFileSync(path.join(temp,"assistant-result-previewed"),"previewed",{mode:0o600,flag:"wx"});
   // Let the workflow independently verify no queue/row before it permits a real browser confirmation.
   const go=path.join(temp,"assistant-result-confirm-go");
   for(let i=0;i<120&&!fs.existsSync(go);i++)await new Promise(r=>setTimeout(r,500));
   assert.ok(fs.existsSync(go),"fixture never verified preview did not mutate");
   await clickPost(resultRoot+"/confirm",page.getByRole("button",{name:"Подтвердить добавление результата",exact:true}),200);
   assert.ok((await page.locator("body").innerText()).includes("Запрос ожидает выбранный телефон"));
   fs.writeFileSync(marker,"queued",{mode:0o600,flag:"wx"});
   // Actual read-only status form, no synthetic browser acknowledgement. Mobile must advance server receipt.
   let acknowledged=false;
   for(let i=0;i<60;i++){
      const text=await page.locator("body").innerText();
      if(text.includes("Результат сохранён и подтверждён телефоном")){acknowledged=true;break;}
      assert.ok(!text.includes("Конфликт")&&!text.includes("Срок истёк")&&!text.includes("Доступ отозван"),"result was not acknowledged");
      await new Promise(r=>setTimeout(r,5000));
      await clickPost(resultRoot+"/status",page.getByRole("button",{name:"Проверить состояние",exact:true}),200);
   }
   assert.ok(acknowledged,"real phone and server did not acknowledge result");
   console.log("PASS: actual Chromium exact standalone preview/confirm then server-and-phone ACK status");
   await ctx.close();
 }
}finally{await browser.close();}
