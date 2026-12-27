---
name: jenkins-cicd
description: Jenkins CI/CD guidance for the AppGestionDesProjets DevOps project, covering declarative Jenkinsfiles, pipeline stages (checkout, build, test, analysis, Docker build and push, deploy), Git and GitHub integration, the Jenkins credentials store, agents and tools, build triggers and pipeline troubleshooting. Use when creating or editing a Jenkinsfile, configuring a Jenkins job or credentials, diagnosing a failed pipeline, or explaining CI/CD concepts.
---

# Jenkins CI/CD

## Project facts (verify first)

- Repository: `~/DevOps-AppGestionDesProjets` (WSL), remote on GitHub, branch `main`. As of 2026-12-12 **there is no `Jenkinsfile` in the repo**; the pipeline is still to be written.
- Stack to build: Spring Boot backend (`backend/`, Maven wrapper), Angular frontend (`frontend/`), Docker images `nadimsboui/gestion-backend` and `nadimsboui/gestion-frontend`, Compose deployment.
- Jenkins was last reported on host port **8080**, which conflicts with any container publishing 8080. Login recovery was unconfirmed. **Do not reset Jenkins security or edit its XML config**; diagnose first and explain the options.
- SonarQube is integrated through the `sonarqube-quality` skill.

## Key concepts

- **CI** (Continuous Integration): every push is built and tested automatically. **CD** (Continuous Delivery/Deployment): the tested artifact is packaged (image) and delivered or deployed automatically.
- **Declarative pipeline**: `pipeline { agent; tools; environment; stages { stage { steps } }; post { } }`. Versioned in the repo as `Jenkinsfile` ("pipeline as code").
- **Agent**: where the steps run (the controller node or an agent). Docker commands require the Jenkins user to have access to the Docker daemon.
- **Credentials store**: secrets live in *Manage Jenkins → Credentials* with an **ID**; the pipeline refers to the ID only (`credentials('dockerhub-creds')`, `withCredentials`). Jenkins masks them in logs.
- **Triggers**: `pollSCM`, a GitHub webhook (needs Jenkins reachable from GitHub), or manual. From WSL/localhost a webhook usually can't reach Jenkins, so polling or manual triggering is normal for a local lab.
- **Artifacts and workspace**: each build checks out into a workspace; `archiveArtifacts` and `junit` publish results.

## Workflow

1. **Inspect** (read-only): Jenkins reachable? (`curl -I http://localhost:8080/login`), service or container mode (`systemctl status jenkins` or `docker ps`), installed tools (JDK, Maven, Node, Docker CLI) and plugins (Pipeline, Git, Docker Pipeline, SonarQube Scanner, JUnit), existing jobs. Don't change security.
2. **Design the stages** with the user before writing code (see the template).
3. **Credentials**: ask the user to create them in the Jenkins UI and tell you only the **IDs**. Never ask for token values in chat; never put them in the Jenkinsfile.
4. **Write the `Jenkinsfile`** at the repo root (new file; show it before saving; commit only with approval).
5. **Create the job** (Pipeline from SCM → repo URL → branch `main` → script path `Jenkinsfile`). This is a GUI step: guide the user one action at a time.
6. **Run, read the console output, fix, re-run.**

## Template (adapt to the real tool names and credential IDs)

```groovy
pipeline {
  agent any
  tools { jdk 'JDK21'; maven 'Maven3' }          // names as configured in Manage Jenkins → Tools
  environment {
    BACKEND_IMAGE  = 'nadimsboui/gestion-backend'
    FRONTEND_IMAGE = 'nadimsboui/gestion-frontend'
    TAG = "${env.BUILD_NUMBER}"
  }
  options { timestamps(); timeout(time: 30, unit: 'MINUTES') }
  stages {
    stage('Checkout') { steps { checkout scm } }
    stage('Backend build & test') {
      steps { dir('backend') { sh './mvnw -B clean verify' } }
      post  { always { junit allowEmptyResults: true, testResults: 'backend/target/surefire-reports/*.xml' } }
    }
    stage('SonarQube analysis') { /* see sonarqube-quality skill */ steps { echo 'todo' } }
    stage('Docker build') {
      steps {
        sh 'docker build -t $BACKEND_IMAGE:$TAG backend'
        sh 'docker build -t $FRONTEND_IMAGE:$TAG frontend'
      }
    }
    stage('Push') {
      when { branch 'main' }
      steps {
        withCredentials([usernamePassword(credentialsId: 'dockerhub-creds',
                         usernameVariable: 'DH_USER', passwordVariable: 'DH_PASS')]) {
          sh 'echo "$DH_PASS" | docker login -u "$DH_USER" --password-stdin'
          sh 'docker push $BACKEND_IMAGE:$TAG && docker push $FRONTEND_IMAGE:$TAG'
        }
      }
    }
    stage('Deploy (compose)') { when { branch 'main' } steps { sh 'docker compose up -d --no-build' } }
  }
  post { always { sh 'docker logout || true' } }
}
```
Teaching points: single quotes in `sh '...'` let the **shell** expand `$VAR`, which keeps secrets out of Groovy string interpolation (Jenkins warns about interpolated secrets). `when { branch 'main' }` only works in multibranch jobs; in a plain Pipeline job, drop it or use a parameter.

## Verification

- The pipeline runs green end to end; each stage's console output shows the expected commands.
- The test report is published (JUnit trend visible).
- Images exist with the build-number tag (`docker images | grep gestion`); the push is visible on Docker Hub (the user checks).
- Credentials appear as `****` in the logs.
- A deliberately failing test makes the build fail, which proves the gate works (do this only with the user's agreement, then revert).

## Troubleshooting

| Error | Cause / fix |
|---|---|
| `./mvnw: Permission denied` | Executable bit lost (Windows checkout); `sh 'chmod +x mvnw'` or `git update-index --chmod=+x` (with approval) |
| `docker: permission denied ... docker.sock` | Jenkins user not in the `docker` group; the user adds it and restarts Jenkins (approval needed) |
| `docker: not found` | Docker CLI not available to Jenkins (or Jenkins runs in a container without the socket and CLI) |
| `Tool type "maven" does not have an install of "Maven3"` | Name mismatch with *Manage Jenkins → Tools* |
| `Could not find credentials entry with ID` | Wrong ID or wrong credentials domain or scope |
| Git checkout auth failure | Private repo: add a GitHub credential (PAT) in Jenkins and select it in the job |
| Port 8080 conflict | Jenkins and another service both want 8080; change the other service's host port, not Jenkins security |
| Can't log in to Jenkins | Diagnose first (service running? `initialAdminPassword` on a fresh install?). Explain the recovery options and get approval before touching config |

## Common mistakes

- Secrets hardcoded in the Jenkinsfile or printed with `echo`.
- Using `"${PASSWORD}"` (Groovy interpolation) instead of shell expansion.
- Building with the host's global Maven instead of the project wrapper (version drift).
- Pushing `latest` only; always tag with the build number or commit SHA.
- Deploy stage running on every branch.

## Example prompts

- "Write a Jenkinsfile for backend build, tests, Docker build and push. Show it before saving."
- "My pipeline fails at the Docker build stage. Here's the console output."
- "Guide me step by step to create the Docker Hub credential in Jenkins."
- "Explain CI vs CD using our pipeline stages."
