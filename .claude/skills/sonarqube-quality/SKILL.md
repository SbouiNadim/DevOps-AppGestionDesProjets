---
name: sonarqube-quality
description: SonarQube static-analysis guidance for the AppGestionDesProjets DevOps project, covering running Maven and SonarScanner analysis, quality gates, bugs, vulnerabilities, security hotspots, code smells, duplication, JaCoCo test coverage, and integration with a Jenkins pipeline (withSonarQubeEnv, waitForQualityGate). Use when setting up or running SonarQube analysis, interpreting or fixing SonarQube issues, configuring coverage, or wiring the quality gate into Jenkins.
---

# SonarQube Quality

## Project facts (verify first)

- SonarQube Community was last reported as a container named `sonarqube` on host port **9000**; project key `spring-demo` was reported (check whether this repo should use its own key, e.g. `gestion-projets-backend`).
- A token named `jenkins` was reportedly created. **Never ask for or display its value**; it belongs in Jenkins Credentials (Secret text) and in Jenkins's SonarQube server configuration.
- Backend: Spring Boot plus Maven wrapper in `backend/`. Frontend: Angular (TypeScript) in `frontend/`.

## Key concepts

- **Static analysis**: inspects source code without running it, using rules per language.
- **Issue types**: **Bug** (likely wrong behaviour), **Vulnerability** (exploitable weakness), **Security Hotspot** (security-sensitive code a human must *review*; not automatically a flaw), **Code Smell** (maintainability problem). Each has a severity.
- **Ratings A–E**: Reliability (bugs), Security (vulnerabilities), Maintainability (technical debt ratio).
- **Coverage**: SonarQube does **not** run tests. It *imports* a coverage report (JaCoCo XML for Java, lcov for TypeScript). No report means 0% coverage.
- **Quality Gate**: pass/fail conditions, by default on **new code** (e.g. coverage ≥ 80%, no new bugs, duplications ≤ 3%). The gate is what CI should enforce.
- **New code period**: issues on code changed since a reference point (previous version or branch). "Clean as you code" means fixing what you touch and not boiling the ocean.

## Workflow

1. **Check the server** (read-only): `docker ps --filter name=sonarqube`, `curl -s http://localhost:9000/api/system/status` should show `"status":"UP"`. If it's DOWN or starting, wait and check the logs (`docker logs --tail 100 sonarqube`); Elasticsearch inside often needs `vm.max_map_count` ≥ 262144 on Linux/WSL.
2. **Coverage first** (Java): a JaCoCo report must exist at `target/site/jacoco/jacoco.xml`. If `jacoco-maven-plugin` is not in `backend/pom.xml`, **propose** adding it (prepare-agent plus report goals bound to `verify`); don't add it without approval.
3. **Run the analysis locally** (the token comes from an environment variable the user sets; never inline it):
   ```bash
   cd backend
   ./mvnw -B clean verify sonar:sonar \
     -Dsonar.projectKey=<key> \
     -Dsonar.host.url=http://localhost:9000 \
     -Dsonar.token="$SONAR_TOKEN"
   ```
   (`sonar.token` on recent SonarQube versions; older ones use `sonar.login`.)
4. **Read the results** in the UI (`http://localhost:9000/dashboard?id=<key>`): gate status first, then new bugs and vulnerabilities, then hotspots, then smells.
5. **Fix by priority**: Blocker/Critical bugs and vulnerabilities → hotspots (review, then mark Safe with a justification or fix) → coverage gaps on changed code → smells. Re-run after each batch.
6. **Integrate into Jenkins** (below).

## Jenkins integration

Prerequisites (GUI, the user does them and you guide one step at a time): *SonarQube Scanner* plugin; *Manage Jenkins → System → SonarQube servers* entry (name e.g. `SonarQube`, URL, token credential ID); a SonarQube **webhook** to `http://<jenkins-host>:8080/sonarqube-webhook/` so `waitForQualityGate` gets the result. From inside a container, `localhost` won't reach Jenkins; use a reachable host or IP.

```groovy
stage('SonarQube analysis') {
  steps {
    withSonarQubeEnv('SonarQube') {          // injects host URL + token
      dir('backend') { sh './mvnw -B verify sonar:sonar -Dsonar.projectKey=<key>' }
    }
  }
}
stage('Quality Gate') {
  steps { timeout(time: 10, unit: 'MINUTES') { waitForQualityGate abortPipeline: true } }
}
```

## Verification

- Analysis log ends with `ANALYSIS SUCCESSFUL` and a dashboard URL.
- The dashboard shows the right project key, a recent analysis date, and coverage > 0% if JaCoCo is configured.
- In Jenkins: the Sonar stage is green, the Quality Gate stage reports OK/ERROR from the webhook (not a timeout), and the token is masked.
- Breaking the gate on purpose (in agreement with the user) fails the pipeline, then revert.

## Troubleshooting

| Problem | Cause / fix |
|---|---|
| `Not authorized` / 401 | Wrong or expired token, or token not passed; regenerate in the UI (the user does it) |
| Coverage 0% | No JaCoCo XML, wrong path (`sonar.coverage.jacoco.xmlReportPaths`), or tests didn't run (`-DskipTests`) |
| `waitForQualityGate` hangs or times out | Webhook missing or unreachable from SonarQube to Jenkins |
| SonarQube container exits | `vm.max_map_count` too low, or not enough memory; check the logs |
| "Project not found" | Key mismatch, or the project needs to be created first (or auto-created by the first analysis with sufficient permissions) |
| Thousands of issues in generated code | Exclude `target/`, `node_modules/`, generated sources via `sonar.exclusions` |

## Common mistakes

- Treating hotspots as confirmed vulnerabilities, or marking them Safe without reasoning.
- Chasing overall coverage instead of coverage on **new code**.
- Putting the token in `pom.xml`, `sonar-project.properties` or the Jenkinsfile.
- Disabling rules to make the gate pass instead of fixing the code (only exclude with a written justification).

## Example prompts

- "Is SonarQube up and is my backend project analysed? Read-only check."
- "Add JaCoCo coverage to the backend so SonarQube shows coverage. Plan first."
- "Explain each issue type on my dashboard and which to fix first."
- "Add SonarQube analysis and a quality gate stage to the Jenkinsfile."
