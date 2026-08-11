# Security remediation report

Scope: the `app` Maven module. Every finding below was fixed in this branch, and the fixes were
exercised against a running instance (Tomcat 9 / MariaDB 10.6) rather than only compiled.

## Code-level findings

| # | Finding | CWE | Location | Fix |
|---|---------|-----|----------|-----|
| 1 | Login query concatenated the username and an MD5 of the password | CWE-89 | `UserController.processLogin` | Look the account up with a bound parameter, verify the password in Java |
| 2 | Password hint endpoint concatenated the username and served any account's hint to anonymous callers | CWE-89, CWE-200 | `UserController.showPasswordHint` | Bound parameter, and the hint is only returned for the caller's own session |
| 3 | Registration duplicate check and insert built SQL by concatenation | CWE-89 | `UserController.processRegister`, `processRegisterFinish` | `PreparedStatement` with bound parameters |
| 4 | Profile page read `users_history` and `users` with concatenated usernames | CWE-89 | `UserController.showProfile` | Bound parameters |
| 5 | Listener/ignore/remove-account commands concatenated usernames and event text into `SELECT`, `INSERT` and `DELETE` | CWE-89 | `commands/ListenCommand`, `IgnoreCommand`, `RemoveAccountCommand` | Bound parameters |
| 6 | `ORDER BY` clause interpolated the `sort` request parameter | CWE-89 | `BlabController.showBlabbers` | Allow-list of the sorts the UI offers, unknown values fall back to the default |
| 7 | Passwords stored as unsalted MD5 | CWE-916, CWE-759 | `PasswordUtils`, `User`, `UserController` | bcrypt (cost 12); an inherited MD5 hash is still accepted once and immediately re-hashed on successful login |
| 8 | `ping` and `fortune` were run through `bash -c` with request data in the command string | CWE-78 | `ToolsController` | Hostname/allow-list validation plus `ProcessBuilder` with an argument vector — no shell is involved |
| 9 | Remember-me cookie was a Base64 Java object graph passed to `ObjectInputStream` | CWE-502 | `UserFactory`, `SignedCookie` | The cookie carries the username with an HMAC-SHA256 tag; nothing from the request is deserialised |
| 10 | Blabber command name was resolved reflectively from the request | CWE-470 | `BlabController`, `BlabberCommands` | Fixed dispatch table; unknown commands are rejected |
| 11 | Profile image upload took the extension from the uploaded filename | CWE-434, CWE-22 | `UserController.processProfile` | Extension allow-list and the target path is confined to the images directory |
| 12 | Profile image download concatenated the `image` parameter into a filesystem path | CWE-22 | `UserController.downloadImage` | Canonicalised and confined to the images directory, image extensions only |
| 13 | SQL exception messages and stack traces were rendered into the login page and admin email | CWE-209, CWE-497 | `UserController` | Generic message to the browser, detail only to the server log |

## Dependency findings

| Dependency | Was | Now | Reason |
|---|---|---|---|
| `spring-boot-starter-parent` | 2.3.1.RELEASE | 2.7.18 | Pulls Spring Framework 5.3.31 and Tomcat 9.0.83, past the RCE/DoS advisories affecting the 5.2/9.0.36 line |
| `slf4j-log4j12` + log4j 1.2 | 1.7.7 | `slf4j-reload4j` 1.7.36 + `reload4j` 1.2.25 | log4j 1.2 is end of life (CVE-2019-17571, CVE-2022-23305/23307); reload4j is the maintained drop-in and `log4j.xml` is unchanged |
| `mysql:mysql-connector-java` | 5.1.48 | `com.mysql:mysql-connector-j` 8.4.0 | Renamed artifact, current driver line |
| `javax.mail:mail` | 1.4.7 | `com.sun.mail:javax.mail` 1.6.2 | Unmaintained coordinates |
| `org.mindrot:jbcrypt` | 0.3m | 0.4 | Current release, now actually used |
| `commons-collections4` | 4.0 | removed | Unused; 4.0 is the classic deserialisation gadget source |
| `commons-fileupload` | 1.3.2 | removed | Unused (Spring's multipart resolver handles uploads); CVE-2023-24998 |
| `commons-io` | 2.4 | removed | Unused; CVE-2021-29425 |
| `keycloak-saml-core` | 1.8.1.Final | removed | Unused, ships known-vulnerable SAML parsing |
| `org.apache.sling:maven-sling-plugin` | 2.0.4-incubator | removed | A build plugin declared as a compile dependency, unused |
| `com.veracode.annotation:VeracodeAnnotations` | `[1.0.4,)` | removed | Unused, and an open version range makes builds unreproducible |

## Accepted, not changed

- **Local MariaDB credential in `Constants`** — it matches `db/0_init.sql` and only exists for the
  throwaway local container; `RDS_*` environment variables already override it in any real
  deployment. Changing it would need a coordinated change to the seed SQL and image.
- **`Random` in `ResetController`** — it picks demo blabs and comments; no security decision depends
  on it, so `SecureRandom` would only slow the reset down.
- **JSON responses that contain `<script>alert(...)`** — the front-end evals these strings, so they
  are part of the app's response contract; changing them is a UI change, not a security fix.
- **`ResetController.recreateDatabaseSchema` reads `/app/src/main/resources/blab_schema.sql`** — a
  pre-existing container-only path assumption. `/reset` returns 500 outside the container both before
  and after this branch.

## Verification

- `mvn -B test` — 18 tests, green (`PasswordUtilsTest`, `InputValidationTest`, `SignedCookieTest`,
  `BlabberCommandsTest`).
- `mvn -B package` — green.
- Manual, against the app on Tomcat with the seeded database:
  - `user=admin' -- ` with any password is rejected; `admin` / `admin` (an MD5 seed row) logs in and
    the stored hash becomes `$2a$12$…`, after which the same password logs in again.
  - Registration stores a bcrypt hash; the new account can log in.
  - `sort=blab_name ASC; DROP TABLE users;--` renders the default ordering, all 28 users intact.
  - `host=localhost; id` is rejected; `host=127.0.0.1` still pings.
  - `downloadprofileimage?image=../../../../etc/passwd` returns 404.
  - Uploading `bad.jsp` as a profile image is refused, a `.png` is accepted.
  - `password-hint` returns the hint only for the logged-in session.
  - A forged `user` cookie is discarded ("invalid signature" in the log) instead of deserialised.
  - Listen/ignore still write the expected `listeners` and `users_history` rows; an unknown
    `command` value is rejected.
