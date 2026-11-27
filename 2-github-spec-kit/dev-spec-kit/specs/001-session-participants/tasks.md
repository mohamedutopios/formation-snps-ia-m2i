---

description: "Task list for Gestion des participants d'une session"
---

# Tasks: Gestion des participants d'une session

**Input**: Design documents from `/specs/001-session-participants/`

**Prerequisites**: plan.md (contrat d'API et matrice de tests), spec.md, research.md, data-model.md, contracts/api.md, quickstart.md

**Tests**: OBLIGATOIRES (constitution, principe I : tests d'abord, non négociable). Chaque test est écrit et constaté en échec AVANT le code qu'il vérifie. Chaque `@DisplayName` commence par l'identifiant de l'exigence, au format `FR-xxx : ...`.

**Organization**: tâches groupées par user story de la spec. Les 4 stories partagent un même service et un même contrôleur : elles s'implémentent dans l'ordre de priorité (US1 → US2 → US3 → US4), chacune livrant un incrément testable.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: parallélisable (fichiers différents, aucune dépendance sur une tâche non terminée)
- **[Story]**: user story concernée (US1 à US4)
- Les chemins sont relatifs à la racine du dépôt ; package `fr.formation.progression`

## Path Conventions

- Code : `src/main/java/fr/formation/progression/`
- Tests : `src/test/java/fr/formation/progression/`
- Les tests tiennent dans la seule classe `ParticipantApiTest.java` (plan.md) : les tâches de test ne sont donc jamais `[P]` entre elles.
- Interdits (constitution) : toute modification de `pom.xml`, toute dépendance ajoutée, tout comportement hors spec.

## Phase 1: Setup

**Purpose**: partir d'une base saine

- [X] T001 Vérifier la branche `001-session-participants` et que `mvn verify` est vert sur le dépôt actuel (`pom.xml`, `src/main/java/fr/formation/progression/ProgressionApplication.java`, `src/test/java/fr/formation/progression/ProgressionApplicationTest.java` existent et restent inchangés)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: types partagés et squelette de test, requis par toutes les stories

**⚠️ CRITICAL**: aucune story ne commence avant la fin de cette phase

- [X] T002 [P] Créer le record `Participant(Long id, String nom, String email)` dans `src/main/java/fr/formation/progression/Participant.java`. Contraintes du data-model : id « unique ; séquence 1, 2, 3… ; jamais réutilisé ; non fourni par l'organisateur » ; nom « conservé tel que reçu ; non unique (homonymes autorisés) » ; email « peut être absent ou nul ; aucun contrôle de format ; conservé tel que reçu »
- [X] T003 [P] Créer le record `ErrorResponse(String message)` dans `src/main/java/fr/formation/progression/ErrorResponse.java`
- [X] T004 [P] Créer `SessionCompleteException extends RuntimeException` dans `src/main/java/fr/formation/progression/SessionCompleteException.java`
- [X] T005 [P] Créer `ParticipantNotFoundException extends RuntimeException` dans `src/main/java/fr/formation/progression/ParticipantNotFoundException.java`
- [X] T006 Créer le squelette `src/test/java/fr/formation/progression/ParticipantApiTest.java` : annotations `@SpringBootTest`, `@AutoConfigureMockMvc` avec l'import EXACT `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` (+ `org.springframework.boot.test.context.SpringBootTest`), `@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)`, injection de `MockMvc`, et deux méthodes utilitaires privées `inscrire(String jsonBody)` (POST `/participants`, `application/json`) et `inscrireN(int n)` qui inscrit n participants valides. Corps JSON écrits en littéraux de chaîne, aucune manipulation directe de la bibliothèque JSON

**Checkpoint**: le projet compile (`mvn test-compile`), aucun test métier encore écrit

---

## Phase 3: User Story 1 - Inscrire un participant (Priority: P1) 🎯 MVP

**Goal**: inscrire un participant (nom obligatoire, e-mail optionnel) et recevoir son identifiant.

**Independent Test**: POST `{"nom":"Alice Martin","email":"alice@exemple.fr"}` → 201 avec `id`, `nom`, `email`.

### Tests for User Story 1 ⚠️ (écrire d'abord, constater l'échec)

> Chaque test est ajouté dans `src/test/java/fr/formation/progression/ParticipantApiTest.java`. Ils doivent échouer (404 : endpoint absent) avant T014.

- [X] T007 [US1] Test « FR-001 : inscrire un participant avec nom et e-mail » : POST `{"nom":"Alice Martin","email":"alice@exemple.fr"}` → 201, `nom` et `email` renvoyés, `id` présent
- [X] T008 [US1] Test « FR-002 : refuser un nom vide » : POST `{"nom":"","email":null}` → 400, `message` = « Le nom est obligatoire »
- [X] T009 [US1] Test « FR-002 : refuser un nom absent » : POST `{"email":"a@b.fr"}` → 400
- [X] T010 [US1] Test « FR-002 : refuser un nom composé d'espaces, liste inchangée » : POST `{"nom":"   "}` → 400, puis GET `/participants` → `[]` (le GET n'étant pas encore codé, ce test reste rouge jusqu'à T019 ; il est conservé ici car il appartient à FR-002)
- [X] T011 [US1] Test « FR-002 : refuser une demande illisible comme un nom absent » : POST avec le corps `{` puis POST sans corps → 400 chacun, `message` = « Le nom est obligatoire »
- [X] T012 [US1] Test « FR-003 : inscrire un participant sans e-mail » : POST `{"nom":"Bob Durand"}` → 201, `email` = null
- [X] T013 [US1] Test « FR-004 : attribuer des identifiants uniques » : deux POST successifs → 201 chacun, deux `id` différents

### Implementation for User Story 1

- [X] T014 [P] [US1] Créer le record `ParticipantRequest(@NotBlank String nom, String email)` dans `src/main/java/fr/formation/progression/ParticipantRequest.java`. Contrainte : nom « ni absent, ni vide, ni composé uniquement d'espaces » ; email « peut être absent ou nul ; aucun contrôle de format »
- [X] T015 [US1] Créer `ParticipantService` (`@Service`) dans `src/main/java/fr/formation/progression/ParticipantService.java` : stockage `LinkedHashMap<Long, Participant>`, compteur d'id démarrant à 1 et jamais décrémenté, méthode `synchronized Participant inscrire(String nom, String email)` qui conserve nom et e-mail tels que reçus. Pas encore de contrôle de capacité ni de méthodes lister/retirer
- [X] T016 [US1] Créer `ParticipantController` (`@RestController`) dans `src/main/java/fr/formation/progression/ParticipantController.java` : `POST /participants`, paramètre `@Valid @RequestBody ParticipantRequest`, réponse 201 avec le `Participant` (dépend de T014, T015)
- [X] T017 [US1] Créer `ApiExceptionHandler` (`@RestControllerAdvice`) dans `src/main/java/fr/formation/progression/ApiExceptionHandler.java` : `MethodArgumentNotValidException` et `HttpMessageNotReadableException` → 400 avec `ErrorResponse("Le nom est obligatoire")`

**Checkpoint**: T007 à T009, T011 à T013 verts ; T010 reste rouge jusqu'à T019 (US2). US1 fonctionne seule pour l'inscription.

---

## Phase 4: User Story 2 - Consulter la liste des inscrits (Priority: P1)

**Goal**: consulter tous les inscrits, dans l'ordre d'inscription.

**Independent Test**: inscrire 3 participants puis GET `/participants` → 200, 3 éléments triés par `id`.

### Tests for User Story 2 ⚠️

- [X] T018 [US2] Dans `ParticipantApiTest.java`, ajouter les tests (à constater en échec avant T019) : « FR-005 : lister les inscrits dans l'ordre d'inscription » (3 POST puis GET → 200, 3 éléments triés par `id`, avec `id`, `nom`, `email`) et « FR-006 : liste vide sans inscrit » (GET sur session neuve → 200, `[]`)

### Implementation for User Story 2

- [X] T019 [US2] Ajouter `synchronized List<Participant> lister()` dans `src/main/java/fr/formation/progression/ParticipantService.java` : copie de la liste, ordre `id` croissant (= ordre d'insertion)
- [X] T020 [US2] Ajouter `GET /participants` dans `src/main/java/fr/formation/progression/ParticipantController.java` : réponse 200 avec la liste (dépend de T019)

**Checkpoint**: T018 vert, et T010 (FR-002, liste inchangée) devient vert. US1 et US2 fonctionnent.

---

## Phase 5: User Story 3 - Refuser les inscriptions au-delà de la capacité (Priority: P1)

**Goal**: la session accepte au maximum 20 participants.

**Independent Test**: inscrire 20 participants puis un 21e → 409 « La session est complète », liste à 20.

### Tests for User Story 3 ⚠️

- [X] T021 [US3] Dans `ParticipantApiTest.java`, ajouter le test « FR-008 : accepter la 20e inscription » : 19 POST puis un 20e → 201
- [X] T022 [US3] Dans `ParticipantApiTest.java`, ajouter le test « FR-007 : refuser la 21e inscription » : 20 POST, puis un 21e avec nom valide → 409, `message` = « La session est complète », puis GET → liste à 20
- [X] T023 [US3] Dans `ParticipantApiTest.java`, ajouter le test « FR-002 : refuser un nom invalide même si la session est complète » : 20 POST valides, puis POST `{"nom":" "}` → 400 (et non 409), `message` = « Le nom est obligatoire », puis GET → liste à 20
- [X] T024 [US3] Dans `ParticipantApiTest.java`, ajouter le test « FR-007 : une seule inscription simultanée obtient la dernière place » : 19 POST, puis 5 POST valides lancés en parallèle (threads + `CountDownLatch` de départ) → exactement un 201 et quatre 409, puis GET → liste à 20

### Implementation for User Story 3

- [X] T025 [US3] Dans `src/main/java/fr/formation/progression/ParticipantService.java`, ajouter la constante `CAPACITE_MAX = 20` et, dans `inscrire` (même section `synchronized`, avant l'attribution de l'id), lever `SessionCompleteException` si 20 participants sont déjà inscrits ; un refus n'avance pas le compteur d'id
- [X] T026 [US3] Dans `src/main/java/fr/formation/progression/ApiExceptionHandler.java`, ajouter `SessionCompleteException` → 409 avec `ErrorResponse("La session est complète")`

**Checkpoint**: T021 à T024 verts. La validation (`@Valid`, T016) s'exécutant avant le service, le 400 reste prioritaire sur le 409.

---

## Phase 6: User Story 4 - Retirer un participant (Priority: P2)

**Goal**: retirer un participant ; la place est libérée.

**Independent Test**: inscrire un participant, DELETE `/participants/{id}` → 204, puis il n'apparaît plus dans la liste.

### Tests for User Story 4 ⚠️

- [X] T027 [US4] Dans `ParticipantApiTest.java`, ajouter le test « FR-009 : retirer un participant inscrit » : POST, DELETE `/participants/{id}` → 204, puis GET → `[]`
- [X] T028 [US4] Dans `ParticipantApiTest.java`, ajouter le test « FR-010 : refuser le retrait d'un participant inconnu » : DELETE `/participants/999` → 404, `message` = « Le participant n'existe pas », puis GET → liste inchangée
- [X] T029 [US4] Dans `ParticipantApiTest.java`, ajouter le test « FR-010 : traiter un identifiant sans sens comme un participant inconnu » : DELETE `/participants/abc` → 404, `message` = « Le participant n'existe pas », puis GET → liste inchangée
- [X] T030 [US4] Dans `ParticipantApiTest.java`, ajouter le test « FR-011 : libérer la place après un retrait » : 20 POST, DELETE d'un participant → 204, puis POST d'un nouveau → 201

### Implementation for User Story 4

- [X] T031 [US4] Ajouter `synchronized void retirer(long id)` dans `src/main/java/fr/formation/progression/ParticipantService.java` : lève `ParticipantNotFoundException` si l'id est absent ; l'id retiré n'est jamais réutilisé
- [X] T032 [US4] Ajouter `DELETE /participants/{id}` dans `src/main/java/fr/formation/progression/ParticipantController.java` : réponse 204 sans corps (dépend de T031)
- [X] T033 [US4] Dans `src/main/java/fr/formation/progression/ApiExceptionHandler.java`, ajouter `ParticipantNotFoundException` et `MethodArgumentTypeMismatchException` → 404 avec `ErrorResponse("Le participant n'existe pas")`

**Checkpoint**: T027 à T030 verts. Les 4 stories fonctionnent.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: vérifier la conformité à la constitution avant tout commit

- [X] T034 Lancer `mvn verify` : build vert (compilation + tous les tests, y compris `ProgressionApplicationTest`)
- [X] T035 Vérifier la traçabilité (principe I, SC-005) : chacun des identifiants FR-001 à FR-011 apparaît dans au moins un `@DisplayName` de `src/test/java/fr/formation/progression/ParticipantApiTest.java` (recherche de `FR-001` … `FR-011`) ; la classe compte au moins 17 tests
- [X] T036 Vérifier le principe II : `git diff -- pom.xml` est vide ; aucun import hors dépendances du `pom.xml` ; aucun accès à une base de données
- [X] T037 Vérifier le principe IV : aucun endpoint, champ ni comportement absent de `specs/001-session-participants/spec.md` et de `contracts/api.md`
- [ ] T038 Dérouler `specs/001-session-participants/quickstart.md` (étapes 1 à 12) si l'application est démarrée

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)** → **Foundational (Phase 2)** → **US1** → **US2** → **US3** → **US4** → **Polish**
- Les stories partagent `ParticipantService`, `ParticipantController`, `ApiExceptionHandler` et `ParticipantApiTest` : elles ne se parallélisent pas, chacune enrichit les mêmes fichiers.
- US2, US3 et US4 supposent le service et le contrôleur créés par US1.
- Dans chaque story : tests (rouges) → service → contrôleur → gestionnaire d'erreurs.

### Task-level

- T003 à T005 : indépendants de T002 et entre eux.
- T016 dépend de T014 et T015 ; T017 est indépendant de T016.
- T010 ne passe au vert qu'avec T019/T020 (US2).
- T020 dépend de T019 ; T032 dépend de T031.

### Parallel Opportunities

- Phase 2 : T002, T003, T004, T005 en parallèle (fichiers distincts) ; T006 ensuite ou en même temps (fichier de test distinct).
- US1 : T014 en parallèle de T017 (fichiers distincts) avant T016.
- Aucune autre tâche n'est `[P]` : même fichier ou dépendance directe.

### Parallel Example: Phase 2

```text
Task: "Créer le record Participant dans src/main/java/fr/formation/progression/Participant.java"
Task: "Créer le record ErrorResponse dans src/main/java/fr/formation/progression/ErrorResponse.java"
Task: "Créer SessionCompleteException dans src/main/java/fr/formation/progression/SessionCompleteException.java"
Task: "Créer ParticipantNotFoundException dans src/main/java/fr/formation/progression/ParticipantNotFoundException.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 seule)

1. Phase 1 + Phase 2.
2. Phase 3 (US1) : écrire T007 à T013, constater l'échec, puis T014 à T017.
3. **Arrêt et validation** : l'inscription fonctionne (T010 reste rouge tant que US2 n'est pas livrée).

### Incremental Delivery

1. Setup + Foundational.
2. US1 → inscription (MVP).
3. US2 → liste ; T010 devient vert.
4. US3 → capacité de 20, priorité du nom invalide, concurrence.
5. US4 → retrait et libération de la place.
6. Polish : `mvn verify` vert avant tout commit.

---

## Notes

- Ordre imposé par la constitution : test rouge → code minimal → test vert.
- Rappel de l'import exact : `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`.
- Messages d'erreur exacts : « Le nom est obligatoire » (400), « La session est complète » (409), « Le participant n'existe pas » (404) ; corps `{"message":"..."}`.
- Point ouvert hors tâches : SC-004 (« nombre de places disponibles ») n'est exposé par aucun endpoint ; aucune tâche ne l'implémente (principe IV). À reformuler via `/speckit.clarify` (question 5).
- Valider chaque checkpoint avant de passer à la story suivante.
