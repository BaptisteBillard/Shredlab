# Shredlab : plan de la V1

Ce plan découpe `docs/SPEC.md` en 12 PR. Une section = une issue = une PR.
Les références Q renvoient aux [réponses et questions](#réponses-et-questions) en fin de document. Seule une question encore ouverte bloque sa PR.

## Principes de découpage
- **`core/rules` à part.** Les règles sont livrées dans trois PR dédiées (02, 03, 10), qui ne modifient que ce module et ses tests. Les autres PR appellent les règles sans en contenir.
- **La sèche d'abord.** L'application est utilisable de bout en bout dès la PR 08, avec un seul mode.
- **Un composant par décision.** Les composants listés dans « Décisions provisoires » de la spécification ont chacun leur interface, leur fichier et leurs tests aux limites. Un seul fichier les assemble, un seul contient les valeurs par défaut.
- **Un mode n'est proposé à l'écran que lorsque sa règle existe.**
- **Des commits séparés.** Dans chaque PR, un commit par point de la liste « Contenu », pour garder une relecture facile.
- **Critère commun à toutes les PR :** `./gradlew lintDevDebug test assembleDevDebug` passe, et aucune donnée de santé réelle n'apparaît dans les tests ou les logs.

## Vue d'ensemble
| PR | Titre | Dépend de | Question ouverte |
| --- | --- | --- | --- |
| 01 | Socle du projet | – | – |
| 02 | Règles communes (`core/rules`) | 01 | – |
| 03 | Règles de la sèche (`core/rules`) | 02 | – |
| 04 | Base de données | 01 | – |
| 05 | Source de santé (`core/health`) | 01 | – |
| 06 | Synchronisation et écran Connexion santé | 04, 05 | – |
| 07 | Profil, démarrage de la sèche et bilan | 03, 06 | – |
| 08 | Écran Aujourd'hui | 07 | – |
| 09 | Séances | 08 | Q15 |
| 10 | Règles des autres modes (`core/rules`) | 03 | – |
| 11 | Autres modes et réglages des règles | 09, 10 | Q22 |
| 12 | Évolution, export et version finale | 11 | Q23, Q24 |

**Jalon 1, après la PR 08 :** sèche utilisable, bilan hebdomadaire expliqué.

**Jalon 2, après la PR 11 :** les quatre modes et tous les réglages.

**Jalon 3, après la PR 12 :** V1 terminée.

Les PR 02, 04 et 05 peuvent avancer en parallèle après la PR 01.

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
- Tendance et dépense : `DayCompletenessRule`, `WeightTrendEstimator`, `ExpenditureEstimator`.
- Cible et macros : formule de la cible, plancher Mifflin-St Jeor, `TargetLimiter`, `MacroSplitter`.
- Conditions du bilan : `ReviewSchedule`.

**Vérification**
- Tests aux limites : 2 et 3 pesées sur 5 jours, 9 et 10 jours complets sur 14, jours 6, 7, 13 et 14.
- Journée en cours exclue, correction manuelle prioritaire, une raison distincte par blocage.
- Plancher homme et femme, prioritaire sur la limite de 200 kcal ; glucides jamais négatifs ; total des macros égal à la cible, à l'arrondi près.
- Un composant se remplace par un faux dans un test.

### 03. Règles de la sèche (`core/rules`)
Dépend de : 02

**Contenu**
- `CuttingRule` : garder, baisser, remonter selon le rythme.
- `CuttingAlerts` : pas, ressenti, volume.
- `CuttingPriority` : ordre des situations.

**Vérification**
- Tests à chaque seuil du tableau, zone de 0,85 % à 1 % comprise.
- Chaque alerte seule, puis combinées ; données d'alerte absentes.
- Contradiction entre tableau et formule : calories gardées, avec explication.

### 04. Base de données
Dépend de : 01

**Contenu**
- Schéma Room version 1 : les six tables, avec identifiant utilisateur partout, DAO, export du schéma.
- Dépôts et conversions vers `core/domain`, paramètres modifiés lus dans `user_profile`.

**Vérification**
- Tests des DAO ; schéma JSON versionné, base des futurs tests de migration.
- Un paramètre absent prend sa valeur par défaut.

### 05. Source de santé (`core/health`)
Dépend de : 01

**Contenu**
- Interface `HealthSource` et implémentation factice, avec scénarios (sèche normale, données manquantes, perte rapide).
- Health Connect : disponibilité, trois permissions de lecture, écran de justification exigé par Android.
- Health Connect : lecture de la nutrition, des pas agrégés et de la première pesée du jour.

**Vérification**
- `dev` fonctionne sans Health Connect.
- Health Connect absent ou à mettre à jour, permission refusée ou partielle.
- Regroupement par jour, fuseau et changement d'heure, pagination.
- Essai sur téléphone avec Yazio : calories et macros bien lues.

### 06. Synchronisation et écran Connexion santé
Dépend de : 04, 05

**Contenu**
- Synchronisation vers `daily_metrics` à l'ouverture et à la demande, date de dernière synchronisation.
- Écran Connexion santé.
- Correction manuelle d'une journée complète.

**Vérification**
- Relancer ne crée pas de doublon ; une correction ou suppression à la source est reprise.
- L'écran couvre tous les états de Health Connect prévus à la PR 05.

### 07. Profil, démarrage de la sèche et bilan
Dépend de : 03, 06

**Contenu**
- Réglages : taille, date de naissance, sexe, rythme visé.
- Démarrer la sèche : rythme visé, poids de référence, cible de départ.
- Cas d'usage du bilan : rassemble les données, appelle les règles, enregistre la proposition.

**Vérification**
- Saisie invalide refusée ; valeurs conservées après redémarrage.
- Chaque cible est enregistrée avec raison, version des règles et paramètres.
- Rejouer un bilan ne crée pas de doublon ; données insuffisantes expliquées.

### 08. Écran Aujourd'hui
Dépend de : 07

**Contenu**
- Cible et macros, consommé, pas, poids et tendance, date du prochain bilan, raison de la cible.
- Accepter la cible proposée ou garder l'ancienne.

**Vérification**
- États complet, sans phase, données manquantes, jamais synchronisé.
- Accepter et refuser mettent à jour le statut de la cible.

### 09. Séances
Dépend de : 08

**Contenu**
- Écran Ajouter une séance : date, séries par muscle, ressenti, commentaire.
- Ressenti et volume transmis au bilan, alertes affichées.

**Vérification**
- Ressenti limité de 1 à 10, commentaire facultatif.
- Une baisse de ressenti ou de volume bloque bien une baisse de calories, de la saisie à l'écran Aujourd'hui.

### 10. Règles des autres modes (`core/rules`)
Dépend de : 03

**Contenu**
- `MaintenanceRule`.
- `StableWeightRule` et `ReverseDietRule`, retour direct au maintien compris.
- `BulkingRule`.

**Vérification**
- Maintien : écart de 1 % dans les deux sens.
- Reverse diet : hausse sous et au-dessus de 0,25 % ; fin du mode ; aucun blocage pendant les 14 premiers jours.
- Prise de masse : trop lent, proche, au-dessus du maximum.

### 11. Autres modes et réglages des règles
Dépend de : 09, 10

**Contenu**
- Choix entre les quatre modes, cible de départ de chacun.
- Suggestions : pause au maintien au plancher ou sur alerte, passage au maintien en fin de reverse diet.
- Réglages : tous les paramètres des règles, retour aux valeurs par défaut.

**Vérification**
- Aucun changement de mode sans action de l'utilisateur.
- Bornes de saisie ; les cibles passées gardent leurs anciens paramètres.

### 12. Évolution, export et version finale
Dépend de : 11

**Contenu**
- Écran Évolution : courbes de poids, calories, pas, volume et ressenti (Vico).
- Export de la base vers un fichier choisi par l'utilisateur.
- Recette sur téléphone en `staging`, corrections mineures, version `prod`.

**Vérification**
- Aucune donnée, jours manquants, longue période, plusieurs séances le même jour.
- Le fichier exporté se relit ; annulation et manque de place gérés.
- Liste de recette suivie avec Health Connect réel.

## Hors V1
Import CSV Hevy, serveur, IA, gestion de plusieurs utilisateurs à l'écran. Les notifications ne figurent pas dans la spécification et ne sont donc pas prévues.

## Réponses et questions

### Réponses reçues
| Question | Réponse |
| --- | --- |
| Q1. Nom de la spécification | Renommée en `docs/SPEC.md` |
| Q2. Dépendances ajoutées | Acceptées : Navigation Compose, KSP, kotlinx.serialization, JUnit, coroutines-test, Room testing, Robolectric |
| Q3. Permissions santé | Trois lectures seulement, synchronisation à l'ouverture et à la demande |
| Q4. Validation de la cible | L'utilisateur accepte ou garde l'ancienne |
| Q5. Poids visé et fin de phase | Non enregistrés : l'utilisateur juge et change de mode |
| Q6. Source de nutrition | Yazio, via Health Connect |

### Décisions provisoires
L'utilisateur a demandé des choix arbitraires, appuyés sur la littérature quand elle existe, et faciles à modifier. Le détail est dans « Décisions provisoires » de `docs/SPEC.md`.

| Question | Composant |
| --- | --- |
| Q7. Journée complète | `DayCompletenessRule` |
| Q8. Démarrage sans assez de données | `ExpenditureEstimator` |
| Q9. Base des pourcentages | `WeightTrendEstimator` |
| Q10. Limite de 200 kcal et changement de mode | `TargetLimiter` |
| Q11. Glucides négatifs | `MacroSplitter` |
| Q12. Quatorze premiers jours | `ReviewSchedule` |
| Q13, Q14. Zone non couverte et montant en sèche | `CuttingRule` |
| Q16. Fenêtres des alertes | `CuttingAlerts` |
| Q17. Priorité des situations | `CuttingPriority` |
| Q18. Maintien | `MaintenanceRule` |
| Q19. Poids stable | `StableWeightRule` |
| Q20. Zones non couvertes en reverse diet | `ReverseDietRule` |
| Q21. Prise de masse | `BulkingRule` |

### Encore ouvertes
Aucune ne bloque avant la PR 09. Répondre « OK » suffit pour retenir la proposition.
- **Q15. Séances.** Plusieurs séances le même jour sont-elles possibles ? Peut-on modifier ou supprimer une séance ? *Proposition : oui aux deux.*
- **Q22. Bornes des paramètres.** Peut-on tout régler librement, y compris désactiver le plancher ? *Proposition : des bornes raisonnables pour chaque valeur ; le plancher n'est pas désactivable.*
- **Q23. Export.** Quel format, et faut-il un import ? *Proposition : une copie du fichier SQLite, sans import en V1. La sauvegarde automatique Android est désactivée pour que les données de santé ne quittent pas le téléphone.*
- **Q24. Installation.** L'application sera-t-elle installée directement ou publiée sur le Play Store ? La publication impose des démarches propres à Health Connect. *Proposition : APK installé directement, clé de signature gardée hors du dépôt.*
