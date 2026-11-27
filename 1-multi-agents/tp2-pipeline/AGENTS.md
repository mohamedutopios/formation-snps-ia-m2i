# Projet tp2-pipeline

API REST de réservation de salles de réunion — Java 21, Spring Boot 4.2.0, Maven.

## Emplacement
- Le workspace parent `tp-multi-agents-v4.0/` contient plusieurs TP indépendants (tp1…tp4, chacun avec son `pom.xml`). Ce fichier concerne uniquement **`tp2-pipeline/`** : lancer toutes les commandes Maven depuis ce dossier.
- Le dossier ne contient au départ que `pom.xml` : `src/` et `docs/` sont créés par les agents.

## Structure imposée
- Package racine : `fr.formation.reservation`
- Classe principale : `fr.formation.reservation.ReservationApplication`
- Code : `src/main/java/fr/formation/reservation/`
- Tests : `src/test/java/fr/formation/reservation/`
- Conception : `docs/design.md` (règles numérotées RG-xx)
- Documentation utilisateur : `README.md`

## Commandes
- Compiler : `mvn -B -ntp compile`
- Tests : `mvn -B -ntp test` (un test : `mvn -B -ntp test -Dtest=NomClasse#methode`)
- Lancer : `mvn -q spring-boot:run` (port 8080)

## Pipeline multi-agents (`tp2-pipeline/.opencode/agents/`)
- Ordre : architect → (validation utilisateur) → developer → tester → doc-writer ; l'orchestrator ne code pas.
- L'orchestrator s'arrête après `docs/design.md` jusqu'à « validé » de l'utilisateur, commite après chaque étape (`design`, `implementation`, `tests`, `documentation`), relance lui-même `mvn -B -ntp test` avant de valider, et limite la boucle developer ↔ tester à 3 allers-retours.
- Périmètres d'écriture appliqués par permissions : developer = `src/main/` seulement ; tester = `src/test/` seulement ; ne jamais modifier le code pour contourner un test ni désactiver/affaiblir un test (`@Disabled`).
- Tests d'API : `@SpringBootTest` + MockMvc ; méthodes nommées `rg01_…`, `rg02_…`. Starters présents : webmvc, validation, webmvc-test (noms Boot 4, pas `starter-web`).

## Conventions
- Stockage en mémoire (pas de base de données dans cette itération).
- Pas de dépendance supplémentaire sans justification dans `docs/design.md`.
