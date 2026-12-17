# Private Maven Package Setup (Reusable Template)

Step-by-step guide for publishing a private Maven artifact from a public source repository
and consuming it from another Maven project, at no cost.

Replace every placeholder with your own values.

## Naming placeholders

| Placeholder | Meaning | Example |
|---|---|---|
| `<OWNER>` | GitHub user or organization that owns the repositories | `my-org` |
| `<owner>` | Lowercase form used in registry URLs | `my-org` |
| `<SOURCE_REPO>` | Public source repository | `my-app` |
| `<PACKAGE_REPO>` | Private repository that hosts the Maven package | `my-app-packages` |
| `<GROUP_ID>` | Maven groupId / Ivy organisation | `com.example` |
| `<ARTIFACT_ID>` | Maven artifactId / Ivy module | `my-app` |
| `<VERSION>` | Published version | `1.0.4` |
| `<CONSUMER_REPO>` | Repository/project that consumes the artifact | `my-app-fx-test` |
| `<PUBLISHER_PAT>` | Classic PAT with `write:packages` | — |
| `<READ_PAT>` | Classic PAT with `read:packages` | — |

> The repository owner in a Maven registry URL **must be lowercase** (`<owner>`), even if
> the GitHub account is written with uppercase letters (`<OWNER>`).

## 0. Overview

| Item | Value |
|---|---|
| Public source repository | `<OWNER>/<SOURCE_REPO>` |
| Private package repository | `<OWNER>/<PACKAGE_REPO>` |
| Coordinates | `<GROUP_ID>:<ARTIFACT_ID>:<VERSION>` |
| Registry root | `https://maven.pkg.github.com/<owner>/<PACKAGE_REPO>` |
| CI version | `<BASE>-rc.<N>+<hash>` for release candidates; `<BASE>` for a stable release |

Why a separate repository: GitHub's Apache Maven registry is **repository-scoped only**. A
Maven package cannot have visibility separate from the repository where it was published.
Publishing to a public source repo would expose the artifact. Therefore the artifact goes
to a separate private repo while the source repo stays public.

GitHub Free includes 500 MB storage and 1 GB monthly data transfer for private packages, so
**no payment is required** for a small JAR.

---

## Setup 1 — Create the private package repository

1. Go to `https://github.com/new`.
2. Owner: `<OWNER>`; repository name: `<PACKAGE_REPO>` (for example `<SOURCE_REPO>-packages`).
3. Set visibility to **Private**.
4. Do not initialize with README / license / `.gitignore` (not required).
5. Click **Create repository**.
6. Confirm `<OWNER>/<SOURCE_REPO>` remains **Public**.

> **Collision rule:** a Maven package name is unique per owner and is bound to the first
> repository it was published to. Publishing the same coordinates to a different repository
> fails with: `422 Package "..." is already associated with another repository.`
> If that happens, delete the old package from the GitHub UI first, then publish to the
> private repo.

---

## Setup 2 — Create the personal access tokens (classic)

GitHub Packages Maven accepts **classic PATs only**. Fine-grained tokens (`github_pat_...`)
do not work.

### 2.1 Publisher token

1. Open `https://github.com/settings/tokens`.
   Or: avatar → **Settings** → **Developer settings** → **Personal access tokens** →
   **Tokens (classic)**.
2. Click **Generate new token** → **Generate new token (classic)**.
3. Fill in:
   - **Note:** `<SOURCE_REPO>-publish`
   - **Expiration:** choose a period (for example 90 days). Avoid "No expiration".
4. Select scopes:
   - `repo` — full control of private repositories.
   - `write:packages` — upload/download packages (`read:packages` is selected automatically).
5. Click **Generate token**.
6. **Copy the token immediately** — GitHub shows it only once. Save it as `<PUBLISHER_PAT>`.
7. If SSO is enforced, click **Configure SSO** and authorize `<OWNER>`.

### 2.2 Consumer / read token

1. Same menu → **Generate new token (classic)**.
2. Note: `<SOURCE_REPO>-read`; scope: `read:packages`.
   Add `repo` only if access to a private repository is denied.
3. Generate, copy, and save as `<READ_PAT>`. Authorize SSO if required.
4. Each collaborator creates their own token. Never share tokens.

### 2.3 Token rules

| Do | Do not |
|---|---|
| Use a classic PAT | Use a fine-grained `github_pat_...` token for Maven |
| Store in GitHub Actions secrets | Commit the token in `github.properties` or `settings.xml` |
| Store locally in `github.properties` / `~/.m2/settings.xml` | Paste a token into Confluence, chat, or tickets |
| Rotate before expiration | Reuse an expired or revoked token |

