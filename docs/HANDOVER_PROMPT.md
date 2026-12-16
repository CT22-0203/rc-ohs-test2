# Handover / Replication Prompt

Use this when transferring the private Maven package setup to another project or when
handing the work to another agent/developer who has no prior context.

## 1. Copy-paste prompt for the new project

```text
Set up a private Maven package for my Java project using GitHub Packages.

Context / requirements:
- The SOURCE repository must stay PUBLIC.
- The artifact/package must be PRIVATE and accessible only to assigned collaborators.
- No payment: use the GitHub Free allowance (500 MB storage / 1 GB transfer per month).
- Publishing must happen ONLY after an approved PR is merged into `main`.
- There must be NO workflow_dispatch / manual publish trigger.
- I will maintain updates myself.
- A separate JavaFX/Maven project must consume the artifact via ~/.m2/settings.xml and
  pom.xml, not by manually copying JARs.

Target values:
- Source repo:        <OWNER>/<SOURCE_REPO>            (public)
- Private pkg repo:   <OWNER>/<SOURCE_REPO>-packages  (private, create it)
- Coordinates:        <GROUP_ID>:<ARTIFACT_ID>:<VERSION>
- Registry URL:       https://maven.pkg.github.com/<lowercase-owner>/<SOURCE_REPO>-packages
- Java version:       11
- Build tool:         Apache Ant + Ivy

Implementation requirements (learned from rc-ohs-test2):
1. Ivy publishes BOTH the JAR and the generated POM. ivy.xml MUST contain:
   <publications>
     <artifact name="<ARTIFACT_ID>" type="jar" ext="jar" conf="*"/>
     <artifact name="<ARTIFACT_ID>" type="pom" ext="pom" conf="*"/>
   </publications>
   Element order: info -> configurations -> publications -> dependencies.
   Without this, Maven gets HTTP 404 for the POM and cannot resolve dependencies.
2. GitHub Maven registry is REPOSITORY-SCOPED ONLY. A public source repo cannot host a
   private package with per-package collaborators. Publish into the separate private repo.
   Owner in the registry URL must be lowercase.
3. Built-in GITHUB_TOKEN cannot publish cross-repo. Use a classic PAT stored as secrets
   in the SOURCE repo: RELEASE_ACTOR = <OWNER>, RELEASE_TOKEN = classic PAT with
   write:packages + read:packages (SSO authorized if required). Fine-grained PATs do NOT
   work for GitHub Packages Maven.
4. Secret NAMES may only use letters, numbers, underscore. The username goes in the VALUE,
   never in the name (e.g. RELEASE_ACTOR, not CT22-0203).
5. Version in CI = 1.0.${GITHUB_RUN_NUMBER}. Local version lives in build.properties and
   ivy.xml revision; keep both in sync.
6. Workflow: checkout, setup Java 11, install Ant/Ivy, apply version, validate secrets,
   publish. No workflow_dispatch.
7. Local publish uses a gitignored github.properties with github.user / github.token.
8. Consumer project: ~/.m2/settings.xml server id "github" with username + read:packages
   PAT; pom.xml repository id "github", lowercase registry URL, dependency version via a
   property (e.g. <rc.ohs.version>). Then `mvn -U compile`.
9. Consumer CI secrets: READ_PACKAGES_ACTOR and READ_PACKAGES_TOKEN (classic PAT,
   read:packages).
10. IMPORTANT collision rule: a Maven package name is unique per owner and is bound to the
    first repo it was published to. If the same coordinates were already published to a
    different repo, PUT returns: 422 "Package ... is already associated with another
    repository". DELETE the old public package (GitHub UI, or PAT with delete:packages)
    before publishing to the new private repo.
11. A browser download link from the GitHub Packages page expires after 300 seconds
    (AccessDenied / Request has expired). Consumers should use Maven, not manual downloads.

For the exact UI steps to create the classic PATs (scopes, expiration, SSO authorization),
follow "Setup 2" in docs/PRIVATE_PACKAGE_DOCUMENTATION.md. Full step-by-step setup is in
Sections 1-11 of that document.

Deliverables:
- All repo changes on a separate branch with a PR ready to merge into main.
- Verification evidence: package visibility private, linked to the private repo, POM and
  JAR return HTTP 200, and consumer `mvn -U compile` succeeds.
- Never put real tokens in files that get committed or in chat output.
```

## 2. What to copy to the other project

### Copy and adapt

| File | What to change |
|---|---|
| `.github/workflows/publish-package.yml` | Repo names, Java version, version scheme. Keep PR-merge trigger only. |
| `build.xml` | `publish-github` target, `github.properties` loading, makepom + publish with `overwrite="true"`. |
| `build.properties` | `version`, `artifact.name`, `artifact.group`, `github.repository`. |
| `ivy.xml` | `organisation` (groupId), `module` (artifactId), `revision`, `<publications>` with JAR + POM, dependencies. |
| `ivysettings-github.xml` | Resolver id `github`, Maven registry root, credentials. |
| `.gitignore` | Add `/github.properties`. |
| `README.md` | Publish/consumer sections. |
| `docs/PRIVATE_PACKAGE_DOCUMENTATION.*` | Rename owner/artifact/repo/version everywhere. |
| `settings.xml.example` (consumer) | Keep placeholders only. |
| `.github/workflows/maven.yml` (consumer) | Consumer CI that generates `~/.m2/settings.xml` from secrets. |

### Do NOT copy

- `github.properties` — recreate it locally with the **new** token; it is gitignored.
- `~/.m2/settings.xml` — contains a real PAT; each collaborator creates their own.
- Real tokens, PAT values, or secret values in any chat/message/file.
- `build/`, `dist/`, `target/`, `~/.m2/repository/...` cached artifacts — rebuild instead.

### One-time setup in the new project

1. Create `<OWNER>/<SOURCE_REPO>-packages` as **private**.
2. In the **source** repo, add secrets `RELEASE_ACTOR` and `RELEASE_TOKEN`.
3. In the **consumer** repo, add secrets `READ_PACKAGES_ACTOR` and `READ_PACKAGES_TOKEN`.
4. Add assigned collaborators to the private package repo with **Read** access.
5. Make sure no old package with the same coordinates exists under the owner. Delete it
   first if it does.

## 3. Verification checklist

```powershell
# Publisher, local
ant publish-github

# Package metadata (use a token with read:packages)
GET https://api.github.com/user/packages/maven/<GROUP_ID>.<ARTIFACT_ID>
# Expect: visibility=private, repository.full_name=<OWNER>/<SOURCE_REPO>-packages

# Files
GET https://maven.pkg.github.com/<lowercase-owner>/<SOURCE_REPO>-packages/<group-path>/<artifact>/<version>/<artifact>-<version>.pom
GET https://maven.pkg.github.com/<lowercase-owner>/<SOURCE_REPO>-packages/<group-path>/<artifact>/<version>/<artifact>-<version>.jar
# Expect: 200 for both

# Consumer
mvn -U compile
```

## 4. Common failures after transfer

| Error | Fix |
|---|---|
| `422 ... already associated with another repository` | Delete the old package with the same coordinates. |
| `401 / Unauthorized` | Classic PAT with `write:packages`; SSO authorized; correct secret names. |
| Secret name rejected | No hyphen in name; use `RELEASE_ACTOR`, value `CT22-0203`. |
| POM 404 | Add `<publications>` for JAR + POM in `ivy.xml`. |
| Dependency not found | Lowercase owner in URL, correct version property, `mvn -U compile`. |
| `Request has expired` from browser | Signed URL lasts 5 minutes; refresh or use Maven. |
