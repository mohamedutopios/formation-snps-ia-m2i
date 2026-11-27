# Conception — API de réservation de salles de réunion

## 1. Contexte et périmètre

API REST Spring Boot 4.2.0 (Java 21, Maven) de réservation de salles de réunion.
- Package racine : `fr.formation.reservation` ; classe principale : `fr.formation.reservation.ReservationApplication`.
- Salles préchargées au démarrage : **Ada (8)**, **Turing (12)**, **Hopper (4)**, dans cet ordre.
- Stockage **en mémoire** (aucune base de données). Aucune dépendance supplémentaire : webmvc, validation (déjà dans le pom) suffisent ; Jackson gère `LocalDateTime` ISO 8601.

### Hors périmètre
Authentification, base de données, persistance, modification (PUT/PATCH) de réservation, création/suppression de salles, fuseaux horaires, pagination, filtres autres que `salle`, GET d'une réservation par id, vérification de capacité vs nombre de participants, réservations dans le passé (autorisées), interface graphique.

## 2. Modèle de données

```java
public record Salle(String nom, int capacite) {}

public record Reservation(long id, String salle, LocalDateTime debut,
                          LocalDateTime fin, String organisateur) {}

// Corps de requête POST
public record ReservationRequest(
    @NotBlank String salle,
    @NotNull LocalDateTime debut,
    @NotNull LocalDateTime fin,
    @NotBlank String organisateur) {}

// Corps d'erreur
public record ErreurReponse(String message) {}
```
- `id` : entier long auto-incrémenté à partir de 1, attribué par le serveur, jamais réutilisé.
- Dates : ISO 8601 sans fuseau, ex. `"2030-01-15T10:00:00"`, sérialisées en chaîne (pas de timestamp numérique) au même format.
- `salle` : nom exact, sensible à la casse (`Ada`, pas `ada`).

## 3. Contrat d'API

### GET /salles
- 200 : `[{"nom":"Ada","capacite":8},{"nom":"Turing","capacite":12},{"nom":"Hopper","capacite":4}]` (cet ordre).

### POST /reservations
Corps : `{"salle":"Ada","debut":"2030-01-15T10:00:00","fin":"2030-01-15T11:00:00","organisateur":"alice"}`
- 201 : `{"id":1,"salle":"Ada","debut":"2030-01-15T10:00:00","fin":"2030-01-15T11:00:00","organisateur":"alice"}` (+ en-tête `Location: /reservations/1` facultatif).
- 400 : corps absent, JSON malformé, champ manquant/null/vide, date non parsable.
- 404 : salle inconnue.
- 422 : fin ≤ début, durée < 15 min ou > 8 h.
- 409 : chevauchement avec une réservation de la même salle.

### GET /reservations?salle=<nom>
- 200 : tableau JSON de réservations de la salle, triées par `debut` croissant (tableau vide `[]` si aucune).
- 404 : salle inconnue.
- 400 : paramètre `salle` absent.

### DELETE /reservations/{id}
- 204 : supprimée, sans corps.
- 404 : id inconnu (y compris déjà supprimé).
- 400 : id non numérique.

### Format d'erreur
Toutes les erreurs (400, 404, 409, 422) : `{"message":"<texte>"}`.

## 4. Règles de gestion

