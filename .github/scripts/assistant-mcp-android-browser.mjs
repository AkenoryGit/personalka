import assert from "node:assert/strict";
import {createHash,randomBytes} from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import {chromium} from "playwright";

// Disposable isolated HTTPS, actual admin and two Android installations. No external OAuth redirects.
const origin="https://assistant.example.test", resource=origin+"/mcp", temp=process.env.RUNNER_TEMP;
const browser=await chromium.launch({headless:true,args:["--host-resolver-rules=MAP assistant.example.test 127.0.0.1, MAP * ~NOTFOUND","--no-proxy-server"]});
try {
  const ctx=await browser.newContext({ignoreHTTPSErrors:true,storageState:path.join(temp,"assistant-multi-admin-state"),viewport:{width:375,height:720}});
  const page=await ctx.newPage(), net=ctx.request;
  const click=name=>page.getByRole("button",{name,exact:true}).click();
  const dashboard=async()=>{assert.equal((await page.goto(origin+"/admin/mcp")).status(),200)};
  await page.goto(origin+"/admin");
  await page.getByRole("link",{name:"AI-помощники",exact:true}).click();
  const meta=await (await net.get(origin+"/.well-known/oauth-authorization-server")).json();
  assert.equal(meta.issuer,origin);
  assert.equal(meta.authorization_response_iss_parameter_supported,true);
  assert.equal(meta.registration_endpoint,resource+"/register");
  const chat=["https://chatgpt.com/connector_platform_oauth_redirect"];
  const claude=["https://claude.ai/api/mcp/auth_callback","https://claude.com/api/mcp/auth_callback"];
  const register=(uris,method="none")=>net.post(meta.registration_endpoint,{data:{redirect_uris:uris,token_endpoint_auth_method:method}});
  assert.equal((await register(chat)).status(),400);
  assert.equal((await net.post(resource)).status(),401);
  for (const name of ["ChatGPT","Claude"]) {
    await click("Подключить "+name);
    await page.getByRole("button",{name:"Отключить "+name,exact:true}).waitFor();
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
  }
  assert.equal((await register([...chat,...claude])).status(),400);
  assert.equal((await register([chat[0]+".invalid"])).status(),400);
  async function connect(uris,method,scope){
    const registered=await register(uris,method);
    assert.equal(registered.status(),201);
    const client=await registered.json(),redirect_uri=uris[0],client_id=client.client_id;
    const verifier=randomBytes(48).toString("base64url"), state=randomBytes(24).toString("base64url");
    const q=new URLSearchParams({response_type:"code",client_id,redirect_uri,resource,state,
      code_challenge_method:"S256",code_challenge:createHash("sha256").update(verifier).digest("base64url")});
    await page.goto(meta.authorization_endpoint+"?"+q);
    let redirect;
    // Capture only the response of our own loopback server, never forward a fixture code.
    await page.route(meta.authorization_endpoint,async route=>{
      const r=await route.fetch({maxRedirects:0});
      if(r.status()===303) redirect=new URL(r.headers().location);
      await route.fulfill({status:200,body:"done",contentType:"text/plain"});
    },{times:1});
    await click(scope==="work"?"Рабочий доступ":"Только чтение");
    await page.waitForURL(meta.authorization_endpoint);
    assert.ok(redirect && redirect.origin+redirect.pathname===redirect_uri);
    assert.ok(redirect.searchParams.get("state")===state && redirect.searchParams.get("iss")===origin);
    const form={client_id,resource,code:redirect.searchParams.get("code"),grant_type:"authorization_code",redirect_uri,code_verifier:verifier};
    if(method==="client_secret_post") form.client_secret=client.client_secret;
    const token=await net.post(meta.token_endpoint,{form});
    assert.equal(token.status(),200);
    const result=await token.json();
    assert.equal(result.scope,scope);
    return result.access_token;
  }
  const main=await connect(chat,"none","work"), second=await connect(claude,"client_secret_post","read");
  let next=0;
  const rpc=(token,method,params={})=>net.post(resource,{headers:{Authorization:"Bearer "+token,
    "MCP-Protocol-Version":"2025-11-25",Accept:"application/json, text/event-stream"},
    data:{jsonrpc:"2.0",id:++next,method,params}});
  const tool=async(token,name,args)=>{
    const r=await rpc(token,"tools/call",{name,arguments:args});
    assert.equal(r.status(),200);
    const v=(await r.json()).result;
    assert.equal(v.isError,false);
    return v.structuredContent;
  };
  for (const t of [main,second]) {
    assert.equal((await rpc(t,"initialize",{protocolVersion:"2025-11-25"})).status(),200);
    const tools=(await (await rpc(t,"tools/list")).json()).result.tools;
    assert.equal(tools.some(x=>x.name==="results_preview"),t===main);
    assert.ok(Array.isArray((await tool(t,"schedule_read",{from:"2025-09-10",to:"2025-09-11"})).slots));
  }
  await dashboard();
  await click("Отключить Claude");
  assert.equal((await rpc(second,"tools/list")).status(),401);
  const event=(await tool(main,"competition_search",{date:"2025-09-10"})).events.find(x=>x.event_name==="Fixture linked online meet");
  const row=(await tool(main,"competition_roster",event)).starts.find(x=>x.name==="Runtime Diary"&&x.style==="BACKSTROKE");
  assert.ok(row);
  const {client_id,start_id,name,style,distance_m}=row;
  const body={...event,request_key:"fixture_batch_1",rows:[{kind:"INDIVIDUAL",client_id,start_id,name,style,distance_m,time_cs:3721}]};
  const draft=await tool(main,"results_preview",body);
  assert.equal(draft.rows[0].outcome,"MATCHED");
  assert.equal((await tool(main,"results_preview",body)).batch_id,draft.batch_id);
  await page.goto(draft.review_url);
  assert.ok((await page.locator("body").innerText()).includes("Runtime Diary"));
  const signal=k=>fs.writeFileSync(path.join(temp,"assistant-linked-"+k),"ok",{mode:0o600,flag:"wx"});
  signal("previewed");
  for(let n=0;!fs.existsSync(path.join(temp,"assistant-linked-confirm-go"));n++) {
    assert.ok(n<90); await new Promise(r=>setTimeout(r,1000));
  }
  await click("Подтвердить запись · 1");
  const status=async()=> (await tool(main,"results_status",{batch_id:draft.batch_id})).rows[0].outcome;
  assert.equal(await status(),"QUEUED");
  signal("queued");
  for(let n=0;await status()!=="ACKNOWLEDGED";n++) {
    assert.ok(n<60); await new Promise(r=>setTimeout(r,2500));
  }
  await dashboard();
  await click("Отключить ChatGPT");
  assert.equal((await rpc(main,"tools/list")).status(),401);
  console.log("PASS: actual Chromium linked preview/confirmation then server-and-phone ACK status");
  console.log("PASS: HTTPS MCP dual synthetic clients, independent revocation, actual admin approval, Android receipt");
} finally { await browser.close(); }
