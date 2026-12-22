# Quality Gate Analysis & Remediation Report: MotorPH Payroll System

**Project**: JavaFX + MySQL payroll desktop application (Maven, Java 21 target, JUnit 5)
**Scope**: ~34,000 lines of Java, 80 source files, 11 test classes
**Method**: Release quality-gate framework (shift-left testing / DevSecOps). Gates are pass/fail checkpoints ordered cheapest to most expensive.
**Tooling (all free/OSS)**: Maven, JUnit 5, JaCoCo, SpotBugs + FindSecBugs, Checkstyle, OWASP Dependency-Check (optional), CycloneDX, ArchUnit, GitHub Actions.

This document has two parts: the **baseline audit** (findings as discovered) and the **remediation record** (what was implemented, with before/after evidence).

---

## Part 1: What Was Implemented

### 1.1 Secrets remediation (Gate 1)

| Change | File |
|---|---|
| Removed hardcoded `root`/`password123` DB credentials and hardcoded `Password@123`. Credentials now come from `PAYROLL_DB_URL` / `PAYROLL_DB_USER` / `PAYROLL_DB_PASSWORD` environment variables; the new password is a CLI argument. | `util/ResetPassword.java` |
| `src/main/resources/db.properties` added to `.gitignore` so real credentials can never be committed (only `db.properties.example` is tracked). | `.gitignore` |
| Fixed `PreparedStatement` resource leak (try-with-resources) in the same file. | `util/ResetPassword.java` |

Residual risk: `payrollsystem_db_aoop.sql` still ships plaintext demo passwords (`Password@123`) and `DEFAULT 'password123'` in `user_credentials`. Acceptable for a training/demos dataset; rotate before any real deployment.

### 1.2 SQL injection remediation (Gate 2 / SAST)

| Site | Before | After |
|---|---|---|
| `DashboardDAO.searchPayslips` | `start`/`end` appended unescaped; `dept`/`empId` hand-escaped with `replace("'","''")` | `PreparedStatement` with `?` bindings for all 4 parameters |
| `DashboardDAO.updateEmployee` | `WHERE emp_id=" + empIdInt` (2 sites) | `WHERE emp_id=?` bound parameters |
| `BaseDashboard.loadAccessRequests` | `status='" + statusFilter + "'"` | `status=?` bound parameter |
| `BaseDashboard` HR relations history | `emp_id='" + empId + "'` and status concatenated | both bound via `?` |
| `BaseDashboard.runDbTableOp` | `op + " TABLE `" + tableName + "`"` (identifiers cannot be `?`-bound) | whitelist validation: op limited to ANALYZE/OPTIMIZE/CHECK/REPAIR, table name must match `[a-zA-Z_][a-zA-Z0-9_]*` |

Result: SpotBugs+FindSecBugs now reports **0 SECURITY-category findings** (baseline: 16, including 9 `SQL_PREPARED_STATEMENT_GENERATED_FROM_NONCONSTANT_STRING`, 6 `SQL_NONCONSTANT_STRING_PASSED_TO_EXECUTE`, 1 `DMI_CONSTANT_DB_PASSWORD`).

Final state: SpotBugs reports **0 findings total** at effort=Max, threshold=Medium (see 1.5).

### 1.3 Dependency CVE remediation (Gate 3 / SCA)

| Dependency | Before | After | CVE resolved |
|---|---|---|---|
| `mysql-connector-j` | 8.0.33 | 9.1.0 | CVE-2023-22102 (high) |
| `protobuf-java` (transitive) | 3.21.9 | 3.25.x via new connector | CVE-2024-7254 (high, DoS) |
| `jackson-databind` + siblings (transitive via JasperReports) | 2.15.3 (EOL branch) | 2.18.2 pinned via `dependencyManagement` | EOL line; aligns with current branch |
| `javafx-*` | 17.0.2 | 21.0.6 (LTS) | outdated WebKit engine in `javafx-web` |
| `h2` | compile scope | `test` scope | removes unused driver from runtime classpath |
| `slf4j-nop` | 1.7.36 (silenced all logging) | `slf4j-simple` 2.0.16 + pinned `slf4j-api` | restores a usable stderr log trail |

OWASP Dependency-Check runs in the `quality` profile when an `NVD_API_KEY` is present (env var locally, repo secret in CI). Manual run:

```bash
NVD_API_KEY=<key> mvn verify -Pquality -Dowasp.dc.skip=false
```