---

## Setup 3 — Add the secrets

### 3.1 In the SOURCE repo (`<OWNER>/<SOURCE_REPO>`)

**Settings → Secrets and variables → Actions → New repository secret**:

| Name | Value |
|---|---|
| `RELEASE_ACTOR` | `<OWNER>` |
| `RELEASE_TOKEN` | `<PUBLISHER_PAT>` from Setup 2.1 |

> Secret **names** may contain only letters, numbers and underscores. Do **not** use the
> owner name as the secret name if it contains a hyphen. The owner goes in the **value** of
> `RELEASE_ACTOR`.

### 3.2 In the CONSUMER repo (`<CONSUMER_REPO>`)

| Name | Value |
|---|---|
| `READ_PACKAGES_ACTOR` | `<OWNER>` |
| `READ_PACKAGES_TOKEN` | `<READ_PAT>` from Setup 2.2 |

The built-in `GITHUB_TOKEN` cannot publish to or read from a different private repo, so
these PAT-based secrets are required.

---

## Setup 4 — Configure the source project files

### 4.1 `build.properties`

```properties
temp.directories=out/,build/
version=<VERSION>
copyright.year=<YEAR>
artifact.name=<ARTIFACT_ID>
artifact.group=<GROUP_ID>
github.repository=<OWNER>/<PACKAGE_REPO>
```

`github.repository` must point to the **private** package repo.

### 4.2 `ivy.xml` — coordinates and publications

```xml
<info organisation="<GROUP_ID>"
      module="<ARTIFACT_ID>"
      revision="<VERSION>"
      status="integration"/>

<configurations>...</configurations>

<publications>
    <artifact name="<ARTIFACT_ID>" type="jar" ext="jar" conf="*"/>
    <artifact name="<ARTIFACT_ID>" type="pom" ext="pom" conf="*"/>
</publications>

<dependencies>...</dependencies>
```

Element order must be `info → configurations → publications → dependencies`.

**Without the `<publications>` block Ivy uploads the JAR only, the POM returns HTTP 404,
and Maven cannot resolve transitive dependencies.**

### 4.3 `ivysettings-github.xml`

Defines the `github` resolver pointing at the Maven registry root and supplies credentials
from `github.user` / `github.token`.

### 4.4 `build.xml` — `publish-github` target

- Reads `github.properties` locally, or `GITHUB_ACTOR` / `GITHUB_TOKEN` environment variables in CI.
- Runs `ivy:makepom` to generate `<ARTIFACT_ID>-<VERSION>.pom`.
- Runs `ivy:publish` with `resolver="github"`, `overwrite="true"`, `publishivy="false"`,
  and artifact pattern `${dist.dir}/[artifact]-[revision].[ext]`.

### 4.5 `.github/workflows/publish-package.yml`

- Trigger: `push` to `main` only. **No `workflow_dispatch`.**
- Steps: checkout → setup JDK (e.g. 11) → install Ant/Ivy → compute version
  `<BASE>-rc.<N>+${GITHUB_SHA::7}` (N resolved from published versions) → apply version to `build.properties`
  and `ivy.xml` → validate `RELEASE_ACTOR` / `RELEASE_TOKEN` → `ant publish-github`.
- `<BASE>` is read from `release.version` in `build.properties` (the last published official
  release), so CI follows the release line rather than the bumped next version.
- The credential-validation step fails early with a clear message if a secret is missing.

### 4.6 `.gitignore`

```gitignore
/github.properties
```

### 4.7 Versioning convention (SemVer)

The patch number is reserved for **stable releases**. Every automatic publish from a merge
is a **release candidate** and uses SemVer pre-release + build metadata:

```text
<MAJOR>.<MINOR>.<PATCH>-rc.<N>+<7-char-commit-hash>

example: 1.0.0-rc.9+3990d3e
```

| Part | Meaning |
|---|---|
| `1.0.0` | Base version. Bump PATCH only when cutting a real release (`1.0.1`, `1.0.2`, ...). |
| `-rc.<N>` | Pre-release sequence: highest published `rc.N` for the base, plus 1. Affects precedence. |
| `+<hash>` | Build metadata: the short commit SHA. Ignored for precedence; identifies the exact build. |

SemVer rules:

```text
1.0.0-rc.1+aaa1111  <  1.0.0-rc.2+bbb2222   ← -rc.N changes precedence
1.0.0-rc.9+aaa1111  == 1.0.0-rc.9+bbb2222   ← +hash is ignored for precedence
1.0.0-rc.9+aaa1111  <  1.0.0                 ← pre-release sorts before the stable release
```

