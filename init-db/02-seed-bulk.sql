-- ============================================================================
-- UniEvent Data Seeder & 2 GB Bulk Generator
-- Южный федеральный университет (ЮФУ) | ИВТиПТ
-- ============================================================================

-- 1. Базовые справочные данные
INSERT INTO event_categories (code, name, description) VALUES
('TECH_CONF', 'Научно-технические конференции', 'Конференции по ИТ, искусственному интеллекту и кибербезопасности'),
('HACKATHON', 'Хакатоны и олимпиады', 'Командные соревнования по разработке ПО и решению кейсов'),
('WORKSHOP', 'Мастер-классы и воркшопы', 'Практические занятия от ведущих инженеров и компаний-партнеров'),
('CAREER_DAY', 'Дни карьеры и ярмарки вакансий', 'Встречи со стажерами и работодателями ведущих ИТ-компаний'),
('ACADEMIC', 'Академические лекции и семинары', 'Открытые лекции профессоров и ученых ЮФУ'),
('SPORTS', 'Университетский спорт', 'Турниры по киберспорту, шахматам и настольному теннису')
ON CONFLICT (code) DO NOTHING;

INSERT INTO venues (name, address, capacity, contact_phone) VALUES
('Главный актовый зал ЮФУ', 'г. Ростов-на-Дону, ул. Большая Садовая, 105/42', 650, '+7 (863) 218-40-00'),
('Точка кипения ИВТиПТ ЮФУ', 'г. Ростов-на-Дону, ул. Мильчакова, 10', 180, '+7 (863) 297-51-11'),
('Коворкинг-центр «Инноватор»', 'г. Таганрог, пер. Некрасовский, 44', 120, '+7 (8634) 37-16-00'),
('Мультимедийный лекторий 204', 'г. Ростов-на-Дону, ул. Зорге, 21', 90, '+7 (863) 222-33-44'),
('Лаборатория сетевых технологий ИВТиПТ', 'г. Ростов-на-Дону, ул. Мильчакова, 8а', 50, '+7 (863) 297-52-22')
ON CONFLICT DO NOTHING;

INSERT INTO organizers (name, email, phone, department) VALUES
('Кафедра прикладной информатики и инноватики', 'piii@sfedu.ru', '+7 (863) 297-50-50', 'ИВТиПТ ЮФУ'),
('Студенческий совет ИВТиПТ', 'studsovet_ivtipt@sfedu.ru', '+7 (863) 297-50-51', 'ИВТиПТ ЮФУ'),
('Центр карьеры ЮФУ', 'career@sfedu.ru', '+7 (863) 218-40-15', 'Департамент развития карьеры ЮФУ'),
('ИТ-лаборатория высоконагруженных систем', 'highload_lab@sfedu.ru', '+7 (863) 297-50-55', 'Институт математики, механики и компьютерных наук')
ON CONFLICT (email) DO NOTHING;

-- Базовые мероприятия для штатной работы системы
INSERT INTO events (title, description, location, start_time, end_time, max_seats, booked_seats, status, category_id, venue_id, organizer_id) VALUES
('SFEDU HighLoad & Architecture Day 2026', 'Ежегодная конференция по распределенным системам, микросервисам и HighLoad архитектуре.', 'Точка кипения ИВТиПТ ЮФУ', NOW() + INTERVAL '7 days', NOW() + INTERVAL '7 days 8 hours', 200, 0, 'ACTIVE', 1, 2, 1),
('Хакатон ИВТиПТ: Код в облаке 2026', '48-часовой студенческий хакатон по разработке распределенных отказоустойчивых сервисов на Java и Python.', 'Главный актовый зал ЮФУ', NOW() + INTERVAL '14 days', NOW() + INTERVAL '16 days', 350, 0, 'ACTIVE', 2, 1, 2),
('Воркшоп: Проектирование gRPC и Saga паттернов', 'Практический воркшоп по межсервисному gRPC взаимодействию и паттерну Saga Outbox.', 'Лаборатория сетевых технологий ИВТиПТ', NOW() + INTERVAL '3 days', NOW() + INTERVAL '3 days 4 hours', 50, 0, 'ACTIVE', 3, 5, 4)
ON CONFLICT DO NOTHING;

-- Типы билетов для базовых мероприятий
INSERT INTO ticket_types (event_id, name, price, quota, booked_count)
SELECT e.id, 'STANDARD', 0.00, e.max_seats, 0
FROM events e
ON CONFLICT DO NOTHING;

-- ============================================================================
-- Хранимая процедура генерации реалистичного датасета любого масштаба (до 2+ ГБ)
-- ============================================================================
CREATE OR REPLACE FUNCTION seed_unievents_dataset(scale_mode VARCHAR DEFAULT 'quick')
RETURNS TABLE (table_name TEXT, row_count BIGINT, total_bytes_pretty TEXT) AS $$
DECLARE
    num_attendees INT;
    num_events INT;
    num_registrations INT;
    num_notifications INT;
    num_audit INT;
