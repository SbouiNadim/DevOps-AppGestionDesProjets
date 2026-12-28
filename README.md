# DevOps-AppGestionDesProjets

Application de gestion de projets (**Spring Boot** + **Angular** + **MySQL**) servant de support à une chaîne DevOps complète :
Git → Jenkins → Maven → SonarQube → Docker Hub → Docker Compose / Kubernetes (Minikube) → Prometheus + Grafana.

---

## 📁 Structure du projet

```
DevOps-AppGestionDesProjets/
├── backend/              # API REST Spring Boot (Java 17, Maven), servie sous /api
├── frontend/             # Angular 22, servi par Nginx (qui relaie /api vers le backend)
├── monitoring/           # Prometheus (scrape) + Grafana (datasource et dashboard provisionnés)
├── k8s-app/              # Manifestes Kubernetes (namespace devops, MySQL, backend, frontend)
├── docker-compose.yml    # Stack complète : MySQL, backend, frontend, Prometheus, Grafana
├── Jenkinsfile           # Pipeline CI/CD
├── .env.example          # Variables (mots de passe, nom des images) à copier en .env
└── README.md
```

## 🧩 Modèle de données

| Entité | Description |
|---|---|
| `Entreprise` | Nom et adresse, regroupe plusieurs équipes |
| `Equipe` | Appartient à une entreprise, a une spécialité, travaille sur plusieurs projets |
| `Projet` | Sujet de travail partagé entre plusieurs équipes |
| `ProjetDetaille` | Détails techniques d'un projet : technologie, coût provisoire, date de début |

---

## 🚀 Lancer le projet

### Option A : tout avec Docker Compose (recommandé)

```bash
cp .env.example .env        # puis modifier les mots de passe et le nom des images
docker compose up -d --build
docker compose ps
```

| Service | URL |
|---|---|
| Application Angular | http://localhost:4200 |
| API Spring Boot | http://localhost:8085/api/entreprise/all |
| Santé du backend | http://localhost:8085/api/actuator/health |
| Métriques (Prometheus format) | http://localhost:8085/api/actuator/prometheus |
| Prometheus | http://localhost:9090 (Status → Targets : `spring-backend` doit être UP) |
| Grafana | http://localhost:3000 (identifiants du `.env`, dashboard « DevOps / Spring Boot - Gestion des projets ») |

### Option B : en local, sans Docker

Prérequis : JDK 17+, Maven 3.6.3+, Node.js 20+, MySQL 8 sur `localhost:3306` (root/root par défaut, voir `backend/src/main/resources/application.properties`).

```bash
cd backend && mvn spring-boot:run          # http://localhost:8080/api
cd frontend && npm install && npm start    # http://localhost:4200 (proxy /api -> 8080)
```

---

## 🛠️ Commandes Maven

```bash
cd backend
mvn clean            # supprime target/
mvn compile          # compile
mvn test             # tests (base H2 en mémoire : MySQL non requis) + rapport JaCoCo
mvn package          # produit target/backend-1.0.0.jar
mvn install          # installe le jar dans ~/.m2
```

Rapport de couverture : `backend/target/site/jacoco/index.html`.

---

## 🔌 Endpoints REST (préfixe `/api`)

| Ressource | Endpoints |
|---|---|
| `/api/entreprise` | `GET /all`, `GET /get/{id}`, `POST /add`, `PUT /update`, `DELETE /delete/{id}` |
| `/api/equipe` | idem + `GET /by-entreprise/{id}`, `PUT /assign-entreprise/{equipeId}/{entrepriseId}`, `PUT /assign-projet/{equipeId}/{projetId}` |
| `/api/projet` | `GET /all`, `GET /get/{id}`, `POST /add`, `PUT /update`, `DELETE /delete/{id}` |
| `/api/projet-detaille` | idem + `GET /by-projet/{id}`, `PUT /assign-projet/{pdId}/{projetId}` |

Un identifiant inconnu renvoie **404**.

---

## 🔧 Pipeline Jenkins

Stages du `Jenkinsfile` : **GIT → Build → Tests → SonarQube → Quality Gate → Package → Docker Build → Docker Push → Deploy**.

Configuration à faire une fois dans Jenkins :

1. **Plugins** : Pipeline, Git, SonarQube Scanner, Docker Pipeline, JUnit (et Blue Ocean pour les captures).
2. **Administrer Jenkins → Configurer le système → SonarQube servers** : nom `SonarQube` (majuscules comprises), URL `http://192.168.33.10:9000`, token SonarQube ajouté en credential *Secret text*. Cocher *Enable injection of SonarQube server configuration*.
3. **SonarQube → Administration → Configuration → Webhooks** : `http://<ip-jenkins>:8080/sonarqube-webhook/` (sinon le stage Quality Gate attend jusqu'au timeout).
4. **Credentials** : `dockerhub-credentials` (*Username with password*, mot de passe = access token Docker Hub).
5. **Job Pipeline** « Pipeline from SCM » pointant sur ce dépôt (ou coller le Jenkinsfile).
6. Lancer avec les paramètres `CLASSE` (ex. `5SIM1`) et `DOCKERHUB_USER`.

Le token SonarQube n'est **jamais** écrit dans `pom.xml` : `withSonarQubeEnv` l'injecte au moment de l'analyse.

### Nom des images Docker

Format imposé `nomprenom-classe-nomprojet`, en minuscules (Docker Hub refuse les majuscules) :
`nadimsboui/nadimsboui-<classe>-gestionprojets-backend` et `...-frontend`, taguées avec le numéro de build et `latest`.

---

## ☸️ Kubernetes (Minikube)

```bash
minikube start --driver=docker --cpus=2 --memory=4096
# Images : soit poussées sur Docker Hub par Jenkins, soit chargées localement :
docker compose build
minikube image load nadimsboui/nadimsboui-4ssa15-gestionprojets-backend:latest
minikube image load nadimsboui/nadimsboui-4ssa15-gestionprojets-frontend:latest

kubectl apply -f k8s-app/namespace.yaml
kubectl apply -f k8s-app/mysql/ -f k8s-app/backend/ -f k8s-app/frontend/
kubectl get all -n devops

# Accès (Minikube) :
kubectl port-forward service/frontend 30080:80 -n devops        # http://localhost:30080
kubectl port-forward service/spring-backend 30081:8080 -n devops # http://localhost:30081/api/entreprise/all
```


---

## 🛠️ Stack technique

| Couche | Technologie |
|---|---|
| Backend | Spring Boot 4.1, Spring Data JPA, Spring Web MVC, Actuator, Micrometer |
| Base de données | MySQL 8.0 (H2 pour les tests) |
| Frontend | Angular 22 (standalone components), Nginx |
| Qualité | JUnit 5, Mockito, JaCoCo, SonarQube |
| CI/CD | Jenkins, Docker, Docker Hub |
| Orchestration | Docker Compose, Kubernetes (Minikube) |
| Monitoring | Prometheus, Grafana |

## 👤 Auteur

**ESPRIT — UP ASI**
