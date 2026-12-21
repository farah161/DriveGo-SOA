# Validation de livraison

## Contrôles effectués dans l'environnement de création

- Analyse syntaxique initiale (avant l'upgrade) des 31 fichiers Java avec le parseur javac (`--release 17`, sans résolution des dépendances).
- `node --check frontend/app.js` : OK.
- Analyse syntaxique Python des scripts : OK.
- Parsing des POM XML, YAML de configuration et collections Postman JSON : OK.
- Validation du XSD autonome et du XSD intégré dans le WSDL par lxml : OK.
- Génération reproductible du WSDL depuis le XSD : OK.
- Vérification : cinq Dockerfiles, six modules Maven, quatre bases distinctes.

## Non exécuté / à vérifier

Maven et Docker ne sont pas installés dans l'environnement de création et le dépôt Maven n'est pas accessible par DNS. L'analyse syntaxique Java ne vérifie pas les types, la génération de stubs ni les dépendances externes. Le navigateur de test bloque l'accès au serveur HTTP local ; aucun test UI automatisé ni capture réelle n'a pu être validé ici. L'application frontend est fournie avec son code réel, pas une capture fictive.

À exécuter sur votre machine ou via GitHub Actions : `mvn verify`, `docker compose config`, `docker compose up --build -d --wait`, `python3 scripts/smoke.py --degraded`. La CI est fournie mais n'a pas été lancée sur un dépôt GitHub. Ne pas considérer les tests comme réussis avant cette exécution.

## Upgrade Java 25

- Cible : Java 25 LTS; Spring Boot 3.5.x et Spring Cloud 2025.0.x pour la compatibilité.
- Baseline Java 17 : compilation des sources de production et de test réussie; 12/12 tests passés.
- Java 25.0.1 : compilation propre des six modules et tests réussis dans un conteneur Linux Maven 3.10.2 / Temurin 25; 12/12 tests passés.
- Les builds Maven lancés directement sur l'hôte Windows ont rencontré des erreurs de nettoyage des fichiers temporaires du plugin protobuf; la validation propre a été confirmée dans le conteneur Linux utilisé par les builds Docker.
- Après correction des avis CVE : protobuf-java 3.25.5, gRPC 1.75.0 et PostgreSQL JDBC 42.7.12. Nouvelle compilation propre Java 25 réussie; 12/12 tests passés.
- Les cinq images Docker des services ont été reconstruites avec succès après ces mises à jour. Le scan des dépendances directes n'a trouvé aucun CVE connu nécessitant une correction.
- `mvn clean verify` a également réussi sur Java 25; aucune configuration JaCoCo n'est présente, donc aucun pourcentage de couverture n'a été produit.

Références techniques consultées : Spring Cloud 2023.0 release notes (compatibilité Boot 3.3), documentation Spring-WS 4.0.x (WebServiceTemplate, transport et faults), documentation MojoHaus JAXB2 Maven Plugin (XJC WSDL).
