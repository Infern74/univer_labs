#!/usr/bin/env python3
"""
Скрипт генерации сравнительных графиков архитектурных этапов (ЛР1 - ЛР6).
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

    scenarios = ["S1_Read_100", "S2_Write_100", "S3_Mixed_80_20"]
    sc_labels = ["S1\n(Чтение)", "S2\n(Запись)", "S3\n(80/20)"]
    w1 = 0.36

    l3_rest_10 = next(r for r in lab3 if r["protocol"] == "REST_JSON" and r["concurrency"] == "10")
    l3_grpc_10 = next(r for r in lab3 if r["protocol"] == "gRPC_PROTOBUF" and r["concurrency"] == "10")
    l3_rest_20 = next(r for r in lab3 if r["protocol"] == "REST_JSON" and r["concurrency"] == "20")
    l3_grpc_20 = next(r for r in lab3 if r["protocol"] == "gRPC_PROTOBUF" and r["concurrency"] == "20")

    l4_keys = ["1_node_baseline", "2_nodes_active_active", "4_nodes_active_active", "2_nodes_under_chaos_kill"]
    l4_labels = ["1 узел", "2 узла", "4 узла", "2 узла\n(Chaos)"]

    l6_keys = ["Sync_REST", "Sync_gRPC", "Async_EDA_Normal", "Async_EDA_Outage_5s"]
    l6_labels = ["Sync REST", "Sync gRPC", "EDA\n(Штатно)", "EDA\n(Сбой 5 с)"]

    # Графики именно для ЛР6
    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(13, 5.0))
    rps_l6 = [float(lab6[k]["throughput_rps"]) for k in l6_keys]
    bars1 = ax1.bar(l6_labels, rps_l6, width=0.5, color=["#d95f02", "#2b5c8f", "#1b9e77", "#e7298a"])
    ax1.set_title("Пропускная способность записи S2 (RPS)")
    ax1.set_ylabel("Throughput (RPS)")
    ax1.set_ylim(0, max(rps_l6) * 1.18)
    ax1.grid(axis="y", linestyle="--", alpha=0.6)
    for bar, val in zip(bars1, rps_l6):
        ax1.text(bar.get_x() + bar.get_width()/2, val + 30, f"{int(val)}", ha="center", va="bottom", fontsize=10)

    lost_l6 = [int(lab6[k]["lost_events"]) for k in l6_keys]
    dlq_l6 = [int(lab6[k]["dlq_routed"]) for k in l6_keys]
    x6 = np.arange(len(l6_keys))
    ax2.bar(x6 - w1/2, lost_l6, w1, label="Потеряно событий", color="#d95f02")
    ax2.bar(x6 + w1/2, dlq_l6, w1, label="Изолировано в DLQ", color="#7570b3")
    ax2.set_title("Надёжность при отказе потребителя")
    ax2.set_ylabel("Количество событий")
    ax2.set_xticks(x6)
    ax2.set_xticklabels(l6_labels)
    ax2.legend()
    ax2.grid(axis="y", linestyle="--", alpha=0.6)

    fig.suptitle("ЛР6: Event-Driven Architecture, идемпотентность и DLQ", fontsize=13, fontweight="bold")
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "lab6_throughput.png"), dpi=150)
    plt.close()

    fig, ax = plt.subplots(figsize=(9, 4.8))
    ax.bar(x6 - w1/2, [float(lab6[k]["latency_p50_ms"]) for k in l6_keys], w1, label="p50 (мс)", color="#7570b3")
    ax.bar(x6 + w1/2, [float(lab6[k]["latency_p95_ms"]) for k in l6_keys], w1, label="p95 (мс)", color="#e7298a")
    ax.set_title("ЛР6: Сравнение задержек Sync vs Async EDA (мс)")
    ax.set_ylabel("Latency (мс)")
    ax.set_xticks(x6)
    ax.set_xticklabels(l6_labels)
    ax.legend()
    ax.grid(axis="y", linestyle="--", alpha=0.6)
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "lab6_latency.png"), dpi=150)
    plt.close()

    # Сводные графики ЛР1 - ЛР6
    fig, axes = plt.subplots(1, 5, figsize=(22, 5.2))
    x1 = np.arange(len(scenarios))
    axes[0].bar(x1 - w1/2, [float(lab1[s]["rps"]) for s in scenarios], w1, label="ЛР1", color="#2b5c8f")
    axes[0].bar(x1 + w1/2, [float(lab2[s]["rps"]) for s in scenarios], w1, label="ЛР2", color="#d95f02")
    axes[0].set_title("ЛР1 vs ЛР2")
    axes[0].set_ylabel("Throughput (RPS)")
    axes[0].set_xticks(x1)
    axes[0].set_xticklabels(sc_labels)
    axes[0].legend()
    axes[0].grid(axis="y", linestyle="--", alpha=0.6)

    x2 = np.arange(2)
    axes[1].bar(x2 - w1/2, [float(l3_rest_10["throughput_rps"]), float(l3_rest_20["throughput_rps"])], w1, label="REST", color="#d95f02")
    axes[1].bar(x2 + w1/2, [float(l3_grpc_10["throughput_rps"]), float(l3_grpc_20["throughput_rps"])], w1, label="gRPC", color="#1b9e77")
    axes[1].set_title("ЛР3: REST vs gRPC")
    axes[1].set_xticks(x2)
    axes[1].set_xticklabels(["10 пот.", "20 пот."])
    axes[1].legend()
    axes[1].grid(axis="y", linestyle="--", alpha=0.6)

    x3 = np.arange(len(l4_keys))
    axes[2].bar(x3, [float(lab4[k]["throughput_rps"]) for k in l4_keys], width=0.55, color=["#7570b3", "#1b9e77", "#2b5c8f", "#e7298a"])
    axes[2].set_title("ЛР4: Кластер")
    axes[2].set_xticks(x3)
    axes[2].set_xticklabels(l4_labels)
    axes[2].grid(axis="y", linestyle="--", alpha=0.6)

    axes[3].bar(["До DDD", "DDD+ACL"], [float(lab5["Before_DDD"]["throughput_rps"]), float(lab5["DDD_ACL"]["throughput_rps"])], width=0.45, color=["#7570b3", "#1b9e77"])
    axes[3].set_title("ЛР5: DDD + ACL")
    axes[3].grid(axis="y", linestyle="--", alpha=0.6)

    axes[4].bar(x6, rps_l6, width=0.52, color=["#d95f02", "#2b5c8f", "#1b9e77", "#e7298a"])
    axes[4].set_title("ЛР6: Async EDA")
    axes[4].set_xticks(x6)
    axes[4].set_xticklabels(["REST", "gRPC", "EDA", "Сбой"])
    axes[4].grid(axis="y", linestyle="--", alpha=0.6)

    fig.suptitle("Сравнение пропускной способности (Throughput, RPS): ЛР1 — ЛР6", fontsize=13, fontweight="bold")
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "throughput_comparison.png"), dpi=150)
    plt.close()

    fig, axes = plt.subplots(1, 5, figsize=(22, 5.2))
    axes[0].bar(x1 - w1/2, [float(lab1[s]["latency_p95_ms"]) for s in scenarios], w1, label="ЛР1", color="#2b5c8f")
    axes[0].bar(x1 + w1/2, [float(lab2[s]["latency_p95_ms"]) for s in scenarios], w1, label="ЛР2", color="#d95f02")
    axes[0].set_title("ЛР1 vs ЛР2 (p95)")
    axes[0].set_ylabel("Latency (мс)")
    axes[0].set_xticks(x1)
    axes[0].set_xticklabels(sc_labels)
    axes[0].legend()
    axes[0].grid(axis="y", linestyle="--", alpha=0.6)

    metrics_l3 = ["latency_p50_ms", "latency_p95_ms", "latency_p99_ms"]
    m_lbls = ["p50", "p95", "p99"]
    x2_m = np.arange(len(metrics_l3))
    axes[1].bar(x2_m - w1/2, [float(l3_rest_20[m]) for m in metrics_l3], w1, label="REST", color="#d95f02")
    axes[1].bar(x2_m + w1/2, [float(l3_grpc_20[m]) for m in metrics_l3], w1, label="gRPC", color="#1b9e77")
    axes[1].set_title("ЛР3: Задержки")
    axes[1].set_xticks(x2_m)
    axes[1].set_xticklabels(m_lbls)
    axes[1].legend()
    axes[1].grid(axis="y", linestyle="--", alpha=0.6)

    axes[2].bar(x3 - w1/2, [float(lab4[k]["latency_p50_ms"]) for k in l4_keys], w1, label="p50", color="#7570b3")
    axes[2].bar(x3 + w1/2, [float(lab4[k]["latency_p95_ms"]) for k in l4_keys], w1, label="p95", color="#e7298a")
    axes[2].set_title("ЛР4: Кластер")
    axes[2].set_xticks(x3)
    axes[2].set_xticklabels(l4_labels)
    axes[2].legend()
    axes[2].grid(axis="y", linestyle="--", alpha=0.6)

    xm = np.arange(3)
    axes[3].bar(xm - w1/2, [float(lab5["Before_DDD"][m]) for m in metrics_l3], w1, label="До DDD", color="#7570b3")
    axes[3].bar(xm + w1/2, [float(lab5["DDD_ACL"][m]) for m in metrics_l3], w1, label="DDD+ACL", color="#1b9e77")
    axes[3].set_title("ЛР5: DDD")
    axes[3].set_xticks(xm)
    axes[3].set_xticklabels(m_lbls)
    axes[3].legend()
    axes[3].grid(axis="y", linestyle="--", alpha=0.6)

    axes[4].bar(x6 - w1/2, [float(lab6[k]["latency_p50_ms"]) for k in l6_keys], w1, label="p50", color="#7570b3")
    axes[4].bar(x6 + w1/2, [float(lab6[k]["latency_p95_ms"]) for k in l6_keys], w1, label="p95", color="#e7298a")
    axes[4].set_title("ЛР6: Sync vs EDA")
    axes[4].set_xticks(x6)
    axes[4].set_xticklabels(["REST", "gRPC", "EDA", "Сбой"])
    axes[4].legend()
    axes[4].grid(axis="y", linestyle="--", alpha=0.6)

    fig.suptitle("Сравнение времени отклика (Latency p50/p95/p99, мс): ЛР1 — ЛР6", fontsize=13, fontweight="bold")
    plt.tight_layout()
    plt.savefig(os.path.join(base_dir, "latency_comparison.png"), dpi=150)
    plt.close()
    print("Графики ЛР6 успешно сформированы.")


if __name__ == "__main__":
    main()
