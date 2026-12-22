# Quality Gate Analysis Report: MotorPH Payroll System

**Project**: JavaFX + MySQL payroll desktop application (Maven, Java 21 target, JUnit 5)
**Scope reviewed**: ~34,000 lines of Java, 80 source files, 10 test classes
**Method**: Universal Release Gate Checklist, a shift-left testing / DevSecOps quality-gate framework. Gates are ordered cheapest to most expensive. Each gate is a pass/fail checkpoint.
**Tooling used (all free/OSS)**: Maven build, JUnit 5 via Surefire, SpotBugs 4.8.6.2 (effort=Max, threshold=Low), manual SAST pattern review, manual dependency CVE review.

---

## Executive Summary

| Area | Verdict |
|---|---|
| Security gates | FAIL: hardcoded credentials, SQL string concatenation, outdated dependencies with known CVEs |
| Functional tests | FAIL: 408 tests ran, 10 failures + 4 errors, all caused by tests requiring a live MySQL database |
| Code quality | FAIL: no linting, 546 SpotBugs findings, 16k-line god class doing JDBC from the UI layer |
| Ops / release | PARTIAL: compiles clean, but `mvn clean verify` cannot pass on a fresh machine without a seeded MySQL |

The application is functional and its authentication path is reasonably designed (BCrypt hashing, parameterized login queries, lazy plaintext upgrade). The primary risks are: committed credentials, inconsistent SQL parameterization, stale dependencies, DB-coupled tests, and a 16,040-line UI class that bypasses the DAO layer.

---

## A. Security Gates

### Gate 1: Secrets scanning: FAIL

| Finding | Location | Severity |
|---|---|---|
| Hardcoded DB credentials `root` / `password123` | `src/main/java/com/motorph/payroll/util/ResetPassword.java:14-15` | High |
| Hardcoded plaintext `Password@123` | `ResetPassword.java:8` | High |
| SpotBugs confirms constant DB password | `DMI_CONSTANT_DB_PASSWORD` | High |
| SQL dump ships plaintext `Password@123` rows in `user_credentials` and `DEFAULT 'password123'` | `payrollsystem_db_aoop.sql:1343,1359`; `src/main/payrollsystem_db.sql:1457` | Medium |
| `db.properties` correctly not committed; only `db.properties.example` present | `src/main/resources/db.properties.example` | OK |

Recommendation: remove `ResetPassword.java` from `src/main` (it is a dev utility) or move it outside the shipped source tree with credentials externalized. Rotate the demo passwords in the SQL dumps if this repo is public.

### Gate 2: SAST: FAIL (medium severity)

SpotBugs reported **16 SECURITY-category findings**, dominated by SQL statements built from non-constant strings:

| Type | Count | Locations |
|---|---|---|
| `SQL_PREPARED_STATEMENT_GENERATED_FROM_NONCONSTANT_STRING` | 9 | DashboardDAO (searchPayslips, generateDepartmentReport, getAccountManagementData, getAllLeaveRequests, getItTickets, updateEmployee, updateItTicket), EmployeeDAOImpl.search, LeaveRequestDAOImpl.existsOverlappingLeave, BaseDashboard |
| `SQL_NONCONSTANT_STRING_PASSED_TO_EXECUTE` | 6 | DashboardDAO, MySQLDatabaseConnection, BaseDashboard (loadAccessRequests, runDbTableOp, showPerformanceReviewDialog) |
| `DM_EXIT` (System.exit in library code) | 2 | LoginController |
| `DMI_CONSTANT_DB_PASSWORD` | 1 | ResetPassword |

**True-positive assessment**: many flagged methods are false positives because user values are bound via `?` parameters (e.g. `getAccountManagementData`, `EmployeeDAOImpl.search`). The genuinely risky spots:

- `DashboardDAO.searchPayslips` (~line 1400): `start`/`end` appended unescaped; `dept`/`empId` escaped manually via `replace("'","''")`, which is incomplete (does not handle backslash escapes under default MySQL SQL modes).
- `BaseDashboard.loadAccessRequests` (~line 15960): `statusFilter` concatenated directly.
- `MySQLDatabaseConnection` DDL/migration statements using `createStatement().executeUpdate(...)` with concatenation.

**Mitigating factor**: current call sites pass `LocalDate` objects and ComboBox selections rather than free-text input, so practical exploitability is low today. The pattern is still unsafe: any future free-text caller becomes injectable.

Recommendation: convert all `createStatement()` + concatenation to `PreparedStatement` with `?` bindings. There are 71 `createStatement()` call sites.

### Gate 3: SCA (dependency CVEs): FAIL

Manual review of `mvn dependency:tree` output:

