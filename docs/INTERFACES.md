# DriveGo — Contrats et interfaces

## Ports / frontières

| Composant | Port conteneur | Hôte par défaut | Protocole |
|---|---:|---|---|
| Frontend (Nginx, fichiers statiques) | 80 | 127.0.0.1:3000 | HTTP |
| Gateway | 8080 | 127.0.0.1:8080 | REST + JWT |
| Gateway Actuator | 9090 | non publié | HTTP interne |
| Reservation | 8081 | non publié | REST |
| Fleet | 8082 / 9091 | non publié | Actuator / gRPC |
| Payment | 8083 | non publié | SOAP 1.1 |
| Notification | 8084 | non publié | AMQP consommateur / Actuator |
| PostgreSQL | 5432 | non publié | SQL |
| RabbitMQ | 5672 / 15672 | 127.0.0.1:15672 (admin) | AMQP / HTTP |

Les cinq services Java et le module `contracts` constituent les six modules Maven. Nginx est un serveur statique, pas un sixième microservice métier. L'override `docker-compose.demo.yml` publie uniquement sur loopback Fleet 9091, Payment 8083 et Reservation 8081 pour l'enseignant. Sans override, le seul point d'entrée métier est Gateway. Le frontend public ne contient aucune donnée métier sans JWT. HTTP local pour la démo ; TLS doit être ajouté par un reverse proxy en production.

## Variables

`POSTGRES_USER`, `POSTGRES_PASSWORD`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`, `JWT_SECRET` (32 octets UTF-8 minimum), `DEMO_USERNAME`, `DEMO_PASSWORD` dans `.env` ; `DB_HOST`, `RABBITMQ_HOST`, `RESERVATION_URL`, `FLEET_TARGET`, `PAYMENT_URL` définies par Compose. `.env.example` contient des valeurs de démo non secrètes à remplacer hors localhost.

## JWT

`POST /login` avec `{"username":"demo","password":"..."}` -> `{"access_token":"...","token_type":"Bearer","expires_in":3600}`. HS256, émetteur `drivego`, sujet = compte, `iat`, `exp`, scope `reservation`. Requêtes `/api/v1/**` avec `Authorization: Bearer <token>`. Seul POST /login public côté métier, Actuator Gateway sur port interne distinct. Token falsifié/absent/expiré = 401. Pas de serveur OAuth2 complet : démonstration resource server JWT + émission locale.

## REST

| Méthode | URL (préfixe /api/v1) | Résultat |
|---|---|---|
| GET / POST | /clients | 200 / 201 |
| GET / PUT / DELETE | /clients/{id} | 200 / 200 / 204 |
| GET / POST | /reservations | 200 / 201 |
| GET / PUT / DELETE | /reservations/{id} | 200 (DELETE = annulation logique avec remboursement) |
| GET | /vehicles | catalogue gRPC |
| GET | /vehicles?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD | catalogue + disponibilité |
| GET | /vehicles/{id}/position | SSE event `position` |
| GET | /openapi | JSON OpenAPI authentifié |

Client : `{"name":"Nom","email":"client@example.test","phone":"123"}`. Création réservation : `{"clientId":"UUID","vehicleId":"V001","startDate":"2027-03-01","endDate":"2027-03-03","cardToken":"TEST_OK","note":"optionnel"}` (utiliser des dates futures). Le prix vient de Fleet et le serveur le calcule, en centimes EUR. La fin est exclusive ; 2 jours × 3900 = 7800. PUT réservation accepte `note` et/ou `cardToken` pour reprise de paiement. Les dates, le client et le véhicule sont immuables après soumission pour ne pas modifier un paiement potentiellement déjà débité ; annuler puis recréer pour changer le séjour. Les états `PENDING`, `CONFIRMED`, `PENDING_PAYMENT`, `CANCELLED` sont stockés. 400 validation, 404 absence, 409 conflit, 503 service indisponible, 504 deadline Fleet. Réponse erreur : `{"status":409,"message":"..."}` ; validation inclut `fields`.

## gRPC

Contrat `contracts/src/main/proto/fleet.proto` : `CheckAvailability`, `GetVehicle`, `StreamVehiclePosition`, plus `ListVehicles`, `HoldVehicle` et `ReleaseVehicle` pour le catalogue et la prévention des doubles réservations. Deadline 2 s pour appels unaires, 70 s pour streaming. Statuts NOT_FOUND, FAILED_PRECONDITION, DEADLINE_EXCEEDED (gRPC). GPS simulé : 1 position/s, jusqu'à 60 positions.

## SOAP

Namespace `https://drivego.tn/payment/v1`, endpoint `/ws`, WSDL `/ws/payment.wsdl`. Contrats `contracts/src/main/resources/wsdl/payment.xsd` et `payment.wsdl`. JAXB généré depuis WSDL au build Maven. Opérations : ProcessPayment, GetPaymentStatus, RefundPayment. `GetPaymentStatus` accepte un paymentId ou un reservationId pour réconcilier un débit incertain. Faults : InsufficientFundsFault, InvalidCardFault, PaymentNotFoundFault. Cartes fictives : TEST_OK (succès), TEST_LOW (solde), TEST_INVALID (invalide). Aucun vrai numéro bancaire. Timeout connexion 1 s, lecture 2 s. Retry max 3 avec backoff 200/400 ms, circuit breaker seuil 50 % (minimum 2 appels), ouverture 15 s. Les faults métier ne déclenchent pas retry ni circuit. Paiement idempotent par reservationId.

## AMQP

Exchange direct durable `drivego.events`, routing key `reservation.confirmed`, queue `drivego.notification.confirmed`, DLQ `drivego.notification.dead`. JSON UTF-8 :

```json
{"eventId":"uuid-reservation","reservationId":"uuid-reservation","clientEmail":"client@example.test","vehicleId":"V001","amountCents":7800,"confirmedAt":"2027-03-01T10:00:00Z"}
```

La transaction de confirmation écrit l'événement dans l'outbox. Publication avec confirm RabbitMQ ; redelivery possible, dédoublonnage en base Notification par eventId et reservationId. E-mail simulé via log, aucun SMTP réel.
