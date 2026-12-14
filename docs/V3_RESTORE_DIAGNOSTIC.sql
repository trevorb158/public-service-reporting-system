-- Read-only comparison of the original schema and the V3 restore-check copy.
-- Run from the repository root with:
--   sudo mysql < docs/V3_RESTORE_DIAGNOSTIC.sql
-- This prints table counts, schema differences, and table checksums only.
-- It does not print application row values or modify either database.

SET SESSION group_concat_max_len = 32768;

SELECT 'SERVER' AS section, VERSION() AS mysql_version,
       @@hostname AS server_host, @@port AS server_port,
       @@time_zone AS session_timezone, @@system_time_zone AS system_timezone;

SELECT 'DATABASE' AS section, schema_name
FROM information_schema.schemata
WHERE schema_name IN ('public_service_reporting', 'public_service_reporting_restore_check')
ORDER BY schema_name;

SELECT 'TABLE_DIFF_CHECK' AS section,
       'No following difference rows means table names, engines and collations match.' AS guidance;

SELECT 'TABLE_DIFF' AS section, CONCAT('source-only or different: ', s.table_name) AS difference
FROM information_schema.tables s
LEFT JOIN information_schema.tables r
  ON r.table_schema = 'public_service_reporting_restore_check'
 AND r.table_name = s.table_name
WHERE s.table_schema = 'public_service_reporting'
  AND (r.table_name IS NULL OR NOT (s.engine <=> r.engine)
    OR NOT (s.table_collation <=> r.table_collation))
UNION ALL
SELECT 'TABLE_DIFF', CONCAT('copy-only: ', r.table_name)
FROM information_schema.tables r
LEFT JOIN information_schema.tables s
  ON s.table_schema = 'public_service_reporting'
 AND s.table_name = r.table_name
WHERE r.table_schema = 'public_service_reporting_restore_check'
  AND s.table_name IS NULL
ORDER BY section, difference;

-- Exact row counts; no report or account values are selected.
SELECT 'ROW_COUNT' AS section, 'public_service_reporting' AS schema_name,
       'resident' AS table_name, COUNT(*) AS row_count
FROM public_service_reporting.resident
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting', 'authority', COUNT(*)
FROM public_service_reporting.authority
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting', 'authority_staff', COUNT(*)
FROM public_service_reporting.authority_staff
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting', 'report', COUNT(*)
FROM public_service_reporting.report
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting', 'report_status_history', COUNT(*)
FROM public_service_reporting.report_status_history
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting', 'flyway_schema_history', COUNT(*)
FROM public_service_reporting.flyway_schema_history
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting_restore_check', 'resident', COUNT(*)
FROM public_service_reporting_restore_check.resident
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting_restore_check', 'authority', COUNT(*)
FROM public_service_reporting_restore_check.authority
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting_restore_check', 'authority_staff', COUNT(*)
FROM public_service_reporting_restore_check.authority_staff
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting_restore_check', 'report', COUNT(*)
FROM public_service_reporting_restore_check.report
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting_restore_check', 'report_status_history', COUNT(*)
FROM public_service_reporting_restore_check.report_status_history
UNION ALL SELECT 'ROW_COUNT', 'public_service_reporting_restore_check', 'flyway_schema_history', COUNT(*)
FROM public_service_reporting_restore_check.flyway_schema_history;

-- Print only differences. An empty result after the COLUMN_DIFF label means
-- the two schemas have matching column definitions for their shared tables.
SELECT 'COLUMN_DIFF_CHECK' AS section,
       'No following difference rows means column definitions match.' AS guidance;

SELECT 'COLUMN_DIFF' AS section, CONCAT('source-only or different: ', s.table_name, '.', s.column_name) AS difference
FROM information_schema.columns s
LEFT JOIN information_schema.columns r
  ON r.table_schema = 'public_service_reporting_restore_check'
 AND r.table_name = s.table_name AND r.column_name = s.column_name
WHERE s.table_schema = 'public_service_reporting'
  AND (r.column_name IS NULL
    OR NOT (s.ordinal_position <=> r.ordinal_position)
    OR NOT (s.column_type <=> r.column_type)
    OR NOT (s.is_nullable <=> r.is_nullable)
    OR NOT (s.column_default <=> r.column_default)
    OR NOT (s.extra <=> r.extra)
    OR NOT (s.character_set_name <=> r.character_set_name)
    OR NOT (s.collation_name <=> r.collation_name))
UNION ALL
SELECT 'COLUMN_DIFF', CONCAT('copy-only: ', r.table_name, '.', r.column_name)
FROM information_schema.columns r
LEFT JOIN information_schema.columns s
  ON s.table_schema = 'public_service_reporting'
 AND s.table_name = r.table_name AND s.column_name = r.column_name
WHERE r.table_schema = 'public_service_reporting_restore_check'
  AND s.column_name IS NULL
ORDER BY section, difference;

-- Compare index definitions, including unique indexes and their column order.
SELECT 'INDEX_DIFF_CHECK' AS section,
       'No following difference rows means index definitions match.' AS guidance;