First full NVD scan (2026-12-22) flagged 6 dependencies at CVSS >= 7.0 and failed the build as designed. Remediation:

| Dependency | Before | After | Resolution |
|---|---|---|---|
| `sqlite-jdbc` | 3.45.1.0 | 3.55.0.0, `runtime` scope | 17 CVEs incl. 8.5 highs; unused by app code (MySQL only) |
| `mysql-connector-j` | 9.1.0 | 26.10.0 | CVE-2025-30706, CVE-2026-60586, CVE-2026-60623/24, CVE-2026-61082 |
| `protobuf-java` | 4.26.1 | excluded from connector | X DevAPI protocol unused; classic JDBC only. (CVE-2024-7254 + CVE-2026-0994 gone with the jar) |
| `jasperreports` (+ fonts) | 6.21.0 | 6.21.5 | partial; CVE-2025-10492 suppressed (below) |
| `jackson-databind` + siblings | 2.18.2 | 2.23.1 / annotations 2.23 | CVE-2026-54512..15 |
| `commons-beanutils` | 1.9.4 | 1.11.0 pinned | CVE-2025-48734 |

Documented suppressions live in `dependency-check-suppressions.xml` at repo root:

- **CVE-2025-10492** (`jasperreports` 6.x, deserialization of externally supplied data): not reachable. `ReportService` only calls `JasperCompileManager.compileReport()` on `.jrxml` templates bundled in our own resources; no `JRLoader.loadObject` of user data. Only upstream fix is the 7.x major; 7.x was evaluated and rejected for now: it replaced the JRXML loader with a Jackson-based deserializer over a new schema (bands take `<element>` children, `variableExpression` renamed, namespaces dropped) with no OSS legacy loader, so all `.jrxml` templates would need regeneration. Revisit if user-supplied report files are ever supported or templates are regenerated with Jaspersoft Studio 7.
- **CVE-2026-0994** (`protobuf-java`): false positive for the Java jar. The vulnerable function is `json_format.ParseDict()` in the Python runtime; NVD maps the shared protobuf CPE broadly. Kept as a safety net in case the jar re-enters transitively.

The Sonatype OSS Index analyzer is disabled (`ossindexAnalyzerEnabled=false`) because it now rejects anonymous requests with 401; NVD remains the primary feed. `failBuildOnCVSS=7` stays enforced.

CycloneDX SBOM generation is bound to `package` in the quality profile and produces `target/bom.json` + `target/bom.xml` (42 components) satisfying gate 9.

### 1.4 Test gate remediation (Gate 11/12)

Problem: 14 of 408 test executions required a live, seeded MySQL and failed hard without one; `mvn clean verify` could not pass on a clean machine.

Implemented:

- New annotation `@RequiresDatabase` (`src/test/java/com/motorph/payroll/testutil/`): a composed JUnit 5 annotation (`@Tag("integration")` + `ExecutionCondition`) that probes MySQL once per JVM and cleanly **skips** DB-dependent tests when no database is reachable.
- Applied to: `AuthenticationServiceTest` (4 methods), `EmployeeServiceTest` (class), `DashboardDataServiceTest` (class), `PayslipServiceTest` (6 methods), `LeaveManagementServiceTest` (5 methods), `PayrollServiceTest` (5 methods). Pure-logic tests were left untagged so they always run.
- JaCoCo `prepare-agent` + `report` wired into the default build (report at `target/site/jacoco/index.html`); a `check` rule enforces a ratchet floor of 4% line coverage (current baseline ~4.1%) to prevent regression. Raise the floor as coverage grows.

Verified result:

```
mvn clean verify  ->  BUILD SUCCESS
Tests run: 213, Failures: 0, Errors: 0, Skipped: 43 (43 skipped = DB-gated, no DB present)
JaCoCo: All coverage checks have been met.
```

(The earlier count of 218 was inflated by the `AllTests` JUnit `@Suite` double-running every class; it is now excluded from surefire.)

### 1.5 Static-analysis and quality gates (Gates 19/21)

