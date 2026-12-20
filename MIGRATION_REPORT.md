# Dishy — Technology Modernization & Post-Migration Verification Report

**Updated:** December 20, 2026  
**Git Branch:** `migrate/java25-spring-boot-4` (branched from baseline commit `chore: baseline before Java 25 and Spring Boot 4 migration`)

---

## 1. Before-and-After Technology Version Table (Verified)

Versions below were verified directly against `mvn dependency:tree`, `mvn -version`, `java --version`, `frontend/package.json`, `frontend/package-lock.json`, and the official Maven Central / npm registries.

| Layer / Tool | Before (Baseline) | After (Actual Resolved) | Status |
| :--- | :--- | :--- | :--- |
| **Java (System JDK)** | `java.version=21` (JDK `22.0.2` removed) | **Eclipse Temurin `25.0.5.1+2` LTS** (`C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot`) | **PASSED** |
| **Apache Maven** | `3.9.16` | **`3.9.16`** | **PASSED** |
| **Spring Boot Parent** | `3.3.3` | **`4.2.1`** | **PASSED** |
| **Spring Core / WebMVC** | `6.1.x` | **`7.1.1`** | **PASSED** |
| **Spring Security Core** | `6.3.x` | **`7.2.1`** | **PASSED** |
| **Spring Data JPA** | Managed by Boot 3.3.3 | **`4.2.1`** | **PASSED** |
| **Hibernate Core** | `6.5.2.Final` | **`7.4.18.Final`** (auto-dialect) | **PASSED** |
| **Jackson Databind** | Jackson 2.x (`com.fasterxml`) | **`3.1.9`** (`tools.jackson.core:jackson-databind`) | **PASSED** |
| **Tomcat Embed Core** | `10.1.28` | **`11.0.30`** | **PASSED** |
| **Jakarta Validation / Hibernate Validator** | `3.0.x` / `8.0.x` | **`3.1.1` / `9.1.6.Final`** | **PASSED** |
| **MySQL Connector/J** | `8.3.0` | **`26.10.0`** | **PASSED (driver)** |
| **MySQL Server (Local)** | `8.0.46` (`MySQL80` service) | `8.0.46` (service **Stopped**, Manual start) | **NOT TESTED** |
| **H2 Database** | Managed by Boot 3.3.3 | **`2.5.252`** | **PASSED** |
| **Lombok** | Managed by Boot 3.3.3 | **`1.18.48`** | **PASSED** |
| **JUnit Jupiter** | `5.10.x` | **`6.1.3`** | **PASSED** |
| **Mockito Core** | `5.11.x` | **`5.24.0`** | **PASSED** |
| **Node.js / npm** | `v24.14.1` LTS / `11.11.0` | **`v24.14.1` LTS / `11.11.0`** | **PASSED** |
| **React / React DOM** | `18.3.1` | **`19.3.1`** | **PASSED** |
| **@types/react / @types/react-dom** | `18.3.3` / `18.3.0` | **`19.3.4` / `19.3.0`** | **PASSED** |
| **TypeScript** | `5.5.3` | **`7.1.2`** | **PASSED** |
| **Vite / @vitejs/plugin-react** | `5.4.21` / `4.3.1` | **`8.4.4` / `6.3.1`** | **PASSED** |
| **lucide-react** | `0.344.0` | **`1.94.0`** | **PASSED** |

---

## 2. Java Environment Verification Finding

- **Root cause confirmed:** The previous missing/JDK 22 `java` behavior in this tool session was caused by a **stale inherited parent process environment**, not a broken installation.
- **Persisted Windows environment (read-only check):**
  - User `JAVA_HOME`: `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot`
  - Machine `PATH`: includes `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot\bin`
  - User `PATH`: includes `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot\bin` and `%MAVEN_HOME%\bin`
  - Oracle JDK 22 (`C:\Program Files\Java\jdk-22`) is no longer present.
- **Verified outputs with refreshed `JAVA_HOME`:**
  - `java --version` → `openjdk 25.0.5.1 2026-11-17 LTS`
  - `javac --version` → `javac 25.0.5.1`
  - `mvn -version` → `Apache Maven 3.9.16`, `Java version: 25.0.5.1, vendor: Eclipse Adoptium`
- *(Optional cleanup: you can delete the earlier portable copy at `C:\Users\laksh\.jdks\jdk-25.0.5.1+2` whenever convenient; it is no longer needed.)*

