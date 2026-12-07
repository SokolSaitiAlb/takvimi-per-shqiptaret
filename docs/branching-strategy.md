# Branching Strategy

- `main`: stable production-ready state.
- `develop`: optional integration branch, created only after branch reconciliation.
- `feature/*`: new functionality.
- `fix/*`: bug fixes.
- `security/*`: security-sensitive changes.
- `release/*`: release preparation.

Rules:

- Do not push directly to `main`.
- Use pull requests for integration.
- Keep branches focused and short-lived.
- Reconcile long-lived integration branches before merging.
