# Security Policy — VeloRix Esports Platform

**Copyright Holder & Controlling Entity:** Anant Singh (VX-Anant / VeloRix Esports)  
**Security Contact:** [service.veloxyra@gmail.com](mailto:service.veloxyra@gmail.com)  
**Package ID:** `com.tournaments.velorix`  
**Related Legal Docs:** [LICENSE](./LICENSE) • [EULA](./EULA.md) • [Privacy Policy](./PRIVACY_POLICY.md) • [Terms of Service](./TERMS_OF_SERVICE.md)

---

## Supported Versions

Only the latest active release branch receives security patches, Firebase rule updates, and dependency upgrades. Please verify you are testing against the newest APK from [`APK_DOWNLOAD/velorix.apk`](./APK_DOWNLOAD/velorix.apk) or [`Releases/velorix.apk`](./Releases/velorix.apk) before filing a report.

| Version / Track | Status | Security Updates |
| :--- | :--- | :---: |
| **`V1-0.0-Dev` (Latest)** | Active Development / Public Preview | ✅ Supported |
| Older Dev Builds (`< V1-0.0-Dev`) | Deprecated | ❌ Unsupported |

---

## Reporting a Vulnerability

**Do NOT report security vulnerabilities through public GitHub issues, discussions, or Discord channels.**

Instead, please report them privately through either of the following channels:

1. **GitHub Private Security Advisories (Preferred):**  
   Open a private advisory via **Security → Advisories → Report a vulnerability** in this repository (`VX-ANANT/Velorix-tournaments`).
2. **Direct Security Email:**  
   Send a detailed report to **[service.veloxyra@gmail.com](mailto:service.veloxyra@gmail.com)** with the subject prefix `[SECURITY][VELORIX]`.

### What to Include in Your Report

- **Affected Component:** Android app screen/flow, Firebase RTDB/Firestore rule path, Cloud Function endpoint, or APK binary component.
- **App Version & Environment:** Exact `versionName`, Android OS version, and device model.
- **Vulnerability Class & Impact:** e.g., auth bypass, wallet/escrow race condition, unauthorized read/write of match credentials, privilege escalation, or PII leakage.
- **Step-by-Step Reproduction:** Clear proof-of-concept steps, screenshots, request traces, or stack traces.
- **Suggested Remediation (Optional):** Any recommended fix or mitigation.

---

## Response & Disclosure Timeline

| Milestone | Target SLA |
| :--- | :--- |
| **Initial Acknowledgement** | Within **48 hours** |
| **Severity Triage & Confirmation** | Within **5–7 business days** |
| **Critical / High Severity Patch** | Target **7–14 days** (wallet, auth, match credential leaks) |
| **Medium / Low Severity Patch** | Included in the next scheduled release cycle |
| **Public Disclosure** | Coordinated after a fix is shipped (default up to **90 days**) |

---

## In-Scope Security Areas

- **Authentication & Identity:** Firebase Auth session handling, Google Sign-In / Credential Manager token validation, and account takeover vectors.
- **Wallet, Escrow & Economy Integrity:** Double-spend flaws, atomic slot-reservation race conditions, UPI UTR replay/spoofing, unauthorized token minting, or negative-balance exploits.
- **Firebase Security Rules & Backend:** Unauthorized reads/writes in Firestore, Realtime Database, or Cloud Storage; exposure of private user data or admin endpoints.
- **Match Integrity & Time-Gated Credentials:** Bypassing the T-15 minute room ID/password gate, unauthorized access to private lobby credentials, or spoofing tournament results.
- **Android Client Security:** Exposed secrets/keys in builds, insecure WebView/Intent/Deep Link handling, exported component hijacking, or improper local storage of sensitive tokens.
- **Supply Chain & CI/CD:** Vulnerable third-party dependencies (monitored via Dependabot) and workflow security.

---

## Out-of-Scope Areas

- Denial-of-Service (DoS/DDoS), volumetric traffic flooding, or automated spam testing against live Firebase endpoints.
- Social engineering, phishing, or physical attacks against players or maintainers.
- Client-side UI modifications or Frida/Xposed hooking on a rooted device that only alter local visuals without affecting server-validated balances, scores, or other users.
- Issues in third-party games (Free Fire, BGMI) or upstream infrastructure outside VeloRix's control.
- Automated scanner output without a verified proof of concept.

---

## Safe Harbor & Contributor Guidelines

- **Good-Faith Research:** We will not pursue legal action against researchers who follow this policy, avoid accessing or modifying other users' accounts/funds, refrain from degrading service availability, and report findings responsibly.
- **Testing Rules:** Always test using your own test account(s) only. Never exfiltrate other players' personal data or perform unauthorized live financial transactions.
- **Repository Hygiene:**
  - Never commit API keys, service account JSONs, `.env` files, or release keystores (`*.jks` / `*.keystore`) to Git.
  - All changes to `/.github/` and protected build/rule paths require `@VX-ANANT` review per [`.github/CODEOWNERS`](./.github/CODEOWNERS).
  - Keep dependencies updated via automated [Dependabot](./.github/dependabot.yml) security and version PRs.

---

<sub>Copyright © 2026 Anant Singh (VX-Anant / VeloRix Esports). All Rights Reserved. Maintained for the **VeloRix Esports Engine** by **VX-ANANT**.</sub>