---

## 3. Dependency & Vulnerability Audit

- **Backend Maven tree (`mvn dependency:tree`):** All reported versions above were confirmed directly from `target/dep-tree.txt`.
- **Frontend vulnerability check (`npm audit`):**
  - `npm --prefix frontend audit --omit=dev`: **`found 0 vulnerabilities`**
  - `npm --prefix frontend audit` (all deps incl. dev): **`found 0 vulnerabilities`**
  - *(Baseline before migration had 4 vulnerabilities: 2 moderate, 1 high, 1 critical.)*
- **Backend vulnerability check (Google OSV Batch API):** **`PASSED` — `0` vulnerabilities found**
  - Scanned all **`120 / 120`** unique resolved third-party Maven JAR artifacts from `target/dep-tree.txt` (excluding the project artifact `com.dishy:dishy:0.0.1-SNAPSHOT`) via `https://api.osv.dev/v1/querybatch` (`ecosystem: Maven`).
  - **Positive control check:** `com.fasterxml.jackson.core:jackson-databind@2.13.0` returned **`15` advisories**, confirming query format and matching accuracy.
  - No security patches were required; no findings were suppressed.

---

## 4. Security Hardening Completed (Post-Migration Review)

| Area | Change Made |
| :--- | :--- |
| **CSRF protection (session auth)** | Enabled Spring Security CSRF in `SecurityConfig.java` using `CookieCsrfTokenRepository.withHttpOnlyFalse()`, `CsrfTokenRequestAttributeHandler` (`csrfRequestAttributeName = null`), and an eager `CsrfCookieFilter`. Updated `frontend/src/services/api.ts` to read the `XSRF-TOKEN` cookie and send `X-XSRF-TOKEN` on mutating requests. Ignored CSRF only for `/h2-console/**` when the `h2` profile is active. Added regression test `shouldRejectMutatingRequestWithoutCsrfToken`. |
| **Session cookie settings** | Kept `http-only=true` and `same-site=lax`, and added `server.servlet.session.cookie.secure=${SESSION_COOKIE_SECURE:false}` (set to `true` behind HTTPS in production). |
| **Demo account seeding** | Restricted `DataSeeder` with `@Profile({"h2", "dev"})` so predictable demo credentials never seed into non-dev/MySQL/production databases. |
| **H2 console access** | Already restricted to the `h2` profile in `SecurityConfig.java` (both `/h2-console/**` and `frameOptions.sameOrigin()`). |
| **Default database credentials** | Removed hardcoded `root`/`root` fallbacks from `src/main/resources/application.properties`; now strictly requires `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` environment variables. |
| **Error detail leakage** | Updated `GlobalExceptionHandler.handleGenericException` to log the stack trace server-side via SLF4J and return a generic `"An unexpected error occurred"` message on unhandled 500s. |
| **Password hashing & isolation** | Verified `BCryptPasswordEncoder`, `@JsonProperty(WRITE_ONLY)` on `UserDto.password`, owner-or-admin checks on menus/orders, and same-user-or-admin checks on carts/profiles. |

---

## 5. Verification Status Matrix (`PASSED` / `FAILED` / `NOT TESTED`)

