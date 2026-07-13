# Rizora API

Rizora is a stateless facade over ABDM. We store nothing: a request comes in with simple keys,
we translate it into ABDM's shape (encrypting whatever ABDM requires in ciphertext), call ABDM,
and translate the answer back.

- Base URL (local): `http://localhost:8080`
- All requests and responses are `application/json`.

## Authentication

Because we store nothing, **the caller supplies the ABDM session token on every call that needs
one**, in the `X-ABDM-Session-Token` header:

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

Get one from `POST /api/v1/session/token` — the only endpoint that does not take the header, since
it is what produces the token. Send the value with or without a `Bearer ` prefix; either works.

The header is not `Authorization` on purpose. That one is reserved for whatever authenticates
*your hospital to us*, so introducing it later will not disturb the ABDM token.

### The second token

Endpoints that act on a **citizen's existing ABHA profile** — rather than on an enrolment in
progress — need a second token, in `X-ABHA-Token`:

```
X-ABHA-Token: eyJhbGciOiJSUzI1NiIs...
```

The two are not interchangeable. The session token says *which integrator is calling*; the ABHA
token says *whose profile is being touched*. The ABHA token is the `token` that came back when the
citizen's ABHA was created.

Only endpoints whose table below lists `X-ABHA-Token` need it.

Leave the header off and you get a 400 naming it:

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "One or more fields in the request are invalid",
    "details": {
      "X-ABDM-Session-Token": "is required — send the accessToken from POST /api/v1/session/token"
    }
  }
}
```

## Testing it in Postman

1. Start the app: `mvn spring-boot:run` (defaults to the `local` profile, port 8080).
2. Import both files from [`docs/postman/`](postman/):
   - `Rizora.postman_collection.json`
   - `Rizora-Local.postman_environment.json`
3. Select the **Rizora - Local** environment and fill in `clientId`, `clientSecret`,
   `aadhaarNumber` and `mobile`.
4. Run **Session → Generate Token** first. Its test script saves the `accessToken` into the
   `sessionToken` collection variable, which every other request sends in the
   `X-ABDM-Session-Token` header on its own — you never copy a token by hand.
5. Run **ABHA enrolment via Aadhaar → Send OTP**. It saves the `txnId` automatically. Paste the
   code the citizen received into the `otp` environment variable, then run **Create ABHA by
   verifying OTP** — the only value you ever type by hand in the whole flow.

The collection also has an **Examples of failure** folder so you can see the error shapes without
having to break something on purpose.

## Response envelope

Every endpoint answers in the same shape, so a hospital writes one response handler rather than
one per ABDM API.

**One exception:** `GET /abha-card` returns the image bytes on success, since it is a file download.
It still returns this envelope on failure.

**Success** — HTTP 2xx:

```json
{
  "success": true,
  "data": { }
}
```

**Failure** — HTTP 4xx/5xx:

```json
{
  "success": false,
  "error": {
    "code": "ABDM_ERROR",
    "message": "Invalid user credentials",
    "details": { }
  }
}
```

`error.details` carries ABDM's own body verbatim when the failure came from them — we never
swallow their diagnostics. `error.code` is one of:

| Code               | HTTP            | Meaning                                                        |
| ------------------ | --------------- | -------------------------------------------------------------- |
| `VALIDATION_ERROR` | 400             | A field in your request is missing or malformed. `details` maps field → problem. |
| `ABDM_ERROR`       | ABDM's status   | ABDM rejected the call. `details` is ABDM's raw body.          |
| `ENCRYPTION_ERROR` | 500             | We could not encrypt a value with ABDM's public key. Our bug, not yours. |
| `INTERNAL_ERROR`   | 500             | Anything else.                                                  |

---

## `POST /api/v1/session/token`

Exchanges your ABDM client credentials for a session token. Every other endpoint needs the
`accessToken` this returns.

**Request**

```json
{
  "clientId": "your-abdm-client-id",
  "clientSecret": "your-abdm-client-secret"
}
```

| Field          | Required | Notes                            |
| -------------- | -------- | -------------------------------- |
| `clientId`     | yes      | Issued to you by ABDM            |
| `clientSecret` | yes      | Issued to you by ABDM            |

We add `grantType: client_credentials` for you.

**Response** — 200

```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJSUzI1NiIs...",
    "tokenType": "bearer",
    "expiresIn": 1800,
    "refreshToken": "eyJhbGciOiJIUzUxMiIs...",
    "refreshExpiresIn": 0
  }
}
```

`expiresIn` is in seconds. Fetch a new token before it lapses; we do not refresh on your behalf.

**Failure** — 400, bad credentials

```json
{
  "success": false,
  "error": {
    "code": "ABDM_ERROR",
    "message": "Invalid user credentials",
    "details": { "error": { "code": "ABDM-9999: ", "message": "Invalid user credentials" } }
  }
}
```

---

## ABHA enrolment via Biometrics

A different shape from the OTP flows. A biometric device signs its own capture, so there is **no OTP
to send, no transaction to open, and no `txnId` anywhere** — each enrolment is a single call.

### `POST /api/v1/abha/enrollment/biometrics/fingerprint`

Enrols the citizen from a fingerprint.

> **Two values, and only one of them is ours to encrypt.** Send the Aadhaar number in **plaintext** —
> we encrypt it. Send the PID block **exactly as your device produced it** — we relay it untouched.
> It is already encrypted and signed by the device under UIDAI's rules; encrypting it again destroys
> it, and ABDM's rejection will not tell you that is what happened.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "aadhaarNumber": "999999999999",
  "fingerPrintAuthPid": "<PidData>...</PidData>",
  "mobile": "9876543210"
}
```

| Field                | Required | Notes                                                            |
| -------------------- | -------- | ----------------------------------------------------------------- |
| `aadhaarNumber`      | yes      | 12 digits, **plaintext**. We encrypt it.                         |
| `fingerPrintAuthPid` | yes      | The PID block from your device, **verbatim**. We do not touch it.|
| `mobile`             | no       | Plaintext. Omit it and ABDM uses the Aadhaar-linked number.      |

We fill in ABDM's `authMethods: ["bio"]` and the consent block.

**Response** — 200

ABDM's response, passed through untouched — the new ABHA profile and the citizen's `token`.

### `POST /api/v1/abha/enrollment/biometrics/face`

Enrols the citizen from a face capture.

Same division of labour as the fingerprint: **plaintext Aadhaar** (we encrypt it), **PID block
verbatim** (we do not touch it).

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "aadhaarNumber": "999999999999",
  "rdPidData": "<PidData>...</PidData>",
  "mobile": "9876543210"
}
```

| Field           | Required | Notes                                                                |
| --------------- | -------- | --------------------------------------------------------------------- |
| `aadhaarNumber` | yes      | 12 digits, **plaintext**. We encrypt it.                             |
| `rdPidData`     | yes      | The PID block from your RD-compliant face device, **verbatim**.      |
| `mobile`        | no       | Plaintext. Omit it and ABDM uses the Aadhaar-linked number.          |

Note the field is `rdPidData` here, not `fingerPrintAuthPid` — ABDM names them differently per
device, and we keep their names.

**Response** — 200

ABDM's response, passed through untouched.

### `POST /api/v1/abha/enrollment/biometrics/iris`

Enrols the citizen from an iris scan.

Same split again: **plaintext Aadhaar** (we encrypt it), **PID block verbatim** (we do not touch it).

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "aadhaarNumber": "999999999999",
  "irisPid": "<PidData>...</PidData>",
  "mobile": "9876543210"
}
```

| Field           | Required | Notes                                                          |
| --------------- | -------- | --------------------------------------------------------------- |
| `aadhaarNumber` | yes      | 12 digits, **plaintext**. We encrypt it.                       |
| `irisPid`       | yes      | The PID block from your iris device, **verbatim**.             |
| `mobile`        | no       | Plaintext. Omit it and ABDM uses the Aadhaar-linked number.    |

ABDM calls this field `"Pid"` — a name that says nothing about which device it came from, with a
capital letter that is easy to get wrong. You send `irisPid`; we do the renaming.

**Response** — 200

ABDM's response, passed through untouched.

---

### The three biometrics, side by side

All three are one call, on the same ABDM endpoint. The only thing that differs is the PID field's
name, which is ABDM's to choose and ours to get right:

| Endpoint      | You send             | ABDM receives          |
| ------------- | -------------------- | ---------------------- |
| `/fingerprint`| `fingerPrintAuthPid` | `fingerPrintAuthPid`   |
| `/face`       | `rdPidData`          | `rdPidData`            |
| `/iris`       | `irisPid`            | `"Pid"`                |

---

## ABHA verification

**Enrolment creates an ABHA. Verification proves the citizen owns one that already exists.** They are
separate ABDM APIs on separate paths, and their request bodies look almost identical — so be sure
which one you are calling.

The section is organised the way ABDM's own is: first by **what identifies the citizen** (their ABHA
number, mobile, or Aadhaar), then by **how they prove it** (an Aadhaar OTP, a mobile OTP, a password,
a biometric).

### `POST /api/v1/abha/verification/abha-number/aadhaar-otp/otp`

Opens a verification by ABHA number, with an OTP sent by **UIDAI**.

> **Where the OTP lands.** It goes to the mobile linked to the **Aadhaar behind the ABHA** — not
> necessarily the number the citizen uses with their ABHA, and not necessarily one you hold on file.
> If you want the OTP to go to their ABHA-registered mobile instead, that is a different endpoint.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "abhaNumber": "91-1234-1234-1234"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `abhaNumber` | yes | The citizen's 14-digit ABHA number, **plaintext** — we encrypt it. Hyphens optional: `91-1234-1234-1234` and `91123412341234` are both accepted and behave identically. |

**Response** — ABDM's, passed through. It carries a `txnId`.

```json
{
  "success": true,
  "data": { "txnId": "6f1a...-...", "message": "OTP sent to Aadhaar registered mobile ******1234" }
}
```

> **Keep the `txnId`.** The verify step quotes it back, and Rizora stores nothing. Lose it and the
> verification starts over.

---

### `POST /api/v1/abha/verification/abha-number/aadhaar-otp/verify`

Answers the OTP and completes the verification.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f1a...-...",
  "otp": "123456"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `txnId` | yes | The one returned when the OTP was sent. |
| `otp` | yes | The 6-digit code, **plaintext** — we encrypt it. |

There is no `scope` field. It has to match the one the OTP was sent under, there is exactly one right
answer, and getting it wrong does not fail as a scope error — the OTP simply refuses to verify. So the
endpoint supplies it.

**Response** — ABDM's, passed through.

```json
{
  "success": true,
  "data": { "token": "eyJhbGciOi...", "expiresIn": 1800, "refreshToken": "eyJhbGciOi...", "..." : "..." }
}
```

> **That `token` is the point of the whole flow.** It is the **citizen's ABHA token** — what a profile
> call wants in `X-ABHA-Token`. It is **not** a session token and does not replace yours; the two travel
> together on the endpoints that need both. Rizora stores nothing, so it is yours to hold from here.

---

### `POST /api/v1/abha/verification/abha-number/mobile-otp/otp`

Opens a verification by ABHA number, with an OTP sent by **ABDM**.

**The request body is identical to the Aadhaar-OTP endpoint's.** The difference is *where the OTP
lands*:

