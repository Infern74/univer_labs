#!/usr/bin/env python3
"""
Скрипт генерации сравнительных графиков архитектурных этапов (ЛР1 vs ЛР2).
Визуализация метрик Throughput и Latency на базе matplotlib.
"""

import os
import csv

os.environ["MPLCONFIGDIR"] = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".matplotlib_cache")

import matplotlib.pyplot as plt
import numpy as np

def load_csv(filepath):
    data = {}
    with open(filepath, "r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            sc = row["scenario"]
            data[sc] = {
                "rps": float(row["rps"]),
                "p50": float(row["latency_p50_ms"]),
                "p95": float(row["latency_p95_ms"]),
                "p99": float(row["latency_p99_ms"])
            }
    return data

def main():
    lab1_data = load_csv("benchmark/results_lab1.csv")
    lab2_data = load_csv("benchmark/results_lab2.csv")

    scenarios = ["S1_Read_100", "S2_Write_100", "S3_Mixed_80_20"]
    labels = ["S1 (Чтение 100%)", "S2 (Запись 100%)", "S3 (80/20 Смешанная)"]
    x = np.arange(len(scenarios))
    width = 0.35

    # 1. График Throughput (RPS)
    plt.figure(figsize=(9, 5))
    rps_lab1 = [lab1_data[s]["rps"] for s in scenarios]
    rps_lab2 = [lab2_data[s]["rps"] for s in scenarios]

    plt.bar(x - width/2, rps_lab1, width, label="ЛР1: Модульный монолит (In-process)", color="#2b5c8f")
    plt.bar(x + width/2, rps_lab2, width, label="ЛР2: REST Декомпозиция (HTTP)", color="#d95f02")

    plt.ylabel("Пропускная способность (RPS, Запросов/сек)")
    plt.title("Сравнение Throughput (RPS): Монолит vs REST Декомпозиция")
    plt.xticks(x, labels)
    plt.legend()
    plt.grid(axis="y", linestyle="--", alpha=0.7)
    plt.tight_layout()
    plt.savefig("benchmark/throughput_comparison.png", dpi=150)
    plt.close()
    print(" График сохранен: benchmark/throughput_comparison.png")

    # 2. График Latency p95
    plt.figure(figsize=(9, 5))
    p95_lab1 = [lab1_data[s]["p95"] for s in scenarios]
    p95_lab2 = [lab2_data[s]["p95"] for s in scenarios]

    plt.bar(x - width/2, p95_lab1, width, label="ЛР1: Модульный монолит (p95)", color="#2b5c8f")
    plt.bar(x + width/2, p95_lab2, width, label="ЛР2: REST Декомпозиция (p95)", color="#d95f02")

    plt.ylabel("Задержка p95 (мс)")
    plt.title("Сравнение Latency (p95, мс): Цена сетевого вызова REST")
    plt.xticks(x, labels)
    plt.legend()
    plt.grid(axis="y", linestyle="--", alpha=0.7)
    plt.tight_layout()
    plt.savefig("benchmark/latency_comparison.png", dpi=150)
    plt.close()
    print(" График сохранен: benchmark/latency_comparison.png")

if __name__ == "__main__":
    main()
