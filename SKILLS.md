# Skills Catalogue: DevOps AppGestionDesProjets

**Project:** containerised project-management app (Spring Boot backend, Angular plus Nginx frontend, MySQL) with Docker Compose, a Jenkins CI/CD pipeline and SonarQube quality analysis.
**Repository root (WSL Ubuntu-22.04):** `~/DevOps-AppGestionDesProjets` = `/home/nadim/DevOps-AppGestionDesProjets`, from Windows `\\wsl.localhost\Ubuntu-22.04\home\nadim\DevOps-AppGestionDesProjets` (remote `github.com/SbouiNadim/DevOps-AppGestionDesProjets`).
**Purpose of these skills:** build a reliable pipeline without leaking secrets or destroying containers, volumes or Jenkins data, and understand every stage for the oral exam.

## Installed skills

### Shared skills (identical copies in all three repositories)

| Skill | Path | What it does | Use it when |
|---|---|---|---|
| `engineering-tutor` | `.claude/skills/engineering-tutor/SKILL.md` | Explains concepts at beginner and advanced levels, anchored in this repo's code; maths step by step; prepares oral-exam questions and mock exams | You want to understand, revise or defend something |
| `git-safe-workflow` | `.claude/skills/git-safe-workflow/SKILL.md` | Read-only Git orientation, diff review, conflict handling; every commit, push, branch switch and destructive command needs your approval | Any Git action beyond `status`/`log`/`diff`, or Git looks wrong |
| `code-review-debugging` | `.claude/skills/code-review-debugging/SKILL.md` | Reproduce → read evidence → hypotheses → root cause → minimal fix → verified result; structured code review | Errors, failing builds or tests, strange behaviour, "review my diff" |

Example prompts:
- "Explain this concept at beginner and advanced level, then quiz me."
- "Check my repo state and tell me if it's safe to pull."
- "Here's the error log. Find the root cause before changing anything."

### DevOps-specific skills

| Skill | Path | What it does | Use it when |
|---|---|---|---|
| `docker-specialist` | `.claude/skills/docker-specialist/SKILL.md` | Dockerfiles, multi-stage builds, layer caching, Compose services, networks, volumes, health checks, port conflicts, safe troubleshooting | Writing or reviewing Docker files; containers failing, restarting or unreachable |
| `jenkins-cicd` | `.claude/skills/jenkins-cicd/SKILL.md` | Declarative Jenkinsfile template, credentials by ID, tools, Docker build and push, deploy, pipeline errors | Creating or editing the pipeline or job, or diagnosing a failed build |
| `sonarqube-quality` | `.claude/skills/sonarqube-quality/SKILL.md` | Analysis with Maven, issue types, quality gates, JaCoCo coverage, `withSonarQubeEnv` and `waitForQualityGate` | Running or interpreting analysis, coverage, gate integration |

Example prompts:
- "Audit docker-compose.yml for secrets, health checks and port conflicts. Read-only."
- "Write the Jenkinsfile: build, test, SonarQube, Docker build and push. Show it before saving."
- "Why is my coverage 0% in SonarQube?"
- "Explain image vs container vs volume with our stack."

Typical flow: `docker-specialist` (images work) → `jenkins-cicd` (automate) → `sonarqube-quality` (gate) → `git-safe-workflow` (approved commit).

## How Claude uses these skills

- Claude Code discovers project skills automatically from `.claude/skills/<name>/SKILL.md` when a session starts **in this repository's root** (or a subfolder of it). The `description` field in each file's YAML frontmatter is what Claude reads to decide when a skill applies.
- **Automatic use:** describe your task normally ("my container keeps restarting"); Claude should load the matching skill.
- **Explicit use:** type `/<skill-name>` (e.g. `/code-review-debugging`) or say "use the `<skill-name>` skill".
- Skills are only loaded at session start. After adding or editing one, start a new session.
- The shared skills are plain copies, so they work identically from Windows or WSL. If you change one, copy the change to the other two repositories so they don't drift.

## Testing that Claude recognises the skills

1. Open a new Claude Code session with this repository as the working folder.
2. Ask: "What skills are available in this project?" Every skill listed above should appear.
3. Send one of the example prompts **without** naming the skill and check that Claude says it is using the expected skill.
4. Type `/` in the prompt box: the project skills should be listed.

## Adding a new skill

1. Pick a unique lowercase, hyphenated name (e.g. `frontend-angular`), different from every existing skill.
2. Create `.claude/skills/<name>/SKILL.md` starting with:
   ```markdown
   ---
   name: <name>
   description: <what it does>. Use when <concrete triggers: tasks, files, error types>.
   ---
   ```
   The `name` must equal the folder name. Keep the description specific: it decides when the skill triggers.
3. Body sections: key concepts, workflow, verification, troubleshooting, common mistakes, example prompts. Reference other skills instead of duplicating their rules (e.g. "follow `git-safe-workflow` before committing").
4. Optional supporting files (`reference.md`, scripts) can sit next to `SKILL.md`; link them from it.
5. Add the skill to the tables in this file.
6. Start a new session and run the recognition test above.
7. Never overwrite an existing skill folder: edit it deliberately, or choose a new name.

_Catalogue created 2026-12-12. These are documentation files only; no application code, scenes, assets or configuration were changed. They are not committed: review and commit them yourself if you want them in Git._
