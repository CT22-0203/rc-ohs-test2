# Private Maven Package Setup — rc-ohs-test2

## 1. Objective

Publish the `rc-ohs-test2` artifact as a **private Maven package** while keeping the source
repository **public**, at no additional cost, with updates published only after an approved
pull request is merged into `main`.

| Item | Value |
|---|---|
| Public source repository | `CT22-0203/rc-ohs-test2` |
| Private package repository | `CT22-0203/rc-ohs-test2-packages` |
| Coordinates | `com.rocs:rc-ohs-test2:<version>` |
| Registry root | `https://maven.pkg.github.com/ct22-0203/rc-ohs-test2-packages` |
| Version scheme | `1.0.${GITHUB_RUN_NUMBER}` in CI; local `build.properties` version otherwise |

> The repository owner in a Maven registry URL **must be lowercase** (`ct22-0203`), even
> though the GitHub account is written as `CT22-0203`.

## 2. Why a separate repository is required

GitHub's **Apache Maven registry only supports repository-scoped permissions**. A Maven
package cannot have its own visibility separate from the repository where it was published.

- Publishing to the public source repo would make the artifact public.
- Therefore the artifact is published to the separate **private** repository
  `CT22-0203/rc-ohs-test2-packages`.
- The source repository remains public.
- Only assigned collaborators are given **Read** access to the private package repository.

GitHub Free includes 500 MB storage and 1 GB monthly data transfer for private packages.
The published JAR is about 63 KB, so **no payment is required**.

## 3. Publishing flow

```text
Approved PR merged to main
        ↓
.github/workflows/publish-package.yml runs automatically
        ↓
Version = 1.0.<GITHUB_RUN_NUMBER>
        ↓
build.properties + ivy.xml version updated
        ↓
Ant + Ivy: makepom → ivy:publish (JAR + POM)
        ↓
Private package repo: CT22-0203/rc-ohs-test2-packages
```

- `workflow_dispatch` was deliberately removed. There is **no manual trigger**.
- The built-in `GITHUB_TOKEN` is scoped to the source repo and cannot publish to a different
  private repo. A **classic PAT** is used instead.
- The token is read from repository secrets `RELEASE_ACTOR` and `RELEASE_TOKEN`.

### 3.1 Required secrets in `CT22-0203/rc-ohs-test2`

| Secret name | Value |
|---|---|
| `RELEASE_ACTOR` | `CT22-0203` |
| `RELEASE_TOKEN` | Classic PAT with `write:packages` and `read:packages` |

Notes:

- Secret **names** may only contain letters, numbers and underscores. Do **not** use
  `CT22-0203` as a name (the hyphen is rejected). The username belongs in the **value**.
- GitHub Packages accepts **classic PATs only**. Fine-grained tokens (`github_pat_...`) are
  not supported for Maven publishing.
- If the organization/account enforces SSO, authorize the token for `CT22-0203`.

### 3.2 Critical build detail: publish the POM too

`ivy.xml` must declare both artifacts. Without this block, Ivy uploads the JAR only and the
POM returns HTTP 404, so Maven cannot resolve transitive dependencies.

```xml
<publications>
    <artifact name="rc-ohs-test2" type="jar" ext="jar" conf="*"/>
    <artifact name="rc-ohs-test2" type="pom" ext="pom" conf="*"/>
</publications>
```

Schema order is `info → configurations → publications → dependencies`.

## 4. Setup / release checklist (publisher)

1. Create the private repository `CT22-0203/rc-ohs-test2-packages`.
2. Add `RELEASE_ACTOR` and `RELEASE_TOKEN` secrets to the **source** repository.
3. Add the assigned collaborators to the private package repository with **Read** access.
4. Merge the approved PR into `main`; the workflow publishes automatically.
5. Verify:
   - Package visibility is `private`.
   - Package is linked to `CT22-0203/rc-ohs-test2-packages`.
   - Both `rc-ohs-test2-<version>.pom` and `.jar` return HTTP 200.

## 5. Local publishing (maintainer)

For a manual release by the maintainer:

```properties
# github.properties — gitignored, never committed
github.user=CT22-0203
github.token=<classic PAT>
```

```powershell
ant publish-github
```

Bump the version in both `build.properties` (`version=...`) and `ivy.xml` (`revision="..."`)
before publishing a new local version. `overwrite="true"` is set in `build.xml`.

## 6. Consuming the artifact from another Maven project

### 6.1 Credentials — `~/.m2/settings.xml`

```xml
<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0 https://maven.apache.org/xsd/settings-1.0.0.xsd">
    <servers>
        <server>
            <id>github</id>
            <username>YOUR_GITHUB_USERNAME</username>
            <password>YOUR_READ_PACKAGES_PAT</password>
        </server>
    </servers>
</settings>
```

Use a classic PAT with `read:packages`. Keep this file out of source control.

### 6.2 `pom.xml`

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

The `<id>github</id>` in `pom.xml` must match the `<id>github</id>` in `settings.xml`.
Update `<rc.ohs.version>` when a new version is published.

### 6.3 Build

```powershell
mvn -U compile
```

`-U` forces re-checking of snapshots/metadata and clears stale failed-download cache.
Manual copying or renaming of JARs inside `~/.m2/repository` is not needed.

### 6.4 Consumer in GitHub Actions

From a different repository, store `READ_PACKAGES_ACTOR` and `READ_PACKAGES_TOKEN`
(classic PAT, `read:packages`) and generate `~/.m2/settings.xml` in the workflow.

## 7. Verification evidence

| Check | Result |
|---|---|
| Workflow run #8 | `conclusion: success` |
| Published version | `1.0.8` |
| POM | HTTP 200, 2464 bytes |
| JAR | HTTP 200, 62768 bytes |
| Package visibility | `private` |
| Linked repository | `CT22-0203/rc-ohs-test2-packages` |
| Consumer build | `mvn -U compile` → `BUILD SUCCESS` |
| Local cache | `~/.m2/repository/com/rocs/rc-ohs-test2/1.0.8/` contains JAR + POM |

## 8. Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `422 Package ... is already associated with another repository` | Same package name already linked to another repo (e.g. old public package in `rc-ohs-test2`) | Delete the old package from the GitHub UI, then publish to `rc-ohs-test2-packages` |
| `401 / Unauthorized` | Wrong PAT, missing scope, or SSO not authorized | Use a classic PAT with `write:packages`; authorize SSO |
| Secret name `CT22-0203` rejected | Hyphen not allowed in secret names | Name `RELEASE_ACTOR`, value `CT22-0203` |
| POM returns 404 | `ivy.xml` has no `<publications>` | Add JAR + POM publications |
| `AccessDenied / Request has expired` (`X-Amz-Expires: 300`) | Browser download link from GitHub Packages expires after 5 minutes | Refresh the page and click again, or use `mvn -U compile` |
| Dependency not updating | Version property not changed, or stale Maven cache | Update `<rc.ohs.version>` and run `mvn -U compile` |
| Uppercase owner in URL | Maven registry URLs require lowercase owner | Use `ct22-0203` |

## 9. Files involved

- `.github/workflows/publish-package.yml` — PR-merge trigger, versioning, credential validation, publish
- `build.xml` — loads `github.properties` / environment credentials; `publish-github` target
- `build.properties` — local version, artifact name/group, package repo
- `ivy.xml` — module coordinates and `<publications>` (JAR + POM)
- `ivysettings-github.xml` — Maven resolver and credentials
- `.gitignore` — ignores `/github.properties`
- `README.md` — quick reference
- Consumer: `rc-ohs-fx-test/pom.xml`, `settings.xml.example`, `.github/workflows/maven.yml`