| Endpoint | Who sends the OTP | Which mobile it reaches |
| -------- | ----------------- | ----------------------- |
| `/aadhaar-otp/otp` | UIDAI | The mobile linked to the **Aadhaar** behind the ABHA — which the citizen may no longer have. |
| `/mobile-otp/otp` | ABDM | The mobile registered against the **ABHA** itself. |

Often the same number. Sometimes not — which is why both exist. Pick by which number you expect the
citizen to be holding.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "abhaNumber": "91-1234-1234-1234"
}
```

**Response** — ABDM's, passed through. It carries a `txnId`, same as above.

---

### `POST /api/v1/abha/verification/abha-number/mobile-otp/verify`

Answers the OTP and completes the verification.

Identical to the Aadhaar-OTP verify — same request body, same response, same `token`. That is the
point: the citizen proved themselves with a different phone, and nothing after that needs to care.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f1a...-...",
  "otp": "123456"
}
```

**Response** — ABDM's, passed through. The `token` is the **citizen's ABHA token**; see the note on the
Aadhaar-OTP verify above.

---

### The two ABHA-number OTP methods, side by side

Same endpoint pair at ABDM, same bodies from you. Everything that differs:

| | `/aadhaar-otp` | `/mobile-otp` |
| --- | --- | --- |
| `scope` | `["abha-login", "aadhaar-verify"]` | `["abha-login", "mobile-verify"]` |
| `loginHint` | `abha-number` | `abha-number` — **the same** |
| `otpSystem` | `aadhaar` (UIDAI sends it) | `abdm` (ABDM sends it) |
| OTP reaches | The Aadhaar-linked mobile | The ABHA-registered mobile |

> The login hint does **not** imply the OTP system. They are two independent fields, and this pair is
> why. If you are choosing between the endpoints, choose on the last row — which phone the citizen is
> actually holding.

---

### `POST /api/v1/abha/verification/abha-number/password/search`

Looks the ABHA up by number, before asking for the password — so you can confirm the number exists and
show the citizen whose account they are about to log into.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "abhaNumber": "91-1234-1234-1234"
}
```

> **This is the only ABHA-number call where the number is *not* encrypted** — ABDM has to read it to
> find the account. Which also makes it the only one where a badly formatted number is reported as a bad
> number, rather than as a citizen who does not exist. If you are unsure whether a number is right, this
> is the endpoint to try it on.

**Response** — ABDM's, passed through. **No `txnId`**: nothing was sent to the citizen, so nothing was
opened. See below.

---

### `POST /api/v1/abha/verification/abha-number/password/verify`

Verifies the password and completes the verification.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "abhaNumber": "91-1234-1234-1234",
  "password": "the citizen's ABHA password"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `abhaNumber` | yes | Plaintext, hyphens optional. Reaches ABDM **unencrypted** — they identify the account from it. |
| `password` | yes | Plaintext to us. **We encrypt it** before it leaves. Never send ciphertext. |

**There is no `txnId` in this flow at all.** No OTP is sent, so nothing is opened, carried, or quoted
back. The two calls are independent — `/verify` works whether or not you called `/search` first. If you
are wiring this after the OTP flows, that is the assumption to drop.

**Response** — ABDM's, passed through. The `token` is the **citizen's ABHA token**, same as the OTP
verifies.

---

### `POST /api/v1/abha/verification/abha-number/face/request`

Opens a face login and returns a transaction.

**No OTP is sent to anyone.** ABDM's endpoint behind this is their `request/otp`, but for a face login
all it does is hand back a `txnId` for the capture to quote. Nothing reaches the citizen's phone.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "abhaNumber": "91-1234-1234-1234"
}
```

**Response** — ABDM's, passed through. Carries the `txnId`. Keep it; we store nothing.

---

### `POST /api/v1/abha/verification/abha-number/face/verify`

Sends the face capture and completes the verification.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f1a...-...",
  "faceAuthPid": "<PidData>...</PidData>"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `txnId` | yes | From `/face/request`. |
| `faceAuthPid` | yes | The PID block from your face device, **exactly as it produced it**. |

> **Send the PID untouched.** It is already encrypted and signed by the device under UIDAI's rules and
> we relay it verbatim. Encrypting it again destroys it, and ABDM's rejection will not tell you that is
> what happened. Nothing on this call is encrypted by us.

> ⚠️ **The field name differs from enrolment.** The ABHA *enrolment* face endpoint takes the identical
> capture as **`rdPidData`**; this login endpoint calls it **`faceAuthPid`**. Same device, same bytes,
> different key — the value is interchangeable, the name is not.

**Response** — ABDM's, passed through. The `token` is the **citizen's ABHA token**.

---

### `POST /api/v1/abha/verification/abha-number/fingerprint/request`

Opens a fingerprint login and returns a transaction. Identical to `/face/request` in every respect
except the scope it runs under — no OTP is sent to anyone.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "abhaNumber": "91-1234-1234-1234"
}
```

---

### `POST /api/v1/abha/verification/abha-number/fingerprint/verify`

Sends the fingerprint capture and completes the verification.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f1a...-...",
  "fingerPrintAuthPid": "<PidData>...</PidData>"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `txnId` | yes | From `/fingerprint/request`. |
| `fingerPrintAuthPid` | yes | The PID block from your fingerprint device, **exactly as it produced it**. |

> **Send the PID untouched.** Already encrypted and signed by the device; we relay it verbatim.
> Nothing on this call is encrypted by us.

**Response** — ABDM's, passed through. The `token` is the **citizen's ABHA token**.

---

### `POST /api/v1/abha/verification/abha-number/iris/request`

Opens an iris login and returns a transaction. Identical to the other two biometrics' `/request` except
the scope — no OTP is sent to anyone.

```json
{
  "abhaNumber": "91-1234-1234-1234"
}
```

---

### `POST /api/v1/abha/verification/abha-number/iris/verify`

Sends the iris capture and completes the verification.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f1a...-...",
  "irisAuthPid": "<PidData>...</PidData>"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `txnId` | yes | From `/iris/request`. |
| `irisAuthPid` | yes | The PID block from your iris device, **exactly as it produced it**. |

> **Send the PID untouched.** Already encrypted and signed by the device; we relay it verbatim.
> Nothing on this call is encrypted by us.

**Response** — ABDM's, passed through. The `token` is the **citizen's ABHA token**.

---

### The PID field names, all of them

Six flows take a device's PID block and **no two of them follow the same rule.** There is nothing to
derive here — this is just what ABDM decided, and it is the single easiest thing to get wrong:

| Flow | Endpoint | PID field |
| ---- | -------- | --------- |
| Enrolment, fingerprint | `/abha/enrollment/biometrics/fingerprint` | `fingerPrintAuthPid` |
| Enrolment, face | `/abha/enrollment/biometrics/face` | `rdPidData` |
| Enrolment, iris | `/abha/enrollment/biometrics/iris` | `irisPid` (ABDM: `"Pid"`) |
| **Verification, fingerprint** | `/abha/verification/abha-number/fingerprint/verify` | `fingerPrintAuthPid` |
| **Verification, face** | `/abha/verification/abha-number/face/verify` | **`faceAuthPid`** |
| **Verification, iris** | `/abha/verification/abha-number/iris/verify` | **`irisAuthPid`** |

The **fingerprint** is the only one whose name survives the trip from enrolment to verification. The
**face** changes (`rdPidData` → `faceAuthPid`) and the **iris** changes completely (`"Pid"` →
`irisAuthPid`). The bytes from the device are interchangeable; the key you put them under is not.

---

### The six ABHA-number methods, side by side

| | `/aadhaar-otp` | `/mobile-otp` | `/password` | `/face` | `/fingerprint` | `/iris` |
| --- | --- | --- | --- | --- | --- | --- |
| Opens with | `/otp` | `/otp` | `/search` | `/request` | `/request` | `/request` |
| Transaction (`txnId`) | yes | yes | **none** | yes | yes | yes |
| ABHA number sent | encrypted | encrypted | **plaintext** | encrypted | encrypted | encrypted |
| Also encrypted | the OTP | the OTP | the password | **nothing** | **nothing** | **nothing** |
| Proof comes from | the citizen's phone | the citizen's phone | the citizen | the device | the device | the device |
| ABDM `authMethods` | `otp` | `otp` | `password` | `face` | **`bio`** | `iris` |
| `scope` on verify | `…aadhaar-verify` | `…mobile-verify` | `…password-verify` | `…aadhaar-face-verify` | `…aadhaar-bio-verify` | `…aadhaar-iris-verify` |

All six end at the same ABDM endpoint and all six answer with the citizen's ABHA token. Every `scope`
above is prefixed with `abha-login`.

---

## Verification by Mobile Number

**Three calls, not two — and the third is not optional.**

Everything above verifies by ABHA number, which identifies exactly one account. **A mobile number does
not.** One number can be registered against several ABHAs, so answering the OTP proves the citizen holds
the phone without saying *which account they meant*. That is why this flow has an extra step.

> ### ⚠️ The `token` from `/mobile/verify` is **not** the citizen's ABHA token
>
> It looks exactly like one — same field name, same JWT shape — and in every ABHA-number flow above,
> that field **is** the real thing. Here it is a **transaction token**: the OTP is answered, but no ABHA
> has been chosen, so there is no citizen yet to have a token.
>
> Send it back on `/select-abha` in the **`X-ABDM-Transaction-Token`** header. Putting it in
> `X-ABHA-Token` fails in a way that mentions neither header.

### `POST /api/v1/abha/verification/mobile/otp`

Sends an OTP, from ABDM's own sender, to the number.

```json
{
  "mobile": "9876543210"
}
```

**Response** — ABDM's, passed through. Carries a `txnId`; both later calls quote it back.

---

### `POST /api/v1/abha/verification/mobile/verify`

Answers the OTP, and lists the ABHAs registered against the number.

```json
{
  "txnId": "6f1a...-...",
  "otp": "123456"
}
```

**Response** — ABDM's, passed through: the ABHAs on that number, and a `token`. **Read the warning
above about what that `token` is.**

---

### `POST /api/v1/abha/verification/mobile/select-abha`

Names which ABHA the citizen meant, and completes the verification. ABDM calls this "Verify User".

**Request**

```
X-ABDM-Session-Token:     eyJhbGciOiJSUzI1NiIs...
X-ABDM-Transaction-Token: eyJhbGciOiJSUzI1NiIs...   ← the token from /mobile/verify
```

```json
{
  "txnId": "6f1a...-...",
  "abhaNumber": "91-1234-1234-1234"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `txnId` | yes | The same transaction, all three calls. |
| `abhaNumber` | yes | One of the ABHAs `/mobile/verify` listed. **Plaintext** — it is a choice among accounts ABDM already named, not a secret. |

**Required even when the number has exactly one ABHA against it.** ABDM has no shortcut for that case,
and the citizen's token does not exist until an account is named.

**Response** — ABDM's, passed through. **This** is where the citizen's real ABHA token comes from, plus
a `refreshToken`.

---

## Verification by Aadhaar Number

Two calls. Unlike a mobile number, an Aadhaar identifies **exactly one ABHA**, so there is nothing to
choose between: no third call, and **no transaction token anywhere in this flow**.

### `POST /api/v1/abha/verification/aadhaar/otp`

Sends a UIDAI OTP to the mobile UIDAI holds against this Aadhaar.

```json
{
  "aadhaarNumber": "999999999999"
}
```

> Note **which phone rings**: the Aadhaar-linked one. Not a number the citizen gave their ABHA, and not
> one you hold. If they no longer have it, this flow cannot complete — use an ABHA-number method instead.

**Response** — ABDM's, passed through. Carries a `txnId`.

---

### `POST /api/v1/abha/verification/aadhaar/verify`

Answers the OTP and completes the verification.

```json
{
  "txnId": "6f1a...-...",
  "otp": "123456"
}
```

**Response** — ABDM's, passed through. The `token` here **is** the citizen's ABHA token. (In the *mobile*
flow, the same field at the same step is not — see the warning above.)

---

### This flow and `abha-number/aadhaar-otp` are one field apart

Worth seeing, because it explains the shape of this whole section:

```
POST /profile/login/request/otp
  aadhaar     → {"scope":["abha-login","aadhaar-verify"], "loginHint":"aadhaar",     "loginId":"…", "otpSystem":"aadhaar"}
  abha-number → {"scope":["abha-login","aadhaar-verify"], "loginHint":"abha-number", "loginId":"…", "otpSystem":"aadhaar"}
```

Same scope. Same OTP system. Same endpoint. **`loginHint` alone** decides whether the encrypted `loginId`
is read as an Aadhaar or an ABHA number — and therefore which citizen gets verified. Both flows send the
OTP to the same phone, so a mix-up does not fail loudly; it verifies the wrong person or nobody.

This is why the login hint and the OTP system are never treated as a pair anywhere in Rizora.

---

### The three tokens

Rizora now carries three distinct bearer tokens, and they are not interchangeable:

| Token | You send it as | We send ABDM | Says |
| ----- | -------------- | ------------ | ---- |
| Session | `X-ABDM-Session-Token` | `Authorization` | which **integrator** is calling |
| ABHA | `X-ABHA-Token` | `X-token` | which **citizen** the call acts for |
| Transaction | `X-ABDM-Transaction-Token` | `T-token` | which **login in progress** — only `/mobile/select-abha` |

The last two are the pair to be careful with: ABDM returns both in a field called `token`.

---

## ABHA enrolment via Driving Licence

A separate flow from the Aadhaar one, and **it runs on a different ABDM gateway.**

### `POST /api/v1/abha/enrollment/driving-licence/session/token`

Mints the session token this flow runs on.

> **This is not the same token as `POST /api/v1/session/token`.** The driving-licence APIs sit on
> ABDM's older v0.5 gateway, which issues its own token; the two are not interchangeable. Use the
> `accessToken` from *this* endpoint for the rest of the driving-licence flow, and the v3 one
> everywhere else.

**Request** — no session header; this is what produces one

```json
{
  "clientId": "your-abdm-client-id",
  "clientSecret": "your-abdm-client-secret"
}
```

Same credentials as the v3 session API. We add `grantType: client_credentials` for you.

**Response** — 200

ABDM's response, passed through untouched.

```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJSUzI1NiIs...",
    "expiresIn": 1800,
    "refreshExpiresIn": 1800,
    "refreshToken": "eyJhbGciOiJIUzUxMiIs...",
    "tokenType": "bearer"
  }
}
```

Note the old gateway reports errors in its own format — a bad credential comes back as
`{"code": "1923", "message": "Invalid client id and secret"}`, where v3 says
`{"code": "ABDM-9999: ", "message": "Invalid user credentials"}`. Both reach you the same way, under
`error.details`.

### `POST /api/v1/abha/enrollment/driving-licence/otp`

Opens the enrolment with an OTP to the citizen's mobile. The licence details come later, once the
mobile is proven — this route starts from the phone, not from the licence.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "mobile": "9876543210"
}
```

| Field    | Required | Notes                                              |
| -------- | -------- | -------------------------------------------------- |
| `mobile` | yes      | The 10-digit number, **plaintext**. We encrypt it. |

**Response** — 200

ABDM's response, passed through untouched. Keep the `txnId` — the rest of the flow needs it.

### `POST /api/v1/abha/enrollment/driving-licence/otp/verify`

Answers the OTP, proving the citizen owns the mobile the enrolment was opened with.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "dl-txn-123",
  "otp": "123456"
}
```