| Check | Status | Evidence |
| :--- | :--- | :--- |
| System-wide Eclipse Temurin 25 JDK & Maven 3.9.16 | **PASSED** | `java --version`, `javac --version`, `mvn -version` |
| Maven dependency tree matches report | **PASSED** | `target/dep-tree.txt` inspected directly |
| Frontend `npm audit` (runtime & dev) | **PASSED** | `0 vulnerabilities` |
| Backend Maven CVE scan (Google OSV) | **PASSED** | `120 / 120` Maven JARs scanned via `api.osv.dev/v1/querybatch`; `0` findings (control returned `15`) |
| Backend tests (`mvn test` on Java 25 + Boot 4.2.1) | **PASSED** | **`38 run, 0 failed, 0 errors`** (`BUILD SUCCESS`) |
| CSRF rejection without `X-XSRF-TOKEN` | **PASSED** | `DishyIntegrationTest.shouldRejectMutatingRequestWithoutCsrfToken` |
| Frontend build (`tsc && vite build` on React 19 / Vite 8 / TS 7) | **PASSED** | Built cleanly in `1.63s` |
| Browser: discovery page, signed-out state, 3 kitchens | **PASSED** | Live browser QA on `http://localhost:5173/` |
| Browser: search & cuisine filter chips | **PASSED** | Live browser QA (`Sakura`, `Italian`, `Japanese`, `All`) |
| Browser: menu category chips, vegetarian toggle, hidden owner buttons | **PASSED** | Live browser QA (`Spicy Vodka Rigatoni` hidden when veg-only) |
| Browser: customer registration (no role picker, forced `CUSTOMER`) | **PASSED** | Registered `browser.tester@example.com` |
| Browser: inline bag stepper & cross-kitchen replace modal | **PASSED** | Bella Italia → Sakura Sushi Bar confirmation & replacement |
| Browser: checkout prefill, order creation, address/phone/note | **PASSED** | Order `#1` created as `PLACED` |
| Browser: order cancellation via confirmation modal | **PASSED** | Order `#1` updated to `CANCELLED` |
| Browser: logout & invalid password inline error | **PASSED** | Displayed `"Invalid email or password"` |
| Browser: owner add/remove dish on own kitchen & blocked on other | **PASSED** | Chef Marco managed Bella Italia; no controls on Sakura |
| Browser: admin `List a kitchen` & cross-kitchen menu access | **PASSED** | Admin saw controls on Sakura Sushi Bar |
| Browser: zero console errors | **PASSED** | `0` console errors across full session |
| **MySQL 8.4 LTS live connectivity & CRUD verification** | **NOT TESTED** | Installed version is `8.0.46`; `MySQL80` service is `Stopped` |

---

## 6. MySQL Blocker & Next Steps (No Passwords Reset / No Data Deleted)

- **Installed version:** MySQL Community Server **`8.0.46`** (`C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe`).
- **Current status:** Service **`MySQL80`** is **`Stopped`** (`StartType: Manual`), and `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` environment variables are **not set**.
- **Why not tested here:** We did not start/alter the system service, reset passwords, delete databases, or prompt/store plaintext passwords in project files. To verify against MySQL locally (and confirm persistence across restarts):
  1. Start the `MySQL80` service (or install MySQL 8.4 LTS side-by-side).
  2. Set environment variables for a dedicated test database (e.g. `dishy_test`):
     ```powershell
     $env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/dishy_test?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
     $env:SPRING_DATASOURCE_USERNAME = "your_mysql_user"
     $env:SPRING_DATASOURCE_PASSWORD = "your_mysql_password"
     mvn spring-boot:run
     ```
     *(Add `-Dspring-boot.run.profiles=dev` if you also want `DataSeeder` to create the demo accounts on an empty database.)*

---

## 7. Minor Browser Network Notes Observed

- `GET /api/auth/me` (initial signed-out check) and `POST /api/auth/login` (wrong-password test) returned expected `HTTP 401`.
- `POST /api/auth/logout` and `DELETE /api/menu-items/16` succeeded with `HTTP 204`; Chromium's tracker briefly logged `net::ERR_ABORTED` on empty `204` responses, with no functional issue or console error.

---

## 8. Running the Updated Application

### Backend (H2 local dev profile — seeds demo accounts)
```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
*(In a freshly opened terminal, the system-wide Temurin 25 JDK and `JAVA_HOME` are already configured.)*

### Frontend (React 19 + Vite 8)
```powershell
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173/`.

---

## 9. Stack Freeze Summary

As of December 20, 2026, the Dishy technology stack is **frozen** on branch `migrate/java25-spring-boot-4`:
- **Backend:** Java 25 LTS (Temurin), Spring Boot `4.2.1`, Spring Framework `7.1.1`, Spring Security `7.2.1`, Spring Data JPA `4.2.1` (Hibernate `7.4.18.Final`), Jackson `3.1.9`, Tomcat `11.0.30`, Lombok `1.18.48`, H2 `2.5.252`, MySQL Connector/J `26.10.0`.
- **Frontend:** React `19.3.1`, TypeScript `7.1.2`, Vite `8.4.4`, `@vitejs/plugin-react` `6.3.1`, `lucide-react` `1.94.0`.
- **Security scans:** Frontend `npm audit` → **0 vulnerabilities**; Backend Google OSV scan (`120 / 120` Maven JARs) → **0 vulnerabilities**.
- **Remaining blocker:** Live MySQL verification (`MySQL80` service `Stopped`, credentials not set in environment).
