<!--
Sync Impact Report
- Version change: (gabarit non rempli) → 1.0.0
- Principes modifiés : aucun renommage (gabarit initial → 4 principes définis)
- Sections ajoutées : Principes fondamentaux I à IV, Socle technique, Gouvernance
- Sections supprimées : emplacement du 5e principe (4 principes demandés), section
  « workflow » fusionnée dans « Socle technique et qualité »
- TODO différés : aucun
-->
# Progression Constitution

## Core Principles

### I. Tests d'abord (NON NÉGOCIABLE)

Chaque exigence FR-xxx de `spec.md` MUST être vérifiée par au moins un test automatisé
dont le `@DisplayName` cite l'identifiant de cette exigence (ex. « FR-003 : ... »).
Les tests sont écrits avant le code qu'ils vérifient. Une exigence sans test citant son
identifiant est considérée comme non livrée.

### II. Simplicité

Le stockage MUST être en mémoire (aucune base de données). Aucune dépendance ne MUST
être ajoutée au `pom.xml` fourni. Toute solution plus complexe que le strict nécessaire
est refusée.

### III. Contrat d'API explicite

Les endpoints et les codes HTTP MUST être écrits dans `plan.md` avant d'être codés.
Les codes de réponse d'erreur sont normalisés :
- entrée invalide → 400 ;
- ressource inconnue → 404 ;
- règle métier violée → 409.

### IV. Rien sans spécification

Aucun comportement MUST être ajouté au code sans exigence correspondante dans `spec.md`.
Tout besoin nouveau passe d'abord par une mise à jour de la spécification.

## Socle technique et qualité

- Java 21, Spring Boot 4.2, Maven.
- Le build Maven MUST être vert (compilation et tous les tests) avant tout commit.

## Governance

- La constitution prévaut sur toute autre pratique du projet.
- Procédure d'amendement : modification documentée de ce fichier, avec rapport d'impact
  et message de commit explicite.
- Politique de versionnage (SemVer) : toute modification MUST incrémenter la version.
  MAJOR : suppression ou redéfinition incompatible d'un principe ; MINOR : ajout d'un
  principe ou section, ou extension substantielle ; PATCH : clarification ou reformulation.
- Revue de conformité : chaque livraison MUST vérifier les quatre principes (tests citant
  les FR, pas de dépendance ajoutée, contrat dans `plan.md`, aucun comportement hors spec)
  et le build vert.

**Version**: 1.0.0 | **Ratified**: 2026-11-24 | **Last Amended**: 2026-11-24
