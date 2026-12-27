---
name: code-review-debugging
description: Systematic root-cause debugging and code review. Use when something fails (exception, stack trace, failing test or build, container crash, wrong behaviour, error in logs or console) or when the user asks to review code, a diff or an architecture for bugs, risks or quality problems, or to verify that a fix actually works.
---

# Code Review & Debugging

Find the **root cause**, not the first plausible symptom. Prove the fix with evidence.

## Debugging workflow

### 1. Reproduce and capture
- Get the exact failing command/action, the full error text and the environment (OS/WSL, versions, branch).
- Reproduce it yourself when safe (build, test, `docker compose logs`, Unity console via the user/MCP). If you cannot reproduce it, say so.
- Record: *expected* vs *actual* behaviour.

### 2. Read the evidence properly
- **Stack traces**: start at the *first* exception and its `Caused by:` chain; find the first frame in **project code** (not framework code). That line is usually where to look.
- **Logs**: find the first error chronologically, not the last. Later errors are often consequences.
- **Build output**: the first compiler error; later ones often cascade.
- Note timestamps, ports, hostnames, profile names, versions mentioned in the log.

### 3. Form hypotheses and rank them
List 2–4 candidate causes with what evidence would confirm or refute each. Test the cheapest, most likely one first. Change **one variable at a time**.

### 4. Narrow down
Techniques: read the code path end to end; add temporary logging (and remove it afterwards); binary search with `git bisect` or by commenting out halves; compare with a known-working version (`git diff <good>..<bad>`); minimal reproduction.

### 5. Fix the cause
- Smallest change that fixes the root cause. Do not refactor unrelated code in the same change.
- Explain *why* the bug happened and *why* the fix works.
- Consider: are there other places with the same pattern?

### 6. Verify
- Re-run the original reproduction: it must now pass.
- Run the related test suite/build to check for regressions.
- Add or propose a regression test when the project has tests.
- State clearly: **verified by** (command + result) vs **not verified** (and why).

## Code review checklist

Review in this order (most important first):
1. **Correctness**: logic errors, off-by-one, null/empty handling, wrong conditions, unhandled errors, race conditions, resource leaks.
2. **Security**: secrets in code/config, injection (SQL, command), missing validation, overly permissive CORS/auth, sensitive data in logs.
3. **Contracts**: API/DTO changes that break callers, changed ports/routes/names, DB schema compatibility, serialized-field renames (Unity).
4. **Error handling and resilience**: timeouts, retries, what happens when a dependency is down.
5. **Tests**: are the changed paths tested? Do tests assert behaviour, not just "no exception"?
6. **Maintainability**: naming, duplication, dead code, overly complex functions. Report these as *suggestions*, not blockers.

Report each finding as: **file:line → problem → concrete failure scenario → suggested fix → severity** (blocker / should-fix / nit). Only report issues you can justify from the code.

## Architecture inspection

When asked "is the architecture OK?":
1. Map components and their dependencies from real config (ports, URLs, service names, compose files, scene hierarchy).
2. Draw it (Mermaid) and mark unknowns as UNKNOWN.
3. Look for: single points of failure, circular dependencies, duplicated responsibilities, inconsistent versions across modules, configuration drift between environments, missing health checks.

## Verification requirements

- A fix counts as verified only when **the original reproduction now passes** and the related build or tests still pass. Show the command and its result.
- Separate the levels clearly: *compiles* → *unit tests pass* → *runs locally* → *works end to end*. Say which level you reached.
- For a review: every finding must point to real code (`file:line`) with a concrete failure scenario. Drop findings you can't justify.
- If you could not run something (no infrastructure, needs a headset or a GUI), say so and give the user the exact steps to verify it.

## Troubleshooting: common root-cause patterns

| Symptom | Frequent root cause |
|---|---|
| `Connection refused` | Service not running, wrong host (`localhost` inside a container), wrong port |
| `NullPointerException` / `NullReferenceException` | Uninitialised dependency, missing injection/serialized reference, execution order |
| Works locally, fails in CI/container | Env vars, file paths, case sensitivity, missing build step, different versions |
| Intermittent failures | Race condition, startup ordering, timeouts, shared state between tests |
| "It compiles but does nothing" | Wrong profile/config loaded, component disabled, event never subscribed, wrong route |
| 404 behind a gateway | Route predicate/path mismatch, service name case, path not stripped/rewritten |

## Common mistakes

- Fixing the last error in a log instead of the first.
- Changing several things at once, so you can't tell which one fixed it.
- Declaring "fixed" because it compiles.
- Silencing the error (catch-and-ignore, disabling a test) instead of fixing it.
- Leaving debug logging or temporary hacks in the code.

## Example prompts

- "Here's the stack trace from the gateway, find the root cause."
- "Review my uncommitted diff for bugs before I commit."
- "My container keeps restarting. Diagnose it without deleting anything."
- "The grab interaction stopped working after my last change. Help me bisect."
