package org.civictracker.coordinator;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Exercises the upgrade on isolated, migration-owned fixture tables. */
class SourceRoleMigrationTests {
  @Test
  void legacyAndCarriedSourcesGetTheOriginalPreparationAndUnmatchedOrAmbiguousRowsFail()
      throws Exception {
    String sql;
    try (var stream = getClass().getResourceAsStream("/db/migration/V5__source_roles.sql")) {
      sql = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }
    for (String mode : List.of("valid", "orphan", "ambiguous")) {
      boolean orphan = mode.equals("orphan"), ambiguous = mode.equals("ambiguous");
      String prefix = "t14_" + UUID.randomUUID().toString().replace("-", "") + "_";
      var names =
          List.of(
              "publication_source",
              "publication_meeting",
              "run_meeting",
              "run_input",
              "publication");
      String migration = sql;
      for (String name : names)
        migration = migration.replace("coordinator." + name, "coordinator." + prefix + name);
      String p0 = UUID.randomUUID().toString(), p1 = UUID.randomUUID().toString();
      String r0 = UUID.randomUUID().toString(), r1 = UUID.randomUUID().toString();
      String m0 = UUID.randomUUID().toString(),
          m1 = UUID.randomUUID().toString(),
          version = UUID.randomUUID().toString();
      String prep0 = UUID.randomUUID().toString(), prep1 = UUID.randomUUID().toString();
      try (var connection =
              DriverManager.getConnection(
                  System.getenv("COORDINATOR_DB_URL"),
                  System.getenv("COORDINATOR_MIGRATION_USER"),
                  System.getenv("COORDINATOR_MIGRATION_PASSWORD"));
          var statement = connection.createStatement()) {
        String schema = "coordinator." + prefix;
        try {
          statement.execute(
              "create table "
                  + schema
                  + "publication(id uuid,run_id uuid,published_at timestamptz)");
          statement.execute(
              "create table "
                  + schema
                  + "publication_meeting(publication_id uuid,meeting_id uuid)");
          statement.execute(
              "create table "
                  + schema
                  + "publication_source(publication_id uuid,meeting_id uuid,version_id uuid)");
          statement.execute(
              "create table "
                  + schema
                  + "run_meeting(run_id uuid,ordinal integer,meeting_id uuid)");
          statement.execute(
              "create table "
                  + schema
                  + "run_input(run_id uuid,ordinal integer,input_order integer,version_id"
                  + " uuid,preparation_id uuid not null,profile_fingerprint text not null)");
          statement.execute(
              "insert into "
                  + schema
                  + "publication values ('"
                  + p0
                  + "','"
                  + r0
                  + "','2026-01-01'),('"
                  + p1
                  + "','"
                  + r1
                  + "','2026-02-01')");
          statement.execute(
              "insert into "
                  + schema
                  + "publication_meeting values ('"
                  + p0
                  + "','"
                  + m0
                  + "'),('"
                  + p1
                  + "','"
                  + m0
                  + "'),('"
                  + p1
                  + "','"
                  + m1
                  + "')");
          statement.execute(
              "insert into "
                  + schema
                  + "run_meeting values ('"
                  + r0
                  + "',0,'"
                  + m0
                  + "'),('"
                  + r1
                  + "',0,'"
                  + m1
                  + "')");
          statement.execute(
              "insert into "
                  + schema
                  + "run_input values ('"
                  + r0
                  + "',0,0,'"
                  + version
                  + "','"
                  + prep0
                  + "','fingerprint'),('"
                  + r1
                  + "',0,0,'"
                  + version
                  + "','"
                  + prep1
                  + "','fingerprint')");
          statement.execute(
              "insert into "
                  + schema
                  + "publication_source values ('"
                  + p0
                  + "','"
                  + m0
                  + "','"
                  + version
                  + "'),('"
                  + p1
                  + "','"
                  + m0
                  + "','"
                  + version
                  + "'),('"
                  + p1
                  + "','"
                  + m1
                  + "','"
                  + version
                  + "')");
          if (orphan)
            statement.execute(
                "insert into "
                    + schema
                    + "publication_source values ('"
                    + p1
                    + "','"
                    + UUID.randomUUID()
                    + "','"
                    + version
                    + "')");
          if (ambiguous) {
            // A second published run also pinning m0's version: the backfill cannot choose.
            statement.execute(
                "insert into " + schema + "run_meeting values ('" + r1 + "',1,'" + m0 + "')");
            statement.execute(
                "insert into "
                    + schema
                    + "run_input values ('"
                    + r1
                    + "',1,0,'"
                    + version
                    + "','"
                    + prep1
                    + "','fingerprint')");
          }
          connection.setAutoCommit(false);
          final String change = migration;
          if (orphan || ambiguous) {
            var failure = assertThrows(SQLException.class, () -> statement.execute(change));
            assertEquals(
                ambiguous,
                failure.getMessage().contains("pinned by more than one published run"),
                failure.getMessage());
            connection.rollback();
          } else {
            statement.execute(change);
            connection.commit();
            try (var rows =
                statement.executeQuery(
                    "select meeting_id,preparation_id,role from "
                        + schema
                        + "publication_source")) {
              int count = 0;
              while (rows.next()) {
                count++;
                assertEquals(rows.getString(1).equals(m0) ? prep0 : prep1, rows.getString(2));
                assertEquals("ANALYSIS_INPUT", rows.getString(3));
              }
              assertEquals(3, count);
            }
            assertThrows(
                SQLException.class,
                () -> statement.execute("update " + schema + "run_input set role='RETAINED_ONLY'"));
            connection.rollback();
          }
        } finally {
          connection.rollback();
          connection.setAutoCommit(true);
          for (String name : names) statement.execute("drop table if exists " + schema + name);
        }
      }
    }
  }
}