| Field   | Required | Notes                                                             |
| ------- | -------- | ------------------------------------------------------------------ |
| `txnId` | yes      | The `txnId` from the send-OTP step                                |
| `otp`   | yes      | The 6-digit code sent to the mobile, **plaintext**. We encrypt it.|

ABDM also wants a timestamp in this body, in a format that is not the one they use in headers, read
in Indian time. We stamp it for you.

**Response** — 200

ABDM's response, passed through untouched.

### `POST /api/v1/abha/enrollment/driving-licence/enrolment-number`

Sends the citizen's licence details and creates the enrolment number, once their mobile is proven.

> **Nothing here is encrypted.** Unlike the Aadhaar flow, ABDM takes the licence number and the
> citizen's details in plaintext on this endpoint. Do not encrypt them yourself.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "dl-txn-123",
  "drivingLicenceNumber": "DL-0420110149646",
  "firstName": "Asha",
  "lastName": "Devi",
  "dob": "01-01-1990",
  "gender": "F",
  "frontSidePhoto": "<base64>",
  "address": "12 MG Road",
  "state": "Karnataka",
  "district": "Bengaluru",
  "pinCode": "560001"
}
```

| Field                  | Required | Notes                                                        |
| ---------------------- | -------- | ------------------------------------------------------------- |
| `txnId`                | yes      | The enrolment already in progress                            |
| `drivingLicenceNumber` | yes      | ABDM calls this `documentId`; we set the document type for you |
| `firstName`            | yes      |                                                              |
| `middleName`           | no       |                                                              |
| `lastName`             | no       | Optional — single-name citizens are common                   |
| `dob`                  | yes      | Passed to ABDM **verbatim**; we do not reformat it           |
| `gender`               | yes      | Passed to ABDM **verbatim**                                  |
| `frontSidePhoto`       | yes      | The licence, base64-encoded. We relay the bytes as given.    |
| `backSidePhoto`        | no       |                                                              |
| `address`              | no       |                                                              |
| `state`                | no       |                                                              |
| `district`             | no       |                                                              |
| `pinCode`              | no       | 6 digits, when sent                                          |

Any optional field you leave out is **omitted from the request to ABDM**, not sent as null.

We fill in `documentType: DRIVING_LICENCE` and the consent block (`abha-enrollment`, version `1.4`).

**Response** — 200

ABDM's response, passed through untouched — it carries the `enrolmentNumber`.

---

## ABHA enrolment via Aadhaar

Two steps. Step 1 sends an OTP to the citizen's Aadhaar-linked mobile and opens a transaction;
step 2 answers that OTP and creates the ABHA.

**Send Aadhaar numbers and OTPs in plaintext.** We RSA-encrypt them with ABDM's public key before
they leave us. Do not encrypt anything yourself.

---

## `POST /api/v1/abha/enrollment/aadhaar/otp`

Step 1. Sends the OTP that opens an ABHA enrolment.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "identifierType": "AADHAAR",
  "identifierValue": "999999999999"
}
```

| Field             | Required | Notes                                                                 |
| ----------------- | -------- | --------------------------------------------------------------------- |
| `identifierType`  | yes      | `AADHAAR`. This endpoint opens an enrolment by Aadhaar, so nothing else is accepted here — to send an OTP to a *mobile* during an enrolment, use `/aadhaar/mobile/otp` below. |
| `identifierValue` | yes      | The 12-digit Aadhaar number, **plaintext**. We encrypt it.            |
| `txnId`           | no       | Omit for the first OTP. Pass one back only when re-requesting an OTP for an enrolment already open. |

We fill in ABDM's `scope`, `loginHint` and `otpSystem` for you — those three have to agree with
each other and with the identifier type, and getting the combination wrong is a rejection.

**Response** — 200

ABDM's response, passed through untouched. The `txnId` in it is what the next step of the
enrolment needs, so hold on to it.

```json
{
  "success": true,
  "data": {
    "txnId": "6f7ea1c5-...",
    "message": "OTP sent to Aadhaar registered mobile number ending ******1234"
  }
}
```

**Failure** — 400, the Aadhaar number is malformed

We check the shape before calling ABDM. Once the value is encrypted, ABDM's rejection cannot tell
you which field was wrong, so this is caught here instead.

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "One or more fields in the request are invalid",
    "details": {
      "identifierValue": "identifierValue must be a 12-digit Aadhaar number when identifierType is AADHAAR"
    }
  }
}
```

---

## `POST /api/v1/abha/enrollment/aadhaar/enrol`

Step 2. Answers the OTP and creates the ABHA.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f7ea1c5-...",
  "otp": "123456",
  "mobile": "9876543210"
}
```

| Field   | Required | Notes                                                                    |
| ------- | -------- | ------------------------------------------------------------------------ |
| `txnId` | yes      | The `txnId` from step 1                                                  |
| `otp`   | yes      | The 6-digit code the citizen received, **plaintext**. We encrypt it.     |
| `mobile`| no       | The number the citizen wants ABHA communication on, plaintext (ABDM does not encrypt this one). Omit it and ABDM uses the mobile already linked to the Aadhaar. |

We fill in ABDM's nested `authData` / `authMethods` / `consent` structure, including the consent
code and version, so you never send it.

**Response** — 200

ABDM's response, passed through untouched: the new ABHA profile plus the citizen's `token` and
`refreshToken`.

```json
{
  "success": true,
  "data": {
    "txnId": "6f7ea1c5-...",
    "ABHAProfile": {
      "abhaNumber": "91-1234-5678-9012",
      "abhaType": "STANDARD",
      "firstName": "...",
      "phrAddress": ["...@sbx"]
    },
    "isNew": true,
    "token": "eyJhbGciOiJSUzI1NiIs...",
    "refreshToken": "eyJhbGciOiJIUzUxMiIs...",
    "message": "..."
  }
}
```

**Failure** — 400, malformed OTP

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "One or more fields in the request are invalid",
    "details": {
      "otp": "otp must be the 6-digit code sent to the citizen"
    }
  }
}
```

---

## `POST /api/v1/abha/enrollment/aadhaar/mobile/otp`

Sends an OTP to a mobile number during an enrolment already in progress, so the citizen can prove
they own it.

Note the OTP here comes from **ABDM's own sender**, not from UIDAI — a different system to the one
that sent the Aadhaar OTP. You do not have to care: we pair the login hint, the OTP system and the
scope correctly for you.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f7ea1c5-...",
  "mobile": "9876543210"
}
```

| Field    | Required | Notes                                                             |
| -------- | -------- | ----------------------------------------------------------------- |
| `txnId`  | yes      | The transaction from the Aadhaar enrolment already in progress    |
| `mobile` | yes      | The 10-digit number, **plaintext**. We encrypt it.                |

**Response** — 200

ABDM's response, passed through untouched.

---

## `POST /api/v1/abha/enrollment/aadhaar/mobile/verify`

Answers the mobile OTP, proving the citizen owns the number.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f7ea1c5-...",
  "otp": "123456"
}
```

| Field   | Required | Notes                                                            |
| ------- | -------- | ---------------------------------------------------------------- |
| `txnId` | yes      | The transaction the mobile OTP was sent against                  |
| `otp`   | yes      | The 6-digit code sent to the mobile, **plaintext**. We encrypt it.|

ABDM also wants a timestamp inside this body, in a format that is *not* the one they use in
headers, read in Indian time. We stamp it for you — there is nothing for you to send.

**Response** — 200

ABDM's response, passed through untouched.

---

## `GET /api/v1/abha/enrollment/aadhaar/address-suggestions`

Lists the ABHA addresses the citizen could claim, for them to pick from.

**Request**

```
GET /api/v1/abha/enrollment/aadhaar/address-suggestions?txnId=6f7ea1c5-...
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

