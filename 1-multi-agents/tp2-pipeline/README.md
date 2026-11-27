# API de réservation de salles de réunion

API REST (Spring Boot 4.2.0, Java 21, Maven) permettant de lister des salles et de gérer leurs réservations.
Le stockage est **en mémoire** : les données sont perdues à l'arrêt, il n'y a ni base de données ni authentification.

## Prérequis

- JDK 21
- Maven

## Lancement

```bash
mvn -q spring-boot:run
```

L'API écoute sur `http://localhost:8080`.

Salles préchargées au démarrage (dans cet ordre) : **Ada** (8), **Turing** (12), **Hopper** (4).

## Endpoints

Dates au format ISO 8601 **sans fuseau** (ex. `2030-01-15T10:00:00`). Les erreurs ont toutes le format `{"message":"..."}`.

### GET /salles — 200

```bash
curl http://localhost:8080/salles
# [{"nom":"Ada","capacite":8},{"nom":"Turing","capacite":12},{"nom":"Hopper","capacite":4}]
```

### POST /reservations

```bash
curl -i -X POST http://localhost:8080/reservations \
  -H "Content-Type: application/json" \
  -d '{"salle":"Ada","debut":"2030-01-15T10:00:00","fin":"2030-01-15T11:00:00","organisateur":"alice"}'
# 201 {"id":1,"salle":"Ada","debut":"2030-01-15T10:00:00","fin":"2030-01-15T11:00:00","organisateur":"alice"}
# en-tête Location: /reservations/1
```

Codes : `201` créée, `400` requête invalide, `404` salle inconnue, `422` dates/durée invalides, `409` chevauchement.

### GET /reservations?salle=NOM

```bash
curl "http://localhost:8080/reservations?salle=Ada"
```

`200` : réservations de la salle triées par `debut` croissant (`[]` si aucune) ; `404` salle inconnue ; `400` paramètre `salle` absent.

### DELETE /reservations/{id}

```bash
curl -i -X DELETE http://localhost:8080/reservations/1
```

`204` sans corps ; `404` id inconnu ou déjà supprimé ; `400` id non numérique.

## Règles de gestion

- Les `id` sont attribués par le serveur, à partir de 1, et ne sont jamais réutilisés.
- Durée d'une réservation : de **15 min à 8 h** inclus, avec `fin` strictement après `debut` (sinon 422).
- Deux réservations d'une **même salle** ne peuvent pas se chevaucher (409) ; les créneaux bord à bord et le même créneau dans des salles différentes sont acceptés.
- Ordre des contrôles : 400 → 404 (salle) → 422 (dates/durée) → 409 (chevauchement). Une réservation refusée n'est pas stockée.
- Après suppression, le créneau libéré peut être réservé de nouveau.

Choix de conception :
- Tout corps absent ou malformé, champ manquant/vide, date non ISO (ex. `2030-01-15` ou avec `Z`), paramètre manquant ou id non numérique → **400**.
- Le nom de salle est **sensible à la casse** (`Ada`, pas `ada`).
- Les réservations **dans le passé sont autorisées**.
- Pas de contrôle de la capacité de la salle.

Détail complet : `docs/design.md`.

## Tests

```bash
mvn -B -ntp test
```

Les tests d'API (`@SpringBootTest` + MockMvc) sont dans `src/test/java/fr/formation/reservation/`.
