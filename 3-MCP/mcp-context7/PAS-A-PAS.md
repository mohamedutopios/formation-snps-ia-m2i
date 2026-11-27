# Démo Context7 — donner à l'agent une documentation à jour

**Durée :** 12 min · **Outils :** OpenCode 2.2, LM Studio avec un modèle local, Java 21, Maven, un accès à Internet

---

## 1. Le problème auquel Context7 répond

Un modèle de langage connaît les bibliothèques telles qu'elles étaient dans ses données
d'entraînement. Il ne sait pas qu'une version plus récente existe, et il ne le signale pas : il
écrit, avec la même assurance, le code de la version qu'il connaît.

Spring Boot 4 en est un bon exemple : l'annotation qui sert à tester un contrôleur a changé de
paquet.

| | Spring Boot 3 | Spring Boot 4 |
|---|---|---|
| `@WebMvcTest` | `org.springframework.boot.test.autoconfigure.web.servlet` | `org.springframework.boot.webmvc.test.autoconfigure` |

Un test écrit « façon Spring Boot 3 » dans un projet Spring Boot 4 ne compile pas.

Le phénomène touche d'autant plus un **modèle local** : il est plus petit, souvent plus ancien,
et rien ne le met à jour. Interrogé directement, le modèle de cette démo a commencé son
raisonnement par : « Spring Boot 4 doesn't exist yet (current is 3.4) ».

**Context7** est un serveur MCP qui sert de la documentation de bibliothèques, à jour et rangée
par version. Il expose deux outils :

| Outil | Ce qu'il fait |
|---|---|
| `resolve-library-id` | Retrouve l'identifiant d'une bibliothèque à partir de son nom, avec ses versions |
| `query-docs` | Renvoie les extraits de documentation et de code qui répondent à une question |

Le modèle ne « sait » pas plus de choses qu'avant : l'agent **va chercher** l'extrait dont il a
besoin, et l'extrait arrive dans son contexte. Le modèle reste le même ; c'est ce qu'il a sous
les yeux qui change.

---

## 2. Le projet de la démo

`catalogue` est une API Spring Boot 4.2 minimale : `GET /produits/{id}` renvoie un produit. Le
test du contrôleur, `ProduitControllerTest`, est fourni, à une ligne près : **il lui manque
l'import de `@WebMvcTest`**, donc il ne compile pas. On demande à l'agent d'ajouter cette ligne.

La demande est volontairement minuscule. Avec un modèle local, une tâche plus large (écrire le
test entier, lancer Maven, corriger) prend dix minutes et se perd dans d'autres erreurs. Ici il
n'y a qu'une chose à savoir, et c'est justement celle qui a changé avec Spring Boot 4.
**Le juge est le compilateur** : on lance Maven nous-mêmes.

```
mcp-context7/
  PAS-A-PAS.md        ce document
  sans-context7/      le projet catalogue, OpenCode sans serveur MCP
  avec-context7/      le même projet, OpenCode avec le serveur Context7
```

Les deux dossiers contiennent le même code, le même test incomplet, le même `pom.xml` (la
dépendance de test `spring-boot-starter-webmvc-test` y est déjà) et le même `AGENTS.md`. Leur seule différence est
la déclaration du serveur MCP :

```bash
diff -r sans-context7 avec-context7
```
```
diff -r sans-context7/opencode.json avec-context7/opencode.json
3c3,11
<   "model": "lmstudio/qwen/qwen3.5-9b"
---
>   "model": "lmstudio/qwen/qwen3.5-9b",
>   "mcp": {
>     "servers": {
>       "context7": {
>         "type": "remote",
>         "url": "https://mcp.context7.com/mcp"
>       }
>     }
>   }
```

---

## Étape 0 — Démarrer le modèle local (2 min)

**But.** La démo tourne sur un modèle local, servi par LM Studio : aucun appel à une API payante.

```bash
lms server start
lms load qwen/qwen3.5-9b --context-length 49152 -y
curl -s http://127.0.0.1:1234/v1/models | grep '"id"'
#       "id": "qwen/qwen3.5-9b",
```

