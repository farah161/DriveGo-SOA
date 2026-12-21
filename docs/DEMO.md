# Démo — scénario et preuves (10 minutes)

| Temps | Action | Preuve attendue |
|---|---|---|
| 1 min | `docker compose ps` | 5 services healthy + infrastructure |
| 1 min | Postman sans token, puis login | 401, puis JWT |
| 2 min | Client, catalogue, réservation TEST_OK | CONFIRMED, données PostgreSQL |
| 1 min | RabbitMQ + logs Notification | ReservationConfirmed traité |
| 1 min | TEST_LOW / TEST_INVALID | Fault SOAP et PENDING_PAYMENT |
| 2 min | Stop Payment, nouvelle réservation, reprise | Fallback et confirmation après redémarrage |
| 1 min | GPS | SSE / grpcurl, coordonnées en continu |
| 1 min | Annulation | CANCELLED et REFUNDED en base |

Capturez vous-mêmes les résultats réels : écran dashboard, commandes, logs, CI. Aucune capture de réussite n'est fabriquée. Pour les tests directs SOAP/gRPC, lancer l'override demo.

## Explication orale

Le REST est l'interface externe. Le gRPC apporte des contrats stricts et un streaming adapté au GPS. SOAP simule un partenaire bancaire historique et ses faults. RabbitMQ découple la notification du chemin de réservation. Gateway masque les API internes et centralise l'authentification. Resilience4j évite les tentatives illimitées en cas d'indisponibilité bancaire. L'outbox garantit la persistance de l'intention de publier et l'idempotence du consumer empêche les notifications doublées.
