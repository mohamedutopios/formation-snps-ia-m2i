# Feature Specification: Gestion des participants d'une session

**Feature Branch**: `001-session-participants`

**Created**: 2026-11-24

**Status**: Draft

**Input**: User description: "Un organisateur enregistre les participants d'une session de formation. Il peut inscrire un participant (nom obligatoire, e-mail optionnel) et consulter la liste des inscrits. Il peut aussi retirer un participant. La session a une capacité maximale de 20 participants : toute inscription dépassant ce seuil est refusée. Chaque règle doit être vérifiable par un test automatisé. Hors périmètre : authentification, pluralité de sessions, listes d'attente."

## Clarifications

### Session 2026-11-24

- Q: Quand l'organisateur tente d'inscrire un participant sans nom valide alors que la session est déjà complète (20 inscrits), quel refus doit-il recevoir ? → A: Le refus pour nom manquant l'emporte : l'organisateur voit « le nom est obligatoire », même si la session est complète.
- Q: Si plusieurs demandes d'inscription valides arrivent en même temps alors qu'il ne reste qu'une seule place (19 inscrits sur 20), que doit-il se passer ? → A: Exactement une des demandes simultanées est acceptée et les autres reçoivent le refus « session complète » ; la liste ne dépasse jamais 20, quel que soit l'ordre d'arrivée.
- Q: Que doit voir l'organisateur lorsqu'il demande à retirer un participant avec un identifiant qui n'a aucun sens, par exemple des lettres au lieu d'un numéro ? → A: Le même refus que pour un participant inconnu (« ce participant n'existe pas »), la liste restant inchangée.
- Q: Que doit-il se passer lorsque la demande d'inscription est illisible ou incomplète au point qu'aucun nom ne peut en être extrait (par exemple un contenu vide ou mal formé) ? → A: Le même refus que pour un nom absent (« le nom est obligatoire »), la liste restant inchangée.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Inscrire un participant (Priority: P1)

L'organisateur inscrit une personne à la session en indiquant son nom (obligatoire) et, s'il le souhaite, son adresse e-mail. Le participant apparaît ensuite parmi les inscrits.

**Why this priority**: sans inscription, aucune autre fonction n'a de sens. C'est le cœur de la valeur.

**Independent Test**: inscrire un participant avec un nom, puis vérifier qu'il est bien enregistré avec les informations saisies.

**Acceptance Scenarios**:

1. **Given** une session vide, **When** l'organisateur inscrit « Alice Martin » avec l'e-mail « alice@exemple.fr », **Then** l'inscription est acceptée et le participant est enregistré avec son nom et son e-mail.
2. **Given** une session vide, **When** l'organisateur inscrit « Bob Durand » sans e-mail, **Then** l'inscription est acceptée et le participant est enregistré sans e-mail.
3. **Given** une session quelconque, **When** l'organisateur tente d'inscrire un participant sans nom (absent ou composé uniquement d'espaces), **Then** l'inscription est refusée avec un message indiquant que le nom est obligatoire, et la liste des inscrits est inchangée.

---

### User Story 2 - Consulter la liste des inscrits (Priority: P1)

L'organisateur consulte la liste de tous les participants inscrits à la session.

**Why this priority**: l'organisateur doit pouvoir vérifier qui est inscrit ; cette fonction rend les inscriptions visibles et contrôlables.

**Independent Test**: inscrire deux participants puis consulter la liste ; les deux y figurent.

**Acceptance Scenarios**:

1. **Given** une session sans inscrit, **When** l'organisateur consulte la liste, **Then** il obtient une liste vide.
2. **Given** trois participants inscrits, **When** l'organisateur consulte la liste, **Then** les trois participants apparaissent, dans leur ordre d'inscription, avec leur nom et leur e-mail éventuel.

---

### User Story 3 - Refuser les inscriptions au-delà de la capacité (Priority: P1)

La session accepte au maximum 20 participants. Toute inscription qui ferait dépasser ce seuil est refusée.

**Why this priority**: c'est la règle métier centrale de la session.

**Independent Test**: inscrire 20 participants, puis tenter d'en inscrire un 21e ; la 21e demande est refusée.

**Acceptance Scenarios**:

1. **Given** 19 participants inscrits, **When** l'organisateur inscrit un 20e participant, **Then** l'inscription est acceptée.
2. **Given** 20 participants inscrits, **When** l'organisateur tente d'inscrire un 21e participant, **Then** l'inscription est refusée avec un message indiquant que la session est complète, et la liste reste à 20 inscrits.

---

### User Story 4 - Retirer un participant (Priority: P2)

L'organisateur retire un participant de la session. La place libérée peut être réutilisée par une nouvelle inscription.

**Why this priority**: utile pour corriger une erreur ou gérer un désistement, mais secondaire par rapport à l'inscription et à la consultation.

**Independent Test**: inscrire un participant, le retirer, puis constater qu'il ne figure plus dans la liste.

**Acceptance Scenarios**:

1. **Given** un participant inscrit, **When** l'organisateur le retire, **Then** il ne figure plus dans la liste des inscrits.
2. **Given** un participant inconnu de la session, **When** l'organisateur tente de le retirer, **Then** l'opération est refusée avec un message indiquant que ce participant n'existe pas, et la liste est inchangée.
3. **Given** 20 participants inscrits, **When** l'organisateur en retire un puis inscrit un nouveau participant, **Then** la nouvelle inscription est acceptée.

---

### Edge Cases

- Nom composé uniquement d'espaces : traité comme un nom absent (inscription refusée).
- Demande d'inscription illisible ou incomplète (contenu vide ou mal formé) : traitée comme un nom absent (« le nom est obligatoire »), liste inchangée.
- 21e inscription alors que la session est complète : refusée, sans modifier la liste.
- Plusieurs inscriptions valides simultanées alors qu'il ne reste qu'une place (19 inscrits) : exactement une est acceptée, les autres sont refusées comme session complète ; la liste compte 20 inscrits.
- Inscription sans nom valide alors que la session est complète : refusée pour nom manquant (« le nom est obligatoire »), et non pour session complète ; la liste est inchangée.
- Retrait d'un participant d'une session complète : une place se libère immédiatement.
- Retrait d'un participant déjà retiré ou jamais inscrit : refusé comme participant inexistant.
- Retrait avec un identifiant qui n'a aucun sens (par exemple des lettres) : même refus que pour un participant inexistant (« ce participant n'existe pas »), liste inchangée.
- Deux participants portant le même nom : autorisés (ils restent distincts).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Le système DOIT permettre à l'organisateur d'inscrire un participant en fournissant un nom et, de façon facultative, une adresse e-mail.
- **FR-002**: Le système DOIT refuser l'inscription d'un participant dont le nom est absent, vide ou composé uniquement d'espaces, ou dont la demande est illisible ou incomplète au point qu'aucun nom n'en ressort, avec un message d'erreur explicite, sans modifier la liste des inscrits. Cette vérification est prioritaire : elle s'applique même lorsque la session est complète, le message indiquant alors que le nom est obligatoire.
- **FR-003**: Le système DOIT accepter l'inscription d'un participant sans adresse e-mail.
- **FR-004**: Le système DOIT attribuer à chaque participant inscrit un identifiant unique, utilisable ensuite pour le retirer.
- **FR-005**: Le système DOIT permettre à l'organisateur de consulter la liste complète des participants inscrits, dans leur ordre d'inscription, avec leur identifiant, leur nom et leur e-mail éventuel.
- **FR-006**: Le système DOIT présenter une liste vide lorsqu'aucun participant n'est inscrit.
- **FR-007**: Le système DOIT limiter la session à 20 participants au maximum et refuser, avec un message indiquant que la session est complète, toute inscription valide qui ferait dépasser ce seuil, sans modifier la liste des inscrits. Une inscription dont le nom est invalide reçoit le refus de FR-002, même si la session est complète. Lorsque plusieurs inscriptions valides sont demandées en même temps pour les places restantes, seules celles pour lesquelles une place existe sont acceptées ; les autres reçoivent le refus « session complète », quel que soit l'ordre d'arrivée.
- **FR-008**: Le système DOIT accepter l'inscription lorsque la session compte moins de 20 participants, y compris pour la 20e place.
- **FR-009**: Le système DOIT permettre à l'organisateur de retirer un participant inscrit, qui ne figure alors plus dans la liste.
- **FR-010**: Le système DOIT refuser, avec un message indiquant que le participant n'existe pas, le retrait d'un participant inconnu, y compris lorsque l'identifiant fourni n'a aucun sens (par exemple des lettres au lieu d'un numéro), sans modifier la liste.
- **FR-011**: Le système DOIT libérer la place d'un participant retiré, de sorte qu'une nouvelle inscription soit de nouveau possible si la session était complète.

### Key Entities

- **Participant**: personne inscrite à la session. Attributs : identifiant unique, nom (obligatoire), adresse e-mail (facultative).
- **Session**: unique session de formation, qui regroupe les participants inscrits, avec une capacité maximale de 20.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un organisateur inscrit un participant en une seule action, et celui-ci apparaît immédiatement dans la liste.
- **SC-002**: 100 % des inscriptions demandées au-delà de la 20e sont refusées ; la liste ne dépasse jamais 20 inscrits, y compris lorsque plusieurs inscriptions sont demandées en même temps pour la dernière place.
- **SC-003**: 100 % des inscriptions sans nom valide sont refusées avec un message compréhensible.
- **SC-004**: Après un retrait, le participant disparaît de la liste et le nombre de places disponibles augmente de 1.
- **SC-005**: Chacune des exigences FR-001 à FR-011 est vérifiée par au moins un test automatisé qui cite son identifiant.

## Assumptions

- Il n'existe qu'une seule session ; la gestion de plusieurs sessions est hors périmètre.
- L'organisateur est le seul utilisateur ; aucune authentification ni gestion de droits n'est prévue.
- Il n'y a pas de liste d'attente : une inscription refusée pour cause de session complète est simplement perdue.
- Les données ne sont conservées que pendant l'exécution de l'application (pas de conservation durable).
- Deux participants peuvent porter le même nom ; aucune détection de doublon n'est faite.
- L'adresse e-mail, lorsqu'elle est fournie, n'est pas contrôlée au-delà de sa saisie.
- Les participants ne sont pas modifiables après inscription (seuls l'inscription, la consultation et le retrait sont prévus).
