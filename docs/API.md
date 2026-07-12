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

## `GET /api/v1/abha/enrollment/aadhaar/profile`

Reads the citizen's ABHA profile.

**Needs both tokens.** It returns their health details, so ABDM wants to know *whose* profile, not
just who is asking.

**Request** — no body, no parameters

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...   ← yours
X-ABHA-Token:         eyJhbGciOiJSUzI1NiIs...   ← the citizen's
```

**Response** — 200

ABDM's response, passed through untouched.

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

## `GET /api/v1/abha/enrollment/aadhaar/abha-card`

Downloads the citizen's ABHA card as an image.

**Needs both tokens.**

> **This is the one endpoint that does not answer in the JSON envelope.** On success it returns the
> image bytes themselves, so you can save or serve the file directly. On failure it still returns the
> usual `{success, error}` JSON. A client should branch on the response's content type.

**Request** — no body, no parameters

```
X-ABDM-Session-Token: eyJhbGciOiJSUzI1NiIs...   ← yours
X-ABHA-Token:         eyJhbGciOiJSUzI1NiIs...   ← the citizen's
```

**Response** — 200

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
