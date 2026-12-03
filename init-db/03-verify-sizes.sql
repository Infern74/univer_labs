-- ============================================================================
-- Запрос для верификации объемов базы данных и мониторинга емкости:
-- 1) Общий объем базы данных UniEvent (в ГБ / МБ)
-- 2) 10 таблиц с количеством строк и занимаемым дисковым пространством
-- ============================================================================

SELECT
    current_database() AS database_name,
    pg_size_pretty(pg_database_size(current_database())) AS total_db_size;

SELECT
    c.relname AS table_name,
    c.reltuples::BIGINT AS estimated_rows,
    pg_size_pretty(pg_table_size(c.oid)) AS data_size,
    pg_size_pretty(pg_indexes_size(c.oid)) AS index_size,
    pg_size_pretty(pg_total_relation_size(c.oid)) AS total_size
FROM pg_class c
JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'public' AND c.relkind = 'r'
ORDER BY pg_total_relation_size(c.oid) DESC;
