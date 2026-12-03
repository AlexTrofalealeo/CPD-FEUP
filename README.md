# CPD (Computação Paralela e Distribuída) 2024/2025

This repository contains the practical assignments for the **Parallel and Distributed Computing (CPD)** course in the **Bachelor in Informatics and Computing Engineering (LEIC)** at **FEUP (Faculdade de Engenharia da Universidade do Porto)**, academic year 2024/2025.

## Team - g16

* Alexandre Santos 202108671
* João Santos 202006525
* Tiago Lourenço 202004374

## Assignments

### [Assignment 1 — Parallel Matrix Multiplication](./assign1) _(Grade: 17.5/20)_

Comparison of different matrix multiplication strategies and their performance characteristics. Implemented in both Java and C++.

**Approaches implemented:**
* **Standard multiplication** — classic `i-j-k` loop order
* **Line multiplication** — `i-k-j` loop reordering to improve cache locality
* **Block multiplication** — tiling/blocking to further reduce cache misses
* **Parallel line multiplication (two variants)** — OpenMP parallelization of the line-based approach

**Technologies:** Java, C++, OpenMP, PAPI (hardware performance counters, L1/L2 cache misses)

The C++ version measures execution time alongside L1 and L2 data cache misses using PAPI, allowing analysis of how each multiplication strategy affects memory hierarchy behavior.

### [Assignment 2 — Secure Distributed Chat System with AI Rooms](./assign2) _(Grade: 17.6/20)_

A multi-user chat application built with Java and secured via SSL/TLS. Supports user registration/login with session tokens, public and AI-powered chat rooms, and real-time messaging.

**Features:**
* **SSL/TLS encryption** — server and client communicate over secure sockets using a self-signed certificate (keystore/truststore)
* **User authentication** — register and login with persistent session tokens stored locally
* **Chat rooms** — create and join text chat rooms; exchange messages in real time
* **AI rooms** — rooms powered by a local LLM via Ollama (Docker); users provide a system prompt that defines the AI bot's behavior
* **Virtual threads** — the server handles each client connection with a Java virtual thread for scalability
* **Command set** — `/back`, `/exit`, `/logout`, `/help` for navigation and session control

**Technologies:** Java, SSL/TLS (javax.net.ssl), Java virtual threads, Ollama (local LLM), JSON-like message protocol

## Repository structure

```
assign1/   # Assignment 1: parallel matrix multiplication (Java + C++ with PAPI/OpenMP)
assign2/   # Assignment 2: secure distributed chat system (Java + SSL/TLS + Ollama)
Week7/     # Week 7 lab work
Week8/     # Week 8 lab work
Week9/     # Week 9 lab work
```

> **Note:** Binary credential files (keystore, truststore, certificates) required to run Assignment 2 are intentionally excluded from this repository. They can be regenerated locally using the `keytool` commands documented in [`assign2/src/README.md`](./assign2/src/README.md).