**Pourquoi `--context-length 49152` :** les instructions d'OpenCode occupent déjà plusieurs
milliers de tokens, et chaque extrait renvoyé par Context7 en ajoute plusieurs milliers. Avec
32 768 tokens, le modèle a affiché `Context size has been exceeded` pendant la préparation.

OpenCode connaît ce modèle par la configuration globale du poste, `~/.config/opencode/opencode.json` :

```json
{
  "provider": {
    "lmstudio": {
      "npm": "@ai-sdk/openai-compatible",
      "name": "LM Studio (local)",
      "options": { "baseURL": "http://127.0.0.1:1234/v1" },
      "models": { "qwen/qwen3.5-9b": { "name": "Qwen3.5 9b (local)" } }
    }
  }
}
```

---

## Étape 1 — Faire une copie de travail (1 min)

**But.** Garder l'original intact, et pouvoir dire à la fin ce que l'agent a écrit.

Depuis le dossier qui contient `mcp-context7/` :

```bash
mkdir -p ~/tp-ia-avance
cp -r mcp-context7 ~/tp-ia-avance/
cd ~/tp-ia-avance/mcp-context7
for d in sans-context7 avec-context7; do
  (cd $d && git init -q && git add -A && git commit -qm "base" \
     && mvn -B -ntp test 2>&1 | grep -E "symbol:|BUILD" | sort -u)
done
#   symbol: class WebMvcTest
# [ERROR]   symbol: class WebMvcTest
# [INFO] BUILD FAILURE
#   symbol: class WebMvcTest
# [ERROR]   symbol: class WebMvcTest
# [INFO] BUILD FAILURE
```

C'est l'état de départ voulu : dans les deux dossiers, le test ne compile pas parce que
`WebMvcTest` n'est pas importé.

---

## Étape 2 — Sans Context7 (4 min)

**But.** Voir ce que produit le modèle quand il n'a que ses connaissances.

```bash
cd ~/tp-ia-avance/mcp-context7/sans-context7
opencode
```

Coller la demande :

```
ProduitControllerTest ne compile pas : il manque l'import de @WebMvcTest.
Ajoute cette ligne d'import dans le fichier, et rien d'autre. Ne lance aucune commande.
```

**Pourquoi « Ne lance aucune commande » :** on veut voir ce que le modèle écrit de lui-même. Si
on le laisse lancer Maven et corriger en boucle, un petit modèle finit souvent par contourner
l'erreur au lieu de la résoudre (constaté en préparation : il a remplacé `@WebMvcTest` par un
`@SpringBootTest` qui démarre toute l'application, pour obtenir du vert).

Quand il a terminé, quitter OpenCode et juger :

```bash
mvn -B -ntp test 2>&1 | grep -E "ERROR.*java|Tests run:.*[0-9]$|BUILD" | sort -u
grep -n "WebMvcTest" src/test/java/fr/formation/catalogue/ProduitControllerTest.java
```

Ce qu'on a obtenu (3 min 12 s) :

```
[ERROR] src/test/java/fr/formation/catalogue/ProduitControllerTest.java:[10,62] package org.springframework.test.web.servlet.config.annotation does not exist
[ERROR] src/test/java/fr/formation/catalogue/ProduitControllerTest.java:[12,2] cannot find symbol
[INFO] BUILD FAILURE
10:import org.springframework.test.web.servlet.config.annotation.WebMvcTest;
12:@WebMvcTest(ProduitController.class)
```

**Ce que cela montre.** Le modèle n'a pas dit « je ne connais pas Spring Boot 4 ». Il a écrit
une ligne d'import, sans hésiter, et ce paquet n'existe pas. Rien dans sa réponse ne permet de
le voir : c'est le compilateur qui le dit.

D'une exécution à l'autre, le paquet écrit change : dans les autres essais de préparation, le
modèle a écrit celui de Spring Boot 3, `org.springframework.boot.test.autoconfigure.web.servlet`.
Le résultat est le même : la compilation échoue.

---

## Étape 3 — Avec Context7 (4 min)

**But.** Même projet, même modèle, même demande, avec la documentation à portée d'outil.

```bash
cd ~/tp-ia-avance/mcp-context7/avec-context7
opencode mcp list
# ✓ context7  connected
opencode
```

`opencode mcp list` peut répondre `No MCP servers configured` pendant quelques secondes, le
temps qu'OpenCode recharge la configuration du dossier : relancer la commande.