| Dependency | Version | Known issue |
|---|---|---|
| com.mysql:mysql-connector-j | 8.0.33 | CVE-2023-22102 (high). Fixed in 8.2.0. Recommend 9.x. |
| com.google.protobuf:protobuf-java | 3.21.9 (transitive via connector) | CVE-2024-7254 (DoS). Fixed in 3.25.5 / 4.27.5. Resolves when connector is upgraded. |
| org.openjfx:javafx-web | 17.0.2 | Bundles an outdated WebKit engine with known browser CVEs. Recommend current LTS (21+). |
| com.fasterxml.jackson.core:jackson-databind | 2.15.3 | 2.15.x is EOL. Bump to current 2.x. |
| com.h2database:h2 | 2.2.224 | Post-fixes for CVE-2022-45868. If used only for tests, scope to `test`. |
| commons-collections:commons-collections | 3.2.2 | Patched for the deserialization CVEs but EOL. Prefer collections4. |
| org.mindrot:jbcrypt | 0.4 | OK. |
| org.xerial:sqlite-jdbc | 3.45.1.0 | OK (past CVE-2023-32697 fix). |

Recommendation: add `org.owasp:dependency-check-maven` to the build to automate this; bump mysql-connector-j and JavaFX first.

### Gate 4: Security regression tests: PARTIAL

`AuthenticationServiceTest` covers password complexity, valid/invalid auth, role mapping, and account-disabled handling. Good coverage of the auth contract. However, these tests depend on a live MySQL instance and fail without one (see Gate 11). No Mockito dependency exists in the pom, so nothing is mocked.

### Gates 5-10

| Gate | Status |
|---|---|
| 5. DAST | N/A for a desktop app; manual ZAP baseline not applicable. |
| 6. Container/IaC scan | N/A, no containers or infra-as-code. |
| 7. Threat modeling | Not evidenced in repo. |
| 8. Penetration test | N/A. |
| 9. SBOM | Not generated. The `cyclonedx-maven-plugin` can produce one for free. |
| 10. License compliance | Not checked. `license-maven-plugin` recommended before distribution. |

---

## B. Functional / Logic Tests

### Gate 11: Unit tests + coverage: FAIL

`mvn clean test` result:

```
Tests run: 408, Failures: 10, Errors: 4, Skipped: 0
```

All 14 failures/errors share one root cause: **the tests require a live MySQL database with seeded data**. With no `db.properties`, connections fail (`Access denied for user 'root'@'localhost'`) and services throw `NullPointerException: conn is null`.

Affected suites:
- `AuthenticationServiceTest` (2 failures)
- `EmployeeServiceTest` (7 failures)
- `PayslipServiceTest` (2 failures)
- `LeaveManagementServiceTest` (4 errors, all NPE on null Connection)

Classification issue: these are **integration tests labeled as unit tests**. Gate 11 expects isolated logic tests; this suite conflates gates 11 and 12.

Additional observations:
- No JaCoCo plugin: coverage is unmeasured and ungated.
- `AllTests` JUnit suite causes each test to run twice under Surefire (Run 1 / Run 2 in reports).
- ~394 tests do pass, including pure-logic suites (`ValidationUtilTest`, `PhilippineDeductionCalculatorTest`).

Recommendation: split DB-dependent tests into `src/test/.../integration` or tag with `@Tag("integration")`; provide an H2 test profile or Testcontainers MySQL for gate 12; add JaCoCo with a coverage floor.

### Gates 12-18

| Gate | Status |
|---|---|
| 12. Integration tests | Effectively present but unlabeled and environment-fragile. |
| 13. Contract tests | N/A, no API consumers. |
| 14. E2E/UI tests | None. AssertJ-Swing/TestFX would apply for JavaFX. |
| 15. Mutation testing | None. PIT available as Maven plugin. |
| 16. DB migration tests | None. Schema lives in raw `.sql` dumps; Flyway recommended. |
| 17. Manual exploratory | N/A. |
| 18. Accessibility/UX | N/A. |

---

## C. Code Quality Gates

### Gate 19: Lint / format: FAIL

- No Checkstyle, PMD, or Spotless configured.
- `pom.xml` sets `-Xlint:none` on the compiler plugin, actively suppressing javac warnings. This hides deprecation, unchecked-cast, and other real signal.

### Gate 21: Bug-pattern static analysis: FAIL

SpotBugs (effort=Max, threshold=Low): **546 findings**

| Category | Count | Notable patterns |
|---|---|---|
| EXPERIMENTAL | 145 | `OBL_UNSATISFIED_OBLIGATION` (145): resource obligations not satisfied on all paths |
| BAD_PRACTICE | 138 | `REC_CATCH_EXCEPTION` (99): catching generic `Exception`; `CT_CONSTRUCTOR_THROW` (10); `DM_EXIT` (2); `DM_STRING_TOSTRING`; `SF_SWITCH_NO_DEFAULT` |
| STYLE | 120 | `UPM_UNCALLED_PRIVATE_METHOD` (61): dead code; `UUF_UNUSED_FIELD` (11); `URF_UNREAD_FIELD` (6) |
| PERFORMANCE | 79 | `ODR_OPEN_DATABASE_RESOURCE` (81): DB resources opened but not reliably closed; `DM_CONVERT_CASE` (29) |
| I18N | 29 | locale-dependent `toLowerCase()`/`toUpperCase()` |
| SECURITY | 16 | see Gate 2 |
| MALICIOUS_CODE | 15 | `EI_EXPOSE_REP`/`EI_EXPOSE_REP2` (14): mutable internal state exposed via getters/constructors |
| CORRECTNESS | 4 | `NP_NULL_ON_SOME_PATH` (2), `BC_UNCONFIRMED_CAST_OF_RETURN_VALUE` (2) |

