# Quickstart : validation de la gestion des participants

## Prérequis

- JDK 21 et Maven installés.
- Branche `001-session-participants`, `pom.xml` inchangé.

## 1. Valider par les tests automatisés

```bash
mvn verify
```

Résultat attendu : build vert ; la classe `ParticipantApiTest` exécute au moins un test par
exigence FR-001 à FR-011 (chaque `@DisplayName` commence par `FR-xxx`). Voir la matrice dans
[plan.md](plan.md).

## 2. Valider à la main (optionnel)

Démarrer l'application :

```bash
mvn spring-boot:run
```

Scénario (contrat détaillé dans [contracts/api.md](contracts/api.md)) :

| Étape | Requête | Résultat attendu |
|-------|---------|------------------|
| 1 | `GET /participants` | 200, `[]` |
| 2 | `POST /participants` `{"nom":"Alice Martin","email":"alice@exemple.fr"}` | 201, `id` = 1 |
| 3 | `POST /participants` `{"nom":"Bob Durand"}` | 201, `email` = `null` |
| 4 | `POST /participants` `{"nom":"  "}` | 400, message sur le nom |
| 5 | `GET /participants` | 200, deux inscrits triés par `id` |
| 6 | `DELETE /participants/1` | 204 |
| 7 | `DELETE /participants/1` | 404 |
| 8 | 20 inscriptions, puis une 21e | 21e : 409 « La session est complète » |
| 9 | `DELETE` d'un inscrit, puis `POST` | 204 puis 201 |
| 10 | Session complète, puis `POST` `{"nom":" "}` | 400 (le nom invalide l'emporte sur 409) |
| 11 | `POST /participants` avec le corps `{` | 400, « Le nom est obligatoire » |
| 12 | `DELETE /participants/abc` | 404, « Le participant n'existe pas » |

Modèle de données : [data-model.md](data-model.md).