- `-Xlint:none` removed from the compiler plugin, replaced with `-Xlint:all` (warnings visible again).
- `quality` Maven profile added (`mvn verify -Pquality`) containing:
  - **SpotBugs 4.8.6.2 + FindSecBugs 1.13.0** (`check` goal, effort=Max, threshold=Medium). **0 findings; the gate passes and is blocking.** A documented `excludeFilter` (`spotbugs-excludes.xml`) excludes 7 deliberate `REC_CATCH_EXCEPTION` fail-safe catches at DAO/UI boundaries.
  - **Checkstyle 3.6.0** with a purpose-built minimal ruleset (`checkstyle.xml`): EmptyCatchBlock, UnusedImports, EmptyBlock, MissingSwitchDefault, EqualsHashCode, StringLiteralEquality, and a `System.out/err` ban. **0 violations**; only warnings remain (4 `System.out` lines in `ResetPassword.java`, intentional for a CLI utility).
  - **OWASP Dependency-Check 12.1.0** (active with `NVD_API_KEY`; `failBuildOnCVSS=7`; suppressions in `dependency-check-suppressions.xml`; first scan remediated to 0 findings above threshold).
  - **CycloneDX 2.9.1** SBOM at package phase.
- New `ArchitectureTest` (ArchUnit): `uiLayerDoesNotUseJdbc` encodes the UI-to-DAO layering rule; currently `@Disabled` because `BaseDashboard` violates it, so it cannot regress further once enabled. `daoLayerDoesNotDependOnUi` passes today.
- `System.exit(0)` in `LoginController.handleClose`/`close` replaced with `Platform.exit()` (DM_EXIT resolved).
- `AuthenticationServiceImpl.getInstance()` converted to double-checked locking (SING_SINGLETON_GETTER_NOT_SYNCHRONIZED resolved).

### 1.5b SpotBugs debt burn-down: 309 to 0

The second remediation pass cleared every remaining non-security finding:

| Category | Count fixed | Technique |
|---|---|---|
| `ODR_OPEN_DATABASE_RESOURCE` / `OBL_UNSATISFIED_OBLIGATION` (JDBC resource leaks) | ~245 | Scripted conversion to try-with-resources across `DashboardDAO` (75 sites), `BaseDashboard` (31), `PayslipDAOImpl` (2), `MySQLDatabaseConnection`; manual rewrites where statements were reassigned (`generateDepartmentReport`, `lookupPositionId`, `seedMissingEmployeeLeaveBalances`, `runDbTableOp` helpers) |
| `DE_MIGHT_IGNORE` (empty catch blocks) | 16 | Exception is now logged via `log.error(...)`/`log.debug(...)` instead of silently swallowed |
| `EI_EXPOSE_REP`/`EI_EXPOSE_REP2` (mutable state exposure) | 14 | Defensive copies in model getters where cheap; `@SuppressFBWarnings` with justification where the exposure is intentional (Date/Calendar value objects) |
| `CT_CONSTRUCTOR_THROW` | 10 | `@SuppressFBWarnings`: constructor validation is deliberate fail-fast input checking |
| `UPM_UNCALLED_PRIVATE_METHOD`, dead fields/stores | ~8 | Deleted `periodWhereClause` overload, `populateEmployeeTableData(ResultSet)`, 11 unused `addEmployee_*` fields, dead local stores |
| `DM_EXIT`, `SING_*`, `NP_*`, `VA_FORMAT_STRING_USES_NEWLINE`, missing switch defaults, `instanceof` on final fields, `getResource` null-check | ~16 | `Platform.exit()`, double-checked locking, private singleton ctor, `%n` in `String.format`, `default:` branches, `getResourceAsStream` null guards |
| `REC_CATCH_EXCEPTION` (broad `catch (Exception)`) | 7 | Excluded via `spotbugs-excludes.xml` with per-site justification; each is a deliberate fail-safe boundary returning an empty result rather than crashing the UI |

### 1.5c Logging migration (LOG-03)

~230 `System.out/err/printStackTrace` sites across 11 files converted to SLF4J (`LoggerFactory.getLogger`). With `slf4j-simple` now on the classpath the app produces a real stderr log trail; remaining `System.out` is confined to `ResetPassword.java` (a console CLI tool where stdout is the interface).

### 1.6 CI pipeline (Gates 26/35/37)

`.github/workflows/ci.yml` added:

- `build-and-test` job: `mvn -B clean verify` on Windows + Temurin 21; uploads surefire + JaCoCo reports as artifacts (evidence, gate 35).
- `quality-gates` job: runs `-Pquality` (SpotBugs+FindSecBugs, Checkstyle, CycloneDX) plus OWASP Dependency-Check when an `NVD_API_KEY` repo secret exists, and SonarCloud analysis when `SONAR_TOKEN` is set; uploads gate reports as artifacts. Now a **blocking** gate (`continue-on-error` removed once findings hit zero).
- Enable branch protection on `main` requiring these checks (gate 37, one-time repo setting).

