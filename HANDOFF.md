# HANDOFF — casehub-ledger

## Last Session

Implemented #250: EigenTrust prior integration. EigenTrust network position
now derives a Bayesian Beta prior (α₀, β₀) for the trust computation instead
of writing to a disconnected `globalTrustScore` field. Pipeline reordered:
EigenTrust → empirical Bayes population fit → per-actor prior → Beta. Dead
code removed (EIGENTRUST/HYBRID enums, mixingWeight, globalTrustScore). Code
review caught Spring module compilation error (stale constructor) and pipeline
test seeding gap — both fixed. Filed #257 (ARC42STORIES update) and #258
(prior round-trip test) as follow-ups.

## Immediate Next Step

#257 — update ARC42STORIES.MD to document the new pipeline, prior model, and
removed fields. S/Low.

## References

- Design spec: `work/specs/issue-250-eigentrust-calibration/2026-11-27-eigentrust-prior-integration-design.md`
- Implementation plan: `work/plans/2026-11-28-eigentrust-prior-integration.md`
- Diary: `docs/blog/2026-11-29-mdp01-when-the-network-becomes-the-prior.md`
- Review workspace: `~/reviews/casehub-ledger/issue-250-plan-20261128-223852/`