| Parameter | Required | Notes                                                  |
| --------- | -------- | ------------------------------------------------------- |
| `txnId`   | yes      | Query parameter. The enrolment already in progress.    |

A `GET` with no body, so `txnId` is a query parameter. ABDM wants it in a header instead — that is
handled for you.

**Response** — 200

ABDM's response, passed through untouched.

```json
{
  "success": true,
  "data": {
    "txnId": "6f7ea1c5-...",
    "abhaAddressList": ["citizen1@sbx", "citizen.2@sbx"]
  }
}
```

---

## `POST /api/v1/abha/enrollment/aadhaar/abha-address`

Claims the ABHA address the citizen chose — normally one of the suggestions above.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

```json
{
  "txnId": "6f7ea1c5-...",
  "abhaAddress": "citizen1@sbx"
}
```

| Field         | Required | Notes                                                                  |
| ------------- | -------- | ----------------------------------------------------------------------- |
| `txnId`       | yes      | The enrolment already in progress                                       |
| `abhaAddress` | yes      | The address the citizen chose                                           |
| `preferred`   | no       | `true`/`false`. Defaults to `true`, which is what an enrolment wants — this is usually their first and only address. ABDM spells this as `1`/`0`; we encode it. |

We do not shape-check `abhaAddress`. ABDM owns the rules for what makes a valid one and revises
them, and rejecting an address they would have accepted is worse than passing it on and relaying
their answer.

**Response** — 200

ABDM's response, passed through untouched.

---

## `POST /api/v1/abha/enrollment/aadhaar/email/verification-link`

Emails the citizen a link to verify an email address on their ABHA.

**This is the first endpoint that needs both tokens.** It acts on an ABHA that already exists, not
on an enrolment in progress, so ABDM wants the citizen's own token alongside yours.

**Request**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...   ← yours, from /api/v1/session/token
X-ABHA-Token:         eyJhbGciOiJSUzI1NiIs...   ← the citizen's, from the enrol response's `token`
```

```json
{
  "email": "citizen@example.com"
}
```

| Field   | Required | Notes                                                  |
| ------- | -------- | ------------------------------------------------------- |
| `email` | yes      | The address to verify, **plaintext**. We encrypt it.   |

There is no `txnId` here — the citizen is identified by their ABHA token, not by an open transaction.

**Response** — 200

ABDM's response, passed through untouched. The citizen receives the link by email; verification
happens when they click it, not through this API.

---

## Find ABHA

**Verification starts from an ABHA you can already name. This starts from a mobile number and asks
ABDM what exists.** The citizen may have several ABHAs on that number, so you search, pick one, and only
then does the citizen prove it is theirs.

Three calls: `/search` → `/challenge` → `/verify`.

### `POST /api/v1/abha/find/search`

Finds the ABHAs registered against a mobile number.

```json
{
  "mobile": "9876543210"
}
```

**Response** — ABDM's, passed through. **A list**, not one account. Each entry carries its own `txnId`;
keep the one from the entry you mean to use.

---

### `POST /api/v1/abha/find/challenge`

Opens the challenge on the ABHA you chose — **by its position in the search results**.

```json
{
  "txnId": "<from /search>",
  "index": "0",
  "authMethod": "MOBILE_OTP"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `txnId` | yes | From the search result you picked. |
| `index` | yes | **A position, not an identifier** — where that ABHA sat in the list, counting from 0. |
| `authMethod` | yes | `MOBILE_OTP`, `AADHAAR_OTP`, `FINGERPRINT`, `FACE` or `IRIS`. |

> **`index` is genuinely a position.** ABDM sends it as the `loginId` under `loginHint: "index"` — the
> only place in this API where the "identifier" is a list offset. We RSA-encrypt it, which is ceremony
> rather than secrecy (there is nothing secret about `0`), but ABDM rejects it in plaintext.

**Response** — ABDM's, passed through, with a **new `txnId`**. Use *that* one to verify, not the search's.

| `authMethod` | OTP goes to | Proved with |
| ------------ | ----------- | ----------- |
| `MOBILE_OTP` | the mobile you searched | an `otp` |
| `AADHAAR_OTP` | the Aadhaar-linked mobile | an `otp` |
| `FINGERPRINT` / `FACE` / `IRIS` | *nothing is sent* | a `pid` from the device |

---

### `POST /api/v1/abha/find/verify`

Answers the challenge and completes the find.

```json
{
  "txnId": "<from /challenge>",
  "authMethod": "MOBILE_OTP",
  "otp": "123456"
}
```

Or, for a biometric:

```json
{
  "txnId": "<from /challenge>",
  "authMethod": "FACE",
  "pid": "<PidData>...</PidData>"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `txnId` | yes | From `/challenge` — **not** the search's. |
| `authMethod` | yes | The same one you opened the challenge with. |
| `otp` | for the OTP methods | The 6-digit code, plaintext. We encrypt it. |
| `pid` | for the biometric methods | The device's PID block, **untouched**. We relay it verbatim and pick the right key for it (`fingerPrintAuthPid` / `faceAuthPid` / `irisAuthPid`). |

Send the wrong one for the method and you get a 400 naming the field — not ABDM's rejection, which would
describe a bad OTP you never sent.

**Response** — ABDM's, passed through. The `token` is the **citizen's ABHA token**.

---

### ⚠️ The two halves of this flow use *different* scopes

Everywhere else in Rizora, the call that requests a challenge and the call that answers it must send the
**identical** scope — ABDM matches the two halves on it. **Find ABHA is the exception:**

```
/challenge → scope: ["abha-login", "search-abha", "mobile-verify"]
/verify    → scope: ["abha-login",                "mobile-verify"]   ← search-abha is dropped
```

That is ABDM's design, not a slip — all six of their sample bodies do it, across every auth method.
It matters to you only if you are reading their raw API; Rizora handles it. But if you ever hand-roll one
of these calls, sending `search-abha` on the verify will fail as *a rejected OTP*, and you will spend a
day looking at the wrong thing.

---

## ABHA Address Verification

**A different family of ABDM endpoints, not a variation on the ones above.** Everything so far talks to
`/profile/login/...`. This talks to `/phr/web/login/...` — ABDM's personal-health-record surface.

An ABHA **number** identifies the account (14 digits). An ABHA **address** is the handle the citizen
actually types to reach their own record: `someone@sbx`.

> The request bodies here are the same five fields as the ABHA-number flows, which is exactly what makes
> them confusable. But the **scope is `abha-address-login`**, not `abha-login`, and the **paths do not
> overlap at any point**. An OTP sent under the wrong scope to the wrong path is rejected in a way that
> names neither.

Five calls: ask how the address can be proved → send the OTP → answer it → read the record or get the card.

### `POST /api/v1/abha/verification/abha-address/search`

Asks which ways this ABHA address can be proved. Worth calling first — what is available depends on what
the citizen has linked to the address.

```json
{
  "abhaAddress": "singh128@sbx"
}
```

> **The address is plaintext here and encrypted on the next call.** Both are right: this asks *how* the
> address could be proved, which is not a secret. The next call *begins* proving it, which is.

---

### `POST /api/v1/abha/verification/abha-address/otp`

Sends the OTP.

```json
{
  "abhaAddress": "singh128@sbx",
  "authMethod": "MOBILE_OTP"
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `abhaAddress` | yes | Plaintext — **we encrypt it**. |
| `authMethod` | yes | One of `MOBILE_OTP`, `AADHAAR_OTP`, `FINGERPRINT`, `FACE`, `IRIS`. All five ABDM offers. |

**The two OTP methods differ in one thing: which phone rings.**

| `authMethod` | Who sends the OTP | Which mobile it reaches |
| ------------ | ----------------- | ----------------------- |
| `MOBILE_OTP` | ABDM | The mobile registered against the **ABHA address**. |
| `AADHAAR_OTP` | UIDAI | The mobile linked to the **Aadhaar** behind it — which the citizen may no longer have. |

On the wire that is `scope: [abha-address-login, mobile-verify]` + `otpSystem: abdm`, against
`scope: [abha-address-login, aadhaar-verify]` + `otpSystem: aadhaar`. Everything else — the endpoint,
the `loginHint`, the encrypted address — is identical.

### ⚠️ The biometric methods run under a *different* flow scope

This is ABDM's, not ours, and it is the single strangest thing in the API:

```
MOBILE_OTP   → scope ["abha-address-login", "mobile-verify"]
AADHAAR_OTP  → scope ["abha-address-login", "aadhaar-verify"]
FINGERPRINT  → scope ["abha-login",         "aadhaar-bio-verify"]    ← not abha-address-login
FACE         → scope ["abha-login",         "aadhaar-face-verify"]   ← nor this one
IRIS         → scope ["abha-login",         "aadhaar-iris-verify"]   ← nor this one
```

Same endpoint. Same `loginHint: "abha-address"` throughout. Different *flow* scope.

On first sight it looks like a copy-paste from the ABHA-number login, and ABDM's fingerprint sample
carries marks of exactly that (its own cURL says `aadhaar-face-verify` on a fingerprint call, and points
at `/profile/login/verify` rather than the PHR path). **But all three biometrics do the same thing,
independently and cleanly — that makes it the rule, not a slip.** So Rizora sends what ABDM specified,
per method.

You never see this; Rizora handles it. It matters only if you hand-roll the call — and a wrong flow scope
does not fail at send. It fails at verify, reported as a rejected capture.

### The three PID keys on this endpoint

You send `pid`; we choose the key ABDM wants. None of the three implies another:

| `authMethod` | ABDM's auth block | ABDM's PID field |
| ------------ | ----------------- | ---------------- |
| `FINGERPRINT` | `bio` | `fingerPrintAuthPid` |
| `FACE` | `face` | `faceAuthPid` |
| `IRIS` | `iris` | `irisAuthPid` |

Note the iris: **`irisAuthPid` here, but `"Pid"` (capital P) on the ABHA *enrolment*.** Same capture,
same device, two unrelated names — see the PID table earlier in this document.

**Response** — ABDM's, passed through. Carries a `txnId`.

---

### `POST /api/v1/abha/verification/abha-address/verify`

Answers the OTP.

```json
{
  "txnId": "6f1a...-...",
  "authMethod": "MOBILE_OTP",
  "otp": "123456"
}
```

Send an `otp` for the OTP methods, or a `pid` for the biometric ones — `authMethod` decides which, and
sending the wrong one gets a 400 naming the field rather than ABDM's rejection.

```json
{
  "txnId": "6f1a...-...",
  "authMethod": "FINGERPRINT",
  "pid": "<PidData>...</PidData>"
}
```

**Response** — ABDM's, passed through. It carries the **citizen's token**, which is what the calls below
want in `X-ABHA-Token`. An ABHA address identifies exactly one citizen, so unlike the mobile-number flow
there is nothing more to choose first.

> **ABDM nests that token differently depending on the method** — `token` at the root for the OTP flows,
> and inside a `tokens` object for the biometric one. We pass their response through untouched, so read
> whichever your method returns.

---

### `GET /api/v1/abha/verification/abha-address/profile`

Reads the health record behind the address. **Needs both tokens.**

> Not the same as `GET /api/v1/abha/profile`. That one is the ABHA *account*; this is the *PHR* behind
> the address. Different endpoint, different content.

---

### `GET /api/v1/abha/verification/abha-address/qr-code`

Downloads the **PHR QR code**. **Needs both tokens.**

> Not the same as `GET /api/v1/abha/profile/qr-code`. That is the ABHA *account's* QR code; this is the
> PHR's. Different endpoint, different image.

Answers with bytes rather than the JSON envelope, under the content type ABDM sent.

---

### `GET /api/v1/abha/verification/abha-address/card`

Downloads the **PHR card**. **Needs both tokens.**

> ABDM calls this the `phr-card`, and it is **not** the ABHA card at `/api/v1/abha/profile/abha-card`.
> Different endpoint, different image.

Answers with bytes rather than the JSON envelope, under the content type ABDM sent.

> **One thing to confirm on sandbox:** ABDM's own sample sends this call with *no* session token — only
> the citizen's. We send both, on the grounds that an extra valid `Authorization` header is far likelier
> to be ignored than a missing required one is to be forgiven. If ABDM objects, it is a one-line fix.

---

## Profile Management

Reading and editing a citizen's ABHA profile — four calls on a record that already exists, in any order.

> ### ⚠️ These endpoints moved
>
> `GET /api/v1/abha/enrollment/aadhaar/profile` → **`GET /api/v1/abha/profile`**
> `GET /api/v1/abha/enrollment/aadhaar/abha-card` → **`GET /api/v1/abha/profile/abha-card`**
>
> They were never enrolment steps: they act on a profile that already exists, whether it was *enrolled*
> or *verified* into being. The old paths now return **404**.

**Every endpoint here needs both tokens** — yours, and the citizen's. That is what makes it profile
management: the citizen must already have proved who they are, by enrolling or by verifying.

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...   ← yours
X-ABHA-Token:         eyJhbGciOiJSUzI1NiIs...   ← the citizen's
```

---

### `GET /api/v1/abha/profile`

Reads the citizen's ABHA profile. No body, no parameters.

**Response** — ABDM's, passed through.

```json
{
  "success": true,
  "data": {
    "ABHANumber": "91-1234-5678-9012",
    "preferredAbhaAddress": "citizen1@sbx",
    "firstName": "..."
  }
}
```

---

### `PATCH /api/v1/abha/profile/photo`

Changes the photo on the citizen's ABHA. **Note the verb: PATCH, not POST** — on the same path the GET
above reads from. ABDM enforces it; a POST here gets a 405 from us.

```json
{
  "profilePhoto": "/9j/4AAQSkZJRgABAQ..."
}
```

| Field | Required | Notes |
| ----- | -------- | ----- |
| `profilePhoto` | yes | The photo, **Base64** — *not* encrypted. See below. |

> **The photo is not encrypted, and it cannot be.**
>
> ABDM's own sample names this field `{{encrypted profile photo}}`, which is misleading. RSA-OAEP with
> their 4096-bit key carries at most **470 bytes** of plaintext; any real photo is orders of magnitude
> larger, and their spec has no chunking scheme. Encrypting it is not merely wrong — it is impossible,
> and the call would fail outright rather than misbehave.
>
> Send Base64, exactly as the driving-licence enrolment already sends its photos. We relay it untouched.

Only the photo changes. Nothing else on the profile is touched.

---

### `GET /api/v1/abha/profile/qr-code`

Downloads the citizen's ABHA QR code.

**Answers with bytes, not the JSON envelope** — under whatever content type ABDM sent. We have
deliberately *not* assumed it is an image: if ABDM answers with JSON here, that JSON reaches you
verbatim.

```
Content-Type: image/png
Content-Disposition: attachment; filename="abha-qr-code.png"

<the bytes ABDM sent>
```

---

### `GET /api/v1/abha/profile/abha-card`

Downloads the citizen's ABHA card as an image.

> **Along with the QR code, one of only two endpoints that does not answer in the JSON envelope.** On
> success it returns the image bytes themselves, so you can save or serve the file directly. On failure
> it still returns the usual `{success, error}` JSON — so branch on the response's content type.

```
Content-Type: image/png
Content-Disposition: attachment; filename="abha-card.png"

<the image bytes>
```

The content type is whatever ABDM declared — they serve PNG today, and we relay rather than assume.

**Failure** — still JSON

```json
{
  "success": false,
  "error": {
    "code": "ABDM_ERROR",
    "message": "...",
    "details": { }
  }
}
```

---

## Benefit — Link and De-link

Putting an ABHA onto a benefit scheme, and taking it off again.

> ### ⚠️ Read this before you call `/de-link`
>
> **ABDM does both of these on one endpoint**, separated by a single word in the request body
> (`"scope": ["link"]` vs `"scope": ["de-link"]`). Everything else about the two calls — path, method,
> headers, identifier, encryption — is identical. Send the wrong word and ABDM **does the opposite thing
> to a real citizen and answers `200`**. There is no validation error, no 4xx, nothing in the response
> that tells you.
>
> **Rizora splits them into two URLs** so a mistyped JSON value cannot reverse the meaning of your
> request. You choose link or de-link by choosing what to call, and a typo in a path is a 404 rather than
> a silent de-linking. The scope is not a field you can send.

**Three ways to name the citizen**, and `identifier` says which. Exactly one — sending two is **refused**,
not resolved, because two identifications may be two different people and we will not guess which one you
meant.

| `identifier` | The citizen is named by | Also send |
|---|---|---|
| `ABHA_TOKEN` | their own token, in a header | `X-ABHA-Token` |
| `ABHA_NUMBER` | their 14-digit ABHA number | `abhaNumber` in the body |
| `XML_UID` | the UID from an Aadhaar offline e-KYC XML | `xmlUid` in the body |

`benefitName` is required on every call. It names the scheme, we relay it to ABDM verbatim, and we do not
validate it — the set of valid names is ABDM's and it will change without us.

---

### `POST /api/v1/abha/benefit/link`
### `POST /api/v1/abha/benefit/de-link`

Same body, same rules. The URL is the only thing that decides which happens.

**Headers**

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...   ← always
X-ABHA-Token:         eyJhbGciOiJSUzI1NiIs...   ← only when identifier is ABHA_TOKEN
```

**Request** — by the citizen's own token. Nothing in the body names them.

```json
{
  "benefitName": "PMJAY",
  "identifier": "ABHA_TOKEN"
}
```

**Request** — by ABHA number. Hyphens are fine; we strip them before encrypting.

```json
{
  "benefitName": "PMJAY",
  "identifier": "ABHA_NUMBER",
  "abhaNumber": "91-1234-1234-1234"
}
```

**Request** — by Aadhaar offline e-KYC XML UID.

```json
{
  "benefitName": "PMJAY",
  "identifier": "XML_UID",
  "xmlUid": "uid-from-your-offline-ekyc"
}
```

**Response** — ABDM's, passed through.

**Errors.** Two identifications on one request is a `VALIDATION_ERROR`, and the message names the one that
does not belong:

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "details": {
      "X-ABHA-Token": "X-ABHA-Token does not belong with identifier ABHA_NUMBER — that identifier names the citizen a different way, and sending two identifications means we cannot know which citizen you meant. Send only the one this identifier calls for"
    }
  }
}
```

**What we send ABDM.** `abhaNumber` and `xmlUid` are RSA-encrypted; `benefitName` becomes their
`BENEFIT_NAME` header. Note `loginHint: "xmlUid"` — camelCase, unlike every other login hint ABDM uses.

```
POST /abha/api/v3/profile/benefit/linkAndDelink
BENEFIT_NAME: PMJAY

