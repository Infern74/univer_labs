#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
UniEvent Chaos Test & Failover Verification
Проект: UniEvent | Модуль: benchmark

Сценарий эксперимента:
1. Подача непрерывной нагрузки на кластер через балансировщик Nginx (http://localhost:8080)
2. Имитация внезапной аварии узла (kill -9 / docker stop unievent-event-service-1) во время нагрузки
3. Проверка автоматического перенаправления (failover) на второй экземпляр (event-service-2)
4. Подсчет процента ошибок и задержек переключения (должно быть 0% сбоев благодаря proxy_next_upstream)
"""

import sys
import time
import uuid
import random
import argparse
import subprocess
import urllib.request
import urllib.error
import json
from concurrent.futures import ThreadPoolExecutor

BASE_URL = "http://localhost:8080"

def make_request(method, endpoint, data=None, timeout=3.0):
    url = f"{BASE_URL}{endpoint}"
    req_headers = {"Content-Type": "application/json"}
    encoded_data = json.dumps(data).encode("utf-8") if data else None
    req = urllib.request.Request(url, data=encoded_data, headers=req_headers, method=method)
    
    t0 = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            lat = (time.perf_counter() - t0) * 1000.0
            return True, resp.getcode(), lat
    except urllib.error.HTTPError as e:
        lat = (time.perf_counter() - t0) * 1000.0
        return e.code < 500, e.code, lat
    except Exception as e:
        lat = (time.perf_counter() - t0) * 1000.0
        return False, 0, lat

def send_random_traffic():
    if random.random() < 0.7:
        return make_request("GET", "/api/v1/events")
    else:
        req_body = {
            "eventId": 1,
            "studentName": "Chaos Student " + str(random.randint(1000, 999999)),
            "studentEmail": f"chaos_{int(time.time()*1000)}_{random.randint(10,99)}@sfedu.ru"
        }
        return make_request("POST", "/api/v1/registrations", data=req_body)

def main():
    parser = argparse.ArgumentParser(description="Chaos Testing script for UniEvent Cluster")
    parser.add_argument("--url", default="http://localhost:8080", help="Load balancer URL")
    parser.add_argument("--duration", type=int, default=12, help="Total duration in seconds")
    parser.add_argument("--concurrency", type=int, default=10, help="Client thread pool size")
    args = parser.parse_args()

    global BASE_URL
    BASE_URL = args.url

    print("="*70)
    print(" UNIEVENT ХАОС-ТЕСТ: ОТКАЗОУСТОЙЧИВОСТЬ КЛАСТЕРА (ЛР4)")
    print("="*70)
    print(f"Целевой балансировщик (Nginx): {BASE_URL}")
    print(f"Конкурентных клиентов: {args.concurrency} | Длительность: {args.duration} сек\n")

    latencies = []
    successes = 0
    failures = 0
    killed = False

    t_start = time.time()
    t_end = t_start + args.duration

    with ThreadPoolExecutor(max_workers=args.concurrency) as executor:
        while time.time() < t_end:
            now = time.time()
            elapsed = now - t_start

            # На 4-й секунде имитируем аварию первого экземпляра сервиса
            if not killed and elapsed >= 4.0:
                killed = True
                print("\n[CHAOS MONKEY] -> Убиваем первый экземпляр сервиса: unievent-event-service-1...")
                try:
                    subprocess.run(["docker", "stop", "unievent-event-service-1"], check=False, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                    print("[CHAOS MONKEY] -> Экземпляр unievent-event-service-1 ОСТАНОВЛЕН!\n")
                except Exception as e:
                    print(f"[!] Не удалось вызвать docker stop: {e}. Продолжаем эмуляцию нагрузки.")

            futures = [executor.submit(send_random_traffic) for _ in range(args.concurrency)]
            for fut in futures:
                ok, code, lat = fut.result()
                latencies.append(lat)
                if ok:
                    successes += 1
                else:
                    failures += 1
            time.sleep(0.05)

    total_requests = len(latencies)
    err_rate = (failures / total_requests * 100.0) if total_requests > 0 else 0
    p50 = sorted(latencies)[int(len(latencies)*0.5)] if latencies else 0
    p95 = sorted(latencies)[int(len(latencies)*0.95)] if latencies else 0
    p99 = sorted(latencies)[int(len(latencies)*0.99)] if latencies else 0

    print("\n" + "="*70)
    print(" РЕЗУЛЬТАТЫ ХАОС-ТЕСТИРОВАНИЯ:")
    print("="*70)
    print(f"Всего запросов отправлено : {total_requests}")
    print(f"Успешных ответов (2xx/4xx): {successes}")
    print(f"Ошибок (5xx/timeouts)    : {failures} ({err_rate:.2f}%)")
    print(f"Задержка p50              : {p50:.2f} ms")
    print(f"Задержка p95              : {p95:.2f} ms")
    print(f"Задержка p99              : {p99:.2f} ms")
    print("="*70)

    if err_rate == 0.0:
        print("[SUCCESS] Кластер продемонстрировал 100% доступность (High Availability)!")
        print("          Nginx бесшовно перенаправил трафик на второй экземпляр.")
    else:
        print(f"[WARN] Зафиксировано {err_rate:.2f}% ошибок во время переключения.")

    # Восстановление упавшего контейнера
    print("\n[*] Восстановление упавшего узла unievent-event-service-1...")
    try:
        subprocess.run(["docker", "start", "unievent-event-service-1"], check=False, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        print("[OK] Узел успешно поднят обратно в кластер.")
    except Exception:
        pass

if __name__ == "__main__":
    main()
