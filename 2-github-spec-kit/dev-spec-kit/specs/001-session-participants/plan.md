# Implementation Plan: Gestion des participants d'une session

**Branch**: `001-session-participants` | **Date**: 2026-11-24 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-session-participants/spec.md`

## Summary

API REST JSON qui permet à l'organisateur d'inscrire un participant (nom obligatoire, e-mail
optionnel), de lister les inscrits et de retirer un participant. La session est unique, limitée
à 20 participants. Les données sont conservées en mémoire. Le contrat d'API ci-dessous est
fixé avant tout code (constitution, principe III).

## Technical Context

**Language/Version**: Java 21

**Primary Dependencies**: celles du `pom.xml` fourni, sans ajout : `spring-boot-starter-webmvc`,
`spring-boot-starter-validation`, `spring-boot-starter-webmvc-test` (test). Spring Boot 4.2.0.

**Storage**: en mémoire (structure Java dans un bean singleton), perdue à l'arrêt

**Testing**: JUnit 5, `@SpringBootTest` + `MockMvc`

**Target Platform**: application Spring Boot exécutée localement (JVM 21)

**Project Type**: service web (API REST), un seul module Maven

**Performance Goals**: aucun objectif chiffré (20 participants maximum)

**Constraints**: aucune dépendance ajoutée, aucune base de données, aucune authentification

**Scale/Scope**: une session, 20 participants maximum, un seul utilisateur (organisateur)

## Constitution Check

| Principe | Verdict | Vérification dans ce plan |
|----------|---------|---------------------------|
| I. Tests d'abord | OK | La matrice « Exigence → Test » couvre FR-001 à FR-011 ; chaque `@DisplayName` commence par l'identifiant FR. Les tests sont écrits avant le code. |
| II. Simplicité | OK | Stockage en mémoire, `pom.xml` inchangé, un seul package, pas de couche repository. |
| III. Contrat d'API explicite | OK | Endpoints, corps et codes écrits dans ce fichier (et détaillés dans `contracts/api.md`). 400 / 404 / 409 respectés. |
| IV. Rien sans spécification | OK | Chaque comportement du plan se rattache à un FR (colonne « FR » du contrat). Aucun champ, endpoint ou règle hors spec. |

Réévaluation après conception (phase 1) : aucun écart, aucune entrée dans « Complexity Tracking ».

## Contrat d'API

Format : JSON (`Content-Type: application/json`). Une seule session, donc pas d'identifiant de
session dans les URL.

### POST /participants : inscrire un participant (FR-001, FR-002, FR-003, FR-004, FR-007, FR-008)

Corps de la requête :

```json
{ "nom": "Alice Martin", "email": "alice@exemple.fr" }
```

- `nom` : chaîne obligatoire ; absent, `null`, vide ou composé d'espaces = invalide.
- `email` : chaîne facultative, non contrôlée ; peut être absente ou `null`.
- Corps illisible ou incomplet au point qu'aucun nom n'en ressort (corps vide, JSON mal formé) :
  traité comme un nom absent (clarification du 2026-11-24, FR-002).

| Cas | Code | Corps de la réponse |
|-----|------|---------------------|
| Inscription acceptée (moins de 20 inscrits, y compris pour la 20e place) | 201 | `{"id":1,"nom":"Alice Martin","email":"alice@exemple.fr"}` |
| Inscription acceptée sans e-mail | 201 | `{"id":2,"nom":"Bob Durand","email":null}` |
| `nom` absent, vide ou composé d'espaces | 400 | `{"message":"Le nom est obligatoire"}` |
| Corps illisible ou mal formé (aucun nom extractible) | 400 | `{"message":"Le nom est obligatoire"}` |
| 20 participants déjà inscrits (nom valide) | 409 | `{"message":"La session est complète"}` |

- L'identifiant `id` est un entier long attribué par le système : séquence 1, 2, 3…, jamais
  réutilisé, même après un retrait.
- `nom` et `email` sont renvoyés tels que reçus (aucune normalisation).
- Ordre de contrôle : le nom invalide est détecté avant la capacité (400 prioritaire sur 409),
  y compris lorsque la session est complète. Règle fixée par la clarification du 2026-11-24
  (spec §Clarifications, FR-002 et FR-007) : le corps de la réponse est alors
  `{"message":"Le nom est obligatoire"}`.
- En cas de 400 ou 409, la liste des inscrits reste inchangée.
- Inscriptions simultanées valides pour les places restantes : seules celles pour lesquelles
  une place existe obtiennent 201, les autres 409 ; jamais plus de 20 inscrits (FR-007).

### GET /participants : consulter les inscrits (FR-005, FR-006)

Pas de corps de requête.

| Cas | Code | Corps de la réponse |
|-----|------|---------------------|
| Aucun inscrit | 200 | `[]` |
| Des inscrits | 200 | `[{"id":1,"nom":"…","email":"…"},{"id":2,…}]` triée par `id` croissant (= ordre d'inscription) |

### DELETE /participants/{id} : retirer un participant (FR-009, FR-010, FR-011)

`{id}` : identifiant entier long du participant. Pas de corps de requête.

| Cas | Code | Corps de la réponse |
|-----|------|---------------------|
| Participant retiré | 204 | aucun |
| `id` inconnu ou déjà retiré | 404 | `{"message":"Le participant n'existe pas"}` |
| `id` qui n'a aucun sens (par exemple des lettres) | 404 | `{"message":"Le participant n'existe pas"}` |

- Après un retrait, la place est libérée : une inscription est de nouveau possible si la
  session était complète (FR-011).
- Un `{id}` non numérique est traité comme un participant inexistant : 404 avec le même
  message (clarification du 2026-11-24, FR-010). Ce choix de la spec prime sur le 400 par
  défaut de Spring MVC : un identifiant qui ne désigne aucun participant est une ressource
  inconnue (constitution, principe III).

### Format commun des erreurs

Toute réponse 400, 404 ou 409 produite par les règles ci-dessus a pour corps
`{"message":"<texte>"}`, avec les textes exacts du tableau. Les tests vérifient le code HTTP
et la présence de `message` ; le texte exact est vérifié pour 400, 404 et 409.

## Décisions de conception

- **Concurrence** : les opérations d'inscription, de liste et de retrait sont rendues atomiques
  (méthodes `synchronized` du service). Le contrôle de capacité, l'attribution de l'`id` et
  l'ajout se font dans la même section critique : la liste ne dépasse jamais 20.
- **Capacité** : constante `CAPACITE_MAX = 20` dans le service.
- **Stockage** : une `LinkedHashMap<Long, Participant>` ou équivalent, dans le service ; le tri
  par `id` est garanti par l'ordre d'insertion, `id` croissant.
- **Validation** : Bean Validation sur le corps de la requête (`@NotBlank` sur `nom`), corps lu
  avec `@Valid`. Les violations sont converties en 400 par le gestionnaire d'erreurs. Un corps
  illisible (`HttpMessageNotReadableException`) donne le même 400 et le même message.
- **Identifiant non numérique** : `MethodArgumentTypeMismatchException` est convertie en 404
  par le gestionnaire d'erreurs, avec le message « Le participant n'existe pas ».
- **Isolation des tests** : l'état étant un singleton en mémoire, chaque test repart d'un
  contexte neuf via `@DirtiesContext(classMode = ClassMode.BEFORE_EACH_TEST_METHOD)`.
- **JSON dans les tests** : corps de requête écrits en littéraux de chaîne, réponses vérifiées
  avec `jsonPath` (pas de manipulation directe de la bibliothèque JSON, dont le package a
  changé avec Spring Boot 4).

## Project Structure

### Documentation (this feature)

```text
specs/001-session-participants/
├── plan.md              # Ce fichier (contrat d'API inclus)
├── research.md          # Décisions et alternatives
├── data-model.md        # Modèle de données
├── quickstart.md        # Guide de validation
├── contracts/
│   └── api.md           # Contrat d'API détaillé
├── checklists/
│   └── requirements.md
└── tasks.md             # Produit par /speckit.tasks (pas par /speckit.plan)
```

### Source Code (repository root)

Le `pom.xml`, `ProgressionApplication` et `application.properties` existent déjà et ne sont
pas modifiés.

```text
src/main/java/fr/formation/progression/
├── ProgressionApplication.java          # existant, inchangé
├── Participant.java                     # record (id, nom, email) : réponse et élément stocké
├── ParticipantRequest.java              # record (nom, email) : corps du POST, @NotBlank sur nom
├── ParticipantService.java              # @Service : stockage en mémoire, capacité, séquence d'id
├── ParticipantController.java           # @RestController : 3 endpoints
├── SessionCompleteException.java        # RuntimeException : → 409
├── ParticipantNotFoundException.java    # RuntimeException : → 404
├── ErrorResponse.java                   # record (message)
└── ApiExceptionHandler.java             # @RestControllerAdvice : 400 / 404 / 409