- **RG-01** : au démarrage, `GET /salles` renvoie 200 et exactement `[Ada/8, Turing/12, Hopper/4]` dans cet ordre, avec uniquement les champs `nom` et `capacite`.
- **RG-02** : `POST /reservations` valide renvoie 201 et un corps `{id, salle, debut, fin, organisateur}` reprenant les valeurs envoyées, avec un `id` généré.
- **RG-03** : les ids sont uniques et distincts d'une réservation à l'autre (1, 2, 3…).
- **RG-04** : salle inconnue → 404 (contrôlé avant 422 et 409, même si les dates sont aussi invalides).
- **RG-05** : `fin` ≤ `début` (égalité incluse) → 422.
- **RG-06** : durée < 15 min (ex. 14 min 59 s) → 422 ; durée exactement 15 min → acceptée (201).
- **RG-07** : durée > 8 h (ex. 8 h 00 min 01 s) → 422 ; durée exactement 8 h → acceptée (201).
- **RG-08** : chevauchement, même partiel (début ou fin à l'intérieur, inclusion, englobement, créneau identique), avec une réservation existante de la **même salle** → 409. Critère : `nouveau.debut < existant.fin` ET `nouveau.fin > existant.debut`.
- **RG-09** : réservations bord à bord (fin de l'une = début de l'autre), avant ou après, → autorisées (201).
- **RG-10** : le même créneau dans des salles différentes est autorisé (201).
- **RG-11** : ordre de contrôle : 400 (format/champs) → 404 (salle) → 422 (dates/durée) → 409 (chevauchement). Une requête 422 n'est jamais soumise au contrôle de chevauchement et ne consomme pas d'id.
- **RG-12** : corps absent, JSON malformé, champ `salle`/`debut`/`fin`/`organisateur` manquant, null ou vide/blanc, ou date non ISO 8601 → 400 ; aucune réservation créée.
- **RG-13** : `GET /reservations?salle=X` renvoie 200 avec uniquement les réservations de X, triées par `debut` croissant quel que soit l'ordre de création.
- **RG-14** : `GET /reservations?salle=X` sans réservation → 200 et `[]`.
- **RG-15** : `GET /reservations?salle=inconnue` → 404 ; paramètre `salle` absent → 400.
- **RG-16** : `DELETE /reservations/{id}` existant → 204 sans corps ; la réservation disparaît du GET.
- **RG-17** : `DELETE` d'un id inconnu (ou déjà supprimé) → 404 ; id non numérique → 400.
- **RG-18** : après suppression, le créneau libéré peut être réservé de nouveau (201).
- **RG-19** : une réservation refusée (404/422/409/400) n'est pas stockée.

## 5. Cas limites à tester
- Durée 15 min pile (201) ; 14 min 59 s (422) ; 8 h pile (201) ; 8 h 00 min 01 s (422).
- fin = début (422) ; fin < début (422).
- Bord à bord avant et après (201) ; chevauchement partiel début/fin, inclus, englobant, identique (409).
- Même créneau dans deux salles (201).
- Salle inconnue + dates invalides → 404 (et non 422).
- Dates invalides + chevauchement → 422 (et non 409).
- Corps vide, JSON malformé, champ manquant, `organisateur` vide, date `"2030-01-15"` ou avec fuseau `Z` invalide/non parsable → 400.
- Tri GET : créer 3 réservations dans le désordre, vérifier l'ordre.
- DELETE deux fois le même id (204 puis 404) ; id `abc` (400) ; réservation recréée sur créneau libéré (201).
- Réservation sur une salle non visible dans le GET d'une autre salle.

## 6. Découpage en classes (`fr.formation.reservation`)

| Classe | Package | Rôle |
|---|---|---|
| `ReservationApplication` | `fr.formation.reservation` | Classe principale `@SpringBootApplication`. |
| `SalleController` | `.controller` | `GET /salles`. |
| `ReservationController` | `.controller` | POST/GET/DELETE `/reservations`, `@Valid`, statuts 201/200/204. |
| `SalleService` | `.service` | Stocke les 3 salles (liste ordonnée), recherche par nom. |
| `ReservationService` | `.service` | Logique RG-04 à RG-19 : contrôle dans l'ordre 404→422→409, id via `AtomicLong`, stockage `ConcurrentHashMap`/liste synchronisée ; création atomique (méthode `synchronized`) pour éviter les chevauchements concurrents. |
| `Salle`, `Reservation`, `ReservationRequest`, `ErreurReponse` | `.model` | Records (section 2). |
| `SalleInconnueException` (→404), `ReservationInconnueException` (→404), `ReservationInvalideException` (→422), `ChevauchementException` (→409) | `.exception` | Exceptions métier. |
| `GestionErreurs` | `.exception` | `@RestControllerAdvice` : mappe les exceptions métier vers 404/422/409 et `MethodArgumentNotValidException`, `HttpMessageNotReadableException`, `MissingServletRequestParameterException`, `MethodArgumentTypeMismatchException` vers 400, au format `ErreurReponse`. |

Configuration : dates sérialisées en ISO (`spring.jackson.serialization.write-dates-as-timestamps=false`, défaut en Boot).
