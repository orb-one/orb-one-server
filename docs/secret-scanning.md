# Secret scanning

The `Secret Scan` GitHub Actions workflow scans the complete Git history on every pull request
and push to `dev` or `master`. It can also be started manually with `workflow_dispatch`.

The workflow downloads a pinned Gitleaks release and verifies the release archive against the
publisher's checksum before execution. Findings are fully redacted in CI logs. The workflow uses
the Gitleaks CLI directly, so it does not require an organization-level Gitleaks Action license.

## Local verification

Install Gitleaks from its official release, verify the downloaded archive checksum, and run both
checks before publishing security-sensitive changes:

```bash
gitleaks git --redact=100 --no-banner .
gitleaks dir --redact=100 --no-banner .
```

The `git` command scans committed history. The `dir` command scans the current working tree,
including content that has not been committed yet.

## Responding to a finding

1. Revoke or rotate the exposed credential before changing repository history.
2. Remove the credential from the current tree and replace it with an environment variable or
   external secret file.
3. Review the finding scope and affected environments.
4. Decide whether history rewriting is necessary with the repository maintainers. Do not rewrite
   shared remote branches without explicit approval.
5. Add a narrowly scoped allowlist entry only after confirming that the finding is a non-secret
   test value. Do not suppress a rule for the entire repository.
