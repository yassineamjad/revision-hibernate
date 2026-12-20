# Révision — Gestion commerciale avec Hibernate & JPA

Ce projet regroupe révision commerciale et les exercices de programmation communs aux labs 159 et 160. Les tests créent des données fictives puis vérifient chaque jeu de requêtes.

- Commerce : catégories, produits, clés composées des lignes de commande, héritage JOINED, pagination et rapport des ventes par mois.
- Stock : produits par catégorie, par dates de commande et par commande, ainsi qu’un seuil de prix via requête nommée.
- Projets : responsable, tâche planifiée ou réalisée, période et seuil de coût.
- État civil : dix femmes, cinq hommes et des mariages fictifs, avec requêtes paramétrées JPQL, SQL et Criteria.

Exécutez `mvn test`. Les tests utilisent H2. Pour MySQL, créez une base de TP vide et indiquez `DB_URL`, `DB_USERNAME` et `DB_PASSWORD`. Lancez `mvn spring-boot:run` pour le servlet `http://127.0.0.1:18407/rapports/ventes?mois=2025-01`.
