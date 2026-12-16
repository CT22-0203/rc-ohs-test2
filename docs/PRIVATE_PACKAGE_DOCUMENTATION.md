# Private Maven Package Setup — rc-ohs-test2

Step-by-step guide for publishing a private Maven artifact from a public source repository
and consuming it from another Maven project, at no cost.

## 0. Overview

| Item | Value |
|---|---|
| Public source repository | `CT22-0203/rc-ohs-test2` |
| Private package repository | `CT22-0203/rc-ohs-test2-packages` |
| Coordinates | `com.rocs:rc-ohs-test2:<version>` |
| Registry root | `https://maven.pkg.github.com/ct22-0203/rc-ohs-test2-packages` |
| CI version | `1.0.${GITHUB_RUN_NUMBER}` |

> The repository owner in a Maven registry URL **must be lowercase** (`ct22-0203`), even
> though the GitHub account is written as `CT22-0203`.

Why a separate repository: GitHub's Apache Maven registry is **repository-scoped only**. A
Maven package cannot have visibility separate from the repository where it was published.
Publishing to the public source repo would expose the artifact. Therefore the artifact goes
to the separate private repo, while the source repo stays public.

GitHub Free includes 500 MB storage and 1 GB monthly data transfer for private packages. The
JAR is about 63 KB, so **no payment is required**.

---

## Setup 1 — Create the private package repository

1. Go to `https://github.com/new`.
2. Owner: `CT22-0203`.
3. Repository name: `rc-ohs-test2-packages`.
4. Set visibility to **Private**.
5. Do not initialize with README / license / `.gitignore` (not required).
6. Click **Create repository**.

Confirm the source repo `CT22-0203/rc-ohs-test2` remains **Public**.

> **Important collision rule:** a Maven package name is unique per owner and is bound to
> the first repository it was published to. If the same coordinates were already published
> to another repo, a publish attempt fails with:
> `422 Package "..." is already associated with another repository.`
> Delete the old package from the GitHub UI first. In this project the old public packages
> `com.rocs.rc-ohs` and `com.rocs.rc-ohs-test2` were deleted before publishing to the
> private repo.

---

## Setup 2 — Create the personal access tokens (classic)

GitHub Packages Maven accepts **classic PATs only**. Fine-grained tokens (`github_pat_...`)
do not work for Maven publishing or downloading.

### 2.1 Publisher token (used by the workflow and local publish)

1. Open `https://github.com/settings/tokens`.
   Or: avatar → **Settings** → **Developer settings** → **Personal access tokens** →
   **Tokens (classic)**.
2. Click **Generate new token** → **Generate new token (classic)**.
3. Fill in:
   - **Note:** `rc-ohs-publish`
   - **Expiration:** choose a period (for example 90 days). Avoid "No expiration".
4. Select scopes:
   - `repo` — full control of private repositories.
   - `write:packages` — upload and download packages (`read:packages` is selected automatically).
5. Click **Generate token**.
6. **Copy the token immediately** — GitHub shows it only once.
7. If the account/organization uses SSO, click **Configure SSO** next to the token and
   authorize `CT22-0203`.

### 2.2 Consumer / read token (used by each collaborator)

1. Same menu: `https://github.com/settings/tokens` → **Generate new token (classic)**.
2. Note: `rc-ohs-read`, expiration as above.
3. Select scope:
   - `read:packages` — download packages.
   - Add `repo` only if access to a private repository is denied.
4. Generate, copy, and authorize SSO if required.

Each collaborator creates their **own** read token. Never share tokens in chat, tickets, or
committed files.

### 2.3 Token rules

| Do | Do not |
|---|---|
| Use classic PAT | Use fine-grained `github_pat_...` for Maven |
| Store in GitHub Actions secrets | Commit the token in `github.properties` or `settings.xml` |
| Store locally in `github.properties` / `~/.m2/settings.xml` | Paste a token into Confluence or chat |
| Rotate before expiration | Reuse an expired/revoked token |

---

## Setup 3 — Add the secrets

### 3.1 In the SOURCE repo (`CT22-0203/rc-ohs-test2`)

Go to **Settings → Secrets and variables → Actions → New repository secret**:

| Name | Value |
|---|---|
| `RELEASE_ACTOR` | `CT22-0203` |
| `RELEASE_TOKEN` | the publisher classic PAT from Setup 2.1 |

> Secret **names** may contain only letters, numbers and underscores. Do **not** use
> `CT22-0203` as the name — the hyphen is rejected. The username belongs in the **value**
> of `RELEASE_ACTOR`.

### 3.2 In the CONSUMER repo (`rc-ohs-fx-test`)

| Name | Value |
|---|---|
| `READ_PACKAGES_ACTOR` | `CT22-0203` |
| `READ_PACKAGES_TOKEN` | the read classic PAT from Setup 2.2 |

The built-in `GITHUB_TOKEN` cannot publish to or read from a different private repo, so
these PAT-based secrets are required.

---

## Setup 4 — Configure the source project files

### 4.1 `build.properties`

```properties
temp.directories=out/,build/
version=1.0.8
copyright.year=2026
artifact.name=rc-ohs-test2
artifact.group=com.rocs
github.repository=CT22-0203/rc-ohs-test2-packages
```

`github.repository` must point to the **private** package repo.

### 4.2 `ivy.xml` — coordinates and publications

