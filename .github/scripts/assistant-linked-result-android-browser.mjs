import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { chromium } from "playwright";

// Disposable actual two-phone fixture. All result writes use the real browser and native worker.
const origin="https://assistant.example.test";
const temp=process.env.RUNNER_TEMP;
assert.ok(temp);
const adminState=path.join(temp,"assistant-multi-admin-state");
const owner="0193a1b2-0000-7000-8000-00000000000a";
const standaloneScope="/admin/coaches/"+owner+"/assistant-competition-result-scope-proof";
const linkedScope="/admin/coaches/"+owner+"/assistant-linked-result-scope-proof";
const resultRoot="/assistant/competition-result-proof";
const phase=process.argv[2];
assert.ok(["assert-linked-default-off","grant-linked","standalone-probe","create-linked"].includes(phase));
const browser=await chromium.launch({headless:true,args:["--host-resolver-rules=MAP assistant.example.test 127.0.0.1","--no-proxy-server"]});
try{
  if(phase==="assert-linked-default-off"||phase==="grant-linked"){
    const ctx=await browser.newContext({ignoreHTTPSErrors:true,storageState:adminState});const page=await ctx.newPage();
    assert.equal((await page.goto(origin+linkedScope)).status(),200);
    const warning=await page.locator("body").innerText();
    for(const text of ["Обновите и синхронизируйте все используемые устройства","не отправлять изменения до обновления и сверки","Несинхронизированные записи сохраняются","не удаляйте приложение и не очищайте данные"])assert.ok(warning.includes(text),text);
    const form=page.locator('form[action="'+linkedScope+'"]');
    if(phase==="assert-linked-default-off"){
      assert.equal(await form.count(),0);
      assert.ok(warning.includes("Подключение пока недоступно"));
      console.log("PASS: actual linked grant stays unavailable before both device capability reports");
    }else{
      assert.equal(await form.count(),1);
      const checkbox=page.getByLabel("Разрешить запись результата существующего старта (без прав на список/соревнование)",{exact:true});
      assert.equal(await checkbox.isChecked(),false);
      await checkbox.check();
      const [response]=await Promise.all([page.waitForResponse(r=>r.request().method()==="POST"&&r.url()===origin+linkedScope),form.getByRole("button",{name:"Сохранить отдельное право",exact:true}).click()]);
      assert.equal(response.status(),303);
      assert.equal((await page.goto(origin+linkedScope)).status(),200);
      assert.equal(await checkbox.isChecked(),true);
      assert.equal((await page.goto(origin+standaloneScope)).status(),200);
      assert.equal(await page.locator('input[name="result_competition_create"]').isChecked(),true);
      console.log("PASS: actual owner explicitly enabled separate linked right; prior standalone right preserved");
    }
    await ctx.close();
  }else{
    const ctx=await browser.newContext({ignoreHTTPSErrors:true}),page=await ctx.newPage();
    async function clickPost(route,locator,status){
      const [response]=await Promise.all([page.waitForResponse(r=>r.url()===origin+route&&r.request().method()==="POST"),locator.click()]);
      assert.equal(response.status(),status,"fixture browser form response");
    }
    if(phase==="create-linked"){
      // Real OTP service enforces a 60-second cooldown. Do not bypass or alter production rate limits.
      const prior=fs.statSync(path.join(temp,"assistant-multi-browser-code")).mtimeMs;
      const wait=Math.max(0,61000-(Date.now()-prior));
      if(wait>0)await new Promise(r=>setTimeout(r,wait));
    }
    await page.goto(origin+"/assistant");
    await page.getByLabel("Почта аккаунта",{exact:true}).fill("a@example.test");
    await clickPost("/assistant/otp/send",page.getByRole("button",{name:"Получить код",exact:true}),303);
    const code=fs.readFileSync(path.join(temp,"assistant-multi-browser-code"),"utf8").trim();assert.ok(/^[0-9]{6}$/.test(code));
    await page.getByLabel("Одноразовый код",{exact:true}).fill(code);
    await clickPost("/assistant/otp/verify",page.getByRole("button",{name:"Войти",exact:true}),303);
    assert.equal(await page.getByRole("link",{name:"Перенести тренировку",exact:true}).count(),0);
    assert.equal(await page.getByRole("link",{name:"Записать дневник проведённой тренировки",exact:true}).count(),0);
    async function enterDraft(name,title){
      assert.equal((await page.goto(origin+resultRoot)).status(),200);
      await page.getByLabel("Имя и фамилия клиента точно",{exact:true}).fill(name);
      await page.getByLabel("Дата соревнования",{exact:true}).fill("2025-09-10");
      await page.getByLabel("Стиль",{exact:true}).selectOption("BACKSTROKE");
      await page.getByLabel("Дистанция, м",{exact:true}).selectOption("50");
      await page.getByLabel("Длина бассейна, м",{exact:true}).selectOption("25");
      await page.locator('input[name="time_cs"]').fill("3721");
      await page.getByLabel("Точное название соревнования",{exact:true}).fill(title);
    }
    async function preview(name,title,code){
      await enterDraft(name,title);
      await clickPost(resultRoot+"/preview",page.getByRole("button",{name:"Показать результат",exact:true}),code);
      return await page.locator("body").innerText();
    }
    if(phase==="standalone-probe"){
      // A linked existing start cannot be treated as standalone just because that older right is ON.
      const refused=await preview("Runtime Diary","Fixture linked online meet",409);
      assert.ok(refused.includes("разрешить отдельное право")&&refused.includes("Ничего не сохранено"));
      assert.equal(await page.locator('form[action$="/confirm"]').count(),0);
      // Different own client, no matching backstroke start: old standalone route is still usable.
      const standalone=await preview("Runtime Move","Fixture standalone online probe",200);
      assert.ok(standalone.includes("Список участников и старт не изменяются"));
      assert.equal(await page.getByRole("heading",{name:"Подтвердите новый результат",exact:true}).count(),1);
      assert.equal(await page.getByRole("button",{name:"Подтвердить добавление результата",exact:true}).count(),1);
      console.log("PASS: standalone right remains functional but cannot authorize existing linked start");
    }else{
      const wrong=await preview("Runtime Diary","Incorrect fixture meet",409);
      assert.ok(wrong.includes("Название не совпадает")&&wrong.includes("Ничего не сохранено"));
      assert.equal(await page.locator('form[action$="/confirm"]').count(),0);
      const body=await preview("Runtime Diary","Fixture linked online meet",200);
      for(const expect of ["Runtime Diary","2025-09-10","Fixture linked online meet","На спине","50 м","25 м","37,21","Состав участников, места и другие результаты не изменяются"])assert.ok(body.includes(expect),expect);
      assert.equal(await page.getByRole("heading",{name:"Подтвердите результат связанного старта",exact:true}).count(),1);
      assert.equal(await page.locator('input[name="start_id"],input[name="rank"],input[name="place"]').count(),0);
      fs.writeFileSync(path.join(temp,"assistant-linked-previewed"),"previewed",{mode:0o600,flag:"wx"});
      const go=path.join(temp,"assistant-linked-confirm-go");
      for(let i=0;i<120&&!fs.existsSync(go);i++)await new Promise(r=>setTimeout(r,500));
      assert.ok(fs.existsSync(go),"fixture never verified preview did not mutate");
      await clickPost(resultRoot+"/confirm",page.getByRole("button",{name:"Подтвердить время связанного старта",exact:true}),200);
      assert.ok((await page.locator("body").innerText()).includes("Запрос ожидает выбранный телефон"));
      fs.writeFileSync(path.join(temp,"assistant-linked-queued"),"queued",{mode:0o600,flag:"wx"});
      let acknowledged=false;
      for(let i=0;i<60;i++){
        const text=await page.locator("body").innerText();
        if(text.includes("Результат сохранён и подтверждён телефоном")){acknowledged=true;break;}
        assert.ok(!text.includes("Конфликт")&&!text.includes("Срок истёк")&&!text.includes("Доступ отозван"),"linked result was not acknowledged");
        await new Promise(r=>setTimeout(r,5000));
        await clickPost(resultRoot+"/status",page.getByRole("button",{name:"Проверить состояние",exact:true}),200);
      }
      assert.ok(acknowledged,"real phone and server did not acknowledge both linked rows");
      console.log("PASS: actual Chromium linked preview/confirmation then server-and-phone ACK status");
    }
    await ctx.close();
  }
}finally{await browser.close();}
