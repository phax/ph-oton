--
-- ph-oton - add a primary key to 'sys_migration' and 'sys_message' (v10.11.0)
-- MySQL 8.x / MariaDB 10.x
--
-- Upgrades the schema of V1__ph_oton_baseline.sql plus V2 to V4 (ph-oton
-- 10.10.0) to ph-oton 10.11.0.
--
-- Every table needs a primary key, also tables that are only appended to:
-- MySQL InnoDB Cluster / Group Replication rejects the first INSERT into a
-- table without one, and replication tools need it to address a row.
-- 'sys_migration' may contain the same migration ID several times (one row per
-- attempt) and 'sys_message' holds at most one row, so neither has a natural
-- key. Both get the surrogate key column 'id', like 'audit'. Existing rows are
-- numbered automatically. SystemMigrationManagerJDBC and
-- SystemMessageManagerJDBC neither insert nor read the column.
--
-- An installation that already added its own key column to one of these tables
-- (e.g. an invisible 'my_row_id' or 'cluster_pk_id' column) must remove it before
-- running this migration, otherwise it fails with "Multiple primary key defined".
--
-- An installation whose schema already exists but was never managed by Flyway
-- should run 'flyway baseline -baselineVersion=4' first, so that only V5 is
-- applied to it.
--


ALTER TABLE sys_migration ADD COLUMN id INT NOT NULL AUTO_INCREMENT FIRST, ADD CONSTRAINT pk_sys_migration PRIMARY KEY (id);
ALTER TABLE sys_message ADD COLUMN id INT NOT NULL AUTO_INCREMENT FIRST, ADD CONSTRAINT pk_sys_message PRIMARY KEY (id);
