# Feature - Dist

> A single `dist` task to build everything that should be shipped, intended as the entry point for CI

This will be added to the root project

## What does it do?

Registers the `dist` task in the `build` group on the root project, which runs (across all projects):

- `assemble`
- `cyclonedxBom` / `cyclonedxDirectBom` (the `org.cyclonedx.bom` plugin is applied to the root project automatically)
  - aggregate SBOM: `build/reports/cyclonedx/bom.json` in the root project
  - per-project SBOMs: `build/reports/cyclonedx-direct/bom.json`
- finally the publication bundle of the root project, if present
  - `createProjectPublicationBundle` for multi-module builds
  - `createPublicationBundle` for single-module library builds

The SBOM is not part of the publication bundle, publish it separately (e.g. via CI).

SBOM generation resolves the POM (and parent POMs) of every dependency. These are cached in the Gradle user home (`~/.gradle/caches`), caching it in CI avoids downloading them on every run.

## Usage

```bash
./gradlew dist
```