src/test/java/fr/formation/progression/
├── ProgressionApplicationTest.java      # existant, inchangé
└── ParticipantApiTest.java              # @SpringBootTest + @AutoConfigureMockMvc
```

**Structure Decision**: un seul module Maven et un seul package `fr.formation.progression`
(principe II : simplicité). Pas de couche repository, le service porte le stockage.

### Comportement de chaque classe

- `Participant(Long id, String nom, String email)` : `email` peut être `null`.
- `ParticipantRequest(@NotBlank String nom, String email)`.
- `ParticipantService` :
  - `Participant inscrire(String nom, String email)` : si 20 inscrits, lève
    `SessionCompleteException` ; sinon attribue le prochain `id`, stocke, renvoie le participant.
  - `List<Participant> lister()` : copie de la liste, ordre `id` croissant.
  - `void retirer(long id)` : si `id` absent, lève `ParticipantNotFoundException`.
- `ParticipantController` :
  - `POST /participants` → `201` + corps `Participant` (`@ResponseStatus(CREATED)` ou
    `ResponseEntity`), paramètre `@Valid @RequestBody ParticipantRequest`.
  - `GET /participants` → `200` + liste.
  - `DELETE /participants/{id}` → `204` sans corps.
- `ApiExceptionHandler` :
  - `MethodArgumentNotValidException` et `HttpMessageNotReadableException` → 400,
    `ErrorResponse("Le nom est obligatoire")` ;
  - `MethodArgumentTypeMismatchException` → 404, `ErrorResponse("Le participant n'existe pas")` ;
  - `SessionCompleteException` → 409, `ErrorResponse("La session est complète")` ;
  - `ParticipantNotFoundException` → 404, `ErrorResponse("Le participant n'existe pas")`.

## Plan de tests (principe I)

Classe unique `ParticipantApiTest`, annotations :

```java
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
// + org.springframework.boot.test.context.SpringBootTest
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
```

L'import de `AutoConfigureMockMvc` MUST être exactement
`org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` (Spring Boot 4 a
déplacé cette classe hors de `spring-boot-test`).

Chaque `@DisplayName` commence par l'identifiant de l'exigence, au format `"FR-xxx : …"`.

| FR | Test (`@DisplayName`) | Scénario | Résultat attendu |
|----|-----------------------|----------|------------------|
| FR-001 | « FR-001 : inscrire un participant avec nom et e-mail » | POST `{"nom":"Alice Martin","email":"alice@exemple.fr"}` | 201, `nom` et `email` renvoyés, `id` présent |
| FR-002 | « FR-002 : refuser un nom vide » | POST `{"nom":"","email":null}` | 400, `message` = « Le nom est obligatoire » |
| FR-002 | « FR-002 : refuser un nom absent » | POST `{"email":"a@b.fr"}` | 400 |
| FR-002 | « FR-002 : refuser un nom composé d'espaces, liste inchangée » | POST `{"nom":"   "}` puis GET | 400 puis `[]` |
| FR-002 | « FR-002 : refuser un nom invalide même si la session est complète » | 20 POST valides, puis POST `{"nom":" "}`, puis GET | 400 (et non 409), `message` = « Le nom est obligatoire », liste à 20 |
| FR-002 | « FR-002 : refuser une demande illisible comme un nom absent » | POST avec corps `{` (JSON mal formé), puis POST sans corps, puis GET | 400, `message` = « Le nom est obligatoire », liste inchangée |
| FR-003 | « FR-003 : inscrire un participant sans e-mail » | POST `{"nom":"Bob Durand"}` | 201, `email` = null |
| FR-004 | « FR-004 : attribuer des identifiants uniques » | 2 POST successifs | 201, deux `id` différents |
| FR-005 | « FR-005 : lister les inscrits dans l'ordre d'inscription » | 3 POST puis GET | 200, 3 éléments triés par `id` avec `id`, `nom`, `email` |
| FR-006 | « FR-006 : liste vide sans inscrit » | GET sur session neuve | 200, `[]` |
| FR-007 | « FR-007 : refuser la 21e inscription » | 20 POST puis un 21e (nom valide), puis GET | 409, `message` = « La session est complète », liste à 20 |
| FR-007 | « FR-007 : une seule inscription simultanée obtient la dernière place » | 19 POST, puis 5 POST valides lancés en parallèle (threads, `CountDownLatch` de départ), puis GET | exactement un 201 et quatre 409, liste à 20 |
| FR-008 | « FR-008 : accepter la 20e inscription » | 19 POST puis un 20e | 201 |
| FR-009 | « FR-009 : retirer un participant inscrit » | POST, DELETE `/participants/{id}`, GET | 204 puis `[]` |
| FR-010 | « FR-010 : refuser le retrait d'un participant inconnu » | DELETE `/participants/999`, puis GET | 404, `message` = « Le participant n'existe pas », liste inchangée |
| FR-010 | « FR-010 : traiter un identifiant sans sens comme un participant inconnu » | DELETE `/participants/abc`, puis GET | 404, `message` = « Le participant n'existe pas », liste inchangée |
| FR-011 | « FR-011 : libérer la place après un retrait » | 20 POST, DELETE d'un, POST d'un nouveau | 204 puis 201 |

Ordre de travail imposé : écrire `ParticipantApiTest` (rouge), puis le code minimal (vert).
Build vert (`mvn verify`) avant tout commit.

## Complexity Tracking

Aucune violation de la constitution : section sans objet.
