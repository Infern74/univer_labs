#!/usr/bin/env python3
"""
Генератор нагрузки для тестирования сценариев S1, S2, S3.
Реализует стандартные сценарии нагрузки:
  S1: 100% чтение (GET /api/v1/events, GET /api/v1/events/{id})
  S2: 100% запись (POST /api/v1/registrations с генерацией Idempotency-Key)
  S3: Смешанный сценарий (80% чтение / 20% запись)

Измеряет и вычисляет:
  - Latency: p50, p95, p99 (мс)
  - Throughput: RPS (запросов в секунду)
  - Error rate: процент ошибок
  - Выгрузка результатов в CSV
"""

import sys
import time
import uuid
import random
import argparse
import statistics
import urllib.request
import urllib.error
import json
import csv
from concurrent.futures import ThreadPoolExecutor

BASE_URL = "http://localhost:8080"

def make_request(method, endpoint, data=None, headers=None, timeout=5.0):
    url = f"{BASE_URL}{endpoint}"
    req_headers = {"Content-Type": "application/json"}
    if headers:
        req_headers.update(headers)
    
    encoded_data = json.dumps(data).encode("utf-8") if data else None
    req = urllib.request.Request(url, data=encoded_data, headers=req_headers, method=method)
    
    start_time = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            elapsed = (time.perf_counter() - start_time) * 1000.0  # ms
            return True, resp.getcode(), elapsed
    except urllib.error.HTTPError as e:
        elapsed = (time.perf_counter() - start_time) * 1000.0
        # 201, 200, 409 (duplicate) считаем обработанными, 5xx - ошибки
        success = e.code < 500
        return success, e.code, elapsed
    except Exception as e:
        elapsed = (time.perf_counter() - start_time) * 1000.0
        return False, 0, elapsed

def run_s1_read():
    """Сценарий S1: Чтение 100%"""
    if random.random() < 0.5:
        return make_request("GET", "/api/v1/events")
    else:
        event_id = random.choice([1, 2, 3])
        return make_request("GET", f"/api/v1/events/{event_id}")

def run_s2_write():
    """Сценарий S2: Запись 100%"""
    event_id = random.choice([1, 2, 3])
    student_num = random.randint(1000, 9_999_999)
    payload = {
        "eventId": event_id,
        "studentName": f"Студент {student_num}",
        "studentEmail": f"student_{student_num}_{int(time.time()*1000)}@university.edu"
    }
    idempotency_key = f"key-{uuid.uuid4()}"
    return make_request("POST", "/api/v1/registrations", data=payload, headers={"Idempotency-Key": idempotency_key})

def run_s3_mixed():
    """Сценарий S3: 80% чтение / 20% запись"""
    if random.random() < 0.8:
        return run_s1_read()
    else:
        return run_s2_write()

def execute_scenario(scenario_code, scenario_func, duration_sec=10, concurrency=5):
    print(f"\n Запуск сценария {scenario_code} (потоков: {concurrency}, длительность: {duration_sec}с)...")
    
    # Прогрев (warmup) 2 секунды - отбрасывается согласно правилам честного замера
    print("  -> Прогрев (warmup) 2 сек...")
    warmup_end = time.time() + 2
    while time.time() < warmup_end:
        scenario_func()
    
    print("  -> Основной замер...")
    latencies = []
    statuses = []
    successes = 0
    failures = 0
    
    start_time = time.time()
    end_time = start_time + duration_sec
    
    with ThreadPoolExecutor(max_workers=concurrency) as executor:
        while time.time() < end_time:
            futures = [executor.submit(scenario_func) for _ in range(concurrency)]
            for fut in futures:
                ok, code, lat = fut.result()
                latencies.append(lat)
                statuses.append(code)
                if ok:
                    successes += 1
                else:
                    failures += 1
    
    total_time = time.time() - start_time
    total_requests = len(latencies)
    rps = total_requests / total_time if total_time > 0 else 0
    err_rate = (failures / total_requests * 100.0) if total_requests > 0 else 0
    
    latencies.sort()
    p50 = statistics.median(latencies) if latencies else 0
    p95 = latencies[int(len(latencies) * 0.95)] if latencies else 0
    p99 = latencies[int(len(latencies) * 0.99)] if latencies else 0
    
    print(f" Результаты {scenario_code}:")
    print(f"  Запросов: {total_requests} | RPS: {rps:.2f} | Ошибок: {err_rate:.2f}%")
    print(f"  Latency (мс): p50 = {p50:.2f} ms | p95 = {p95:.2f} ms | p99 = {p99:.2f} ms")
    
    return {
        "scenario": scenario_code,
        "concurrency": concurrency,
        "duration_sec": duration_sec,
        "total_requests": total_requests,
        "rps": round(rps, 2),
        "error_rate_pct": round(err_rate, 2),
        "latency_p50_ms": round(p50, 2),
        "latency_p95_ms": round(p95, 2),
        "latency_p99_ms": round(p99, 2)
    }

def main():
    parser = argparse.ArgumentParser(description="Load generator for TKRP labs")
    parser.add_argument("--url", default="http://localhost:8080", help="Event service base URL")
    parser.add_argument("--output", default="benchmark/results.csv", help="CSV output file")
    parser.add_argument("--duration", type=int, default=10, help="Duration per scenario in seconds")
    parser.add_argument("--concurrency", type=int, default=10, help="Concurrent client threads")
    args = parser.parse_args()
    
    global BASE_URL
    BASE_URL = args.url
    
    print(f"==================================================")
    print(f" UniEvent - Генератор нагрузки ТКРПС")
    print(f" Целевой хост: {BASE_URL}")
    print(f"==================================================")
    
    results = []
    scenarios = [
        ("S1_Read_100", run_s1_read),
        ("S2_Write_100", run_s2_write),
        ("S3_Mixed_80_20", run_s3_mixed)
    ]
    
    for code, fn in scenarios:
        res = execute_scenario(code, fn, duration_sec=args.duration, concurrency=args.concurrency)
        results.append(res)
    
    # Запись в CSV
    with open(args.output, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=results[0].keys())
        writer.writeheader()
        writer.writerows(results)
    
    print(f"\n Данные сохранены в файл: {args.output}")

if __name__ == "__main__":
    main()
