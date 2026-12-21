# Couverture des lots

| Lot | Élément | Emplacement |
|---|---|---|
| 1 | Maven 6 modules, Java 25, Boot 3.5 | pom.xml |
| 1 | Gateway JWT, login, 401, tests | gateway/ |
| 1 | 5 Dockerfiles multi-stage, 4 bases, RabbitMQ, healthchecks | docker-compose.yml, infra/ |
| 1 | CI, env, Git, smoke, interfaces | .github/, .env.example, scripts/, docs/ |
| 2 | CRUD clients/réservations, validation, OpenAPI | reservation/ |
| 2 | gRPC deadline, SOAP timeout, retry/CB, fallback | FleetClient, PaymentClient, BookingService |
| 2 | Événement JSON, outbox, SSE | OutboxPublisher, ApiController |
| 2 | Tests JUnit et scénario d'intégration | reservation/src/test, scripts/smoke.py |
| 3 | Proto, XSD, WSDL, code généré | contracts/ |
| 3 | Fleet DB, catalogue, disponibilité, GPS, erreurs | fleet/ |
| 3 | Payment DB, banque simulée, faults, remboursements | payment/ |
| 3 | Consumer, idempotence, notification_db | notification/ |
| Plus | Dashboard et interface responsive | frontend/ |

## Choix et limites

- L'énoncé de la fiche montre `notif_db` dans le dessin page 2 ; le texte et la liste corrigée fixent `notification_db`, utilisé partout dans le projet.
- Cinq services backend, un module de contrats, un conteneur Nginx stock pour le frontend. Pas de sixième Dockerfile.
- Un compte de démonstration commun, pas de gestion d'identités/rôles par client. Les données sont des données fictives. Pas de vrai paiement ni SMTP.
- Réservation : PUT modifie la note ou reprend le paiement, pas les dates/voiture/client d'un paiement existant. Annulation logique, puis recréation si changement de séjour.
- Fleet ajoute un hold transactionnel avec verrou véhicule. Payment est idempotent par reservationId. Outbox et consumer protègent la notification des doublons. Il ne s'agit pas d'une saga distribuée de production : interruption entre services peut nécessiter reprise manuelle du paiement/annulation ; pas de réconciliation périodique complète.
- HTTP local ; TLS, chiffrement interne, rotation secrets, contrôle d'accès fin, migrations et supervision à prévoir pour production. Les bases sont séparées logiquement mais partagent un utilisateur PostgreSQL pour la démo.
- Tests intégration par smoke script réel, tests JUnit unitaires et Gateway web. Exécution non certifiée dans l'environnement de livraison.
