<!-- GENERATED FILE — do not edit directly.
     Edit claude-md.yaml in this repo + platform.yaml in parent,
     then run: python3 ../parent/docs/claude-md/generate.py
     Source: docs/claude-md/template.md + platform.yaml + claude-md.yaml -->

# CLAUDE.md

**Name:** casehub-ledger

## CaseHub Platform Context

**This repo:** Tamper-evident audit trail, Merkle chains, trust scoring, GDPR erasure

**CaseHub** is a 31-repo Quarkus/Java platform for accountable multi-agent AI systems.
Four tiers:
- **Foundation:** platform, ledger, work, qhorus, eidos, neocortex, connectors, worker, ras, desiredstate, iot, pages, mosaic
- **Orchestration:** engine
- **Integration:** agency, claudony, workers, openclaw, ops, chat-app, casehub-langchain4j
- **Applications:** aml, clinical, devtown, life, drafthouse, quarkmind, soc, fsitrading, scaffold

This repo sits in the **foundation** tier.

**Pre-release discipline:**
- Best design is paramount — APIs can change across repos. No backward compatibility constraints.
- Right work in the right repo. Check platform docs first: does this already exist? Is this the right owner?
- Check decisions against the platform for coherence. Don't reinvent what another repo provides.

**Documentation — read via parent, write locally:**

Read all docs — including this repo's — through parent:
- `../parent/docs/INDEX.md` — start here, links to every repo and topic
- `../parent/docs/brief/PLATFORM-BRIEF.md` — full capability catalog
- `../parent/docs/repos/<name>/` — any repo's guides via submodule
- GitHub fallback: `https://raw.githubusercontent.com/casehubio/parent/main/docs/`

Parent aggregates all 31 repos as submodules under `docs/repos/<name>/`.
That includes this repo — don't follow links back into your own repo
through parent; you're already here.

Parent is READ-ONLY. Never commit or write to parent.

Write guide updates to this repo's local copies:
- `docs/guides/consumer-guide.md`
- `docs/guides/contributor-guide.md`

CI syncs local guides into parent's copies automatically.

---

## Project Type

**Type:** java
**Stack:** Java 21 (on Java 26 JVM), Quarkus 3.39.3

---

## Work Tracking

**Issue tracking:** enabled
**Repository:** casehubio/ledger

All commits reference an issue — `Refs #N` or `Closes #N`. Before implementation,
check for an active issue. If none, run issue-workflow Phase 1 first.

---

## Documentation Index

| Topic | Document | Section |
|-------|----------|---------|
| Architecture & threading model | `docs/guides/contributor-guide.md` | §Architecture Overview |
| Module structure | `docs/guides/contributor-guide.md` | §Module Structure |
| Trust score architecture | `docs/guides/contributor-guide.md` | §Trust Score Architecture |
| Cloud KMS signers | `docs/guides/contributor-guide.md` | §Cloud KMS Signers |
| Privacy architecture | `docs/guides/contributor-guide.md` | §Privacy Architecture |
| Repository architecture | `docs/guides/contributor-guide.md` | §Repository Architecture |
| Consumer pattern (JOINED inheritance) | `docs/guides/consumer-guide.md` | §Consumer Pattern |
| Modules to depend on | `docs/guides/consumer-guide.md` | §Modules to Depend On |
| Configuration reference | `docs/guides/consumer-guide.md` | §Configuration |
| Spring Boot deployment | `docs/guides/consumer-guide.md` | §Spring Boot Deployment |
| Federation services | `docs/guides/contributor-guide.md` | §Federation Services |
| Trust routing events | `docs/guides/contributor-guide.md` | §Trust Routing Events |
| REST API | `docs/guides/consumer-guide.md` | §REST API |
| Enricher pipeline | `docs/guides/consumer-guide.md` | §Enricher Pipeline |
| Annotation-driven audit | `docs/guides/consumer-guide.md` | §Annotation-Driven Audit |
| Flyway conventions | `docs/guides/consumer-guide.md` | §Flyway Conventions |
| Multi-tenancy | `docs/guides/consumer-guide.md` | §Multi-Tenancy |

---

## Build & Test

```bash
mvn install -DskipTests -q              # install all modules
mvn verify                               # full test suite
```

**GitHub Packages:** `server-id: github` at `https://maven.pkg.github.com/casehubio/*`

**Use `mvn` not `./mvnw`** — wrapper not configured.

**Versions:** Quarkus `3.39.3`, casehub `0.4-SNAPSHOT`. Bump together across all repos.

---

## Dual-Framework Support

Ledger publishes both Quarkus and Spring Boot modules. The `-core` modules are
framework-neutral POJOs. Spring auto-configurations are generated from Quarkus
`@Produces` via `spring-generator`.


---

## Critical Gotchas

These cause silent failures — read before making changes in the relevant area.

- **`NoOpLedgerEntryRepository` is `@DefaultBean`.** It silently swallows all `save()` calls. Consumers MUST add `JpaLedgerEntryRepository` to `selected-alternatives` or ledger writes silently do nothing.
- **`NoOpActorTrustScoreRepository` is `@DefaultBean`.** Same pattern — trust score reads return `Optional.empty()` silently. Add `JpaActorTrustScoreRepository` to `selected-alternatives`.
- **Extend `JpaLedgerEntry`, not `LedgerEntry`.** `LedgerEntry` is `@MappedSuperclass`. Extending it directly duplicates all parent columns into the subclass table.
- **Override `domainContentBytes()` on all entity subclasses.** Build-time guard in `LedgerProcessor` enforces this. Pipe-delimited UTF-8 bytes of all non-`@Transient` fields.
- **`_remote.repositories` in cached JARs.** Maven rejects cached artifacts whose source repo ID doesn't match. Strip these files before caching.

---

## IntelliJ MCP Tools

Two servers available: `mcp__intellij__*` and `mcp__intellij-index__*`. Prefer IntelliJ over Bash for all code navigation. Check availability at session start.


---

## Writing Style Guide

Blog and diary entries: load `~/claude-workspace/writing-styles/blog-technical.md` before drafting.
