# Contributing to ComiXed

Thank you for contributing to ComiXed! Please follow these guidelines when setting up your development environment and submitting pull requests.

## Prerequisites

* **Java 25** (Eclipse Temurin recommended)
* **Gradle** (use the included `./gradlew` wrapper)

## Building Locally

To clean, compile, and package the project:

```bash
./gradlew clean build
```

To run the unit tests:

```bash
./gradlew test
```

To build the downloadable distribution ZIP:

```bash
./gradlew assembleDistribution
```

The distribution ZIP is created in the project root.

## Commit & Pull Request Guidelines

ComiXed uses **semantic-release** to automatically calculate version numbers, generate `CHANGELOG.md`, and publish GitHub Releases.

### Conventional Commits

All pull requests are **squash-merged** into `main`, using the **Pull Request Title** as the final commit message. Your PR title **must** follow the [Conventional Commits](https://conventionalcommits.org) specification:

```text
<type>(<optional-scope>): <description starting with lowercase>
```

| Prefix | Release Impact | Example |
| :--- | :--- | :--- |
| `fix:` | Patch release (`4.1.0` → `4.1.1`) | `fix(rest): handle missing comic metadata gracefully` |
| `feat:` | Minor release (`4.1.0` → `4.2.0`) | `feat(opds): add reading list feed support` |
| `feat!:` / `fix!:` | Major release (`4.1.0` → `5.0.0`) | `feat(api)!: remove deprecated v1 comic endpoints` |
| `docs:`, `chore:`, `refactor:`, `test:`, `ci:` | No release triggered | `chore(deps): bump spring boot version` |

### Branch & Release Model

* **`main` (Development Prereleases):** Every PR merged to `main` automatically triggers a prerelease build tagged as `vX.Y.Z-dev.N`.
* **`release/vX.Y` (Production Releases):** Stable releases are cut from `release/vX.Y` branches (e.g., `release/v4.1`), which publish `v4.1.0`, update `CHANGELOG.md`, and tag the release.
* **Do Not Manually Edit Versions:** Never manually modify `version` in `gradle.properties` inside a pull request—CI updates it automatically during release builds.
