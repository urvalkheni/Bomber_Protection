# SMS Protocol Deep Dive (SS7, MAP & LTE/5G)

Understanding how SMS is transported helps explain why SMS works without mobile data, why messages are capped at 160 characters, and why sender IDs/routing behave the way they do in bombing attacks.

## 1. Core Concept

SMS is **not a data service** — it rides on the **SS7 signaling channel** originally built for voice call setup. That is why SMS continues to arrive even when mobile data is turned off.

### End-to-End Path (MO-SMS → MT-SMS)

```text
Phone (MS) ──► BSC ──► MSC ──► SMSC ──► SMS-GMSC ──► HLR (lookup) ──► MSC ──► Phone (MS)

Air Interface : CM-SM sublayer → LAPDm → Physical (SDCCH / SACCH)
Core Network  : MAP MO-ForwardSM (over SS7 TCAP)
SMSC          : Store & Forward, validates TPDU, queries HLR via SRI-for-SM
Delivery      : MAP MT-ForwardSM → MSC → Radio (SMS-DELIVER PDU)
```

---

## 2. Protocol Stack (Bottom-Up)

| Layer | Protocol | Role |
| :--- | :--- | :--- |
| **L1 (Physical)** | MTP Level 1 | 64 kbps DS0 timeslot (or SCTP over IP via SIGTRAN) |
| **L2 (Data Link)** | MTP Level 2 | Reliable sequenced delivery per link |
| **L3 (Network)** | MTP Level 3 | Routing by Destination Point Code (DPC) |
| **L4 (Transport)** | SCCP | Global Title (GT) translation — routes by phone number |
| **L5 (Session)** | TCAP | Transaction management (dialogues between nodes) |
| **L6 (Application)** | MAP | SMS operations: `MO-ForwardSM`, `MT-ForwardSM`, `SRI-for-SM` |
| **L7 (App-specific)** | SM-TL / SM-RL | SMS Transfer Layer (TPDU) + Relay Layer (RP messages) |

### Why 140 Bytes / 160 Characters?
The **TCAP** layer in SS7 caps payload size at **140 bytes** — a hard signaling protocol constraint, not an application choice:
- `140 bytes × 8 bits = 1120 bits`
- `1120 bits / 7 bits per char = 160 characters` (in GSM 7-bit encoding)

---

## 3. Key Network Entities

| Entity | Role |
| :--- | :--- |
| **MS (Mobile Station)** | Phone + SIM; submits/receives SMS via `SDCCH` or `SACCH`. |
| **BSC (Base Station Controller)** | Radio resource management. |
| **MSC (Mobile Switching Center)** | Routes traffic; interfaces with VLR, HLR, and SMSC. |
| **VLR (Visitor Location Register)** | Temporary location data for subscribers in a local area. |
| **HLR (Home Location Register)** | Master subscriber database — tracks which VLR/MSC serves the subscriber. |
| **SMSC (Short Message Service Center)** | Store-and-forward node — accepts, stores, retries, and forwards messages (why SMS works when a phone is offline). |
| **SMS-GMSC (Gateway MSC)** | Entry point from SMSC; queries HLR for routing (`SRI-for-SM`). |
| **SGSN (Serving GPRS Support Node)** | Handles packet-switched (PS) domain SMS when the phone is in data mode. |
| **IP-SM-GW** | Gateway translating between SS7 MAP and IMS SIP for LTE/5G. |

---

## 4. The 4 MAP Procedures for SMS (3GPP TS 29.002)

1. **MO-SMS Transfer** — `MAP_MO_FORWARD_SM` (phone → SMSC)
2. **MT-SMS Transfer** — `MAP_MT_FORWARD_SM` (SMSC → phone)
3. **SMS Alert** — notifies phone/MSC of waiting messages
4. **SMS Waiting Data Set** — reports how many messages are queued

---

## 5. SMS Over LTE / 5G

Because LTE lacks legacy circuit-switched signaling, 3GPP defines two transport mechanisms:
1. **SMS over IMS (VoLTE / 5G)**: Carried as a `SIP MESSAGE` (RFC 3428) over the IMS core. The `IP-SM-GW` translates between MAP (SS7) and SIP.
2. **SMS over SGs (Fallback)**: Uses the `Gm` interface (HTTP-based) to tunnel SMS through the LTE core back to the circuit-switched (CS) domain.

---

## 6. Relevance to `Bomber_Protection`

- **Store-and-Forward Burst Delivery**: Because the SMSC retries and queues messages, a phone coming back online or regaining signal can receive a concentrated burst of queued bomber messages at once.
- **Enterprise DLT / Alphanumeric Sender IDs**: Enterprise gateways connect via SMPP to aggregators/SMSCs, allowing attackers abusing misconfigured OTP endpoints to trigger legitimate-looking rotating alphanumeric sender IDs (e.g., `VM-MARUTI-S`).
- **Offline/Airplane Mode Behavior**: SMS arrives over signaling channels independently of mobile data; device-level protection must operate strictly on local `RECEIVE_SMS` / default SMS role without requiring network connectivity.
