# Exemples de code

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées. Statut : **PLANIFIÉ**.

**Statut des exemples :**
- Envoi de transaction : **ILLUSTRATIF, non testé** (l'API n'existe pas).
- Vérification de webhook : fonctions exécutées localement le 2026-12-05 contre le vecteur de test de la page [Webhooks](08-webhooks.md) (Python 3.11, Node.js 22, Java 25) ; **non testées contre PANOPTES**.

## Envoyer une transaction

### Python (bibliothèque `requests`)

```python
import os, uuid, requests

AUTH = "https://auth.sandbox.panoptes.example/oauth2/token"
API = "https://api.sandbox.panoptes.example"

token = requests.post(
    AUTH,
    data={"grant_type": "client_credentials", "scope": "transactions:write"},
    auth=(os.environ["PANOPTES_CLIENT_ID"], os.environ["PANOPTES_CLIENT_SECRET"]),
    timeout=10,
).json()["access_token"]

transaction = {
    "schema_version": "1.0",
    "source_transaction_id": "SYN-MFI-DEP-000913",
    "transaction_type": "CASH_DEPOSIT",
    "channel": "BRANCH",
    "status": "BOOKED",
    "occurred_at": "2026-12-01T10:42:10+01:00",
    "legs": [{"side": "CREDIT", "account_scope": "INTERNAL", "account_ref": "acc_tok_t7w3e9xb",
              "amount": {"value": "1250.500", "currency": "TND"}}],
}
# Conservez la clé avec l'opération : un renvoi doit réutiliser la même.
key = str(uuid.uuid4())
r = requests.post(f"{API}/v1/transactions", json=transaction, timeout=10,
                  headers={"Authorization": f"Bearer {token}", "Idempotency-Key": key})
print(r.status_code, r.json())
```

### Node.js 22+ (`fetch` natif)

```js
const AUTH = "https://auth.sandbox.panoptes.example/oauth2/token";
const API = "https://api.sandbox.panoptes.example";

const basic = Buffer.from(`${process.env.PANOPTES_CLIENT_ID}:${process.env.PANOPTES_CLIENT_SECRET}`).toString("base64");
const { access_token } = await (await fetch(AUTH, {
  method: "POST",
  headers: { Authorization: `Basic ${basic}`, "Content-Type": "application/x-www-form-urlencoded" },
  body: new URLSearchParams({ grant_type: "client_credentials", scope: "transactions:write" }),
})).json();

const res = await fetch(`${API}/v1/transactions`, {
  method: "POST",
  headers: { Authorization: `Bearer ${access_token}`, "Content-Type": "application/json",
             "Idempotency-Key": crypto.randomUUID() },
  body: JSON.stringify(transaction), // même objet que l'exemple Python
});
console.log(res.status, await res.json());
```

### Java 21+ (`java.net.http`)

```java
var http = HttpClient.newHttpClient();
String basic = Base64.getEncoder().encodeToString(
    (System.getenv("PANOPTES_CLIENT_ID") + ":" + System.getenv("PANOPTES_CLIENT_SECRET")).getBytes(StandardCharsets.UTF_8));
var tokenResponse = http.send(HttpRequest.newBuilder(URI.create("https://auth.sandbox.panoptes.example/oauth2/token"))
        .header("Authorization", "Basic " + basic)
        .header("Content-Type", "application/x-www-form-urlencoded")
        .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials&scope=transactions:write"))
        .build(), HttpResponse.BodyHandlers.ofString());
String token = /* lire access_token avec votre bibliothèque JSON */ extractAccessToken(tokenResponse.body());

var response = http.send(HttpRequest.newBuilder(URI.create("https://api.sandbox.panoptes.example/v1/transactions"))
        .header("Authorization", "Bearer " + token)
        .header("Content-Type", "application/json")
        .header("Idempotency-Key", UUID.randomUUID().toString())
        .POST(HttpRequest.BodyPublishers.ofString(transactionJson))
        .build(), HttpResponse.BodyHandlers.ofString());
System.out.println(response.statusCode() + " " + response.body());
```

## Vérifier un webhook

### Python

```python
import hashlib, hmac, time

def verify_webhook(headers: dict, raw_body: bytes, secret: str, tolerance: int = 300) -> bool:
    wid, ts = headers.get("Panoptes-Webhook-Id", ""), headers.get("Panoptes-Webhook-Timestamp", "")
    if not (ts.isascii() and ts.isdigit()) or abs(time.time() - int(ts)) > tolerance:
        return False
    expected = hmac.new(secret.encode(), f"{wid}.{ts}.".encode() + raw_body, hashlib.sha256).hexdigest()
    return any(hmac.compare_digest(expected, p.strip()[3:])
               for p in headers.get("Panoptes-Signature", "").split(",") if p.strip().startswith("v1="))
```

### Node.js

```js
import crypto from "node:crypto";

export function verifyWebhook(headers, rawBody, secret, toleranceSec = 300) {
  const id = headers["panoptes-webhook-id"] ?? "";
  const ts = headers["panoptes-webhook-timestamp"] ?? "";
  if (!/^\d{1,12}$/.test(ts) || Math.abs(Date.now() / 1000 - Number(ts)) > toleranceSec) return false;
  const expected = crypto.createHmac("sha256", secret).update(`${id}.${ts}.`).update(rawBody).digest();
  return (headers["panoptes-signature"] ?? "").split(",").map((s) => s.trim())
    .filter((s) => s.startsWith("v1="))
    .some((s) => {
      const got = Buffer.from(s.slice(3), "hex");
      return got.length === expected.length && crypto.timingSafeEqual(got, expected);
    });
}
```

### Java

```java
static boolean verifyWebhook(String id, String ts, String signatureHeader, byte[] rawBody, byte[] secret,
                             long toleranceSec)
        throws GeneralSecurityException {
    if (ts == null || !ts.matches("\\d{1,12}")
            || Math.abs(Instant.now().getEpochSecond() - Long.parseLong(ts)) > toleranceSec) {
        return false;
    }
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(secret, "HmacSHA256"));
    mac.update((id + "." + ts + ".").getBytes(StandardCharsets.UTF_8));
    byte[] expected = mac.doFinal(rawBody);
    for (String part : signatureHeader == null ? new String[0] : signatureHeader.split(",")) {
        part = part.trim();
        if (!part.startsWith("v1=")) continue;
        try {
            if (MessageDigest.isEqual(expected, HexFormat.of().parseHex(part.substring(3)))) return true;
        } catch (IllegalArgumentException ignored) { /* signature mal formée */ }
    }
    return false;
}
```
