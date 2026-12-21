# DriveGo | Plateforme de location de véhicules

Mini-projet Architecture SOA et Services Web — 3GLSI TP9. Application pédagogique en français, Java 25, Spring Boot 3.5.x, Spring Cloud, PostgreSQL, gRPC, SOAP, RabbitMQ et frontend HTML/CSS/JavaScript sans dépendance npm.

## 1. Démarrage rapide (Windows / Linux / macOS)

Prérequis : Docker Desktop (Compose v2), accès Internet pour les images et dépendances Maven, environ 6 Go de RAM disponibles pour Docker, ports 3000, 8080 et 15672 libres. Java/Maven locaux ne sont nécessaires que pour un build hors Docker.

Depuis le dossier `DriveGo` :

```powershell
Copy-Item .env.example .env
# Modifiez éventuellement les valeurs dans .env
 docker compose up --build -d --wait
```

Sous Linux/macOS : `cp .env.example .env && docker compose up --build -d --wait`.
Ou sous Windows : `powershell -ExecutionPolicy Bypass -File scripts/start.ps1`.

- Interface : http://localhost:3000
- Gateway : http://localhost:8080
- RabbitMQ : http://localhost:15672
- Identifiant de démo : `demo` / `DriveGoDemo2027!` (valeurs de `.env.example`, si non modifiées).

Créez un client, ouvrez Véhicules, sélectionnez des dates futures, réservez avec `TEST_OK`. Le tableau de bord reflète les données réelles. La notification est visible dans `docker compose logs notification`.

## 2. Architecture

```mermaid
flowchart LR
 UI[Frontend Nginx] -->|HTTP JWT| G[Gateway 8080]
 G -->|REST /api/v1| R[Reservation]
 R -->|gRPC deadline 2s| F[Fleet]
 R -->|SOAP + retry + CB| P[Payment]
 R -->|ReservationConfirmed| Q[RabbitMQ]
 Q --> N[Notification]
 R --> DB1[(reservation_db)]
 F --> DB2[(fleet_db)]
 P --> DB3[(payment_db)]
 N --> DB4[(notification_db)]
```

Cinq services Java + contracts. Le frontend est servi par Nginx, sans sixième image Java. Toutes les bases PostgreSQL sont distinctes, sur une instance partagée pour la démo. Les services internes ne publient aucun port par défaut.

## 3. Démonstration devant l'enseignant

1. Sans token : `curl -i http://localhost:8080/api/v1/clients` → 401. Login invalide → 401, valide → JWT. Voir Postman.
2. Créer un client, lister la flotte, filtrer par dates, réserver `TEST_OK` → CONFIRMED. Réessayer les mêmes dates/véhicule → 409. Montrer les logs Notification.
3. Réserver un autre véhicule avec `TEST_LOW` → PENDING_PAYMENT, message de solde insuffisant. Payer avec TEST_OK → CONFIRMED. Annuler → CANCELLED, remboursement SOAP.
4. Arrêter Payment : `docker compose stop payment`. Réserver un véhicule disponible avec `TEST_OK` → PENDING_PAYMENT. Redémarrer : `docker compose start payment`. Une fois healthy, attendre au moins 15 secondes (circuit breaker), reprendre le paiement depuis Réservations.
5. GPS : sélectionner un véhicule et démarrer le suivi. SSE sécurisé relayant le streaming gRPC. Les coordonnées sont simulées et le plan est schématique.
6. Vérifier RabbitMQ dans l'interface admin et les bases via `docker compose exec postgres psql -U drivego -d notification_db -c "select * from notification;"` (adapter user si changé).

## 4. Tests et outils

```bash
mvn verify                          # tests JUnit, génération contrats
python3 scripts/smoke.py             # tests réels sur Compose démarré
python3 scripts/smoke.py --degraded  # + arrêt/redémarrage Payment
```

Importer `postman/DriveGo.postman_collection.json` dans Postman, définir les variables de collection (identifiants si modifiés), lancer Login puis les requêtes dans l'ordre. Dates générées par le script de collection ; modifiez si le véhicule est occupé. Collection SOAP séparée.

Pour la démo interne, démarrer avec l'override loopback :

```bash
docker compose -f docker-compose.yml -f docker-compose.demo.yml up -d --build --wait
```

Swagger UI : http://localhost:8081/swagger-ui.html (accès direct seulement en mode démo). OpenAPI JSON sécurisé via Gateway : `/api/v1/openapi`. WSDL : http://localhost:8083/ws/payment.wsdl. Le protocole interne gRPC utilise plaintext dans le réseau local Docker :

```bash
grpcurl -plaintext -import-path contracts/src/main/proto -proto fleet.proto -d '{"vehicleId":"V001"}' localhost:9091 drivego.fleet.v1.FleetService/GetVehicle
grpcurl -plaintext -import-path contracts/src/main/proto -proto fleet.proto -d '{"vehicleId":"V001"}' localhost:9091 drivego.fleet.v1.FleetService/StreamVehiclePosition
```

Pour vérifier le statut NOT_FOUND, remplacer V001 par UNKNOWN. Pour FAILED_PRECONDITION, appeler CheckAvailability avec endDate avant startDate. Pour DEADLINE_EXCEEDED, utiliser `grpcurl -max-time 0.001` sur un appel (selon latence) ou le stream avec `-max-time 2`. Voir `docs/INTERFACES.md`.

## 5. Arrêt / dépannage

`docker compose ps`, `docker compose logs -f reservation`, `docker compose down` (garde les données). Pour repartir de zéro : `docker compose down -v` **supprime les données**. Le script PostgreSQL ne s'exécute qu'à l'initialisation du volume. Si 401, reconnectez-vous. Si un service n'est pas healthy, inspectez ses logs. Ne pas lancer avec `-v` si vous souhaitez conserver vos données.

## 6. Documentation et suivi

- `docs/INTERFACES.md` — ports, contrats, JWT, erreurs, événement.
- `docs/Fiche_DriveGo_SOA2026.pdf` — fiche originale fournie.
- `python3 scripts/generate_wsdl.py` — régénère le WSDL à partir du XSD.
- `docs/LIVRABLES.md` — couverture des trois lots et limites.
- `docs/GIT.md` — branches et CI.
- `docs/DEMO.md` — scénario oral et preuves à collecter.
- `postman/` — collections REST et SOAP.
- `.github/workflows/ci.yml` — vérification Maven, cinq images Docker, validation Compose et smoke test.

**État de vérification de cette livraison** : fichiers sources fournis, contrôles statiques réalisés (XML/XSD, JSON, YAML, syntaxe JavaScript/Python). Maven/Docker et accès au dépôt Maven indisponibles dans l'environnement de création ; compilation, démarrage, tests JUnit, tests d'intégration et CI verte restent à exécuter localement ou sur GitHub Actions. Voir `docs/VALIDATION.md`.
