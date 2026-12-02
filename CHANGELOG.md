# Changelog

## Unreleased

- The repository, holding unpacking.
- `archives`: `ArchivePathGuard`, the entry-name check and destination resolver migrated from droidtop's `ArchiveExtractor` (rules and limits unchanged).
- `archives`: `TarPaths`, the tar member-name rule (relative to a root, no `..`, no NUL) and its path helpers, migrated from droidtop `runtime-common` (unchanged).
