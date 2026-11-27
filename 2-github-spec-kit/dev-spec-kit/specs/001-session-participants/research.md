# Research: Gestion des participants d'une session

Aucun point « NEEDS CLARIFICATION » : le socle technique est imposé par l'utilisateur.

## Décision 1 : stockage en mémoire dans le service

- **Decision**: une structure ordonnée par identifiant (`LinkedHashMap<Long, Participant>`) dans
  le bean `ParticipantService`.
- **Rationale**: principe II (simplicité), aucune base de données, aucune dépendance.
- **Alternatives considered**: repository Spring Data (dépendance interdite) ; interface
  repository maison (couche inutile pour 20 éléments).

## Décision 2 : identifiants séquentiels, jamais réutilisés

- **Decision**: entier long, séquence 1, 2, 3…, non réutilisé après retrait.
- **Rationale**: FR-004 (unicité) ; le tri par `id` donne l'ordre d'inscription (FR-005) ;
  éviter qu'un `id` retiré désigne ensuite une autre personne.
- **Alternatives considered**: UUID (le contrat impose un tri par `id` et un identifiant
  simple) ; `id` = taille de la liste + 1 (collisions après retrait).

## Décision 3 : atomicité par méthodes `synchronized`

- **Decision**: les trois opérations du service sont `synchronized`.
- **Rationale**: le point relevé à la clarification (inscriptions simultanées autour de la 20e
  place) : contrôle de capacité et ajout doivent être indivisibles pour que FR-007 tienne.
- **Alternatives considered**: structures concurrentes + compteur atomique (plus complexe,
  risque de dépasser 20).

## Décision 4 : validation par Bean Validation

- **Decision**: `@NotBlank` sur `nom` de `ParticipantRequest`, corps lu avec `@Valid`.
- **Rationale**: `spring-boot-starter-validation` est déjà dans le `pom.xml` ; `@NotBlank`
  couvre absent, vide et espaces seuls (FR-002).
- **Alternatives considered**: test manuel dans le service (duplique ce que fournit la
  dépendance existante).

## Décision 5 : gestion centralisée des erreurs

- **Decision**: un `@RestControllerAdvice` convertit les exceptions en 400 / 404 / 409 avec
  un corps `{"message": "..."}`. Corps illisible → 400 « Le nom est obligatoire » ; identifiant
  non numérique → 404 « Le participant n'existe pas » (clarifications du 2026-11-24).
- **Rationale**: principe III ; la spec exige un message explicite (FR-002, FR-007, FR-010).
- **Alternatives considered**: `ResponseStatusException` dans le service (mélange HTTP et
  règles métier) ; `ProblemDetail` (format plus lourd que nécessaire).

## Décision 6 : stratégie de test

- **Decision**: `@SpringBootTest` + `@AutoConfigureMockMvc` (import
  `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`), un contexte neuf
  par test (`@DirtiesContext` avant chaque méthode).
- **Rationale**: exigé par l'utilisateur ; l'état en mémoire est un singleton qui doit être
  remis à zéro entre les tests.
- **Alternatives considered**: méthode `reset()` publique sur le service (comportement ajouté
  hors spec, interdit par le principe IV).