WITH source_indexes AS (
  SELECT table_name, index_name,
         GROUP_CONCAT(CONCAT_WS('|', seq_in_index, COALESCE(column_name, '#NULL'),
           COALESCE(expression, '#NULL'), COALESCE(collation, '#NULL'),
           COALESCE(sub_part, '#NULL'), non_unique, index_type, is_visible)
           ORDER BY seq_in_index SEPARATOR ';') AS definition
  FROM information_schema.statistics
  WHERE table_schema = 'public_service_reporting'
  GROUP BY table_name, index_name
), copy_indexes AS (
  SELECT table_name, index_name,
         GROUP_CONCAT(CONCAT_WS('|', seq_in_index, COALESCE(column_name, '#NULL'),
           COALESCE(expression, '#NULL'), COALESCE(collation, '#NULL'),
           COALESCE(sub_part, '#NULL'), non_unique, index_type, is_visible)
           ORDER BY seq_in_index SEPARATOR ';') AS definition
  FROM information_schema.statistics
  WHERE table_schema = 'public_service_reporting_restore_check'
  GROUP BY table_name, index_name
)
SELECT 'INDEX_DIFF' AS section, CONCAT('source-only or different: ', s.table_name, '.', s.index_name) AS difference
FROM source_indexes s
LEFT JOIN copy_indexes r ON r.table_name = s.table_name AND r.index_name = s.index_name
WHERE r.index_name IS NULL OR NOT (s.definition <=> r.definition)
UNION ALL
SELECT 'INDEX_DIFF', CONCAT('copy-only: ', r.table_name, '.', r.index_name)
FROM copy_indexes r
LEFT JOIN source_indexes s ON s.table_name = r.table_name AND s.index_name = r.index_name
WHERE s.index_name IS NULL
ORDER BY section, difference;

-- Compare foreign-key definitions while ignoring the expected schema-name change.
SELECT 'FOREIGN_KEY_DIFF_CHECK' AS section,
       'No following difference rows means foreign-key definitions match.' AS guidance;

WITH source_fks AS (
  SELECT k.table_name, k.constraint_name,
         GROUP_CONCAT(CONCAT_WS('|', k.ordinal_position, k.column_name,
           k.referenced_table_name, k.referenced_column_name,
           rc.update_rule, rc.delete_rule)
           ORDER BY k.ordinal_position SEPARATOR ';') AS definition
  FROM information_schema.key_column_usage k
  JOIN information_schema.referential_constraints rc
    ON rc.constraint_schema = k.constraint_schema
   AND rc.constraint_name = k.constraint_name
   AND rc.table_name = k.table_name
  WHERE k.constraint_schema = 'public_service_reporting'
    AND k.referenced_table_name IS NOT NULL
  GROUP BY k.table_name, k.constraint_name
), copy_fks AS (
  SELECT k.table_name, k.constraint_name,
         GROUP_CONCAT(CONCAT_WS('|', k.ordinal_position, k.column_name,
           k.referenced_table_name, k.referenced_column_name,
           rc.update_rule, rc.delete_rule)
           ORDER BY k.ordinal_position SEPARATOR ';') AS definition
  FROM information_schema.key_column_usage k
  JOIN information_schema.referential_constraints rc
    ON rc.constraint_schema = k.constraint_schema
   AND rc.constraint_name = k.constraint_name
   AND rc.table_name = k.table_name
  WHERE k.constraint_schema = 'public_service_reporting_restore_check'
    AND k.referenced_table_name IS NOT NULL
  GROUP BY k.table_name, k.constraint_name
)
SELECT 'FOREIGN_KEY_DIFF' AS section, CONCAT('source-only or different: ', s.table_name, '.', s.constraint_name) AS difference
FROM source_fks s
LEFT JOIN copy_fks r ON r.table_name = s.table_name AND r.constraint_name = s.constraint_name
WHERE r.constraint_name IS NULL OR NOT (s.definition <=> r.definition)
UNION ALL
SELECT 'FOREIGN_KEY_DIFF', CONCAT('copy-only: ', r.table_name, '.', r.constraint_name)
FROM copy_fks r
LEFT JOIN source_fks s ON s.table_name = r.table_name AND s.constraint_name = r.constraint_name
WHERE s.constraint_name IS NULL
ORDER BY section, difference;

-- MySQL table checksums permit a quick content comparison without printing rows.
CHECKSUM TABLE
  public_service_reporting.authority,
  public_service_reporting.authority_staff,
  public_service_reporting.flyway_schema_history,
  public_service_reporting.report,
  public_service_reporting.report_status_history,
  public_service_reporting.resident;

CHECKSUM TABLE
  public_service_reporting_restore_check.authority,
  public_service_reporting_restore_check.authority_staff,
  public_service_reporting_restore_check.flyway_schema_history,
  public_service_reporting_restore_check.report,
  public_service_reporting_restore_check.report_status_history,
  public_service_reporting_restore_check.resident;