{"scope": ["link"], "loginHint": "abha-number", "loginId": "<encrypted>"}
```

---

## Benefit — Search

Asking what a citizen's standing is against a benefit scheme. Nothing here changes anything.

**Two ways to ask, and they are not variants of one call.** ABDM built them differently, and the
difference matters to you:

| | `POST /search` | `GET /abha/{abhaNumber}` |
|---|---|---|
| The ABHA number is | **RSA-encrypted**, in the body | **plaintext, in the URL** |
| Names the scheme | yes, `benefitName` | **no** — ABDM sends none |
| Also accepts | an `xmlUid` | ABHA number only |

**Prefer the POST.** It is the only one of the two that keeps the citizen's number out of a URL — and
URLs are logged where bodies are not: access logs, proxies, anything sitting between you and us and
between us and ABDM. The GET sends the very same number in the clear, one path away from the POST that
seals it under RSA. That inconsistency is ABDM's; we relay both faithfully rather than "fixing" either.

There is **no search by the citizen's token**. ABDM does not offer one, so `identifier` here takes only
`ABHA_NUMBER` or `XML_UID` — `ABHA_TOKEN` is rejected, unlike on the link calls.

---

### `POST /api/v1/abha/benefit/search`

**Request**

```json
{
  "benefitName": "PMJAY",
  "identifier": "ABHA_NUMBER",
  "abhaNumber": "91-1234-1234-1234"
}
```

or

```json
{
  "benefitName": "PMJAY",
  "identifier": "XML_UID",
  "xmlUid": "uid-from-your-offline-ekyc"
}
```

Exactly one identifier. Sending both is a `VALIDATION_ERROR` naming the one that does not belong — an
answer about the wrong citizen looks exactly like an answer about the right one, so we refuse rather than
guess.

**What we send ABDM.** Note the scope is `search` — **not** `search-abha`, which belongs to the Find ABHA
login flow and means something else entirely.

```
POST /abha/api/v3/profile/benefit/search
BENEFIT_NAME: PMJAY

{"scope": ["search"], "loginHint": "abha-number", "loginId": "<encrypted>"}
```

---

### `GET /api/v1/abha/benefit/abha/{abhaNumber}`

Searches by ABHA number alone. No body, no `benefitName`.

```
GET /api/v1/abha/benefit/abha/91-1234-1234-1234
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

Hyphens are accepted and stripped before the URL is built. A malformed number is a `400`, not a `500`.

**What we send ABDM** — the number in the clear, and no scheme named at all:

```
GET /abha/api/v3/profile/benefit/abha/91123412341234
```

---

## ⚠️ The benefit header is spelled two different ways

ABDM asks for the benefit scheme under **two genuinely different header names**. This is not a
capitalisation quirk — an underscore is not a hyphen, and a server matching on one will not see the other.

| ABDM request | Header |
|---|---|
| `/profile/benefit/linkAndDelink`, `/profile/benefit/search` | `BENEFIT_NAME` (**underscore**) |
| `/enrollment/enrol/byAadhaar`, `/enrollment/profile/children` | `Benefit-Name` (**hyphen**) |
| `PATCH /profile/account` — **benefit profile update** | `BENEFIT_NAME` (**underscore**) |
| `PATCH /profile/account` — **child update** | `Benefit-Name` (**hyphen**) |

**Yes, the last two rows are the same endpoint.** ABDM's collection sends the underscored header when
that path updates a profile against a benefit, and the hyphenated one when it updates a child — same URL,
same verb, two different headers. That is a contradiction in their documentation, not a rule, and one of
the two is presumably already broken on their side. We copy each sample as written rather than guess which.

You never have to think about any of this: **you always send `benefitName` in the body** (or as a query
parameter, for the children list) and Rizora picks the header that request's sample specifies. It is
documented only so a wire capture makes sense — and because sending the wrong one is invisible: the header
simply would not arrive, and ABDM would answer as though no scheme had been named.

(ABDM also writes it `BENEFIT-NAME` on one call. HTTP field names are case-insensitive, so that is the
same header as `Benefit-Name`.)

