package com.akenory.personalka.server

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.MigrationVersion
import java.sql.DriverManager
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** Real PostgreSQL schema10 -> current additive guard, only fabricated rows. */
class ProtectedGuardMigrationProofTest{
    @Test fun v30ExistingGrantDoesNotEnrollMcp()=runBlocking {
        val config=TestDb.fresh()
        Flyway.configure().dataSource(config.dbUrl,config.dbUser,config.dbPassword)
            .locations("classpath:db/migration").target(MigrationVersion.fromVersion("30")).load().migrate()
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        DriverManager.getConnection(config.dbUrl,config.dbUser,config.dbPassword).use{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,'a@example.test','Fixture','fixture',now())",owner)
            c.update("""INSERT INTO assistant_grant(coach_id,enabled,schedule_read,result_linked_create,revision)
                VALUES (?,true,true,true,22)""",owner)
        }
        Database.connect(config).use{db->
            assertEquals("31",db.schemaVersion)
            db.tx{c->
                assertEquals(true,c.queryOne("""SELECT enabled AND schedule_read AND result_linked_create AND revision=22
                    FROM assistant_grant WHERE coach_id=?""",owner){it.getBoolean(1)})
                assertEquals(0,c.queryOne("SELECT count(*) FROM assistant_mcp_connection"){it.getInt(1)})
                assertEquals(0,c.queryOne("SELECT count(*) FROM assistant_mcp_batch"){it.getInt(1)})
            }
        }
    }

    @Test fun existingOrdinaryRowsAndReadGrantsSurviveAdditiveGuardMigration()=runBlocking{
        val config=TestDb.fresh()
        val flyway=Flyway.configure().dataSource(config.dbUrl,config.dbUser,config.dbPassword)
            .locations("classpath:db/migration").target(MigrationVersion.fromVersion("10")).load()
        flyway.migrate()
        assertEquals("10",flyway.info().current()?.version?.version)
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val other="0193a1b2-0000-7000-8000-00000000000b"
        val before=DriverManager.getConnection(config.dbUrl,config.dbUser,config.dbPassword).use{c->
            for((coach,email) in listOf(owner to "a@example.test",other to "b@example.test")){
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'fixture',now())",coach,email,"Fixture")
                c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",coach)
                c.update("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
                    VALUES (?,'training','same-id',1,1800000000000,'legacy','{"id":"same-id","plan":"synthetic"}'::jsonb,nextval('sync_seq'),?)""",coach,coach)
            }
            c.update("INSERT INTO assistant_grant(coach_id,enabled,schedule_read,revision) VALUES (?,true,true,4)",owner)
            assertNotNull(c.queryOne("SELECT md5(string_agg(to_jsonb(sync_row)::text,',' ORDER BY owner,entity,id)) FROM sync_row"){it.getString(1)})
        }
        Database.connect(config).use{db->
            assertEquals("31",db.schemaVersion)
            db.tx{c->
                assertEquals(before,c.queryOne("SELECT md5(string_agg(to_jsonb(sync_row)::text,',' ORDER BY owner,entity,id)) FROM sync_row"){it.getString(1)})
                assertEquals(2,c.queryOne("SELECT count(*) FROM coach_feature WHERE feature='server_copy'"){it.getInt(1)})
                assertEquals(true,c.queryOne("SELECT enabled AND schedule_read AND revision=4 AND NOT schedule_move_write AND NOT diary_read AND NOT diary_create FROM assistant_grant WHERE coach_id=?",owner){it.getBoolean(1)})
                assertEquals(0,c.queryOne("SELECT count(*) FROM owner_protected_row_proof"){it.getInt(1)})
                assertEquals(0,c.queryOne("SELECT count(*) FROM owner_result_reservation_proof"){it.getInt(1)})
                assertEquals(0,c.queryOne("SELECT count(*) FROM owner_sync_reserved_row"){it.getInt(1)})
                assertEquals(0,c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof"){it.getInt(1)})
            }
        }
    }
    @Test fun v26ProtectedTrainingEvidenceSurvivesV27AndResultTablesStartEmpty()=runBlocking{
        val config=TestDb.fresh()
        val flyway=Flyway.configure().dataSource(config.dbUrl,config.dbUser,config.dbPassword)
            .locations("classpath:db/migration").target(MigrationVersion.fromVersion("26")).load()
        flyway.migrate()
        assertEquals("26",flyway.info().current()?.version?.version)
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        DriverManager.getConnection(config.dbUrl,config.dbUser,config.dbPassword).use{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,'a@example.test','Fixture','fixture',now())",owner)
            c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,'old-epoch')",owner)
            c.update("INSERT INTO owner_protected_row_proof(coach_id,entity,row_id,epoch,initial_seq) VALUES (?,'training','old-training','old-epoch',12)",owner)
            c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES (?,'old-epoch','training','old-training','old-command')",owner)
        }
        Database.connect(config).use{db->
            assertEquals("31",db.schemaVersion)
            db.tx{c->
                assertEquals(12L,c.queryOne("SELECT initial_seq FROM owner_protected_row_proof WHERE coach_id=? AND row_id='old-training'",owner){it.getLong(1)})
                assertEquals("old-command",c.queryOne("SELECT command_id FROM owner_sync_reserved_row WHERE coach_id=? AND row_id='old-training'",owner){it.getString(1)})
                assertEquals(0,c.queryOne("SELECT count(*) FROM owner_result_reservation_proof"){it.getInt(1)})
            }
        }
    }
    @Test fun v28ExistingResultGuardAndReservationSurviveLinkedGuardMigration()=runBlocking{
        val config=TestDb.fresh()
        val flyway=Flyway.configure().dataSource(config.dbUrl,config.dbUser,config.dbPassword)
            .locations("classpath:db/migration").target(MigrationVersion.fromVersion("28")).load()
        flyway.migrate()
        assertEquals("28",flyway.info().current()?.version?.version)
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        DriverManager.getConnection(config.dbUrl,config.dbUser,config.dbPassword).use{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,'a@example.test','Fixture','fixture',now())",owner)
            c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,'old-result-epoch')",owner)
            c.update("INSERT INTO owner_result_reservation_proof(coach_id,row_id,epoch,command_id,duplicate_hash,committed_seq) VALUES (?,'old-result','old-result-epoch','old-command',decode(repeat('00',32),'hex'),12)",owner)
            c.update("INSERT INTO owner_protected_row_proof(coach_id,entity,row_id,epoch,initial_seq) VALUES (?,'result','old-result','old-result-epoch',12)",owner)
            c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES (?,'old-result-epoch','result','old-result','old-command')",owner)
        }
        Database.connect(config).use{db->
            assertEquals("31",db.schemaVersion)
            db.tx{c->
                assertEquals(12L,c.queryOne("SELECT committed_seq FROM owner_result_reservation_proof WHERE coach_id=? AND row_id='old-result'",owner){it.getLong(1)})
                assertEquals(12L,c.queryOne("SELECT initial_seq FROM owner_protected_row_proof WHERE coach_id=? AND row_id='old-result'",owner){it.getLong(1)})
                assertEquals("old-command",c.queryOne("SELECT command_id FROM owner_sync_reserved_row WHERE coach_id=? AND row_id='old-result'",owner){it.getString(1)})
                assertEquals(0,c.queryOne("SELECT count(*) FROM owner_linked_competition_result_proof"){it.getInt(1)})
            }
        }
    }
}