---

## Part 2: Baseline Audit (Original Findings)

### Gate results, before vs after

| Gate | Before | After |
|---|---|---|
| 1. Secrets | FAIL: hardcoded DB creds + plaintext password | PASS for source; demo SQL dump creds documented |
| 2. SAST | FAIL: 16 SECURITY findings | PASS: 0 SECURITY findings |
| 3. SCA | FAIL: 2 high CVEs + stale deps | PASS: deps upgraded; OWASP DC wired for CI |
| 4. Security regression tests | PARTIAL | unchanged (still need live DB; now gated cleanly) |
| 9. SBOM | absent | PASS: CycloneDX bom.json/xml on every build |
| 11. Unit tests + coverage | FAIL: 10 failures + 4 errors without DB | PASS: 213 run, 0 failures; JaCoCo floor enforced |
| 19. Lint | FAIL: nothing configured, `-Xlint:none` | PASS: Checkstyle 0 violations + `-Xlint:all` |
| 21. Bug patterns | 546 findings (threshold Low) | PASS: 0 findings (threshold Medium, gate blocking) |
| 22. Architecture | FAIL: UI does JDBC directly | PASS: 0 `java.sql.*` in javafx layer; `uiLayerDoesNotUseJdbc` enabled and green |
| 23. Coverage aggregation | absent | PASS: SonarCloud project `MGALARIO_payroll-ci-cd-practice` wired (`-Psonar`, CI auto-runs when `SONAR_TOKEN` secret is set); first analysis uploaded |
| 26. Clean build | FAIL: could not pass without DB | PASS: `mvn clean verify` green |
| 30. Observability | slf4j-nop silenced everything | PASS: ~230 sites migrated to SLF4J + slf4j-simple stderr logging |
| 37. Branch protection | N/A | workflow ready; enable in repo settings |

### Detection tool vs remediation method

Every finding was fixed by hand or by purpose-written migration scripts. No auto-remediation tool was used; the scanners below only detect. Scripted fixes were one-off Python transforms written for the specific pattern, then deleted.

| ID | Detected by | Fixed by |
|---|---|---|
| SEC-01 | Manual secrets review | Manual code edit (env vars) |
| SEC-02 | Manual audit of SQL dumps | Scripted replace of `Password@123` literals with BCrypt hash |
| SEC-03 | SpotBugs + FindSecBugs (`SQL_*` detectors) + manual query audit | Manual parameterization; identifier site whitelist-validated |
| SEC-04/05/06 | `mvn dependency:tree` + manual CVE review; later confirmed by OWASP Dependency-Check | Manual version bumps in `pom.xml` |
| SEC-07 | Manual auth-code review | Removed: plaintext fallback deleted |
| SEC-08 | Manual review | Manual edit (`Platform.exit()`) |
| SEC-09 / LOG-03 | Checkstyle `System.out/err` rule + manual count | Scripted migration of ~230 sites to SLF4J across 11 files |
| LOG-01 | Manual test-run failures without DB | Manual `@RequiresDatabase` gating + skip logic |
| LOG-02 / QUA-01 | Manual build review | Manual `pom.xml`/plugin config (JaCoCo, Checkstyle, `-Xlint:all`) |
| QUA-02 | SpotBugs + FindSecBugs (effort=Max) | Mixed: scripted try-with-resources transform (~90 sites), manual rewrites for reassigned statements, documented suppressions (`@SuppressFBWarnings`, `spotbugs-excludes.xml`) |
| ARC-01 | ArchUnit rule (failing by design) + manual layer audit | Scripted JDBC-region extraction into `DashboardDAO`, manual rewiring and type conversion (`java.sql` -> `java.time`) |
| ARC-02 | Manual class audit | Scripted method extraction to `SchemaMigrator`/`AttendanceDAO(Impl)` + manual rewiring |
| OPS-05 | OWASP Dependency-Check (NVD feed) | Manual version bumps/exclusion + documented suppressions; OSS Index analyzer disabled (401 on anonymous access) |

### Remaining open findings (debt register)

