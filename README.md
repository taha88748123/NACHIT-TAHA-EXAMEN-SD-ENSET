# NACHIT-TAHA-EXAMEN-SD-ENSET

**Examen — Systèmes Distribués Agentiques (ENSET Mohammedia)**
Filière : GLSID / II-BDCC / SDIA — Pr. Mohammed YOUSSFI

## Sujet

POC d'une application bancaire web permettant aux clients de gérer leurs **bénéficiaires** et leurs
**virements**, basée sur une architecture de **micro-services** mettant en œuvre **CQRS** et
**Event Sourcing**, avec un **assistant conversationnel** connecté aux services métier via le
protocole **MCP** (Model Context Protocol).

## Stack technique

| Composant | Technologie |
|---|---|
| Backend | Java 17, Spring Boot 3.4, Spring Cloud 2024.0 |
| CQRS / Event Sourcing | Axon Framework 4.10, Axon Server |
| Base de données | H2 (dev/test) / PostgreSQL (prod) |
| Découverte | Eureka Server |
| Configuration | Spring Cloud Config (profil `native`) |
| Passerelle | Spring Cloud Gateway (réactif) |
| Assistant | Spring AI 1.0 + MCP (client & serveur) |
| Frontend | React 18 + Vite |
| DevOps | Docker, Docker Compose, GitHub Actions, Jenkins, Kubernetes |

## Modules Maven

| Module | Port | Rôle |
|---|---|---|
| `common` | — | DTO, énumérations, exceptions partagées |
| `discovery-service` | 8761 | Serveur Eureka |
| `config-service` | 8888 | Serveur de configuration centralisée |
| `gateway-service` | 8080 | API Gateway réactive + CORS |
| `beneficiary-service` | 8081 | Gestion des bénéficiaires (CQRS/ES + MCP) |
| `transfer-service` | 8082 | Gestion des virements (CQRS/ES + MCP) |
| `chatbot-service` | 8083 | Assistant conversationnel (client MCP) |
| `frontend` | 5173 / 3000 | Interface React |

## Démarrage rapide

```bash
# 1. Compiler et tester
mvn clean test

# 2. Lancer l'infrastructure (Axon Server + services)
docker compose up -d --build

# 3. Frontend
cd frontend && npm install && npm run dev
```

- Frontend : http://localhost:5173
- Gateway : http://localhost:8080
- Eureka : http://localhost:8761
- Axon Server : http://localhost:8024

## Documentation

- Rapport (LaTeX + PDF) : `docs/rapport/`
- Diagrammes Mermaid : `docs/diagrams/`
- Captures d'écran : `docs/screenshots/`

## Auteur

**NACHIT Taha** — Examen final Systèmes Distribués Agentiques — ENSET 2025/2026.