Because the consumer pins an **exact** version string, two RCs with different hashes remain
distinguishable even though their precedence is equal.

To cut a stable release, publish the base version with no `-rc` / `+hash` suffix (for example
`1.0.0`). To start the next release line, bump the base to `1.0.1` and RCs become
`1.0.1-rc.<N>+<hash>`.

---

## Setup 5 — Add collaborators

1. Open `<OWNER>/<PACKAGE_REPO>`.
2. **Settings → Collaborators and teams → Add people**.
3. Add each assigned collaborator with **Read** permission.
4. Each collaborator creates a read token (Setup 2.2) and configures their local
   `~/.m2/settings.xml` (Setup 8).

---

## Setup 6 — Publish through an approved PR

1. Create a branch from `main`, make the approved changes, commit and push.
2. Open a PR with `base: main`.
3. After approval, **merge the PR**.
4. The `push` to `main` automatically runs the publish workflow.
5. Monitor **Actions → Publish package to GitHub Packages**.

```text
Workflow run #<N>  → conclusion: success
Published version  → <BASE>-rc.<N>+<hash>
```

No manual "Run workflow" is available — merging an approved PR is the only trigger.

---

## Setup 7 — Local publish (maintainer)

```properties
# github.properties — gitignored, never committed
github.user=<OWNER>
github.token=<PUBLISHER_PAT>
```

```properties
# build.properties — two distinct version roles
version=<NEXT_RELEASE_VERSION>        # next official release to publish
release.version=<LAST_RELEASE_VERSION> # base for RC publishes (auto-updated)
```

`build.xml` exposes **two publish targets** — pick the command that matches the release type:

```powershell
# Official release → ${version} from build.properties
ant publish-release
ant '-Dversion=1.0.1' publish-release   # one-off release version

# Release candidate → ${release.version}-rc.<N>+<short-commit-hash>
ant publish-rc                          # N = highest published rc.N + 1
ant '-Drc.number=9' publish-rc          # optional manual override
```

| Target | Version published | Meaning |
|---|---|---|
| `publish-release` | `${version}` (next release) | Stable release, e.g. `1.0.0`, `1.0.1` |
| `publish-rc` | `${release.version}-rc.${rc.number}+${rc.sha}` | e.g. `1.0.1-rc.14+c653781` |
| `publish-github` | alias of `publish-rc` | Backward-compatible entry point used by CI |

**Division of responsibility:**

| Where | Command | Meaning |
|---|---|---|
| Local — official release | `ant publish-release` | Stable release, developer picks the version |
| Local — release candidate | `ant publish-rc` | RC with automatic short commit hash |
| Remote / GitHub Actions after merge | `ant publish-github` (alias of `publish-rc`) | `<BASE>-rc.<N>+<short-sha from merge commit>` |

Notes:

- `rc.number` is resolved automatically by `.github/tools/RcNumberResolver.java`: it queries
  GitHub Packages for the highest published `rc.N` of the base and adds 1. So a local publish
  follows the CI automation (`rc.13` → local `rc.14`) instead of resetting to `0`. The same
  tool runs in CI. Override manually with `-Drc.number=N`.
- `rc.sha` is the first 7 characters of `git rev-parse HEAD` locally, or of the merge commit
  in CI (`GITHUB_SHA::7`).
- Credentials for the resolver: `github.user` / `github.token` from `github.properties`
  locally, or `GITHUB_ACTOR` / `GITHUB_TOKEN` env vars in CI.
- If `version` already contains `-rc.` (as in CI, where the workflow seds the computed
  version into `build.properties`), `publish-rc` uses it as-is — the suffix is **not**
  appended twice. CI is therefore unaffected.
- **Two version roles:** `version` is the *next* official release to publish;
  `release.version` is the *last* official release published and is the base for RC.
  After a successful `publish-release`, `.github/tools/VersionBumper.java` sets
  `release.version=<published>` and bumps `version` (and `ivy.xml` revision) by one PATCH.
  Publishing `1.0.1` therefore leaves `version=1.0.2`, `release.version=1.0.1`, so the next
  `ant publish-rc` is `1.0.1-rc.N+<hash>` — the base does **not** advance to `1.0.2`.
  Both `rc.N` and the hash advance on every RC publish, so local and CI never reuse a version.
  Both tools are compiled on demand into `build/tools` by the `compile-tools` target.
  No tools live outside `.github/tools`. Commit release-version bumps so CI stays in sync.
- Quote `-D` arguments in PowerShell: `ant '-Dversion=1.0.1' publish-release`.
- `build.xml` copies `ivy.xml` to `build/ivy-publish.xml` and patches its `revision` to the
  published version before `ivy:makepom`, so the POM version always matches the JAR path.
  `publish-rc` does not modify tracked files; `publish-release` intentionally does (the bump).
