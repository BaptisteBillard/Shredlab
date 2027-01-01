# Shredlab : plan de la V1

Ce plan découpe `docs/SPEC.md` en 12 PR, plus deux ajouts (02 bis et 06 bis). Une section = une issue = une PR.
Les références Q renvoient aux [réponses et questions](#réponses-et-questions) en fin de document. Questions ouvertes : Q26 et Q27.

## Principes de découpage
- **`core/rules` à part.** Les règles sont livrées dans des PR dédiées (02, 02 bis, 03, 10), qui ne modifient que ce module, ses tests et les documents. Les autres PR appellent les règles sans en contenir.
- **La sèche d'abord.** L'application est utilisable de bout en bout dès la PR 08, avec un seul mode.
- **Un composant par décision.** Les composants listés dans « Décisions provisoires » de la spécification ont chacun leur interface, leur fichier et leurs tests aux limites. Un seul fichier les assemble, un seul contient les valeurs par défaut.
- **Un mode n'est proposé à l'écran que lorsque sa règle existe.**
- **Des commits séparés.** Dans chaque PR, un commit par point de la liste « Contenu », pour garder une relecture facile.
- **Critère commun à toutes les PR :** `./gradlew lintDevDebug test assembleDevDebug` passe, et aucune donnée de santé réelle n'apparaît dans les tests ou les logs.

## Vue d'ensemble
| PR | Titre | Dépend de |
| --- | --- | --- |
| 01 | Socle du projet | – |
| 02 | Règles communes (`core/rules`) | 01 |
| 02 bis | Révision : poids et volume seulement (documents, `core/rules`) | 02 |
| 03 | Règles de la sèche (`core/rules`) | 02 bis |
| 04 | Base de données | 01 |
| 05 | Source de santé (`core/health`) | 01 |
| 06 | Synchronisation et écran Connexion santé | 04, 05 |
| 06 bis | Saisie manuelle du poids | 06 |
| 07 | Profil, démarrage de la sèche et bilan | 03, 06 bis |
| 08 | Écran Aujourd'hui | 07 |
| 09 | Séances | 08 |
| 10 | Règles des autres modes (`core/rules`) | 03 |
| 11 | Autres modes et réglages des règles | 09, 10 |
| 12 | Évolution, export et version finale | 11 |

**Jalon 1, après la PR 08 :** sèche utilisable, bilan hebdomadaire expliqué.

**Jalon 2, après la PR 11 :** les quatre modes et tous les réglages.

**Jalon 3, après la PR 12 :** V1 terminée.

## Ordre de travail
1. Fusionner 02 bis, puis 04, puis 05. 04 et 05 modifient toutes deux `gradle/libs.versions.toml` : la seconde fusionnée garde les lignes des deux.
2. 03 et 06, en parallèle, puis 06 bis.
3. 07 (après la réponse à Q26), puis 08 : première version à essayer sur téléphone.
4. 09 et 10, en parallèle.
5. 11 (après la réponse à Q27), puis 12.

## Détail

### 01. Socle du projet
Dépend de : –

**Contenu**
- Projet Gradle : modules `app`, `core/rules`, `core/domain`, `core/data`, `core/health`, catalogue de versions, Hilt, flavors `dev`, `staging`, `prod`.
- Intégration continue : les trois commandes à chaque PR (mise en place initiale de `.github/`).
- Thème Material 3 et navigation vers les cinq écrans, encore vides.

**Vérification**
- L'intégration continue est verte sur la PR.
- Les trois flavors s'installent côte à côte ; chaque écran est accessible, retour compris.
- `core/rules` est un module Kotlin pur, sans dépendance Android.

### 02. Règles communes (`core/rules`)
Dépend de : 01

**Contenu**
- Types d'entrée et de sortie, raison de la cible, version des règles, fichier des paramètres par défaut, point d'assemblage.
- Tendance et dépense : `WeightTrendEstimator`, `ExpenditureEstimator`.
- Cible : plancher Mifflin-St Jeor, `TargetLimiter`.
- Conditions du bilan : `ReviewSchedule`, `StableWeightRule`.

**Vérification**
- Tests aux limites : 2 et 3 pesées sur 5 jours, 9 et 10 jours avec une cible sur 14, jours 4, 5, 6, 7, 13 et 14, seuil de poids stabilisé.
- Journée en cours exclue, une raison distincte par blocage.
- Plancher homme et femme, prioritaire sur la limite de 200 kcal.
- Un composant se remplace par un faux dans un test.

### 02 bis. Révision : poids et volume seulement
Dépend de : 02

**Contenu**
- Documents : ni nourriture consommée, ni macros, ni pas, ni ressenti, ni rythme visé.
- `core/rules` : la dépense se déduit des cibles en vigueur ; les composants devenus inutiles sont supprimés.

**Vérification**
- Tests des règles restantes, version des règles augmentée.

### 03. Règles de la sèche (`core/rules`)
Dépend de : 02 bis

**Contenu**
- `CuttingRule` : garder, baisser, remonter selon le rythme.

**Vérification**
- Tests à chaque seuil du tableau.
- Pesées manquantes : aucun changement, avec explication.
- Première baisse de 200 kcal au début de la phase.

### 04. Base de données
Dépend de : 01

**Contenu**
- Schéma Room version 1 : les six tables, avec identifiant utilisateur partout, DAO, export du schéma.
- `daily_metrics` : date et poids. Séances : date et séries par muscle.
- Dépôts et conversions vers `core/domain`, paramètres modifiés lus dans `user_profile`.

**Vérification**
- Tests des DAO ; schéma JSON versionné, base des futurs tests de migration.
- Un paramètre absent prend sa valeur par défaut.

### 05. Source de santé (`core/health`)
Dépend de : 01

**Contenu**
- Interface `HealthSource` et implémentation factice, avec scénarios (sèche normale, données manquantes, perte rapide).
- Health Connect : disponibilité, une seule permission, la lecture du poids, écran de justification exigé par Android.
- Health Connect : lecture de la première pesée du jour.

**Vérification**
- `dev` fonctionne sans Health Connect.
- Health Connect absent ou à mettre à jour, permission refusée.
- Regroupement par jour, fuseau et changement d'heure, pagination.
- Essai sur téléphone : poids bien lu (possible avec l'écran de la PR 06).

### 06. Synchronisation et écran Connexion santé
Dépend de : 04, 05

**Contenu**
- Synchronisation du poids vers `daily_metrics` à l'ouverture et à la demande, date de dernière synchronisation.
- Écran Connexion santé.

**Vérification**
- Relancer ne crée pas de doublon ; une correction ou suppression à la source est reprise.
- L'écran couvre tous les états de Health Connect prévus à la PR 05.

### 06 bis. Saisie manuelle du poids
Dépend de : 06

**Contenu**
- Base : poids saisi, séparé du poids lu ; schéma version 2 et sa migration.
- Dépôt : un seul poids par jour pour le reste de l'application, le poids saisi en priorité.
- Écran Saisir un poids, accessible depuis Aujourd'hui : ajouter, modifier, supprimer.

**Vérification**
- Migration testée : les poids déjà lus sont conservés.
- Une synchronisation n'efface ni ne modifie un poids saisi ; le supprimer fait revenir le poids lu.
- Saisie possible un jour sans pesée ; poids invalide et date future refusés ; valeurs conservées après redémarrage.

### 07. Profil, démarrage de la sèche et bilan
Dépend de : 03, 06 bis

**Contenu**
- Réglages : taille, date de naissance, sexe.
- Démarrer la sèche : poids de référence, cible de départ. Au premier lancement, saisie manuelle de la première cible (Q25).
- Calories supposées consommées chaque jour : cible acceptée en vigueur, transmise aux règles.
- Cas d'usage du bilan : rassemble les données, appelle les règles, enregistre la proposition.

**Vérification**
- Première cible saisie appliquée telle quelle, refusée sous le plancher.
- Saisie invalide refusée ; valeurs conservées après redémarrage.
- Chaque cible est enregistrée avec raison, version des règles et paramètres.
- Rejouer un bilan ne crée pas de doublon ; données insuffisantes expliquées.

### 08. Écran Aujourd'hui
Dépend de : 07

**Contenu**
- Cible, poids et tendance, date du prochain bilan, raison de la cible.
- Accepter la cible proposée ou garder l'ancienne.

**Vérification**
- États complet, sans phase, données manquantes, jamais synchronisé.
- Accepter et refuser mettent à jour le statut de la cible.

### 09. Séances
Dépend de : 08

**Contenu**
- Écran Ajouter une séance : date, séries par muscle.
- Modification et suppression d'une séance.
- Archivage seulement : le volume n'entre dans aucune règle.

**Vérification**
- Nombre de séries invalide refusé, plusieurs séances le même jour.
- Une séance enregistrée, modifiée ou supprimée se relit correctement après redémarrage.

### 10. Règles des autres modes (`core/rules`)
Dépend de : 03

**Contenu**
- `MaintenanceRule`.
- `ReverseDietRule`, retour direct au maintien compris.
- `BulkingRule`.

**Vérification**
- Maintien : écart de 1 % dans les deux sens.
- Reverse diet : hausse sous et au-dessus de 0,25 % ; fin du mode ; aucun blocage pendant les 14 premiers jours.
- Prise de masse : trop lent, proche, au-dessus du maximum.

### 11. Autres modes et réglages des règles
Dépend de : 09, 10

**Contenu**
- Choix entre les quatre modes, cible de départ de chacun.
- Suggestions : pause au maintien au plancher, passage au maintien en fin de reverse diet.
- Réglages : tous les paramètres des règles, retour aux valeurs par défaut.

**Vérification**
- Aucun changement de mode sans action de l'utilisateur.
- Bornes de saisie, plancher non désactivable ; les cibles passées gardent leurs anciens paramètres.

### 12. Évolution, export et version finale
Dépend de : 11

**Contenu**
- Écran Évolution : courbes de poids, cible calorique et volume par muscle (Vico).
- Export : copie du fichier SQLite vers un emplacement choisi par l'utilisateur, sans import.
- Recette sur téléphone en `staging`, corrections mineures, version `prod` en APK signé, clé hors du dépôt.

**Vérification**
- Aucune donnée, jours manquants, longue période, plusieurs séances le même jour.
- Le fichier exporté se relit ; annulation et manque de place gérés.
- Liste de recette suivie avec Health Connect réel.

## Hors V1
Suivi de la nourriture consommée (Yazio ou autre), macronutriments, alertes sur le volume, pas, ressenti et commentaire de séance, rythme visé, import CSV Hevy, serveur, IA, gestion de plusieurs utilisateurs à l'écran. Les notifications ne figurent pas dans la spécification et ne sont donc pas prévues.

## Réponses et questions

### Réponses reçues
| Question | Réponse |
| --- | --- |
| Q1. Nom de la spécification | Renommée en `docs/SPEC.md` |
| Q2. Dépendances ajoutées | Acceptées : Navigation Compose, KSP, kotlinx.serialization, JUnit, coroutines-test, Room testing, Robolectric |
| Q3. Permissions santé | Une lecture seulement (poids), synchronisation à l'ouverture et à la demande |
| Saisie du poids | Possible à la main, en plus de Health Connect ; le poids saisi l'emporte |
| Q4. Validation de la cible | L'utilisateur accepte ou garde l'ancienne |
| Q5. Poids visé et fin de phase | Non enregistrés : l'utilisateur juge et change de mode |
| Q6. Source de nutrition | Aucune : les calories consommées sont supposées égales à la cible. Remplace la première réponse (Yazio, via Health Connect). Macronutriments retirés |
| Q15. Séances | Plusieurs par jour possibles, modifiables et supprimables |
| Q22. Bornes des paramètres | Tout est réglable dans des bornes raisonnables ; plancher non désactivable |
| Q23. Export | Copie du fichier SQLite, sans import ; sauvegarde automatique Android désactivée |
| Q24. Installation | APK installé directement, clé de signature hors du dépôt |
| Q25. Toute première cible | Saisie manuelle au premier lancement |
| Données suivies | Poids et volume d'entraînement par muscle uniquement. Seul le poids sert au calcul ; le volume est archivé |

### Questions ouvertes
**Q26. Premier lancement sans assez de pesées (avant la PR 07).** Le plancher de sécurité demande un poids tendance, donc 3 pesées sur 5 jours. Que faire s'il en manque ?
- Demander aussi le poids du jour au premier lancement, pour calculer le plancher (recommandé).
- Attendre 3 pesées avant de pouvoir commencer.

**Q27. Passage au maintien sans dépense estimée (avant la PR 11).** L'estimation demande 10 jours avec une cible sur 14, et des pesées aux deux bouts de la période. Quelle cible de départ sinon ?
- Garder la dernière cible jusqu'à ce que l'estimation soit possible (recommandé).
- Demander une saisie manuelle.

### Décisions provisoires
L'utilisateur a demandé des choix arbitraires, appuyés sur la littérature quand elle existe, et faciles à modifier. Le détail est dans « Décisions provisoires » de `docs/SPEC.md`.

| Question | Composant |
| --- | --- |
| Q8. Démarrage sans assez de données | `ExpenditureEstimator` |
| Q9. Base des pourcentages | `WeightTrendEstimator` |
| Q10. Limite de 200 kcal et changement de mode | `TargetLimiter` |
| Q12. Quatorze premiers jours | `ReviewSchedule` |
| Q13, Q14. Zone non couverte et montant en sèche | `CuttingRule` |
| Q18. Maintien | `MaintenanceRule` |
| Q19. Poids stable | `StableWeightRule` |
| Q20. Zones non couvertes en reverse diet | `ReverseDietRule` |
| Q21. Prise de masse | `BulkingRule` |
