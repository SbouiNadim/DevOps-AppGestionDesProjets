// CI/CD pipeline: GIT -> Build -> Tests -> SonarQube -> Quality Gate -> Package -> Docker -> Deploy
//
// One-time Jenkins setup (Administrer Jenkins):
//   - Configurer le système > SonarQube servers: name "SonarQube", URL http://192.168.33.10:9000,
//     token stored as a "Secret text" credential (never in Git)
//   - SonarQube > Administration > Webhooks: http://<jenkins-host>:8080/sonarqube-webhook/
//     (needed by the Quality Gate stage)
//   - Credentials: "dockerhub" (Username with password, Docker Hub access token)
//   - The agent needs: JDK 17+, Maven, Docker (the jenkins user in the docker group)
pipeline {
    agent any

    parameters {
        string(name: 'CLASSE', defaultValue: '4ssa15', description: 'Votre classe (ex: 5SIM1), utilisée dans le nom des images')
        string(name: 'DOCKERHUB_USER', defaultValue: 'nadimsboui', description: 'Compte Docker Hub')
        booleanParam(name: 'DEPLOY', defaultValue: true, description: 'Redéployer la stack avec Docker Compose')
    }

    environment {
        GIT_URL        = 'https://github.com/SbouiNadim/DevOps-AppGestionDesProjets.git'
        SONAR_SERVER   = 'SonarQube'                 // name given in "SonarQube servers"
        DOCKER_CREDS   = 'dockerhub'
        // Required format: nomprenom-classe-nomprojet (Docker Hub only accepts lowercase)
        IMAGE_PREFIX   = "nadimsboui-${params.CLASSE}-gestionprojets".toLowerCase()
        IMAGE_TAG      = "${env.BUILD_NUMBER}"
        BACKEND_IMAGE  = "${params.DOCKERHUB_USER}/${IMAGE_PREFIX}-backend"
        FRONTEND_IMAGE = "${params.DOCKERHUB_USER}/${IMAGE_PREFIX}-frontend"
    }

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 45, unit: 'MINUTES')
    }

    stages {
        stage('GIT') {
            steps {
                git branch: 'main', url: "${GIT_URL}"
            }
        }

        stage('Build') {
            steps {
                dir('backend') {
                    sh 'mvn -B clean compile'
                }
            }
        }

        stage('Tests') {
            steps {
                dir('backend') {
                    // H2 in-memory database: no MySQL needed. JaCoCo writes target/site/jacoco/jacoco.xml
                    sh 'mvn -B test'
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('SonarQube') {
            steps {
                dir('backend') {
                    withSonarQubeEnv("${SONAR_SERVER}") {
                        sh 'mvn -B sonar:sonar'
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Package') {
            steps {
                dir('backend') {
                    sh 'mvn -B package -DskipTests'
                }
            }
            post {
                success {
                    archiveArtifacts artifacts: 'backend/target/*.jar', fingerprint: true
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh '''
                    docker build -t "$BACKEND_IMAGE:$IMAGE_TAG"  -t "$BACKEND_IMAGE:latest"  backend
                    docker build -t "$FRONTEND_IMAGE:$IMAGE_TAG" -t "$FRONTEND_IMAGE:latest" frontend
                '''
            }
        }

        stage('Docker Push') {
            steps {
                withCredentials([usernamePassword(credentialsId: "${DOCKER_CREDS}",
                                                  usernameVariable: 'DH_USER', passwordVariable: 'DH_TOKEN')]) {
                    sh '''
                        echo "$DH_TOKEN" | docker login -u "$DH_USER" --password-stdin
                        docker push "$BACKEND_IMAGE:$IMAGE_TAG"  && docker push "$BACKEND_IMAGE:latest"
                        docker push "$FRONTEND_IMAGE:$IMAGE_TAG" && docker push "$FRONTEND_IMAGE:latest"
                    '''
                }
            }
            post {
                always {
                    sh 'docker logout || true'
                }
            }
        }

        stage('Deploy') {
            when { expression { params.DEPLOY } }
            steps {
                // Values exported here take precedence over .env (passwords stay in .env on the agent)
                sh '''
                    [ -f .env ] || cp .env.example .env
                    export DOCKERHUB_USER="$DOCKERHUB_USER" IMAGE_PREFIX="$IMAGE_PREFIX" IMAGE_TAG="$IMAGE_TAG"
                    # Same project name as the local stack: updates it instead of clashing on its ports
                    export COMPOSE_PROJECT_NAME=devops-appgestiondesprojets
                    docker compose up -d --no-build
                    docker compose ps
                '''
            }
        }
    }

    post {
        success { echo "Pipeline OK : $BACKEND_IMAGE:$IMAGE_TAG et $FRONTEND_IMAGE:$IMAGE_TAG" }
        failure { echo 'Pipeline en échec : voir le premier stage rouge et ses logs.' }
    }
}