```xml
<info organisation="com.rocs"
      module="rc-ohs-test2"
      revision="1.0.8"
      status="integration"/>

<configurations>...</configurations>

<publications>
    <artifact name="rc-ohs-test2" type="jar" ext="jar" conf="*"/>
    <artifact name="rc-ohs-test2" type="pom" ext="pom" conf="*"/>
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
- Runs `ivy:makepom` to generate `<artifactId>-<version>.pom`.
- Runs `ivy:publish` with `resolver="github"`, `overwrite="true"`, `publishivy="false"`,
  and artifact pattern `${dist.dir}/[artifact]-[revision].[ext]`.

### 4.5 `.github/workflows/publish-package.yml`

- Trigger: `push` to `main` only. **No `workflow_dispatch`.**
- Steps: checkout → setup JDK 11 → install Ant/Ivy → compute version
  `1.0.${GITHUB_RUN_NUMBER}` → apply version to `build.properties` and `ivy.xml` →
  validate `RELEASE_ACTOR` / `RELEASE_TOKEN` → `ant publish-github`.
- The credential-validation step fails early with a clear message if a secret is missing.

### 4.6 `.gitignore`

```gitignore
/github.properties
```

---

## Setup 5 — Add collaborators

1. Open `https://github.com/CT22-0203/rc-ohs-test2-packages`.
2. **Settings → Collaborators and teams → Add people**.
3. Add each assigned collaborator with **Read** permission.
4. Each collaborator creates their own read token (Setup 2.2) and configures their local
   `~/.m2/settings.xml` (Setup 8).

---

## Setup 6 — Publish through an approved PR

1. Create a branch from `main`, make the approved changes, commit and push.
2. Open a PR with `base: main`.
3. After approval, **merge the PR**.
4. The `push` to `main` automatically runs the publish workflow.
5. Monitor **Actions → Publish package to GitHub Packages**.

Evidence from this project:

```text
Workflow run #8   → conclusion: success
Published version → 1.0.8
```

No manual "Run workflow" is available — merging an approved PR is the only trigger.

---

## Setup 7 — Local publish (maintainer)

For a manual release by the maintainer:

```properties
# github.properties — gitignored, never committed
github.user=CT22-0203
github.token=<publisher classic PAT>
```

```powershell
ant publish-github
```

Before publishing a new local version, bump the version in **both** `build.properties`
(`version=...`) and `ivy.xml` (`revision="..."`). `overwrite="true"` is already set.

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

Use the read token from Setup 2.2. Keep this file out of source control.

### 8.2 `pom.xml`

```xml
<properties>
    <rc.ohs.version>1.0.8</rc.ohs.version>
</properties>

<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/ct22-0203/rc-ohs-test2-packages</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.rocs</groupId>
        <artifactId>rc-ohs-test2</artifactId>
        <version>${rc.ohs.version}</version>
    </dependency>
</dependencies>
```

- The `<id>github</id>` must match in both files.
- Update `<rc.ohs.version>` (not the dependency's `<version>`) when a new version is published.
- Owner must be lowercase in the URL.

### 8.3 Build

```powershell
cd C:\Users\Admin\Desktop\rc-ohs-fx-test
mvn -U compile
```

`-U` forces metadata refresh and clears stale failed-download cache. Manual copying or
renaming of JARs inside `~/.m2/repository` is not needed.

---

## Setup 9 — Consumer in GitHub Actions

In the consumer repo, store `READ_PACKAGES_ACTOR` and `READ_PACKAGES_TOKEN` (Setup 3.2),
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
| Linked repository | `CT22-0203/rc-ohs-test2-packages` |
| Version | `1.0.8` |
| POM | HTTP 200, 2464 bytes |
| JAR | HTTP 200, 62768 bytes |
| Consumer build | `mvn -U compile` → `BUILD SUCCESS` |
| Local cache | `~/.m2/repository/com/rocs/rc-ohs-test2/1.0.8/` contains JAR + POM |

Useful API check:

```text
GET https://api.github.com/user/packages/maven/com.rocs.rc-ohs-test2
```

---

## Setup 11 — Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `422 ... already associated with another repository` | Same package name already linked to another repo | Delete the old public package in GitHub UI, then republish |
| `401 / Unauthorized` | Wrong token, missing scope, SSO not authorized | Classic PAT with `write:packages`; authorize SSO |
| Secret name `CT22-0203` rejected | Hyphen not allowed in names | Name `RELEASE_ACTOR`, value `CT22-0203` |
| POM returns 404 | No `<publications>` in `ivy.xml` | Declare JAR + POM publications |
| Dependency not downloading | Version property unchanged / stale cache | Update `<rc.ohs.version>`, run `mvn -U compile` |
| `AccessDenied / Request has expired` | Browser link valid 300 seconds | Refresh the page or use Maven |
| Uppercase owner in URL | Maven URLs require lowercase owner | Use `ct22-0203` |

---

## Files involved

- `.github/workflows/publish-package.yml` — PR-merge trigger, versioning, validation, publish
- `build.xml` — `publish-github` target, credentials, makepom + publish
- `build.properties` — version, artifact name/group, package repo
- `ivy.xml` — coordinates and `<publications>` (JAR + POM)
- `ivysettings-github.xml` — Maven resolver and credentials
- `.gitignore` — ignores `/github.properties`
- `README.md` — quick reference
- Consumer: `rc-ohs-fx-test/pom.xml`, `settings.xml.example`, `.github/workflows/maven.yml`
- Documentation: `docs/PRIVATE_PACKAGE_DOCUMENTATION.*`, `docs/HANDOVER_PROMPT.md`