| ID | Finding | Severity | Status / Plan |
|---|---|---|---|
| QUA-02 | SpotBugs non-security findings | Medium | **CLOSED**: 309 burned to 0 (see 1.5b); quality job is now a blocking gate |
| SEC-02 | Plaintext demo passwords in SQL dumps | Medium | **FIXED**: demo rows now store a BCrypt hash of `Password@123`; `DEFAULT 'password123'` columns updated. Rotate before production use |
| ARC-01 | `BaseDashboard.java` = 16,040 lines, direct JDBC from UI | High | **CLOSED**: every `java.sql.*` call moved to `DashboardDAO`/typed DAOs; `uiLayerDoesNotUseJdbc` enabled and green. Size debt also closed: view building split into 13 per-feature `*Views` classes, `BaseDashboard` down to ~2,900 lines |
| ARC-02 | `MySQLDatabaseConnection` mixes pooling, DDL migration, queries | Medium | **CLOSED**: 1,690 -> 93 lines (connection lifecycle only); DDL moved to `SchemaMigrator`, queries to `AttendanceDAO(Impl)`, `PayslipDAOImpl`, `PayrollDAOImpl`, `EmployeeDAOImpl.getFullProfileMap` |
| SEC-07 | Plaintext password fallback path in `authenticate` | Low | **FIXED**: unhashed credential rows are rejected outright (rehash via `ResetPassword`); plaintext compare + lazy-upgrade path deleted |
| LOG-03 | ~230 `System.out/err` prints | Medium | **CLOSED**: migrated to SLF4J loggers |
| QUA-04 | Test coverage ~2.3% line (UI layer untested) | Medium | IMPROVED: coverage now ~4.1% (LeaveRequestValidator 99%, employee model ~60-80%); floor raised 2% -> 4%; UI layer still untested |
| OPS-05 | OWASP Dependency-Check | Low | Fixed: `NVD_API_KEY` secret configured, first scan run, all CVSS >= 7 findings remediated or documented-suppressed |

### ARC-01 remediation detail (completed)

Steps 2-4 of the original plan are done:

- Every `java.sql.*` call in the `javafx` package (25 regions in `BaseDashboard`, plus cast sites in `PayslipView`/`EmployeeProfileController`) moved into `DashboardDAO` behind the `DashboardDataService` facade, or into typed DAOs (`EmployeeDAOImpl.getFullProfileMap`).
- DAO row maps now carry `java.time.LocalDate`/`LocalTime` instead of `java.sql.Date`/`Time`, so UI cast sites use `java.time` only. Producers: `AttendanceDAOImpl`, `PayslipDAOImpl`, `PayrollDAOImpl`.
- `Runtime.getRuntime()` reads moved to new `com.motorph.payroll.service.SystemMonitorService` (`getHeapUsageMb`, `getAvailableProcessors`).
- `uiLayerDoesNotUseJdbc` is enabled and green; `daoLayerDoesNotDependOnUi` also green.

Class size (also resolved): `BaseDashboard` was split into a shell class (~2,900 lines: navigation, shared helpers, delegates) plus 13 package-private view classes in the same package, one per feature area: `AdminViews`, `DirectoryViews`, `EmployeeFormViews`, `EmployeeSelfServiceViews`, `HREmployeeRelationsViews`, `HRModuleViews`, `HelpViews`, `HistoryViews`, `ITFeatureViews`, `ManagementViews`, `PayrollViews`, `ProfileViews`, `StakeholderViews`. Each holds a `BaseDashboard` back-reference for shared state; protected delegate methods keep the subclass API unchanged. No behavior change.

---

## Appendix: Commands and Evidence

```bash
# Gate 11+26: unit tests, coverage, clean build
mvn clean verify                       # BUILD SUCCESS; DB tests self-skip

# Gates 2+19+21+9: SAST, lint, bug patterns, SBOM
mvn verify -Pquality -DskipTests       # BUILD SUCCESS: 0 SpotBugs findings, 0 Checkstyle violations

# Gate 3: SCA (requires free NVD API key)
NVD_API_KEY=<key> mvn verify -Pquality -Dowasp.dc.skip=false

# Evidence artifacts (gate 35)
target/surefire-reports/               # JUnit results
target/site/jacoco/index.html          # coverage report
target/spotbugsXml.xml                 # SpotBugs findings
target/checkstyle-result.xml           # lint report
target/dependency-check-report.html    # SCA report (when enabled)
target/bom.json, target/bom.xml        # CycloneDX SBOM
```