Highest-value fixes:
1. **81 `ODR_OPEN_DATABASE_RESOURCE`**: JDBC Connections/Statements opened outside try-with-resources. Leak under exceptions. The 145 OBL findings overlap this theme.
2. **99 `REC_CATCH_EXCEPTION`**: broad `catch (Exception)` swallows signals; several sites print to stderr and continue (e.g. `AuthenticationServiceImpl` swallows auth exceptions).
3. **`DM_EXIT` in `LoginController`**: `System.exit` inside a UI controller kills the JVM from library code.
4. **`EI_EXPOSE_REP` x14**: model objects exposing mutable internals.

### Gate 22: Architecture rules: FAIL

Layering is violated at scale:

- **`BaseDashboard.java`: 16,040 lines**, roughly 47% of all source. It is a UI class that performs direct JDBC (`createStatement`, `executeQuery`, `executeUpdate`) at 22+ call sites, bypassing the DAO layer entirely.
- `DashboardDAO.java`: 2,440 lines of static methods mixing report queries, DDL migration, seeding, and account management.
- `MySQLDatabaseConnection.java`: 1,690 lines mixing connection management, schema DDL, stored-procedure creation, and query helpers.

An ArchUnit rule like "no `javafx` package may call `java.sql`" would fail immediately. Recommended decomposition: extract per-feature controllers from `BaseDashboard` (attendance, leave, payroll, IT tickets, reports, admin) behind the existing service interfaces.

### Gates 23-25

| Gate | Status |
|---|---|
| 23. Coverage aggregation | Not configured (no JaCoCo, no Sonar/Codecov). |
| 24. Dependency freshness | No Dependabot/Renovate. Several deps are stale (see Gate 3). |
| 25. Code review | N/A, single-developer zip distribution; branch protection applies once pushed to GitHub. |

---

## D. Ops / Release Gates

| Gate | Result | Detail |
|---|---|---|
| 26. Clean build | PARTIAL | Compiles clean on JDK 23 targeting Java 21. `mvn clean verify` fails at test phase without a seeded MySQL, so it cannot gate a merge today. |
| 27. Deploy & smoke test | N/A desktop app. No scripted launch smoke test exists (would be the desktop equivalent). |
| 28. Rollback/backup drill | N/A. |
| 29. Artifact integrity | No signing/checksums. `jarsigner` is free and built into the JDK. |
| 30. Observability | None. 225 `System.out/err`/`printStackTrace` sites; `slf4j-nop` deliberately silences all SLF4J output, so there is no usable log trail. For a payroll app, audit logging should go to a real logger (slf4j-simple or logback) at minimum. |
| 31. Progressive delivery | N/A desktop app. |

---

## E. Performance

Not assessed (desktop app, single-user). `Runtime.getRuntime()` calls in `BaseDashboard` are only JVM memory stats for the system-monitor screen.

---

## F. Governance Layer

| Item | Status |
|---|---|
| Exception registry | None. |
| Evidence artifacts | SpotBugs XML + Surefire reports land in `target/` but nothing archives them. |
| Fault injection | Not done. |
| Branch protection | Not applicable until pushed to a hosted repo. |
| Failure semantics | N/A, no pipeline exists. |
| Environment parity | Dev/test/prod are the same local MySQL; no parity checks. |

---

## Prioritized Recommendations

1. **Remove committed credentials**: delete or externalize `ResetPassword.java`; rotate demo passwords in the SQL dumps before public release.
2. **Upgrade vulnerable deps**: `mysql-connector-j` to 9.x (fixes CVE-2023-22102 and pulls a patched protobuf), `javafx-*` to a current LTS, `jackson-databind` off 2.15.x.
3. **Fix the test gate**: isolate unit tests from MySQL (H2 profile or Testcontainers), tag integration tests, add JaCoCo. This makes `mvn clean verify` a real gate.
4. **Parameterize all SQL**: convert the ~15 concatenated-SQL sites to `PreparedStatement`; never hand-escape quotes.
5. **Minimal gate set in pom.xml**: SpotBugs + FindSecBugs, Checkstyle or Spotless, JaCoCo floor, OWASP dependency-check. Remove `-Xlint:none`.
6. **Real logging**: replace `slf4j-nop` with slf4j-simple/logback; route the 225 stderr prints through a logger, especially auth and audit events.
7. **Refactor `BaseDashboard`**: 16k lines with direct JDBC is the largest maintainability and security risk; split into feature controllers behind service interfaces.

---

## Appendix: Raw Evidence

- Test report: `target/surefire-reports/` (408 run, 10 failures, 4 errors)
- SpotBugs report: `target/spotbugsXml.xml` (546 BugInstances)
- Dependency tree: `mvn dependency:tree`
- SpotBugs command used: `mvn com.github.spotbugs:spotbugs-maven-plugin:4.8.6.2:spotbugs -Dspotbugs.xmlOutput=true -Dspotbugs.effort=Max -Dspotbugs.threshold=Low`
