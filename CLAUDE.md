# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

The canonical, tool-agnostic project guide is `AGENTS.md` (architecture, data
flow, concurrency model, conventions, domain terms). It is imported here so
there is a single source of truth — update `AGENTS.md`, not this file, when
project facts change.

@AGENTS.md

What Claude may do without asking, what needs a "yes" first, and what it must
never do are set out in `WORKING_AGREEMENT.md` (enforced in part by
`.claude/settings.json`). Read it at the start of every session.

## Claude-specific notes

### Commands (Windows, from the repo root)

- Full build + all tests: `.\mvnw.cmd verify` (Git Bash: `./mvnw verify`).
  Requires `JAVA_HOME` pointing at JDK 21+.
- Single test class: `.\mvnw.cmd test "-Dtest=MacroArgumentsTest"`
- Single test method: `.\mvnw.cmd test "-Dtest=MacroArgumentsTest#methodName"`
  (quote the `-D` argument in PowerShell so it is not split).
- Package into `target/` (plugin jar + copied dependencies): `.\mvnw.cmd package`
- Local Fiji: `bin\install-to-fiji.cmd`, `bin\run-fiji.cmd`,
  `bin\smoke-test-fiji.cmd` (need `bin\local-env.cmd`; template
  `bin\local-env.cmd.example`).
- Output regression check: `bin\verify-baseline.cmd` (regenerate hashes with
  `bin\compute-baseline.cmd` only when an output change is intentional).

### Points that are easy to miss

- **Bump `pom.xml` `<version>` (plain `X.Y.Z`, no `-SNAPSHOT`) with every
  committed change.** Never edit `project.properties` directly.
- Much of the real algorithmic work lives in the external `IAClassLibrary` /
  `TrackerLibrary` jars (`pom.xml` holds the authoritative pinned versions).
  Inspect those sources before assuming behaviour lives in this repo.
- Strings in `StaticVariables` are output column headings; changing one changes
  the CSV schema and will break the SHA-256 output baselines.
- Docs to keep in sync when behaviour changes: `README.md`, `docs/` (Read the
  Docs user/developer guides), `DEVELOPMENT_PLAN.md`, `REVISION_LOG.md`, and
  `RELEASE_NOTES.md`.
