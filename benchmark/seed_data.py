#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
UniEvent Bulk Data Generator & Database Sizer
Проект: UniEvent | Модуль: benchmark

Скрипт запускает генерацию реалистичного объема данных (до 2 ГБ)
в отдельном контейнере PostgreSQL для проведения бенчмарков.
"""

import sys
import argparse
import subprocess
import time

def run_sql_command(sql, container="unievent-postgres", user="postgres", db="unievent_db"):
    cmd = [
        "docker", "exec", "-i", container,
        "psql", "-U", user, "-d", db, "-c", sql
    ]
    try:
        res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", check=True)
        return res.stdout
    except FileNotFoundError:
        cmd_direct = ["psql", "-U", user, "-d", db, "-c", sql]
        res = subprocess.run(cmd_direct, capture_output=True, text=True, encoding="utf-8", errors="replace", check=True)
        return res.stdout
    except subprocess.CalledProcessError as e:
        print(f"[ERROR] Ошибка выполнения SQL: {e.stderr}", file=sys.stderr)
        return None

def check_db_size():
    sql = """
    SELECT
        current_database() AS db_name,
        pg_size_pretty(pg_database_size(current_database())) AS total_size;
    
    SELECT
        c.relname AS table_name,
        c.reltuples::BIGINT AS approx_rows,
        pg_size_pretty(pg_total_relation_size(c.oid)) AS total_size
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public' AND c.relkind = 'r'
    ORDER BY pg_total_relation_size(c.oid) DESC;
    """
    output = run_sql_command(sql)
    if output:
        print("\n" + "="*70)
        print(" ТЕКУЩИЙ ОБЪЕМ БАЗЫ ДАННЫХ UNIEVENT (10 ТАБЛИЦ):")
        print("="*70)
        print(output)
        print("="*70 + "\n")

def seed_data(mode="full_2gb"):
    print(f"[*] Запуск генерации данных в режиме '{mode}'...")
    print("    - 'quick'    : ~10,000 записей (~15 МБ, быстрый старт)")
    print("    - 'medium'   : ~250,000 записей (~250 МБ)")
    print("    - 'full_2gb' : ~3,500,000 записей (~2.0 - 2.3 ГБ для нагрузочного тестирования)\n")
    
    t0 = time.time()
    sql = f"SELECT * FROM seed_unievents_dataset('{mode}');"
    output = run_sql_command(sql)
    duration = time.time() - t0
    
    if output:
        print(f"[OK] Генерация успешно завершена за {duration:.2f} сек!")
        check_db_size()
    else:
        print("[!] Не удалось выполнить генерацию через Docker. Убедитесь, что контейнер 'unievent-postgres' запущен:")
        print("    docker-compose up -d postgres")

def main():
    parser = argparse.ArgumentParser(description="UniEvent 2GB Data Seeder")
    parser.add_argument("--mode", choices=["quick", "medium", "full_2gb"], default="full_2gb",
                        help="Режим генерации данных (по умолчанию: full_2gb)")
    parser.add_argument("--check-only", action="store_true",
                        help="Только вывести текущий размер БД и 10 таблиц")
    args = parser.parse_args()

    if args.check_only:
        check_db_size()
    else:
        seed_data(args.mode)

if __name__ == "__main__":
    main()
