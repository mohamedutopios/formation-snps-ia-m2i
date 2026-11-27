# Data Model: Gestion des participants d'une session

## Participant

Personne inscrite à la session.

| Attribut | Type | Obligatoire | Règles |
|----------|------|-------------|--------|
| id | entier long | oui (attribué par le système) | unique ; séquence 1, 2, 3… ; jamais réutilisé ; non fourni par l'organisateur |
| nom | texte | oui | ni absent, ni vide, ni composé uniquement d'espaces (FR-002) ; conservé tel que reçu ; non unique (homonymes autorisés) |
| email | texte | non | peut être absent ou nul (FR-003) ; aucun contrôle de format ; conservé tel que reçu |

## Session

Session unique, représentée par la collection des participants inscrits.

| Attribut | Valeur | Règles |
|----------|--------|--------|
| participants | collection ordonnée par id croissant | taille maximale 20 (FR-007, FR-008) |
| capacité maximale | 20 | constante |
| prochain id | compteur | augmente à chaque inscription acceptée ; jamais décrémenté |

## Cycle de vie d'un participant

```text
(inexistant) --inscription acceptée--> inscrit --retrait--> (retiré = inexistant)
```

- Inscription refusée (nom invalide ou session pleine) : aucun changement d'état, le compteur
  d'`id` n'avance pas.
- Un participant n'est pas modifiable après inscription.
- Retrait : le participant disparaît, la place est libérée (FR-011), son `id` n'est pas réutilisé.

## Invariants

- Le nombre de participants est toujours compris entre 0 et 20.
- Les `id` des participants présents sont distincts.
- La liste est toujours présentée triée par `id` croissant.