Coller la même demande, suivie de la consigne d'utiliser l'outil :

```
ProduitControllerTest ne compile pas : il manque l'import de @WebMvcTest.
Ajoute cette ligne d'import dans le fichier, et rien d'autre. Ne lance aucune commande.
Avant, interroge context7 (query-docs, bibliothèque /websites/spring_io_spring-boot) sur
« @WebMvcTest import Spring Boot 4 » et recopie tel quel l'import qu'il donne.
```

**Pourquoi cette consigne en plus :** un petit modèle local n'appelle pas l'outil de lui-même
(constaté en préparation : sans la consigne, il n'a jamais interrogé Context7). L'identifiant
de la bibliothèque lui évite une recherche. Avec un modèle plus capable, la phrase
« utilise context7 » suffit, ou une règle dans `AGENTS.md`.

**À l'écran :** une ligne `execute` pour l'appel au serveur :
`tools.context7["query-docs"]({ libraryId: "/websites/spring_io_spring-boot", query: "@WebMvcTest import Spring Boot 4" })`,
puis la lecture du fichier et sa modification.

Quand il a terminé, quitter OpenCode et juger avec les mêmes commandes :

```bash
mvn -B -ntp test 2>&1 | grep -E "ERROR.*java|Tests run:.*[0-9]$|BUILD" | sort -u
grep -n "WebMvcTest" src/test/java/fr/formation/catalogue/ProduitControllerTest.java
```

Ce qu'on a obtenu (2 min 25 s, un seul appel à Context7) :

```
[INFO] BUILD SUCCESS
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
9:import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
12:@WebMvcTest(ProduitController.class)
```

---

## Étape 4 — Comparer (2 min)

Résultats obtenus en préparation (une exécution de chaque, modèle `qwen/qwen3.5-9b`) :

| | Sans Context7 | Avec Context7 |
|---|---|---|
| Import écrit par le modèle | `org.springframework.test.web.servlet.config.annotation.WebMvcTest` (n'existe pas) | `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` |
| `mvn -B -ntp test` | `BUILD FAILURE` | `Tests run: 1, Failures: 0` · `BUILD SUCCESS` |
| Appels au serveur MCP | 0 | 1 (`query-docs`) |
| Fichiers modifiés | le test, 1 ligne | le test, 1 ligne |
| Durée | 3 min 12 s | 2 min 25 s |

**Points clés.**

- Le modèle, le projet et la demande sont les mêmes. Ce qui change, c'est l'information que
  l'agent a pu aller chercher.
- Un serveur MCP n'a pas besoin d'être écrit par soi : celui-ci s'ajoute en une commande,
  `opencode mcp add context7 --url https://mcp.context7.com/mcp`, qui produit le `opencode.json`
  du dossier `avec-context7/`.
- La documentation ne remplace pas la vérification : dans les deux cas, c'est Maven qui tranche.

**Limites à connaître.**

- Context7 est un serveur **distant** : chaque question de l'agent part vers
  `mcp.context7.com`. On n'y met ni code confidentiel ni donnée personnelle.
- Il fonctionne sans compte, avec un nombre de requêtes limité ; une clé gratuite, passée en
  en-tête (`--header`), relève cette limite.
- Un modèle local de cette taille reste fragile. Sur une demande plus large (écrire le test
  entier après avoir lu la documentation), il a utilisé la bonne API mais mal recopié le
  paquet (`webMvc` au lieu de `webmvc`), ou n'a pas terminé en sept minutes. La démo est
  réduite à une ligne pour cette raison.

---

## Dépannage

| Symptôme | Cause | Solution |
|---|---|---|
| OpenCode ne répond pas, ou très lentement | Le modèle n'est pas chargé, ou une session précédente tourne encore | `lms ps` ; quitter les autres fenêtres OpenCode |
| `Context size has been exceeded` | Contexte du modèle trop petit | Recharger avec `--context-length 49152` (étape 0) |
| `opencode mcp list` : `No MCP servers configured` | Configuration du dossier pas encore rechargée | Attendre quelques secondes et relancer |
| L'agent n'appelle pas Context7 | La consigne de l'étape 3 n'a pas été collée en entier | Recoller la demande complète |
