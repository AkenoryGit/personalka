-- Only for the disposable CI database assistant_stage_test. No real account data.
INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at,synced_at)
VALUES ('0193a1b2-0000-7000-8000-00000000000a','a@example.test','Тест A','unused',now(),'2026-12-25 01:23:00+00'),
       ('0193a1b2-0000-7000-8000-00000000000b','b@example.test','Тест B','unused',now(),'2026-12-25 01:24:00+00');
INSERT INTO coach_feature (coach_id,feature)
SELECT id,'server_copy' FROM coach WHERE email IN ('a@example.test','b@example.test');

WITH fixture(owner,entity,id,data,deleted) AS (
  VALUES
    ('0193a1b2-0000-7000-8000-00000000000a','coach','0193a1b2-0000-7000-8000-00000000000a','{"timezone":"Asia/Yekaterinburg"}'::jsonb,false),
    ('0193a1b2-0000-7000-8000-00000000000a','training_type','type','{"name":"Тип только A"}'::jsonb,false),
    ('0193a1b2-0000-7000-8000-00000000000b','training_type','type','{"name":"Чужой тип B"}'::jsonb,false),
    ('0193a1b2-0000-7000-8000-00000000000b','location','pool','{"name":"Чужая локация B"}'::jsonb,false),
    ('','location','pool','{"name":"Общий бассейн"}'::jsonb,false),
    ('0193a1b2-0000-7000-8000-00000000000a','training','same-id','{"start":"2026-12-26T09:00","durationMin":50,"status":"PLANNED","typeId":"type","locationId":"pool","fact":"Секрет дневника A"}'::jsonb,false),
    ('0193a1b2-0000-7000-8000-00000000000b','training','same-id','{"start":"2026-12-26T12:15","durationMin":60,"status":"DONE","typeId":"type","locationId":"pool","coachId":"0193a1b2-0000-7000-8000-00000000000a"}'::jsonb,false),
    ('0193a1b2-0000-7000-8000-00000000000a','training','cancelled','{"start":"2026-12-26T11:00","durationMin":60,"status":"CANCELLED"}'::jsonb,false),
    ('0193a1b2-0000-7000-8000-00000000000a','training','removed','{"start":"2026-12-26T14:00","status":"DONE"}'::jsonb,true),
    ('0193a1b2-0000-7000-8000-00000000000a','training','outside','{"start":"2026-12-27T15:00","status":"DONE"}'::jsonb,false),
    ('0193a1b2-0000-7000-8000-00000000000a','client','child','{"firstName":"Секрет имени A","contactPhone":"Секрет контакта A"}'::jsonb,false)
)
INSERT INTO sync_row (owner,entity,id,version,updated_at,deleted_at,device_id,data,seq,coach_id)
SELECT owner,entity,id,1,1798200000000,CASE WHEN deleted THEN 1798200000000 ELSE NULL END,'fixture',data,
       nextval('sync_seq'),COALESCE(NULLIF(owner,''),'0193a1b2-0000-7000-8000-00000000000a')
FROM fixture;
