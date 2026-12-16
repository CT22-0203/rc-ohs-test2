# RC OHS Test2

## Publish

The GitHub Packages artifact is published with:

```bash
GITHUB_ACTOR=<username> GITHUB_TOKEN=<token> ant publish-github
```

For local runs you can instead edit `github.properties`:

```properties
github.user=YOUR_GITHUB_USERNAME
github.token=YOUR_GITHUB_TOKEN
```

That file is gitignored. GitHub Actions uses the `RELEASE_ACTOR` / `RELEASE_TOKEN`
secrets instead.

Coordinates:

```text
com.rocs:rc-ohs-test2:<version>
```

Registry root:

```text
https://maven.pkg.github.com/CT22-0203/rc-ohs-test2-packages
```

That value is set in `build.properties` as `github.repository`.

In GitHub Actions, the version is `1.0.${GITHUB_RUN_NUMBER}`. Publishing to the separate
private package repo requires a classic PAT stored as `RELEASE_ACTOR` and `RELEASE_TOKEN`
secrets in this repo.

## Important: public source repo, private artifact

GitHub's **Apache Maven registry only supports repository-scoped permissions**. A Maven
package cannot have separate visibility/access from the repository where it is published.

Therefore, to keep this source repository public while making only the artifact private:

1. This project uses the separate **private** repository `CT22-0203/rc-ohs-test2-packages`.
2. The Maven artifact is published to that private repository.
3. Add the allowed collaborators to that private package repository.
4. This source repository remains public.

`build.properties` is configured as:

```properties
github.repository=CT22-0203/rc-ohs-test2-packages
```

If the artifact is published to a public repository, anyone with the package URL and a
GitHub token can download it. If the requirement is "public repo but private Maven package
with per-package collaborators," GitHub Packages Maven cannot do that; a different registry
or manual distribution would be needed.

## Private consumption from another Maven project (`fx`)

Each collaborator uses their own GitHub username and a personal access token (classic)
with `read:packages` scope. The token goes in the password field.

### 1. Configure credentials locally

Create or update `~/.m2/settings.xml`:

```xml
<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0 https://maven.apache.org/xsd/settings-1.0.0.xsd">
    <servers>
        <server>
            <!-- Must match the <id> of the repository in pom.xml -->
            <id>github</id>
            <username>YOUR_GITHUB_USERNAME</username>
            <password>YOUR_GITHUB_TOKEN</password>
        </server>
    </servers>
</settings>
```

Do not commit this file with a real token.

### 2. Add the repository and dependency in the `fx` project

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/CT22-0203/rc-ohs-test2-packages</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.rocs</groupId>
        <artifactId>rc-ohs-test2</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

The `<id>github</id>` here must match the `<id>github</id>` in `settings.xml`.

Then:

```bash
mvn clean compile
```

Maven will download the JAR automatically. Manual renaming and pasting into
`~/.m2/repository/...` is not necessary once this is configured.

### 3. GitHub Actions in the consuming project

If the workflow runs in the same private package repository, `${{ secrets.GITHUB_TOKEN }}`
can be used. From a different repository (such as `fx`), store a classic PAT with
`read:packages` as `READ_PACKAGES_TOKEN` and its owner as `READ_PACKAGES_ACTOR`:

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

`GITHUB_TOKEN` from the public source repo cannot publish to, or read from, this private
package repo.

## Notes about dependencies

The generated POM declares the project dependencies (`compile` and `runtime`). If the
consuming environment cannot reach Maven Central, those dependencies will not resolve.
If the teacher requires a dependency-free artifact, publish a fat/uber JAR and generate a
POM without dependencies instead.
