# CLAUDE.md

**Name:** casehub-ledger

## CaseHub Platform Context

This repo is one of 31 in the CaseHub platform — a multi-repo Quarkus/Java
infrastructure stack for accountable multi-agent AI systems. You are working
in ONE repo. Other repos own adjacent capabilities. Before designing anything,
check what already exists and where boundaries are.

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
| Architecture & design decisions | `ARC42STORIES.MD` | §4 Solution Strategy |
| Module structure | `docs/guides/contributor-guide.md` | §Module Structure |
| Save pipeline & threading | `docs/guides/contributor-guide.md` | §Architecture Overview |
| Trust score architecture | `docs/guides/contributor-guide.md` | §Trust Score Architecture |
| Attestation relevance pipeline | `docs/guides/contributor-guide.md` | §Attestation Relevance Pipeline |
| Merkle hash & verification | `docs/guides/contributor-guide.md` | §Content-Aware Merkle Leaf Hash |
| Repository architecture | `docs/guides/contributor-guide.md` | §Repository Architecture |
| CDI bean graph | `docs/guides/contributor-guide.md` | §CDI Bean Graph |
| Enricher pipeline | `docs/guides/contributor-guide.md` | §LedgerEnricherPipeline |
| GDPR erasure | `docs/guides/contributor-guide.md` | §LedgerErasureService |
| Consumer API & quick start | `docs/guides/consumer-guide.md` | — |
| Ledger deep-dive | `../parent/docs/repos/casehub-ledger.md` | — |

---

## Build & Test

```bash
mvn clean install                        # build all modules
mvn test                                 # full test suite
mvn test -pl runtime                     # runtime module only
mvn test -Pwith-signing                  # signing module tests
```

**Versions:** Quarkus `3.39.3`, casehub `0.4-SNAPSHOT`. Bump together across all repos.

**GitHub Packages:** `server-id: github` at `https://maven.pkg.github.com/casehubio/*`

**Use `mvn` not `./mvnw`** — wrapper not configured.

**Docker required for PostgreSQL tests.** `JpaSequenceNumberPgIT` and `LedgerHealthJobPgIT`
use Testcontainers. All other tests use H2 in-memory.

---

## Schema Convention

No existing installations — all schema changes go directly into base migration files
(V1000–V1011). Do NOT create incremental migrations. Rewrite the relevant file in place.

Migrations live at `runtime/src/main/resources/db/ledger/migration/`. Consumers must add
`classpath:db/ledger/migration` to `quarkus.flyway.locations`.

---

## Critical Gotchas

These cause silent failures — read before making changes in the relevant area.

- **Extend `JpaLedgerEntry`, not `LedgerEntry`.** `LedgerEntry` is `@MappedSuperclass` with JPA annotations in `orm.xml`. Extending it directly duplicates columns → silent bad INSERTs.
- **`domainContentBytes()` override required.** All `@Entity` subclasses with persistent fields must override it — build-time guard in `LedgerProcessor` enforces this.
- **Inject `LedgerEntryRepository`, not concrete class.** Concrete-class injection creates two stores → silent data loss.
- **`findEntryById()`, not `findById()`.** Renamed to avoid Panache method conflict — calling `findById()` resolves to wrong implementation.
- **`canonicalBytes()` is `public final`.** Do not attempt to override — subclass-specific content goes in `domainContentBytes()`.
- **`metadata` must not contain PII.** GDPR erasure does not scan field contents — PII in metadata survives erasure.
- **`NoOp*Repository` beans are `@DefaultBean`.** If you depend on ledger without a persistence module (JPA or in-memory), all writes silently no-op. Check CDI wiring.
- **`ActorType.HUMAN` only for pseudonymisation.** SYSTEM and AGENT actors skip tokenisation — not natural persons.

---

## IntelliJ MCP Tools

Two servers available: `mcp__intellij__*` and `mcp__intellij-index__*`. Prefer
IntelliJ over Bash for all code navigation. Check availability at session start.

---

## Writing Style Guide

Blog and diary entries: load `~/claude-workspace/writing-styles/blog-technical.md` before drafting.