- A version can only be uploaded **once** to GitHub Packages. Re-running the same publish
  fails with HTTP `409`; the resolver normally prevents this by choosing the next `rc.N`.

---

## Setup 8 — Consumer local configuration

### 8.1 `~/.m2/settings.xml`

```xml
<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0 https://maven.apache.org/xsd/settings-1.0.0.xsd">
    <servers>
        <server>
            <!-- Must match the <id> in pom.xml -->
            <id>github</id>
            <username>YOUR_GITHUB_USERNAME</username>
            <password>YOUR_READ_PACKAGES_PAT</password>
        </server>
    </servers>
</settings>
```

Use `<READ_PAT>` from Setup 2.2. Keep this file out of source control.

### 8.2 `pom.xml`

```xml
<properties>
    <app.version>1.0.0-rc.9+3990d3e</app.version>
</properties>

<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/<owner>/<PACKAGE_REPO></url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId><GROUP_ID></groupId>
        <artifactId><ARTIFACT_ID></artifactId>
        <version>${app.version}</version>
    </dependency>
</dependencies>
```

- The `<id>github</id>` must match in both files.
- Update `<app.version>` (not the dependency's `<version>`) when a new version is published.
- Owner must be lowercase in the URL.

### 8.3 Build

```powershell
cd <CONSUMER_PROJECT_DIR>
mvn -U compile
```

`-U` forces metadata refresh and clears stale failed-download cache. Manual copying or
renaming of JARs inside `~/.m2/repository` is not needed.

---

## Setup 9 — Consumer in GitHub Actions

In `<CONSUMER_REPO>`, store `READ_PACKAGES_ACTOR` and `READ_PACKAGES_TOKEN` (Setup 3.2),
then generate `~/.m2/settings.xml` inside the workflow:

```yaml
- name: Configure GitHub Packages credentials
  run: |
    mkdir -p ~/.m2
    cat > ~/.m2/settings.xml <<'EOF'
    <settings>
      <servers>
        <server>
          <id>github</id>
          <username>${{ secrets.READ_PACKAGES_ACTOR }}</username>
          <password>${{ secrets.READ_PACKAGES_TOKEN }}</password>
        </server>
      </servers>
    </settings>
    EOF
```

---

## Setup 10 — Verification

| Check | Expected result |
|---|---|
| Package visibility | `private` |
| Linked repository | `<OWNER>/<PACKAGE_REPO>` |
| Version | `<VERSION>` |
| POM | HTTP 200 |
| JAR | HTTP 200 |
| Consumer build | `mvn -U compile` → `BUILD SUCCESS` |
| Local cache | `~/.m2/repository/<group-path>/<ARTIFACT_ID>/<VERSION>/` contains JAR + POM |

Useful API check:

```text
GET https://api.github.com/user/packages/maven/<GROUP_ID>.<ARTIFACT_ID>
```

(For an organization owner, use `/orgs/<OWNER>/packages?package_type=maven`.)

---

## Setup 11 — Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `422 ... already associated with another repository` | Same package name already linked to another repo | Delete the old package in the GitHub UI, then republish |
| `401 / Unauthorized` | Wrong token, missing scope, SSO not authorized | Classic PAT with `write:packages`; authorize SSO |
| Secret name rejected | Hyphen or invalid character in the name | Use `RELEASE_ACTOR`; put the owner in the value |
| POM returns 404 | No `<publications>` in `ivy.xml` | Declare JAR + POM publications |
| Dependency not downloading | Version property unchanged / stale cache | Update `<app.version>` and run `mvn -U compile` |
| `AccessDenied / Request has expired` | Browser link valid 300 seconds | Refresh the page or use Maven |
| Uppercase owner in URL | Maven URLs require lowercase owner | Use `<owner>` |
| RC version not resolving | `+` treated as a dynamic version by some tools | Use the full `+<hash>` form and pin the exact version; verified working with Ant/Ivy + Maven |

---

## Files involved

- `.github/workflows/publish-package.yml` — PR-merge trigger, versioning, validation, publish
- `build.xml` — `publish-github` target, credentials, makepom + publish
- `build.properties` — version, artifact name/group, package repo
- `ivy.xml` — coordinates and `<publications>` (JAR + POM)
- `ivysettings-github.xml` — Maven resolver and credentials
- `.gitignore` — ignores `/github.properties`
- `README.md` — quick reference
- Consumer: `pom.xml`, `settings.xml.example`, `.github/workflows/maven.yml`
- This document and `HANDOVER_PROMPT.md`