---

## Benefit — Demographic Authentication

Enrolling a citizen for an ABHA by matching their demographics against UIDAI.

> **The citizen proves nothing and holds nothing.** No OTP reaches their phone, no finger touches a
> scanner. Their name, gender, date of birth and address are sent with their Aadhaar number, and UIDAI
> answers whether the two agree. **The demographics *are* the credential.**
>
> So accuracy is the whole story here. A name spelled the way the citizen writes it rather than the way
> Aadhaar holds it does not enrol them slightly wrong — it fails to enrol them, and ABDM's rejection will
> not tell you which field disagreed.

---

### `POST /api/v1/abha/benefit/demo-auth/enrol`

One call, and it creates an ABHA. No transaction, no second step, no citizen token (they don't exist yet).

**Request** — `aadhaarNumber` is RSA-encrypted by us; everything else goes in plaintext.

```json
{
  "benefitName": "PMJAY",
  "aadhaarNumber": "123412341234",
  "name": "Asha Devi",
  "gender": "F",
  "dateOfBirth": "1990-01-01",
  "mobile": "9876543210",
  "address": "New Delhi",
  "pincode": "110092",
  "districtCode": "D1",
  "stateCode": "S1",
  "profilePhoto": "<base64>"
}
```

Required: `benefitName`, `aadhaarNumber`, `name`, `gender`, `dateOfBirth`. The rest are optional as far as
Rizora is concerned — ABDM has the last word, and we do not invent requirements they have not published.

**`profilePhoto` is plain Base64, not encrypted** — and cannot be. RSA-OAEP under ABDM's 4096-bit key
carries 470 bytes of plaintext, and no photograph is 470 bytes.

**What we send ABDM.** Note `demo_auth` (underscore) and `aadhaarNumber` — the biometric blocks on this
*same endpoint* call the identical field `aadhaar`.

```
POST /abha/api/v3/enrollment/enrol/byAadhaar
Benefit-Name: PMJAY

{"authData": {"authMethods": ["demo_auth"], "demo_auth": {"aadhaarNumber": "<encrypted>", ...}},
 "consent": {"code": "abha-enrollment", "version": "1.4"}}
```

---

## Benefit — Child ABHA

Creating and managing an ABHA for a child.

> **The child never authenticates. The parent does.** A newborn has no Aadhaar, no fingerprint and no
> mobile. ABDM authenticates the *parent* — by their ABHA token — and the child is created underneath them.

**Two of these three calls take the parent's token, and one does not.** That is not a mistake:

| Call | Identifies | Citizen token |
|---|---|---|
| `GET /children` | the **parent** | `X-ABHA-Token` — the parent's |
| `POST /children` | the **parent** | `X-ABHA-Token` — the parent's |
| `PATCH /children` | the **child**, by ABHA number in the body | **none at all** |

**Nothing in this section is encrypted.** There is no Aadhaar in it and no secret of any kind.

---

### `GET /api/v1/abha/benefit/children?benefitName=PMJAY`

Lists the children already enrolled under the parent. The parent's token is the whole query.

```
X-ABDM-Session-Token: eyJ...   ← yours
X-ABHA-Token:         eyJ...   ← the PARENT's
```

---

### `POST /api/v1/abha/benefit/children`

Creates the child's ABHA, under the parent whose token you send.

```json
{
  "benefitName": "PMJAY",
  "name": "Baby Devi",
  "gender": "F",
  "dayOfBirth": "5",
  "monthOfBirth": "3",
  "yearOfBirth": "2024",
  "parentConsent": true,
  "password": "",
  "profilePhoto": ""
}
```

**`parentConsent` must be `true`.** That rule is Rizora's, not ABDM's: a child's health identity should
not be creatable because a flag was left unset, and requiring you to state it is the only record that the
question was ever asked. `false` is a `400`.

The date arrives in **three fields** here. The call that *updates* the same child takes it as one string.
Both shapes are ABDM's.

---

### `PATCH /api/v1/abha/benefit/children`

Corrects a child's name, gender or date of birth.

> **Send no `X-ABHA-Token` on this one** — not the child's, and not the parent's. ABDM names the child by
> the ABHA number in the body and asks for no citizen token. If you have the parent's token to hand, it is
> not wanted here.

```json
{
  "benefitName": "PMJAY",
  "abhaNumber": "91-1234-1234-1234",
  "dob": "2024-03-05",
  "name": "Baby Devi",
  "gender": "F"
}
```

`abhaNumber` goes to ABDM in **plaintext** (their sample sends it unencrypted, and their collection says
"encrypted" plainly wherever it means it). Hyphens are stripped. `dob` is one string — see above.

**What we send ABDM** — `PATCH`, not `POST`; ABDM enforces the verb:

```
PATCH /abha/api/v3/profile/account
Benefit-Name: PMJAY

{"abhaNumber": "91123412341234", "dob": "2024-03-05", "name": "Baby Devi", "gender": "F"}
```

---

## Benefit — Profile Update

Updating a citizen's ABHA profile against a benefit scheme. One call.

> ### ⚠️ This endpoint can deactivate a citizen
>
> It sets `accountStatus`. **We relay whatever you send** — ABDM has documented exactly one value
> (`ACTIVE`) and an allow-list built on one sighting could only reject a legitimate status they later add.
>
> So if ABDM accepts a value meaning *deactivated*, sending it here will deactivate a real person's health
> identity, and the answer will be a cheerful `200`. This is the second call in the benefit APIs that can
> do real harm while looking like it worked, after `/de-link`. **Do not wire `accountStatus` to anything a
> user can type into.**

---

### `PATCH /api/v1/abha/benefit/profile`

**No `X-ABHA-Token`.** The `abhaNumber` in the body names the citizen — like the child update, and unlike
every other profile call in Rizora.

**Request**

```json
{
  "benefitName": "PMJAY",
  "abhaNumber": "91-1234-1234-1234",
  "mobile": "9876543210",
  "accountStatus": "ACTIVE",
  "profilePhoto": ""
}
```

Required: `benefitName`, `abhaNumber`, `accountStatus`. `mobile` and `profilePhoto` are optional and are
**omitted from the ABDM body entirely** when you leave them out — they are never sent as nulls, which
could blank a field that is currently set.

Nothing here is encrypted, `abhaNumber` included. Hyphens are stripped.

**What we send ABDM.** Note the **underscored** header — the child update, on this identical path, sends
the hyphenated one:

```
PATCH /abha/api/v3/profile/account
BENEFIT_NAME: PMJAY

{"abhaNumber": "91123412341234", "mobile": "9876543210", "accountStatus": "ACTIVE"}
```

---

## Forgot ABHA & Retrieval of Enrolment Number

ABDM groups three flows under this heading. **Two of them are endpoints you already have.**

| ABDM's section | Use |
|---|---|
| Forgot ABHA via Mobile OTP | `POST /api/v1/abha/verification/mobile/otp` then `/verify` |
| Forgot ABHA via Aadhaar OTP | `POST /api/v1/abha/verification/aadhaar/otp` then `/verify` |
| **Retrieval of Enrolment** | **`POST /api/v1/abha/enrolment-number/retrieve/otp`** then `/verify` |

The two "Forgot ABHA" flows are **byte-identical on the wire** to verifying a citizen by mobile or by
Aadhaar — same endpoints, same scopes, same login hints, same OTP systems. ABDM lists them separately
because a citizen who has *forgotten* their ABHA number reaches them from a different screen, but nothing
in the request says so. There is nothing new to call.

---

### `POST /api/v1/abha/enrolment-number/retrieve/otp`
### `POST /api/v1/abha/enrolment-number/retrieve/verify`

Retrieves the enrolment number of an ABHA that was **started but never finished**.

> **This is a mobile-OTP login with one extra word in the scope.** Same two ABDM endpoints, same hint,
> same OTP system, same body. The word `retrieval` is the entire feature — leave it out and you have
> simply logged the citizen in, and ABDM will not tell you that you meant something else.
>
> Rizora sends it for you. It is not a field you can set or forget.

Not the same thing as **Find ABHA** (`/api/v1/abha/find`), which searches for an ABHA that *exists* and
hands back a list. This retrieves an *enrolment* that was left incomplete.

**Request** — send the OTP

```json
{ "mobile": "9876543210" }
```

**Request** — answer it

```json
{ "txnId": "<from the otp response>", "otp": "123456" }
```

The mobile and the OTP are RSA-encrypted before they leave us.

> The `token` in the verify response is a **transaction token**, not the citizen's ABHA token — a mobile
> number can belong to several ABHAs and nothing has yet said which. Same field name, same endpoint, same
> trap as the mobile login's second step.

**What we send ABDM** — note `retrieval` is on **both** calls:

```
POST /abha/api/v3/profile/login/request/otp
{"scope": ["abha-login", "mobile-verify", "retrieval"], "loginHint": "mobile",
 "loginId": "<encrypted>", "otpSystem": "abdm"}

POST /abha/api/v3/profile/login/verify
{"scope": ["abha-login", "mobile-verify", "retrieval"], "authData": {...}}
```

Contrast **Find ABHA**, which is built the same way — a mobile-OTP login with a third scope — and behaves
the opposite way: it sends `search-abha` on the request and **drops it** on the verify. Two third scopes,
two opposite rules, neither derivable from the other. Both are ABDM's.

---

## ABHA Profile — Update Email / Update Mobile

Changing the email address or mobile number on a citizen's ABHA. Two calls each, and **they are the same
two calls** — only the scope and the login hint differ.

The OTP goes **to the contact being added**, never to one already on file. That is the entire mechanism: a
citizen cannot attach a number or an address they cannot receive a code at.

> ### ⚠️ These look exactly like a login, and are not one
>
> The ABDM endpoints are one word from the login endpoints and take the **identical body**:
>
> ```
> /profile/login/request/otp     → proves who a citizen is, so they can log in
> /profile/account/request/otp   → proves a citizen owns a contact, so it can be added
> ```
>
> Two things separate them, and both are easy to lose:
> - the scope is **`abha-profile`**, not `abha-login`;
> - the citizen's **`X-ABHA-Token` is required**, where a login carries none.
>
> Get either wrong and ABDM reports no routing error and no scope error. **It tries to log somebody in.**
> Rizora sends both correctly for you; neither is a field you can set.

**Both tokens, on every call here.**

```
X-ABDM-Session-Token: eyJ...   ← yours
X-ABHA-Token:         eyJ...   ← the citizen's
```

---

### `POST /api/v1/abha/profile/email/otp`
### `POST /api/v1/abha/profile/email/verify`

```json
{ "email": "asha@example.com" }
```
```json
{ "txnId": "<from the otp response>", "otp": "123456" }
```

The email and the OTP are RSA-encrypted before they leave us.

> Not the same as ABDM's email **link** mechanism
> (`POST /api/v1/abha/enrollment/aadhaar/email/verification-link`), which mails the citizen a *link*
> rather than a code. Different scope (`email-link-verify` vs **`email-verify`**), different endpoint,
> different thing in their inbox.

---

### `POST /api/v1/abha/profile/mobile/otp`
### `POST /api/v1/abha/profile/mobile/verify`

```json
{ "mobile": "9876543210" }
```
```json
{ "txnId": "<from the otp response>", "otp": "123456" }
```

**ABDM's own sender delivers this OTP, not UIDAI's.** The number does not have to be the one on the
citizen's Aadhaar — which is the point: this is how a citizen moves their ABHA to a phone they still have.

**What we send ABDM** — note `abha-profile`, and the `/account/` path:

```
POST /abha/api/v3/profile/account/request/otp
X-token: Bearer <citizen's>

{"scope": ["abha-profile", "mobile-verify"], "loginHint": "mobile",
 "loginId": "<encrypted>", "otpSystem": "abdm"}
```

---

## ABHA Profile — Re-KYC

Re-running a citizen's KYC against UIDAI — refreshing the Aadhaar-backed details on an ABHA that already
exists.

Same two endpoints as Update Email and Update Mobile, same body, same tokens. **One difference, and it
changes what the citizen has to do:**

| | Update email / mobile | **Re-KYC** |
|---|---|---|
| Who sends the OTP | **ABDM** (`otpSystem: abdm`) | **UIDAI** (`otpSystem: aadhaar`) |
| Where it lands | on the contact being **added** | on the **Aadhaar-linked** phone |
| `loginId` is | the new email / mobile | the citizen's **ABHA number** |
| `scope` | `[abha-profile, email-verify]` / `[…, mobile-verify]` | `[abha-profile, re-kyc]` |

> **The OTP goes to the phone registered against the citizen's Aadhaar** — not to any number in your
> request. If they have changed their number and never told UIDAI, **this flow cannot complete**, and it
> will look to you like a failed OTP. Nothing in the request can fix that; they must update their Aadhaar
> first.

---

### `POST /api/v1/abha/profile/re-kyc/otp`
### `POST /api/v1/abha/profile/re-kyc/verify`

Both tokens required — a re-KYC refreshes an identity, it does not establish one.

```json
{ "abhaNumber": "91-1234-1234-1234" }
```
```json
{ "txnId": "<from the otp response>", "otp": "123456" }
```

The `abhaNumber` **names the citizen**; it is not where the code goes. Hyphens are stripped and the number
is RSA-encrypted before it leaves us, as is the OTP.

**What we send ABDM:**

```
POST /abha/api/v3/profile/account/request/otp
X-token: Bearer <citizen's>

{"scope": ["abha-profile", "re-kyc"], "loginHint": "abha-number",
 "loginId": "<encrypted>", "otpSystem": "aadhaar"}
```

---

## ABHA Profile — Set / Change Password

**Two routes to the same outcome.** Which one you use depends on whether the citizen still knows their
current password.

| | They know it | They have forgotten it |
|---|---|---|
| Calls | `POST /password/change` | `POST /password/otp` → `POST /password/verify` |
| Authorised by | the **old password** | an **OTP** |
| The new password is sent | with the change | **with the OTP request** — not the verify |

Every password here is RSA-encrypted before it leaves us, and none is ever logged. Both tokens are
required throughout.

---

### `POST /api/v1/abha/profile/password/change`

The citizen knows their password. One call, no OTP.

```json
{
  "oldPassword": "current",
  "newPassword": "replacement",
  "confirmPassword": "replacement"
}
```

`confirmPassword` is **optional** — ABDM's own two samples disagree about whether it belongs, so we send
it only when you do. When you send it, **we check it matches before the call goes out**. That check is
ours: both values are encrypted before they leave us, and RSA-OAEP is randomised, so on the wire the same
password becomes two *different* ciphertexts. ABDM cannot compare them for you, and their error would name
two strings you cannot read back.

---

### `POST /api/v1/abha/profile/password/otp`

The citizen has forgotten their password.

```json
{
  "newPassword": "replacement",
  "otpChannel": "ABDM"
}
```

> ### ⚠️ The new password is sent **here**, not with the OTP
>
> ABDM carries it in their `loginId` field — the slot that everywhere else names *who the citizen is*.
> They hold it against the transaction, and the OTP that follows is what **commits** it. The verify step
> carries nothing but the code.
>
> So: if the citizen never answers, nothing changes. And if the password sent here was wrong, `/verify`
> will cheerfully commit it. There is no chance to correct it in between.

**`otpChannel` decides which phone rings**, and it is not a formality:

| | Sent by | Lands on |
|---|---|---|
| `AADHAAR` | UIDAI | the mobile behind the citizen's **Aadhaar** — which they may no longer hold |
| `ABDM` | ABDM | the mobile registered against their **ABHA** |

A citizen who changed their number and never told UIDAI can complete one of these routes and not the other.

---

### `POST /api/v1/abha/profile/password/verify`

```json
{ "txnId": "<from the otp response>", "otp": "123456" }
```

The password sent with `/otp` is now the citizen's password.

---

**What we send ABDM.** Note that `authMethods: ["password"]` appears here *and* on the password **login** —
where it means the opposite. Only the scope separates them:

```
change-password  → /profile/account/verify   replaces the password
password-verify  → /profile/login/verify     proves it, so they can log in
```

```
POST /abha/api/v3/profile/account/verify
{"scope": ["abha-profile", "change-password"],
 "authData": {"authMethods": ["password"],
              "password": {"oldPassword": "<enc>", "newPassword": "<enc>"}}}

POST /abha/api/v3/profile/account/request/otp
{"scope": ["abha-profile", "change-password"], "loginHint": "password",
 "loginId": "<the new password, encrypted>", "otpSystem": "aadhaar"}
```

---

## ABHA Profile — Deactivate / Delete ABHA

> # ⚠️ One word separates these, and only one can be taken back
>
> ```
> /deactivate  → the ABHA is switched off.  The citizen can be reactivated.
> /delete      → the ABHA is destroyed.     Nothing brings it back.
> ```
>
> On ABDM's side these are **the same request** with `"de-activate"` against `"delete"` in the scope.
> Neither fails if you send the wrong one — ABDM answers `200` either way.

### Why it is the URL and never a field

Here are three requests, exactly as Rizora put them on the wire:

```
{"scope": ["abha-profile", "re-kyc"],      "loginHint": "abha-number", "otpSystem": "aadhaar"}
{"scope": ["abha-profile", "de-activate"], "loginHint": "abha-number", "otpSystem": "aadhaar"}
{"scope": ["abha-profile", "delete"],      "loginHint": "abha-number", "otpSystem": "aadhaar"}
```

Same endpoint. Same hint. Same OTP system. **The same phone rings with the same six digits.** One refreshes
the citizen's KYC, one switches their ABHA off, one destroys it — and ABDM answers `200` to all three.

So **the action comes from the URL you call**, never from anything in the body. A typo in a JSON value
cannot turn a deactivation into a deletion; a typo in a path is a `404`.

**Every route requires `reasons`.** ABDM asks for them and Rizora insists — a caller who cannot say why
they are ending a citizen's account may not have meant to. We don't police the values (ABDM's own examples
are `"aaaaa"` and `"bbbb"`).

---

### Deactivate — reversible

```
POST /api/v1/abha/profile/deactivate/otp        ← deactivates nothing; sends a code
POST /api/v1/abha/profile/deactivate/verify     ← switches the ABHA off
POST /api/v1/abha/profile/deactivate/password   ← one call, no OTP
```

### Delete — **irreversible**

```
POST /api/v1/abha/profile/delete/otp            ← deletes nothing; sends a code
POST /api/v1/abha/profile/delete/verify         ← DESTROYS the ABHA
POST /api/v1/abha/profile/delete/password       ← one call, no OTP, no undo
```

Both take both tokens — yours and the citizen's.

---

**Request** — send the OTP. `otpChannel` decides which phone rings: `AADHAAR` reaches the mobile behind the
citizen's Aadhaar (which they may no longer hold), `ABDM` the one registered against their ABHA.

```json
{ "abhaNumber": "91-1234-1234-1234", "otpChannel": "ABDM" }
```

**Request** — answer it. *This is the call that acts.*

```json
{ "txnId": "<from the otp response>", "otp": "123456", "reasons": ["moved abroad"] }
```

**Request** — by password. One call, nothing in between.

```json
{ "password": "the-citizen's-password", "reasons": ["moved abroad"] }
```

> **`/delete/password` is the most destructive single request in Rizora.** No code is sent, no transaction
> is opened, and nothing stands between it and the end of a citizen's health identity except the password
> inside it. If you are wiring deletion to a screen, prefer the OTP route — it at least puts six digits and
> a phone between the intent and the act. And check that `/deactivate/password` isn't what you meant.

---

**What we send ABDM.** Note `reasons`, a top-level array no other verify body has — and the `password`
block, which holds **one field**. That is the *third* incompatible shape ABDM gives a block of that name,
and all three send `authMethods: ["password"]`:

```
login    → {"ABHANumber": "…", "password": "…"}      proves it, to log in
change   → {"oldPassword": "…", "newPassword": "…"}  replaces it
closure  → {"password": "…"}                         ends the account with it
```

Only the scope separates them.

```
POST /abha/api/v3/profile/account/verify
{"scope": ["abha-profile", "de-activate"],
 "authData": {"authMethods": ["password"], "password": {"password": "<enc>"}},
 "reasons": ["aaaaa", "bbbb"]}
```

---

## ABHA Profile — Reactivate ABHA

Switching a deactivated ABHA back on.

> ### ⚠️ Send **no** citizen token. There cannot be one.
>
> This is the opposite of what the endpoint next door teaches, so read it twice. Deactivating needs the
> citizen's `X-ABHA-Token`. **Reactivating cannot use one** — a citizen whose account is switched off holds
> no valid token for it.
>
> **A reactivation is a login.** Like any login, the verify step *answers* with the token rather than
> asking for it. That is the value you then send as `X-ABHA-Token` on every profile call from there on.

### It is not the mirror of the deactivation it undoes

The two look like a pair and behave like different species. Straight from a wire capture:

```
X-token: Bearer …   POST /profile/account/request/otp
                    {"scope": ["abha-profile", "de-activate"], "loginHint": "abha-number", …}

X-token: (none)     POST /profile/login/request/otp
                    {"scope": ["abha-login", "aadhaar-verify", "re-activate"], "loginHint": "abha-number", …}
```

Different endpoint, different root scope, no `reasons`, no token.

---

### `POST /api/v1/abha/profile/reactivate/otp`
### `POST /api/v1/abha/profile/reactivate/verify`

```json
{ "abhaNumber": "91-1234-1234-1234", "otpChannel": "ABDM" }
```
```json
{ "txnId": "<from the otp response>", "otp": "123456", "otpChannel": "ABDM" }
```

**Send the same `otpChannel` to both calls.** It decides the *scope*, not just who sends the code — and
ABDM matches the two halves of the transaction on the scope, so a mismatch fails as a **rejected OTP** with
nothing to say the scope was the problem:

| `otpChannel` | Sent by | Scope |
|---|---|---|
| `AADHAAR` | UIDAI, to the Aadhaar-linked phone | `["abha-login", "aadhaar-verify", "re-activate"]` |
| `ABDM` | ABDM, to the ABHA-registered phone | `["abha-login", "mobile-verify", "re-activate"]` |

The verify response carries the citizen's token.

---

### `POST /api/v1/abha/profile/reactivate/password`

One call, and the response carries the citizen's token.

```json
{ "abhaNumber": "91-1234-1234-1234", "password": "the-citizen's-password" }
```

> **The ABHA number goes to ABDM in plaintext on this route** — where the OTP route above RSA-encrypts the
> identical number. ABDM's password block names it `ABHANumber` and takes it in the clear, exactly as the
> ordinary password login does. Both are theirs; we copy each as written. Only the password is encrypted.

**What we send ABDM:**

```
POST /abha/api/v3/profile/login/verify        ← the LOGIN endpoint, no X-token

{"scope": ["abha-login", "password-verify", "re-activate"],
 "authData": {"authMethods": ["password"],
              "password": {"ABHANumber": "91123412341234", "password": "<enc>"}}}
```

`re-activate` is a third scope on a login and is **kept** on the verify — like `retrieval`, unlike
`search-abha`, which Find ABHA drops. Three flows built the same way, two rules between them.

---

## ABHA Profile — Citizen Session (Logout / Refresh)

Ending the citizen's session, and renewing it.

> **This is not your own session.** `POST /api/v1/session/token` mints *your* token — it says which
> hospital is calling and is bought with a client secret. These two act on the **citizen's** token. Two
> things called a session, and nothing in common but the word.

### The two JWTs a login hands back

```
token         → the citizen's ABHA token.  This is X-ABHA-Token on every profile call.
refreshToken  → good for exactly one thing: the refresh below.
```

They look identical. They are not. (ABDM's header names don't help: `X-token` for the citizen, `T-token`
for a login in progress, `R-token` for the refresh.)

---

### `POST /api/v1/abha/profile/session/logout`

Ends the citizen's session. Their ABHA token stops working, and every call needing it fails from here on.

```
X-ABDM-Session-Token: eyJ...   ← yours
X-ABHA-Token:         eyJ...   ← the citizen's
```

No body.

> ABDM serves this as a **GET**. We expose it as a **POST** on purpose: a GET that changes state is a thing
> proxies, browsers and link-prefetchers may replay, and this one revokes a credential. The call we make to
> ABDM is still their GET.

---

### `POST /api/v1/abha/profile/session/refresh`

Renews the citizen's ABHA token.

```
X-ABDM-Session-Token: eyJ...   ← yours
X-ABHA-Refresh-Token: eyJ...   ← the citizen's refreshToken, from their login response
```

No body.

> ### ⚠️ Send the **refreshToken**, and send **no** ABHA token
>
> Not an oversight in this API — **a refresh is what you reach for once the ABHA token has expired.**
> Asking for it would defeat the endpoint. The refresh token stands in for the citizen entirely.
>
> Send the wrong one and you get a `400` naming `X-ABHA-Refresh-Token` and explaining which of the two JWTs
> we mean.

**What we send ABDM** — note `R-token`, the only place in Rizora it appears, and no `X-token`:

```
GET /abha/api/v3/profile/account/request/token
Authorization: Bearer <yours>
R-token:       Bearer <the citizen's refreshToken>
```

> **One thing to confirm on sandbox.** ABDM's own sample for this endpoint sends **no `Authorization` at
> all** — unlike every other call on that host, including the logout beside it. We send it anyway, because
> an extra valid `Authorization` is far likelier to be ignored than a missing required one is to be
> forgiven. If ABDM objects, it is a one-line fix.

---

## Bridge Setup (Scan & Share prerequisites)

The calls you make **once**, before anything else works. **Nothing here concerns a citizen** — no ABHA
token, no OTP, nothing encrypted. This is your hospital telling ABDM where to reach it and what it claims
to be.

Only your session token is needed. (The session API itself is already documented above — ABDM lists it
again here as a reminder, but it is the same call.)

---

### `PATCH /api/v1/bridge/url`

Points ABDM's callbacks at your URL.

```json
{ "url": "https://your-hospital.example.com/abdm" }
```

> **Every asynchronous reply ABDM sends you arrives here** — consent notifications, care-context links, the
> answers to discovery requests. Get it wrong and nothing errors: ABDM's calls just go somewhere else, and
> your integration looks like it is being ignored.

---

### `POST /api/v1/bridge/services`

Registers — or updates — your HIP and HIU services against a facility.

```json
{
  "facilityId": "IN0710000001",
  "facilityName": "Rizora Hospital",
  "services": [
    { "bridgeId": "YOUR_CLIENT_ID", "name": "Rizora Hospital", "type": "HIP", "active": true },
    { "bridgeId": "YOUR_CLIENT_ID", "name": "Rizora Hospital", "type": "HIU", "active": true }
  ]
}
```

A bridge is usually **both**: a **HIP** when it hands records over, a **HIU** when it asks for them. Send
both entries in one call — ABDM takes a list.

**`bridgeId` is your client id** — the same value you exchange for a session token. ABDM calls it one thing
here and another there, with no hint they are the same.

`active` is required rather than defaulted: this endpoint *updates* as well as adds, so omitting it on a
re-registration would have us guessing whether you meant to disable a live service.

**What we send ABDM.** Three names here are not guessable, and all three are theirs:

```
POST https://facilitysbx.abdm.gov.in/v1/bridges/MutipleHRPAddUpdateServices
                                                 ^^^^^^^ their typo — no second "l"

{"facilityId": "...", "facilityName": "...",
 "HRP": [                                  ← capitalised; a word used nowhere else in their API
   {"bridgeId": "...", "hipName": "...",   ← hipName, even on the HIU entry
    "type": "HIU", "active": true}]}
```

This is the **only call in Rizora that reaches ABDM's Facility host** — a third base URL, with its own
`/v1` prefix.

---

### `GET /api/v1/bridge/services/{serviceId}`

Looks up one registered service. `?stateCode=10&districtCode=20` are optional filters, and are left off the
call to ABDM entirely when you omit them.

### `GET /api/v1/bridge/services`

Lists the services on **your** bridge. Nothing to send — **the session token is what says which bridge.**
(ABDM's own name for this, "Find Services By Bridge ID", mentions an id the request does not carry.)

---

## Gateway Discovery

The only two endpoints in Rizora that need **no token at all** — not yours, not a citizen's. These are
public documents.

### `GET /api/v1/gateway/certs`

ABDM's **signing** keys — the JWK set you verify *their* JWTs against.

> ### ⚠️ This is not `/api/v1/certificate/public-key`
>
> ```
> /api/v1/certificate/public-key  → the RSA key we ENCRYPT Aadhaar numbers and OTPs with
> /api/v1/gateway/certs           → the keys ABDM SIGNS its tokens with
> ```
>
> One keeps a citizen's data secret on the way to ABDM. The other proves a token came from ABDM. **Neither
> will do the other's job**, and the names are close enough to reach for the wrong one.

### `GET /api/v1/gateway/openid-configuration`

ABDM's OIDC discovery document — where they say what their own endpoints are.

---

## Scan & Share

A citizen scans the QR code at your counter and their profile arrives at your desk.

**This flow runs the other way round, and Rizora is only in half of it.**

```
1. The citizen scans your QR code.
2. ABDM POSTs their profile to YOUR bridge URL.     ← ABDM calls YOU. Not us.
3. You acknowledge, with the token number.          ← POST /api/v1/scan-share/on-share
```

> ### Step 2 does not pass through Rizora, and cannot
>
> ABDM posts to whatever URL you registered with `PATCH /api/v1/bridge/url` — **which is yours**. Rizora
> stores nothing, so it has no mapping from a `hipId` to your server, and no business holding a citizen's
> profile on your behalf.
>
> **You receive that push directly.** The exact shape is below, so you can build the receiver.

---

### Step 2 — what ABDM POSTs to your bridge URL

`POST https://your-bridge-url/api/v3/hip/patient/share`

```json
{
  "intent": "PROFILE_SHARE",
  "metaData": {
    "hipId": "IN0710000001",
    "context": "1",
    "hprId": "doctor@hpr.abdm",
    "latitude": "-38.670",
    "longitude": "58.498"
  },
  "profile": {
    "patient": {
      "abhaNumber": 91123412341234,
      "abhaAddress": "citizen@sbx",
      "name": "Asha Devi",
      "gender": "M",
      "dayOfBirth": "1*",
      "monthOfBirth": "0*",
      "yearOfBirth": "19**",
      "address": { "line": "...", "district": null, "state": null, "pinCode": null },
      "phoneNumber": "9876543210"
    }
  }
}
```

**Two things here will break a naive parser, and both are ABDM's:**

1. **The date of birth is masked.** `"1*"`, `"0*"`, `"19**"` — not a date, not a number, and not always the
   same length. Treat all three as opaque strings. A citizen who shared only partially has *literal
   asterisks* in their date of birth.
2. **`abhaNumber` arrives unquoted** — a JSON **number**, not a string, in ABDM's own sample. A 14-digit
   integer overflows a 32-bit int. Parse it as a string or a long, and expect either form.

`address` fields may be `null`. So may most of the rest: a scan shares what the citizen chose to share.

**Read the `REQUEST-ID` header off this request.** You need it in step 3, and it is not in the body.

---

### Step 3 — `POST /api/v1/scan-share/on-share`

Acknowledge the push, and tell ABDM what token number you gave the patient.

```json
{
  "requestId": "20a1b39a-87d7-456a-a95b-df0844c0a9c6",
  "status": "SUCCESS",
  "abhaAddress": "citizen@sbx",
  "tokenNumber": "15",
  "context": "5",
  "expiry": "1800"
}
```

> ### ⚠️ `requestId` is the **`REQUEST-ID` header** of the callback you are answering
>
> **Not a value you generate.** Not a field in its body. Every other `requestId` in ABDM's world is one
> *you* make; this is the only one *they* make and you hand back.
>
> Send anything else and nothing errors — ABDM simply cannot match your acknowledgement to the push, and
> **the patient stands at your counter while their phone says the share is still pending.**

`tokenNumber` is the queue number you gave them — it is what their phone shows. `expiry` is presumably
seconds (ABDM's sample says `1800` and they do not say what it counts). `status`: their samples only ever
show `SUCCESS`, and we relay whatever you send.

**What we send ABDM** — your six flat fields, nested into their three objects:

```
POST /api/hiecm/patient-share/v3/on-share      ← note: patient-share/v3, NOT gateway/v3

{"acknowledgement": {"status": "SUCCESS", "abhaAddress": "citizen@sbx",
                     "profile": {"context": "5", "tokenNumber": "15", "expiry": "1800"}},
 "response": {"requestId": "20a1b39a-..."}}
```

---

## `GET /api/v1/certificate/public-key`

Returns the RSA public key ABDM's encrypted fields are sealed with.

**You do not need this endpoint to use Rizora** — we encrypt Aadhaar numbers, mobile numbers and
OTPs for you, so you always send us plaintext. It is here for anyone who wants to encrypt on
their own side, or to verify what we are doing.

**Request** — no body, just the header

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...
```

**Response** — 200

```json
{
  "success": true,
  "data": {
    "publicKey": "-----BEGIN PUBLIC KEY-----\nMIICIjANBgkq...\n-----END PUBLIC KEY-----",
    "algorithm": "RSA",
    "transformation": "RSA/ECB/OAEPWithSHA-1AndMGF1Padding"
  }
}
```

Encrypt with `transformation` and Base64-encode the result. Note the digest is SHA-1 for both the
OAEP hash **and** MGF1 — that is Java's default for this transformation, so no explicit
`OAEPParameterSpec` is needed. (It is only a trap on the SHA-256 variant, where Java silently
leaves MGF1 on SHA-1.)

---

## Where the public key comes from

ABDM's certificate API is not reachable from our environment yet, so we ship the sandbox key at
`src/main/resources/abdm/abdm-public-key.pem` and read it from there. Switching to the live API is
one property, no code change:

```properties
abdm.public-key.source=remote
```

`local` and `remote` are both wired; `prod` and `uat` already default to `remote` so a key checked
into the repo can never be used against production.
