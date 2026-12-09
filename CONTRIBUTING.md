# Contributing Guidelines

Thank you for your interest in contributing to **CarExpense**! To keep the repository clean, readable, and easy to maintain, please follow the conventions outlined below.

## 🌿 Branch Naming Convention

We follow **GitHub Flow**. The `main` branch is protected and always contains deployable, working code. Always create a new branch from `main` for your work using the following prefixes:

* `feat/<short-description>` – new features (e.g., `feat/add-fuel-entry`)
* `fix/<short-description>` – bug fixes (e.g., `fix/odometer-validation`)
* `chore/<short-description>` – maintenance, dependencies, tooling (e.g., `chore/setup-docker-compose`)
* `refactor/<short-description>` – code restructuring without behavior changes (e.g., `refactor/expense-calculator`)
* `docs/<short-description>` – documentation updates (e.g., `docs/update-readme`)
* `test/<short-description>` – adding or updating tests (e.g., `test/vehicle-repository-integration`)

## 📝 Commit Message Convention

We follow the [Conventional Commits](https://conventionalcommits.org) specification. Every commit message should be structured as follows:

```text
<type>(optional scope): <short imperative description>
```

### Allowed Types:
* **`feat`**: A new feature for the user (correlates with `MINOR` in Semantic Versioning).
  * *Example:* `feat(fuel): add average consumption calculation endpoint`
* **`fix`**: A bug fix for the user (correlates with `PATCH` in Semantic Versioning).
  * *Example:* `fix(expense): prevent negative amount values`
* **`chore`**: Routine tasks, dependency updates, build configuration, no production code change.
  * *Example:* `chore(deps): upgrade spring boot to 3.5.0`
* **`docs`**: Changes to documentation only (`README.md`, OpenAPI descriptions, comments).
  * *Example:* `docs: add local setup instructions`
* **`refactor`**: A code change that neither fixes a bug nor adds a feature.
  * *Example:* `refactor(service): extract tax calculation logic`
* **`test`**: Adding missing tests or correcting existing tests.
  * *Example:* `test(api): add testcontainers setup for postgres`
* **`ci`**: Changes to CI/CD configuration files and scripts (e.g., GitHub Actions).
  * *Example:* `ci: add maven build and test workflow`
* **`style`**: Code formatting changes (whitespace, missing semicolons, linting) with no logic impact.
  * *Example:* `style: format code according to checkstyle rules`

### Rules for Good Commit Messages:
1. Use the **imperative mood** in the description (e.g., *"add feature"*, not *"added feature"* or *"adds feature"*).
2. Keep the subject line under **72 characters**.
3. Do not end the subject line with a period.

## 🔄 Pull Request Process

1. Ensure your branch is up to date with `main`.
2. Verify that the application builds locally and all tests pass.
3. Open a **Pull Request** targeting `main` with a clear title (following the commit convention) and a brief summary of changes.
4. Once reviewed and all CI checks pass, merge using **Squash and merge** (for messy commit histories) or **Create a merge commit** (for clean, atomic commits).