BEGIN
    IF scale_mode = 'full_2gb' THEN
        -- Режим полной нагрузки: генерация ~2-2.5 ГБ данных в PostgreSQL для стресс-тестирования
        num_attendees     := 300000;
        num_events        := 2000;
        num_registrations := 800000;
        num_notifications := 1200000;
        num_audit         := 2500000;
    ELSIF scale_mode = 'medium' THEN
        -- Средний объем для стресс-тестирования (~250 МБ)
        num_attendees     := 50000;
        num_events        := 300;
        num_registrations := 100000;
        num_notifications := 150000;
        num_audit         := 300000;
    ELSE
        -- Быстрый базовый объем (~15 МБ, мгновенно)
        num_attendees     := 5000;
        num_events        := 50;
        num_registrations := 8000;
        num_notifications := 12000;
        num_audit         := 25000;
    END IF;

    RAISE NOTICE 'Запуск генерации данных: режим=%, аудит=%, уведомления=%, регистрации=%',
        scale_mode, num_audit, num_notifications, num_registrations;

    TRUNCATE TABLE outbox_events, audit_logs, notifications, tickets, registrations, ticket_types, events, attendees RESTART IDENTITY CASCADE;

    INSERT INTO events (title, description, location, start_time, end_time, max_seats, booked_seats, status, category_id, venue_id, organizer_id) VALUES
    ('SFEDU HighLoad & Architecture Day 2026', 'Ежегодная конференция по распределенным системам, микросервисам и HighLoad архитектуре.', 'Точка кипения ИВТиПТ ЮФУ', NOW() + INTERVAL '7 days', NOW() + INTERVAL '7 days 8 hours', 500, 0, 'ACTIVE', 1, 2, 1),
    ('Хакатон ИВТиПТ: Код в облаке 2026', '48-часовой студенческий хакатон по разработке распределенных отказоустойчивых сервисов на Java и Python.', 'Главный актовый зал ЮФУ', NOW() + INTERVAL '14 days', NOW() + INTERVAL '16 days', 500, 0, 'ACTIVE', 2, 1, 2),
    ('Воркшоп: Проектирование gRPC и Saga паттернов', 'Практический воркшоп по межсервисному gRPC взаимодействию и паттерну Saga Outbox.', 'Лаборатория сетевых технологий ИВТиПТ', NOW() + INTERVAL '3 days', NOW() + INTERVAL '3 days 4 hours', 500, 0, 'ACTIVE', 3, 5, 4);

    INSERT INTO ticket_types (event_id, name, price, quota, booked_count)
    SELECT e.id, 'STANDARD', 0.00, e.max_seats, 0
    FROM events e;

    -- 1. Генерация студентов (attendees)
    INSERT INTO attendees (full_name, email, student_id, faculty, phone, created_at)
    SELECT
        'Студент ' || i || ' ИВТиПТ',
        'student_' || i || '@sfedu.ru',
        'STUD-2026-' || LPAD(i::text, 7, '0'),
        (ARRAY['ИВТиПТ', 'ИММиКН', 'Физфак', 'Химфак', 'Инжтех'])[1 + (i % 5)],
        '+7-9' || LPAD((700000000 + (i % 99999999))::text, 9, '0'),
        NOW() - (i || ' minutes')::interval
    FROM generate_series(1, num_attendees) AS i;

    -- 2. Генерация мероприятий (events)
    INSERT INTO events (title, description, location, start_time, end_time, max_seats, booked_seats, status, category_id, venue_id, organizer_id, created_at)
    SELECT
        'Университетское мероприятие №' || i || ': Информационные технологии ' || (2026 + (i % 3)),
        'Подробное описание научного семинара, проектного тренинга и архитектурного практикума кафедры №' || (1 + (i % 10)) || '. Обсуждаются вопросы Clean Architecture, gRPC протокола, горизонтального масштабирования и отказоустойчивости систем.',
        'Аудитория ' || (100 + (i % 400)),
        NOW() + ((i % 60) || ' days')::interval,
        NOW() + ((i % 60) || ' days')::interval + '4 hours'::interval,
        50 + (i % 450),
        0,
        'ACTIVE',
        1 + (i % 6),
        1 + (i % 5),
        1 + (i % 4),
        NOW() - ((i % 100) || ' hours')::interval
    FROM generate_series(1, num_events) AS i;

    -- 3. Генерация категорий билетов (ticket_types)
    INSERT INTO ticket_types (event_id, name, price, quota, booked_count)
    SELECT
        e.id,
        tt.name,
        CASE WHEN tt.name = 'VIP' THEN 500.00 ELSE 0.00 END,
        e.max_seats / 2,
        0
    FROM events e
    CROSS JOIN (VALUES ('STANDARD'), ('VIP')) AS tt(name)
    WHERE e.id > 3;

    -- 4. Генерация регистраций (registrations)
    INSERT INTO registrations (event_id, attendee_id, student_name, student_email, status, ticket_number, idempotency_key, registered_at)
    SELECT
        4 + (i % num_events),
        1 + (i % num_attendees),
        'Студент ' || (1 + (i % num_attendees)),
        'student_' || (1 + (i % num_attendees)) || '@sfedu.ru',
        (ARRAY['CONFIRMED', 'CONFIRMED', 'CONFIRMED', 'CANCELLED'])[1 + (i % 4)],
        'TICK-SFEDU-' || LPAD(i::text, 9, '0'),
        'idemp-key-bulk-' || LPAD(i::text, 10, '0'),
        NOW() - ((i % 20000) || ' minutes')::interval
    FROM generate_series(1, num_registrations) AS i;

    -- 5. Генерация выданных билетов (tickets)
    INSERT INTO tickets (registration_id, ticket_code, status, qr_payload, issued_at)
    SELECT
        i,
        'QR-CODE-HASH-' || md5(i::text || 'unievents-salt-2026'),
        'ACTIVE',
        'https://events.sfedu.ru/verify?ticket=' || md5(i::text),
        NOW() - ((i % 15000) || ' minutes')::interval
    FROM generate_series(1, LEAST(num_registrations, 500000)) AS i;

    -- 6. Генерация уведомлений (notifications)
    INSERT INTO notifications (recipient_email, type, subject, payload, status, created_at, sent_at)
    SELECT
        'student_' || (1 + (i % num_attendees)) || '@sfedu.ru',
        (ARRAY['REGISTRATION_CONFIRMATION', 'TICKET_ISSUED', 'REMINDER_24H', 'EVENT_UPDATE'])[1 + (i % 4)],
        'Уведомление о мероприятии UniEvent ЮФУ #' || i,
        'Уважаемый участник! Ваша заявка успешно обработана. Ваш персональный электронный билет доступен в личном кабинете студента ЮФУ. Пожалуйста, предъявите QR-код на пункте контроля входа в день проведения мероприятия. Дата генерации транзакции: ' || NOW() || '. Системный идентификатор пакета: ' || md5(i::text),
        (ARRAY['SENT', 'SENT', 'SENT', 'DEGRADED'])[1 + (i % 4)],
        NOW() - ((i % 10000) || ' minutes')::interval,
        NOW() - ((i % 10000) || ' minutes')::interval + '2 seconds'::interval
    FROM generate_series(1, num_notifications) AS i;

    -- 7. Генерация журнала аудита (audit_logs) — ключевой поставщик объема данных
    INSERT INTO audit_logs (entity_name, entity_id, action, performed_by, details, created_at)
    SELECT
        (ARRAY['REGISTRATION', 'EVENT', 'TICKET', 'NOTIFICATION', 'USER_PROFILE'])[1 + (i % 5)],
        (1 + (i % 1000000)),
        (ARRAY['CREATE', 'UPDATE', 'VALIDATE_IDEMPOTENCY', 'STATE_TRANSITION', 'DISPATCH_MESSAGE', 'RESERVE_SEATS'])[1 + (i % 6)],
        'SYSTEM_WORKER_' || (1 + (i % 8)),
        'Транзакционный лог события системы UniEvent ЮФУ: итерация=' || i || 
        ', correlation_id=' || md5(i::text || 'correlation') || 
        ', trace_id=00-4bf92f3577b34da6a3ce929d0e0e4736-' || LPAD(to_hex(i), 16, '0') || '-01' ||
        ', metadata={"client_ip":"192.168.1.' || (1 + (i % 250)) || '", "protocol":"HTTP/2-gRPC", "execution_time_ms":' || (1 + (i % 45)) || 
        ', "jvm_memory_used_mb":284, "thread_pool":"catalina-exec-' || (1 + (i % 64)) || '", "db_statement_hash":"' || md5('sql-statement-' || i) || '"}',
        NOW() - ((i % 30000) || ' seconds')::interval
    FROM generate_series(1, num_audit) AS i;

    -- Обновляем счетчик занятых мест в мероприятиях
    UPDATE events e
    SET booked_seats = LEAST(e.max_seats, (
        SELECT COUNT(*) FROM registrations r WHERE r.event_id = e.id AND r.status = 'CONFIRMED'
    ));

    RETURN QUERY
    SELECT
        relname::TEXT,
        n_live_tup::BIGINT,
        pg_size_pretty(pg_total_relation_size(relid))::TEXT
    FROM pg_stat_user_tables
    ORDER BY pg_total_relation_size(relid) DESC;
END;
$$ LANGUAGE plpgsql;

-- Процедура-обертка для вызова через CALL seed_unievents_dataset_proc('full_2gb');
CREATE OR REPLACE PROCEDURE seed_unievents_dataset_proc(scale_mode VARCHAR DEFAULT 'quick')
LANGUAGE plpgsql AS $$
BEGIN
    PERFORM seed_unievents_dataset(scale_mode);
END;
$$;

-- По умолчанию при старте базы генерируем базовый стартовый объем
SELECT * FROM seed_unievents_dataset('quick');
