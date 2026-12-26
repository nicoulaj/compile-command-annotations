# Contributing

## Building

[mise](https://mise.jdx.dev) installs the right Java and Maven versions:

```shell
mise install
mise run build   # full build, with unit and integration tests
mise run test    # unit tests only
mise run it 'IT-01/pom.xml'   # some integration tests
mise run compatibility temurin-8   # test the jar with an old Java version
mise run site    # documentation, in target/site
```

Integration tests are Maven projects in `src/it/projects`, run by `maven-invoker-plugin`. Logs are in
`target/it/projects/*/build.log`.

`mvn license:format` updates license headers.

The build requires Java 17, but the library must keep supporting Java 8.

## Commits and pull requests

[Release Drafter](https://github.com/release-drafter/release-drafter) writes the release notes from the titles of pull
requests and of commits pushed directly to `master`. Titles must follow
[Conventional Commits](https://www.conventionalcommits.org), with one commit or pull request per change:

| Title | Release notes section | Version |
|---|---|---|
| `feat!: ...`, `fix!: ...` | Breaking changes | major |
| `feat: ...`, `perf: ...` | Features | minor |
| `fix: ...` | Bug fixes | patch |
| `build(deps): ...` | Dependencies | patch |
| `docs: ...` | Documentation | patch |
| `build: ...`, `ci: ...` | Build and CI | patch |
| `refactor: ...`, `test: ...`, `style: ...`, `chore: ...` | Internal changes | patch |
| `chore(release): ...` | not listed | |

Pull requests without such a title are classified by label: `enhancement`, `bug`, `dependencies`.

## Continuous integration

- To change the reference Java or Maven version, update both `mise.toml` and the reference versions of the matrix in
  `.github/workflows/build.yml`. The build fails if they differ.
- Pin actions to the commit of a release, followed by its exact version: `actions/checkout@<sha> # v7.0.1`. Dependabot
  updates both. The build fails if the version is missing or does not match.

## Releasing

Releases are published to Maven Central by the `Release` GitHub Actions workflow. Its credentials are secrets of the
`maven-central` environment, **not** of the repository:

| Secret | Content |
|---|---|
| `CENTRAL_USERNAME`, `CENTRAL_PASSWORD` | User token from <https://central.sonatype.com/usertoken> |
| `MAVEN_GPG_KEY` | ASCII-armored GPG private key |
| `MAVEN_GPG_PASSPHRASE` | Passphrase of the key |

The environment must be configured with:

- deployment branches and tags: only the `master` branch and the `[0-9]*` tags
- required reviewers: a maintainer, who approves each publication

To release version `X.Y.Z`:

1. Run `mise run release X.Y.Z`. It requires [`gh`](https://cli.github.com) and a Git signing key, but no other secrets.
   In a temporary clone of `master`, it sets the version in `README.md` and runs
   [`release:prepare`](https://maven.apache.org/maven-release/maven-release-plugin/) to create the signed release commit
   and tag, and the commit of the next `-SNAPSHOT` version. It asks for confirmation before pushing them.
2. Approve the deployment of the `Release` workflow, started by the tag. It builds, signs and uploads the release, then
   updates the draft GitHub release. Do not push to `master` until step 4 is done, this would change the draft.
3. Check the deployment on <https://central.sonatype.com/publishing/deployments> and publish it.
4. Review and publish the draft GitHub release. This also deploys the documentation to GitHub Pages.
5. After releasing 2.0.0, remove the temporary `from` input of Release Drafter in `release-drafter.yml` and `release.yml`.

To publish a snapshot, run the `Release` workflow manually on `master`.
