# Projet catalogue

API REST de consultation d'un catalogue de produits — Java 21, Spring Boot 4.2, Maven.
Code : `src/main/java/fr/formation/catalogue/`. Tests : `src/test/java/fr/formation/catalogue/`.

## Commandes
- Compiler : `mvn -B -ntp compile`
- Tests : `mvn -B -ntp test`

## Conventions
- Le test d'un contrôleur ne démarre que la couche web : `@WebMvcTest` et `MockMvc`.
- Tout ce qu'il faut pour tester est déjà dans `pom.xml` : ne pas le modifier.
- Ne pas modifier le code de `src/main/`.
