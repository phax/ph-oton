--
-- ph-oton - add the table for generic per-user settings (v10.10.0)
-- MySQL 8.x / MariaDB 10.x
--
-- Upgrades the schema of V1__ph_oton_baseline.sql plus V2 and V3
-- (ph-oton 10.5.0) to ph-oton 10.10.0.
--
-- 'secusersetting' is written by UserSettingsManagerJDBC. Every setting is a
-- separate row, so a single setting can be changed without touching the
-- others. The primary key starts with 'userid', so it also serves the lookup
-- of all settings of one user.
--
-- 'settingvalue' is nullable, because Oracle stores an empty string as NULL.
-- The manager itself never writes NULL - it deletes the row instead.
--
-- An installation whose schema already exists but was never managed by Flyway
-- should run 'flyway baseline -baselineVersion=3' first, so that only V4 is
-- applied to it.
--

CREATE TABLE secusersetting (
  userid         VARCHAR(45) NOT NULL,                                   -- IUser.USER_ID_MAX_LENGTH
  settingkey     VARCHAR(255) NOT NULL,                                  -- IUserSettingsManager.SETTING_KEY_MAX_LENGTH
  settingvalue   LONGTEXT,
  lastmoddt      DATETIME(6),
  lastmoduserid  VARCHAR(45),
  CONSTRAINT pk_secusersetting PRIMARY KEY (userid, settingkey)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
