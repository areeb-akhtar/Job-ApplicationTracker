# Repository contribution rules

- Never commit directly to `main`. Create one branch per task, named `feature/...`, `docs/...`, or `chore/...`.
- Make small, focused commits, one logical change each, using Conventional Commit prefixes: `feat:`, `fix:`, `docs:`, `test:`, `chore:`, or `refactor:`. Include the user story ID (for example, `US-03`) in the commit message when relevant.
- Every commit must compile and pass the existing tests.
- Never rewrite history: do not force-push, rebase pushed commits, amend after pushing, or set or alter commit dates or authors.
- Never commit build output (`target/`), IDE files, or secrets.
- Do not merge pull requests. After pushing a branch, stop and tell the user the branch name.
- Keep the layout: `README.md` and `docker-compose.yml` at the root, documentation in `docs/`, the Spring Boot backend in `src/backend/`, and the JavaFX client in `src/client/`.
- Treat the `job-tracker-prototype` folder as a read-only code source. Never modify it.
