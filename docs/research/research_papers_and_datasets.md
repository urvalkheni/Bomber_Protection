# Research Papers, Standards & Engineering Takeaways

Curated academic literature, 3GPP specifications, and datasets relevant to SMS security, OTP abuse, traffic modeling, and `Bomber_Protection` heuristics.

## 1. SMS OTP Security & Fraud Detection Papers

| Paper | Venue | Key Findings & Relevance |
| :--- | :--- | :--- |
| **"On the Insecurity of SMS OTP Messages against Local Attackers"** | NDSS 2021 | Measured 140,586 Android apps; found 36 vulnerable apps (230M+ installs); proposes a secure SMS OTP API design. |
| **"An Empirical Study of SMS OTP in Android Apps" (AUTH-EYE)** | ACM 2019 | Analyzed 3,303 apps; 98.5% violated at least one SMS OTP security rule. |
| **"Fine with 1234?" (OTP-Lint)** | arXiv 2021 | Analyzed 6,431 apps; found 399 using predictable OTPs via weak PRNGs. |
| **"An Empirical Analysis of SMS Scam Detection Systems"** | arXiv 2022 | Largest public SMS scam dataset (**153,551 messages**); benchmarks ML/DL classifiers and adversarial robustness. |
| **"Smish-Checker"** | WACV 2025 | Zero-training LLM-based smishing detection on **12.5M real messages** from Sinch (clusters into 17K campaigns, propagates labels via graph). |
| **"Large-Scale Multilingual SMS Fraud Detection for Telecom Networks"** | ACL 2026 | Multilingual `HAM` / `SPAM` / `SMISHING` classification using fine-tuned embedding models. |

---

## 2. SMS Protocol, Traffic & SS7 Security Literature

| # | Paper / Standard | Venue / Source | Why It Matters |
| :--- | :--- | :--- | :--- |
| 1 | **"A Study of the Short Message Service of a Nationwide Cellular Network"** | ACM IMC 2006 | Definitive empirical SMS traffic study. Models thread duration (**Weibull/Lognormal**), interarrival times (**Gamma**), and static thread behavior (87.1%). Gold standard for baseline traffic modeling. |
| 2 | **"The Short Message Service: Standards, infrastructure and innovation"** | Telecommunications Policy, 2014 | History of GSM 03.40, emergence of SMSC, and why SMS survived 4G/5G. |
| 3 | **"SMS over LTE: Interoperability between legacy and Next Generation Networks"** | IEEE 2010 | Detailed analysis of `IP-SM-GW`, transport-level vs. service-level interworking, and 3GPP Rel-11 architectures. |
| 4 | **"SMS over LTE: services, architecture and protocols"** | HAL / ResearchGate, 2013 | Breaks down all 4 protocol layers (`SM-AL`, `SM-TL`, `SM-RL`, `CM-SM`) with PDU-level detail. |
| 5 | **"Tutorial overview of the short message service within GSM"** | ResearchGate, 2000 | Classic tutorial covering the full GSM signaling stack (`MTP → SCCP → TCAP → MAP`) and SMS procedures. |
| 6 | **"We Know Where You Are!" (Location disclosure via SMS)** | CCD CoE, 2018 | Shows how MAP messages during SMS delivery leak subscriber location (Cell-ID). |
| 7 | **"The Fall of SS7 — How Can the Critical Security Controls Help?"** | GIAC 2017 | Practical SS7/MAP exploitation (`anyTimeInterrogation → provideSubscriberInfo → cell-ID`) mapped to NIST CSF controls. |
| 8 | **"Study of SMS air interface delay in strong and weak signal environments"** | 2013 | Measures air-interface SMS latency (~0.5s increase in weak signal; standard deviation doubles). Useful for timing/burst thresholds. |
| 9 | **3GPP TS 29.002 (MAP specification)** | 3GPP Standard | Source of truth for `MO-ForwardSM`, `MT-ForwardSM`, `SRI-for-SM`, etc. |
| 10 | **3GPP TS 24.011 (SMS protocol)** | 3GPP Standard | Defines `SM-TL` and `SM-RL` layers, TPDU structure, and `CM-SM` sublayer. |

---

## 3. Actionable Ideas for `Bomber_Protection`

1. **Template Clustering & Campaign Graph Propagation (from *Smish-Checker*)**:
   - `Bomber_Protection` already generates `message_hash` and `campaign_id` (e.g., `otp_template_12ab34cd_krxg2`).
   - Next step: Normalize digits/tokens before hashing so rotating OTP codes (`5279 is your OTP...` vs `8412 is your OTP...`) collapse into the same template cluster even across different sender IDs (`[A-Z]{2}-[A-Z0-9]+`).
2. **Interarrival & Burst Modeling (from *ACM IMC 2006* & *Air Interface Delay 2013*)**:
   - Account for weak-signal/SMSC store-and-forward bursts: a short burst of 2–3 legitimate messages can happen when reconnecting to a tower, whereas bombing exhibits sustained low-interarrival rates across **multiple distinct sender clusters**.
3. **Multilingual / Regional Keyword Normalization (from *ACL 2026* & *153K Scam Dataset*)**:
   - Expand template/keyword heuristics beyond English OTP phrasing to handle regional/transliterated OTP templates without requiring heavy on-device ML models.
4. **Local Benchmark Dataset**:
   - Use the **153,551-message SMS scam dataset** (arXiv 2022) alongside exported forensic JSON/CSV attack logs from `Bomber_Protection` to regression-test false positives (`ALLOW` vs `SILENCED` vs `QUARANTINED`).
