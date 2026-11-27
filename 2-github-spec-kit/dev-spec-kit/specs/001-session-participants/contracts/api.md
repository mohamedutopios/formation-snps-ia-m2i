# Contrat d'API : participants

Source de vérité : la section « Contrat d'API » de [plan.md](../plan.md). Ce fichier en donne
la vue détaillée, avec des exemples d'échange. Format : JSON.

## Schémas

**ParticipantRequest** (corps du POST)

| Champ | Type | Obligatoire |
|-------|------|-------------|
| nom | chaîne | oui (non vide, non blanc) |
| email | chaîne | non (absent ou `null` accepté) |

**Participant** (réponse)

| Champ | Type | Remarque |
|-------|------|----------|
| id | entier long | attribué par le système |
| nom | chaîne | |
| email | chaîne ou `null` | `null` si non fourni |

**Erreur** : `{ "message": "<texte>" }`

## POST /participants

| Cas | FR | Code | Corps |
|-----|----|------|-------|
| Inscription acceptée | FR-001, FR-004, FR-008 | 201 | Participant |
| Sans e-mail | FR-003 | 201 | Participant (`email` = `null`) |
| Nom absent, vide ou blanc | FR-002 | 400 | `{"message":"Le nom est obligatoire"}` |
| Corps illisible ou mal formé (aucun nom extractible) | FR-002 | 400 | `{"message":"Le nom est obligatoire"}` |
| Session pleine (20 inscrits), nom valide | FR-007 | 409 | `{"message":"La session est complète"}` |
| Session pleine (20 inscrits), nom invalide | FR-002, FR-007 | 400 | `{"message":"Le nom est obligatoire"}` (le nom invalide l'emporte) |

Exemple :

```http
POST /participants
Content-Type: application/json

{"nom":"Alice Martin","email":"alice@exemple.fr"}
```

```http
HTTP/1.1 201
Content-Type: application/json

{"id":1,"nom":"Alice Martin","email":"alice@exemple.fr"}
```

## GET /participants

| Cas | FR | Code | Corps |
|-----|----|------|-------|
| Aucun inscrit | FR-006 | 200 | `[]` |
| Des inscrits | FR-005 | 200 | tableau de Participant trié par `id` croissant |

## DELETE /participants/{id}

| Cas | FR | Code | Corps |
|-----|----|------|-------|
| Participant retiré (la place est libérée) | FR-009, FR-011 | 204 | aucun |
| `id` inconnu ou déjà retiré | FR-010 | 404 | `{"message":"Le participant n'existe pas"}` |
| `id` sans sens (par exemple `abc`) | FR-010 | 404 | `{"message":"Le participant n'existe pas"}` |

## Règles transverses

- 400 = entrée invalide ; 404 = ressource inconnue ; 409 = règle métier violée (constitution,
  principe III).
- Une réponse d'erreur ne modifie jamais la liste des inscrits.
- Inscriptions simultanées pour les dernières places : seules celles qui disposent d'une place
  obtiennent 201, les autres 409 (FR-007).
- Aucune authentification.
