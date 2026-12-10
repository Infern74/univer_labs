#!/usr/bin/env python3
"""
Скрипт генерации сравнительных графиков архитектурных этапов (ЛР1 - ЛР8).
"""

import os
import csv

os.environ["MPLCONFIGDIR"] = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".matplotlib_cache")

import matplotlib.pyplot as plt
import numpy as np


def load_csv_by_key(filepath, key_col):
    data = {}
    with open(filepath, "r", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            data[row[key_col]] = row
    return data


def load_csv_list(filepath):
    with open(filepath, "r", encoding="utf-8") as f:
        return list(csv.DictReader(f))


def main():
    base_dir = os.path.dirname(os.path.abspath(__file__))
    lab1 = load_csv_by_key(os.path.join(base_dir, "results_lab1.csv"), "scenario")
    lab2 = load_csv_by_key(os.path.join(base_dir, "results_lab2.csv"), "scenario")
    lab3 = load_csv_list(os.path.join(base_dir, "results_lab3.csv"))
    lab4 = load_csv_by_key(os.path.join(base_dir, "results_lab4.csv"), "cluster_instances")
    lab5 = load_csv_by_key(os.path.join(base_dir, "results_lab5.csv"), "variant")
    lab6 = load_csv_by_key(os.path.join(base_dir, "results_lab6.csv"), "mode")
    lab7 = load_csv_list(os.path.join(base_dir, "results_lab7.csv"))
    lab8 = load_csv_by_key(os.path.join(base_dir, "results_lab8.csv"), "profile")

    l8_keys = [
        "DB_Direct_Baseline",
        "InMemory_Cold_Start",
        "InMemory_Warm_LRU",
        "Stampede_No_Singleflight",
        "Stampede_With_Singleflight",
    ]
    l8_labels = ["Без кэша\n(БД)", "Холодный\nстарт", "Тёплый\nLRU-кэш", "Stampede\n(без защиты)", "Stampede\n(Singleflight)"]
    rps_l8 = [float(lab8[k]["throughput_rps"]) for k in l8_keys]
    p95_l8 = [float(lab8[k]["latency_p95_ms"]) for k in l8_keys]
    db_calls_l8 = [int(lab8[k]["db_load_calls"]) for k in l8_keys]

    # Графики ЛР8
    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(14, 5.0))
    colors8 = ["#7570b3", "#2b5c8f", "#1b9e77", "#d95f02", "#66a61e"]
    bars1 = ax1.bar(l8_labels, rps_l8, width=0.55, color=colors8)
    ax1.set_title("Пропускная способность горячего чтения (RPS)")
    ax1.set_ylabel("Throughput (RPS)")
    ax1.set_ylim(0, max(rps_l8) * 1.15)
    ax1.grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars1, rps_l8):
        ax1.text(bar.get_x() + bar.get_width()/2, val + 300, f"{int(val)}", ha="center", va="bottom", fontsize=9)

    bars2 = ax2.bar(l8_labels, db_calls_l8, width=0.55, color=colors8)
    ax2.set_title("Обращения к источнику при нагрузке / Stampede")
    ax2.set_ylabel("Запросов в БД")
    ax2.set_yscale("log")
    ax2.grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars2, db_calls_l8):
        ax2.text(bar.get_x() + bar.get_width()/2, val * 1.25, f"{val}", ha="center", va="bottom", fontsize=9)

    fig.suptitle("ЛР8: Ограниченный LRU-кэш, прогрев и защита от Cache Stampede", fontsize=13, fontweight="bold")
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "lab8_throughput.png"), dpi=150)
    plt.close()

    fig, ax = plt.subplots(figsize=(10, 4.8))
    w1 = 0.36
    x8 = np.arange(len(l8_keys))
    ax.bar(x8 - w1/2, [float(lab8[k]["latency_p50_ms"]) for k in l8_keys], w1, label="p50 (мс)", color="#7570b3")
    ax.bar(x8 + w1/2, p95_l8, w1, label="p95 (мс)", color="#e7298a")
    ax.set_title("ЛР8: Время отклика по профилям кэширования и при Stampede (мс)")
    ax.set_ylabel("Latency (мс)")
    ax.set_xticks(x8)
    ax.set_xticklabels(l8_labels)
    ax.legend()
    ax.grid(axis="y", linestyle="--", alpha=0.6)
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "lab8_latency.png"), dpi=150)
    plt.close()

    # Сводные графики по всем 8 этапам (ЛР1 - ЛР8)
    l3_grpc_20 = next(r for r in lab3 if r["protocol"] == "gRPC_PROTOBUF" and r["concurrency"] == "20")
    cqrs_99 = next(r for r in lab7 if r["workload"] == "S_99_1" and r["architecture"] == "CQRS_ReadModel")

    stages = [
        "ЛР1\nМонолит",
        "ЛР2\nREST",
        "ЛР3\ngRPC",
        "ЛР4\nКластер 4x",
        "ЛР5\nDDD+ACL",
        "ЛР6\nEDA Async",
        "ЛР7\nCQRS",
        "ЛР8\nHot Cache",
    ]
    rps_all = [
        float(lab1["S1_Read_100"]["rps"]),
        float(lab2["S1_Read_100"]["rps"]),
        float(l3_grpc_20["throughput_rps"]),
        float(lab4["4_nodes_active_active"]["throughput_rps"]),
        float(lab5["DDD_ACL"]["throughput_rps"]),
        float(lab6["Async_EDA_Normal"]["throughput_rps"]),
        float(cqrs_99["throughput_rps"]),
        float(lab8["InMemory_Warm_LRU"]["throughput_rps"]),
    ]
    p95_all = [
        float(lab1["S1_Read_100"]["latency_p95_ms"]),
        float(lab2["S1_Read_100"]["latency_p95_ms"]),
        float(l3_grpc_20["latency_p95_ms"]),
        float(lab4["4_nodes_active_active"]["latency_p95_ms"]),
        float(lab5["DDD_ACL"]["latency_p95_ms"]),
        float(lab6["Async_EDA_Normal"]["latency_p95_ms"]),
        float(cqrs_99["read_p95_ms"]),
        float(lab8["InMemory_Warm_LRU"]["latency_p95_ms"]),
    ]

    colors_all = ["#2b5c8f", "#d95f02", "#1b9e77", "#7570b3", "#66a61e", "#e7298a", "#e6ab02", "#1f78b4"]

    fig, ax = plt.subplots(figsize=(14, 5.4))
    bars = ax.bar(stages, rps_all, width=0.58, color=colors_all)
    ax.set_title("Эволюция пропускной способности (Throughput, RPS): ЛР1 — ЛР8", fontsize=13, fontweight="bold")
    ax.set_ylabel("Throughput (RPS)")
    ax.set_ylim(0, max(rps_all) * 1.15)
    ax.grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars, rps_all):
        ax.text(bar.get_x() + bar.get_width()/2, val + 250, f"{int(val)}", ha="center", va="bottom", fontsize=9)
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "throughput_comparison.png"), dpi=150)
    plt.close()

    fig, ax = plt.subplots(figsize=(14, 5.4))
    bars = ax.bar(stages, p95_all, width=0.58, color=colors_all)
    ax.set_title("Эволюция задержек отклика (Latency p95, мс): ЛР1 — ЛР8", fontsize=13, fontweight="bold")
    ax.set_ylabel("Latency p95 (мс)")
    ax.set_ylim(0, max(p95_all) * 1.18)
    ax.grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars, p95_all):
        ax.text(bar.get_x() + bar.get_width()/2, val + 0.4, f"{val:.2f}", ha="center", va="bottom", fontsize=9)
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "latency_comparison.png"), dpi=150)
    plt.close()
    print("Финальные графики ЛР1-ЛР8 успешно сформированы.")


if __name__ == "__main__":
    main()
