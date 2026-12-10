#!/usr/bin/env python3
"""
Скрипт генерации сравнительных графиков архитектурных этапов (ЛР1 - ЛР5).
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

    scenarios = ["S1_Read_100", "S2_Write_100", "S3_Mixed_80_20"]
    sc_labels = ["S1\n(Чтение)", "S2\n(Запись)", "S3\n(80/20)"]
    w1 = 0.36

    l3_rest_10 = next(r for r in lab3 if r["protocol"] == "REST_JSON" and r["concurrency"] == "10")
    l3_grpc_10 = next(r for r in lab3 if r["protocol"] == "gRPC_PROTOBUF" and r["concurrency"] == "10")
    l3_rest_20 = next(r for r in lab3 if r["protocol"] == "REST_JSON" and r["concurrency"] == "20")
    l3_grpc_20 = next(r for r in lab3 if r["protocol"] == "gRPC_PROTOBUF" and r["concurrency"] == "20")

    l4_keys = ["1_node_baseline", "2_nodes_active_active", "4_nodes_active_active", "2_nodes_under_chaos_kill"]
    l4_labels = ["1 узел", "2 узла", "4 узла", "2 узла\n(Chaos)"]

    # Графики именно для ЛР5: производительность и локальность изменений DDD + ACL
    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(13, 5.0))
    variants = ["Before_DDD", "DDD_ACL"]
    v_labels = ["До DDD (общие модели)", "После DDD + ACL"]
    rps_l5 = [float(lab5[v]["throughput_rps"]) for v in variants]
    bars1 = ax1.bar(v_labels, rps_l5, width=0.45, color=["#7570b3", "#1b9e77"])
    ax1.set_title("Пропускная способность S3 (RPS): цена ACL")
    ax1.set_ylabel("Throughput (RPS)")
    ax1.set_ylim(0, max(rps_l5) * 1.2)
    ax1.grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars1, rps_l5):
        ax1.text(bar.get_x() + bar.get_width()/2, val + 25, f"{val:.1f}", ha="center", va="bottom", fontsize=10)

    rules = ["Правило 1\n(SeatQuota)", "Правило 2\n(StudentEmail/Ticket)", "Правило 3\n(Канал уведомлений)"]
    xr = np.arange(len(rules))
    before_files = [int(lab5["Before_DDD"][f"files_touched_rule{i}"]) for i in (1, 2, 3)]
    after_files = [int(lab5["DDD_ACL"][f"files_touched_rule{i}"]) for i in (1, 2, 3)]
    ax2.bar(xr - w1/2, before_files, w1, label="До DDD", color="#d95f02")
    ax2.bar(xr + w1/2, after_files, w1, label="После DDD + ACL", color="#1b9e77")
    ax2.set_title("Локальность изменений (число файлов)")
    ax2.set_ylabel("Затронуто файлов")
    ax2.set_xticks(xr)
    ax2.set_xticklabels(rules)
    ax2.set_ylim(0, 5)
    ax2.legend()
    ax2.grid(axis="y", linestyle="--", alpha=0.6)

    fig.suptitle("ЛР5: DDD Bounded Context и Anti-Corruption Layer", fontsize=13, fontweight="bold")
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "lab5_throughput.png"), dpi=150)
    plt.close()

    fig, ax = plt.subplots(figsize=(8, 4.8))
    xm = np.arange(3)
    m_keys = ["latency_p50_ms", "latency_p95_ms", "latency_p99_ms"]
    m_lbls = ["p50", "p95", "p99"]
    ax.bar(xm - w1/2, [float(lab5["Before_DDD"][m]) for m in m_keys], w1, label="До DDD", color="#7570b3")
    ax.bar(xm + w1/2, [float(lab5["DDD_ACL"][m]) for m in m_keys], w1, label="После DDD + ACL", color="#1b9e77")
    ax.set_title("ЛР5: Задержки при смешанной нагрузке S3 (мс)")
    ax.set_ylabel("Latency (мс)")
    ax.set_xticks(xm)
    ax.set_xticklabels(m_lbls)
    ax.legend()
    ax.grid(axis="y", linestyle="--", alpha=0.6)
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "lab5_latency.png"), dpi=150)
    plt.close()

    # Общие сравнительные графики ЛР1 - ЛР5 для README
    fig, axes = plt.subplots(1, 4, figsize=(19, 5.2))
    x1 = np.arange(len(scenarios))
    axes[0].bar(x1 - w1/2, [float(lab1[s]["rps"]) for s in scenarios], w1, label="ЛР1: Монолит", color="#2b5c8f")
    axes[0].bar(x1 + w1/2, [float(lab2[s]["rps"]) for s in scenarios], w1, label="ЛР2: REST HTTP", color="#d95f02")
    axes[0].set_title("ЛР1 vs ЛР2")
    axes[0].set_ylabel("Throughput (RPS)")
    axes[0].set_xticks(x1)
    axes[0].set_xticklabels(sc_labels)
    axes[0].legend()
    axes[0].grid(axis="y", linestyle="--", alpha=0.6)

    x2 = np.arange(2)
    axes[1].bar(x2 - w1/2, [float(l3_rest_10["throughput_rps"]), float(l3_rest_20["throughput_rps"])], w1, label="REST JSON", color="#d95f02")
    axes[1].bar(x2 + w1/2, [float(l3_grpc_10["throughput_rps"]), float(l3_grpc_20["throughput_rps"])], w1, label="gRPC Protobuf", color="#1b9e77")
    axes[1].set_title("ЛР3: REST vs gRPC")
    axes[1].set_xticks(x2)
    axes[1].set_xticklabels(["10 потоков", "20 потоков"])
    axes[1].legend()
    axes[1].grid(axis="y", linestyle="--", alpha=0.6)

    x3 = np.arange(len(l4_keys))
    rps_l4 = [float(lab4[k]["throughput_rps"]) for k in l4_keys]
    axes[2].bar(x3, rps_l4, width=0.55, color=["#7570b3", "#1b9e77", "#2b5c8f", "#e7298a"])
    axes[2].set_title("ЛР4: Кластер Nginx")
    axes[2].set_xticks(x3)
    axes[2].set_xticklabels(l4_labels)
    axes[2].grid(axis="y", linestyle="--", alpha=0.6)

    axes[3].bar(v_labels, rps_l5, width=0.45, color=["#7570b3", "#1b9e77"])
    axes[3].set_title("ЛР5: DDD + ACL (S3)")
    axes[3].grid(axis="y", linestyle="--", alpha=0.6)

    fig.suptitle("Сравнение пропускной способности (Throughput, RPS): ЛР1 — ЛР5", fontsize=13, fontweight="bold")
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "throughput_comparison.png"), dpi=150)
    plt.close()

    fig, axes = plt.subplots(1, 4, figsize=(19, 5.2))
    axes[0].bar(x1 - w1/2, [float(lab1[s]["latency_p95_ms"]) for s in scenarios], w1, label="ЛР1: Монолит", color="#2b5c8f")
    axes[0].bar(x1 + w1/2, [float(lab2[s]["latency_p95_ms"]) for s in scenarios], w1, label="ЛР2: REST HTTP", color="#d95f02")
    axes[0].set_title("ЛР1 vs ЛР2 (p95)")
    axes[0].set_ylabel("Latency (мс)")
    axes[0].set_xticks(x1)
    axes[0].set_xticklabels(sc_labels)
    axes[0].legend()
    axes[0].grid(axis="y", linestyle="--", alpha=0.6)

    metrics_l3 = ["latency_p50_ms", "latency_p95_ms", "latency_p99_ms"]
    x2_m = np.arange(len(metrics_l3))
    axes[1].bar(x2_m - w1/2, [float(l3_rest_20[m]) for m in metrics_l3], w1, label="REST JSON", color="#d95f02")
    axes[1].bar(x2_m + w1/2, [float(l3_grpc_20[m]) for m in metrics_l3], w1, label="gRPC Protobuf", color="#1b9e77")
    axes[1].set_title("ЛР3: Задержки")
    axes[1].set_xticks(x2_m)
    axes[1].set_xticklabels(m_lbls)
    axes[1].legend()
    axes[1].grid(axis="y", linestyle="--", alpha=0.6)

    axes[2].bar(x3 - w1/2, [float(lab4[k]["latency_p50_ms"]) for k in l4_keys], w1, label="p50", color="#7570b3")
    axes[2].bar(x3 + w1/2, [float(lab4[k]["latency_p95_ms"]) for k in l4_keys], w1, label="p95", color="#e7298a")
    axes[2].set_title("ЛР4: Кластер и Chaos")
    axes[2].set_xticks(x3)
    axes[2].set_xticklabels(l4_labels)
    axes[2].legend()
    axes[2].grid(axis="y", linestyle="--", alpha=0.6)

    axes[3].bar(xm - w1/2, [float(lab5["Before_DDD"][m]) for m in m_keys], w1, label="До DDD", color="#7570b3")
    axes[3].bar(xm + w1/2, [float(lab5["DDD_ACL"][m]) for m in m_keys], w1, label="DDD + ACL", color="#1b9e77")
    axes[3].set_title("ЛР5: Задержки (DDD)")
    axes[3].set_xticks(xm)
    axes[3].set_xticklabels(m_lbls)
    axes[3].legend()
    axes[3].grid(axis="y", linestyle="--", alpha=0.6)

    fig.suptitle("Сравнение времени отклика (Latency p50/p95/p99, мс): ЛР1 — ЛР5", fontsize=13, fontweight="bold")
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "latency_comparison.png"), dpi=150)
    plt.close()
    print("Графики ЛР5 успешно сформированы.")


if __name__ == "__main__":
    main()
