#!/usr/bin/env python3
"""
Скрипт генерации сравнительных графиков архитектурных этапов (ЛР1 - ЛР7).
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

    workloads = ["S_99_1", "S_80_20", "S_50_50"]
    w_labels = ["99/1 (Read)", "80/20 (Mixed)", "50/50 (Balanced)"]
    sql_rps = [float(next(r for r in lab7 if r["workload"] == w and r["architecture"] == "Unified_SQL")["throughput_rps"]) for w in workloads]
    cqrs_rps = [float(next(r for r in lab7 if r["workload"] == w and r["architecture"] == "CQRS_ReadModel")["throughput_rps"]) for w in workloads]
    sql_rp95 = [float(next(r for r in lab7 if r["workload"] == w and r["architecture"] == "Unified_SQL")["read_p95_ms"]) for w in workloads]
    cqrs_rp95 = [float(next(r for r in lab7 if r["workload"] == w and r["architecture"] == "CQRS_ReadModel")["read_p95_ms"]) for w in workloads]
    cqrs_lag = [float(next(r for r in lab7 if r["workload"] == w and r["architecture"] == "CQRS_ReadModel")["projection_lag_ms"]) for w in workloads]

    w1 = 0.36
    x7 = np.arange(len(workloads))

    # Графики ЛР7
    fig, ax = plt.subplots(figsize=(9, 4.8))
    ax.bar(x7 - w1/2, sql_rps, w1, label="Единая модель (SQL)", color="#7570b3")
    ax.bar(x7 + w1/2, cqrs_rps, w1, label="CQRS (Read Model)", color="#1b9e77")
    ax.set_title("ЛР7: Пропускная способность CQRS при разной доле чтения/записи")
    ax.set_ylabel("Throughput (RPS)")
    ax.set_xticks(x7)
    ax.set_xticklabels(w_labels)
    ax.legend()
    ax.grid(axis="y", linestyle="--", alpha=0.6)
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "lab7_throughput.png"), dpi=150)
    plt.close()

    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(13, 4.8))
    ax1.bar(x7 - w1/2, sql_rp95, w1, label="SQL Read p95", color="#d95f02")
    ax1.bar(x7 + w1/2, cqrs_rp95, w1, label="CQRS Read p95", color="#1b9e77")
    ax1.set_title("Задержка чтения p95 (мс)")
    ax1.set_ylabel("Latency (мс)")
    ax1.set_xticks(x7)
    ax1.set_xticklabels(w_labels)
    ax1.legend()
    ax1.grid(axis="y", linestyle="--", alpha=0.6)

    ax2.bar(w_labels, cqrs_lag, width=0.45, color="#e7298a")
    ax2.set_title("Лаг обновления проекции (мс)")
    ax2.set_ylabel("Projection Lag (мс)")
    ax2.grid(axis="y", linestyle="--", alpha=0.6)

    fig.suptitle("ЛР7: Время отклика чтения и лаг проекции CQRS", fontsize=13, fontweight="bold")
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "lab7_latency.png"), dpi=150)
    plt.close()

    # Сводные графики ЛР1 - ЛР7
    scenarios = ["S1_Read_100", "S2_Write_100", "S3_Mixed_80_20"]
    sc_labels = ["S1", "S2", "S3"]
    l3_rest_20 = next(r for r in lab3 if r["protocol"] == "REST_JSON" and r["concurrency"] == "20")
    l3_grpc_20 = next(r for r in lab3 if r["protocol"] == "gRPC_PROTOBUF" and r["concurrency"] == "20")
    l4_keys = ["1_node_baseline", "2_nodes_active_active", "4_nodes_active_active"]
    l6_keys = ["Sync_REST", "Sync_gRPC", "Async_EDA_Normal", "Async_EDA_Outage_5s"]

    stages = [
        "ЛР1\nМонолит", "ЛР2\nREST", "ЛР3\ngRPC", "ЛР4\nКластер 4x",
        "ЛР5\nDDD+ACL", "ЛР6\nEDA Async", "ЛР7\nCQRS 99/1"
    ]
    rps_evolution = [
        float(lab1["S1_Read_100"]["rps"]),
        float(lab2["S1_Read_100"]["rps"]),
        float(l3_grpc_20["throughput_rps"]),
        float(lab4["4_nodes_active_active"]["throughput_rps"]),
        float(lab5["DDD_ACL"]["throughput_rps"]),
        float(lab6["Async_EDA_Normal"]["throughput_rps"]),
        cqrs_rps[0],
    ]
    p95_evolution = [
        float(lab1["S1_Read_100"]["latency_p95_ms"]),
        float(lab2["S1_Read_100"]["latency_p95_ms"]),
        float(l3_grpc_20["latency_p95_ms"]),
        float(lab4["4_nodes_active_active"]["latency_p95_ms"]),
        float(lab5["DDD_ACL"]["latency_p95_ms"]),
        float(lab6["Async_EDA_Normal"]["latency_p95_ms"]),
        cqrs_rp95[0],
    ]

    colors = ["#2b5c8f", "#d95f02", "#1b9e77", "#7570b3", "#66a61e", "#e7298a", "#e6ab02"]
    fig, ax = plt.subplots(figsize=(13, 5.2))
    bars = ax.bar(stages, rps_evolution, width=0.55, color=colors)
    ax.set_title("Эволюция пропускной способности (Throughput, RPS): ЛР1 — ЛР7", fontsize=13, fontweight="bold")
    ax.set_ylabel("Throughput (RPS)")
    ax.set_ylim(0, max(rps_evolution) * 1.15)
    ax.grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars, rps_evolution):
        ax.text(bar.get_x() + bar.get_width()/2, val + 100, f"{int(val)}", ha="center", va="bottom", fontsize=9)
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "throughput_comparison.png"), dpi=150)
    plt.close()

    fig, ax = plt.subplots(figsize=(13, 5.2))
    bars = ax.bar(stages, p95_evolution, width=0.55, color=colors)
    ax.set_title("Эволюция задержек отклика (Latency p95, мс): ЛР1 — ЛР7", fontsize=13, fontweight="bold")
    ax.set_ylabel("Latency p95 (мс)")
    ax.set_ylim(0, max(p95_evolution) * 1.18)
    ax.grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars, p95_evolution):
        ax.text(bar.get_x() + bar.get_width()/2, val + 0.5, f"{val:.2f}", ha="center", va="bottom", fontsize=9)
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "latency_comparison.png"), dpi=150)
    plt.close()
    print("Графики ЛР7 успешно сформированы.")


if __name__ == "__main__":
    main()
