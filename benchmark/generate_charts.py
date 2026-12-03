#!/usr/bin/env python3
"""
Скрипт генерации сравнительных графиков архитектурных этапов (ЛР1 - ЛР4).
Визуализация метрик Throughput и Latency на базе matplotlib.
"""

import os
import csv

os.environ["MPLCONFIGDIR"] = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".matplotlib_cache")

import matplotlib.pyplot as plt
import numpy as np


def load_csv_by_key(filepath, key_col):
    data = {}
    with open(filepath, "r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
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

    scenarios = ["S1_Read_100", "S2_Write_100", "S3_Mixed_80_20"]
    sc_labels = ["S1\n(Чтение)", "S2\n(Запись)", "S3\n(80/20)"]

    l3_rest_10 = next(r for r in lab3 if r["protocol"] == "REST_JSON" and r["concurrency"] == "10")
    l3_grpc_10 = next(r for r in lab3 if r["protocol"] == "gRPC_PROTOBUF" and r["concurrency"] == "10")
    l3_rest_20 = next(r for r in lab3 if r["protocol"] == "REST_JSON" and r["concurrency"] == "20")
    l3_grpc_20 = next(r for r in lab3 if r["protocol"] == "gRPC_PROTOBUF" and r["concurrency"] == "20")

    l4_keys = ["1_node_baseline", "2_nodes_active_active", "4_nodes_active_active", "2_nodes_under_chaos_kill"]
    l4_labels = ["1 узел", "2 узла", "4 узла", "2 узла\n(Chaos)"]

    # 1. График Throughput (RPS) по всем 4 этапам
    fig, axes = plt.subplots(1, 3, figsize=(16, 5.2))

    # Панель 1: ЛР1 vs ЛР2
    x1 = np.arange(len(scenarios))
    w1 = 0.36
    axes[0].bar(x1 - w1/2, [float(lab1[s]["rps"]) for s in scenarios], w1, label="ЛР1: Монолит", color="#2b5c8f")
    axes[0].bar(x1 + w1/2, [float(lab2[s]["rps"]) for s in scenarios], w1, label="ЛР2: REST HTTP", color="#d95f02")
    axes[0].set_title("ЛР1 vs ЛР2: Цена перехода на сеть")
    axes[0].set_ylabel("Throughput (RPS)")
    axes[0].set_xticks(x1)
    axes[0].set_xticklabels(sc_labels)
    axes[0].legend()
    axes[0].grid(axis="y", linestyle="--", alpha=0.6)

    # Панель 2: ЛР3 (REST vs gRPC)
    x2 = np.arange(2)
    axes[1].bar(x2 - w1/2, [float(l3_rest_10["throughput_rps"]), float(l3_rest_20["throughput_rps"])], w1, label="REST JSON", color="#d95f02")
    axes[1].bar(x2 + w1/2, [float(l3_grpc_10["throughput_rps"]), float(l3_grpc_20["throughput_rps"])], w1, label="gRPC Protobuf", color="#1b9e77")
    axes[1].set_title("ЛР3: Межсервисный REST vs gRPC")
    axes[1].set_ylabel("Throughput (RPS)")
    axes[1].set_xticks(x2)
    axes[1].set_xticklabels(["10 потоков", "20 потоков"])
    axes[1].legend()
    axes[1].grid(axis="y", linestyle="--", alpha=0.6)

    # Панель 3: ЛР4 (Масштабирование и Chaos Failover)
    x3 = np.arange(len(l4_keys))
    rps_l4 = [float(lab4[k]["throughput_rps"]) for k in l4_keys]
    colors_l4 = ["#7570b3", "#1b9e77", "#2b5c8f", "#e7298a"]
    bars3 = axes[2].bar(x3, rps_l4, width=0.55, color=colors_l4)
    axes[2].set_title("ЛР4: Кластер Nginx и Chaos Failover")
    axes[2].set_ylabel("Throughput (RPS)")
    axes[2].set_xticks(x3)
    axes[2].set_xticklabels(l4_labels)
    axes[2].grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars3, rps_l4):
        axes[2].text(bar.get_x() + bar.get_width()/2, val + 50, f"{int(val)}", ha="center", va="bottom", fontsize=9)

    fig.suptitle("Сравнение пропускной способности (Throughput, RPS): ЛР1 — ЛР4", fontsize=13, fontweight="bold")
    plt.tight_layout()
    out_tp = os.path.join(base_dir, "throughput_comparison.png")
    out_tp_l4 = os.path.join(base_dir, "lab4_throughput.png")
    plt.savefig(out_tp, dpi=150)
    plt.savefig(out_tp_l4, dpi=150)
    plt.close()
    print(f"Сохранен график: {out_tp}")

    # 2. График Latency p95 по всем 4 этапам
    fig, axes = plt.subplots(1, 3, figsize=(16, 5.2))

    # Панель 1: ЛР1 vs ЛР2 p95
    axes[0].bar(x1 - w1/2, [float(lab1[s]["latency_p95_ms"]) for s in scenarios], w1, label="ЛР1: Монолит", color="#2b5c8f")
    axes[0].bar(x1 + w1/2, [float(lab2[s]["latency_p95_ms"]) for s in scenarios], w1, label="ЛР2: REST HTTP", color="#d95f02")
    axes[0].set_title("ЛР1 vs ЛР2: Задержка p95 (мс)")
    axes[0].set_ylabel("Latency p95 (мс)")
    axes[0].set_xticks(x1)
    axes[0].set_xticklabels(sc_labels)
    axes[0].legend()
    axes[0].grid(axis="y", linestyle="--", alpha=0.6)

    # Панель 2: ЛР3 REST vs gRPC (p50, p95, p99 при c=20)
    metrics_l3 = ["latency_p50_ms", "latency_p95_ms", "latency_p99_ms"]
    m_labels = ["p50", "p95", "p99"]
    x2_m = np.arange(len(metrics_l3))
    axes[1].bar(x2_m - w1/2, [float(l3_rest_20[m]) for m in metrics_l3], w1, label="REST JSON (c=20)", color="#d95f02")
    axes[1].bar(x2_m + w1/2, [float(l3_grpc_20[m]) for m in metrics_l3], w1, label="gRPC Protobuf (c=20)", color="#1b9e77")
    axes[1].set_title("ЛР3: Задержки REST vs gRPC")
    axes[1].set_ylabel("Latency (мс)")
    axes[1].set_xticks(x2_m)
    axes[1].set_xticklabels(m_labels)
    axes[1].legend()
    axes[1].grid(axis="y", linestyle="--", alpha=0.6)

    # Панель 3: ЛР4 p50 vs p95 под нагрузкой и при отказе узла
    p50_l4 = [float(lab4[k]["latency_p50_ms"]) for k in l4_keys]
    p95_l4 = [float(lab4[k]["latency_p95_ms"]) for k in l4_keys]
    axes[2].bar(x3 - w1/2, p50_l4, w1, label="p50 (мс)", color="#7570b3")
    axes[2].bar(x3 + w1/2, p95_l4, w1, label="p95 (мс)", color="#e7298a")
    axes[2].set_title("ЛР4: Задержки кластера и Chaos Failover")
    axes[2].set_ylabel("Latency (мс)")
    axes[2].set_xticks(x3)
    axes[2].set_xticklabels(l4_labels)
    axes[2].legend()
    axes[2].grid(axis="y", linestyle="--", alpha=0.6)

    fig.suptitle("Сравнение времени отклика (Latency p50/p95/p99, мс): ЛР1 — ЛР4", fontsize=13, fontweight="bold")
    plt.tight_layout()
    out_lat = os.path.join(base_dir, "latency_comparison.png")
    out_lat_l4 = os.path.join(base_dir, "lab4_latency.png")
    plt.savefig(out_lat, dpi=150)
    plt.savefig(out_lat_l4, dpi=150)
    plt.close()
    print(f"Сохранен график: {out_lat}")


if __name__ == "__main__":
    main()
