# Shredlab : plan de la V1

Ce plan découpe `docs/SPEC.md` en 31 petites PR. Une ligne = une issue = une PR.
Les références Q renvoient aux [réponses et questions](#réponses-et-questions) en fin de document. Seule une question encore ouverte bloque sa PR. Le numéro 22 n'est plus utilisé.

## Principes de découpage
- **La sèche d'abord.** L'application est utilisable de bout en bout dès la PR 21, avec un seul mode. Les autres modes s'ajoutent ensuite, un par PR.
- **Les règles avant les écrans.** `core/rules` ne dépend d'aucun autre module. `core/domain` l'appelle et fait la conversion avec les données stockées.
- **Chaque PR de règle ajoute ses propres valeurs** au fichier unique des paramètres par défaut, avec ses tests aux limites.
- **Un composant par décision.** Les composants listés dans « Décisions provisoires » de la spécification ont chacun leur interface, leur fichier et leurs tests. Un seul fichier les assemble.
- **Un mode n'est proposé à l'écran que lorsque sa règle existe.**
- **Critère commun à toutes les PR :** `./gradlew lintDevDebug test assembleDevDebug` passe, et aucune donnée de santé réelle n'apparaît dans les tests ou les logs.

## Découpage

### A. Socle
| PR | Contenu | Vérification | Dépend de | Questions |
| --- | --- | --- | --- | --- |
| 01 | Projet Gradle : modules `app`, `core/rules`, `core/domain`, `core/data`, `core/health`, catalogue de versions, Hilt, flavors `dev`, `staging`, `prod`, écran vide | Les trois commandes passent ; les trois flavors s'installent côte à côte | – | Q1, Q2 |
| 02 | Intégration continue : les trois commandes à chaque PR (mise en place initiale de `.github/`) | L'exécution est verte sur la PR | 01 | – |
| 03 | Thème Material 3 et navigation vers les cinq écrans, encore vides | Chaque écran est accessible, retour compris | 01 | – |

### B. Règles communes (`core/rules`)
| PR | Contenu | Vérification | Dépend de | Questions |
| --- | --- | --- | --- | --- |
| 04 | Types d'entrée et de sortie, raison de la cible, version des règles, fichier des paramètres par défaut, point d'assemblage des composants | Tests des types ; un composant se remplace par un faux dans un test ; le module n'a aucune dépendance Android | 01 | – |
| 05 | Poids tendance et rythme observé | 2 et 3 pesées sur 5 jours, jours manquants, historique trop court | 04 | Q9 |
| 06 | Journée complète et dépense estimée, en deux composants | Journée en cours exclue, correction manuelle prioritaire, 9 et 10 jours complets sur 14, poids en hausse et en baisse | 05 | Q7, Q8 |
| 07 | Cible brute, plancher Mifflin-St Jeor, limite de 200 kcal par bilan | Homme et femme, limite dans les deux sens, plancher prioritaire | 06 | Q10 |
| 08 | Répartition en macros | Le total retombe sur la cible, à l'arrondi près ; glucides jamais négatifs | 07 | Q11 |
| 09 | Conditions du bilan : tous les 7 jours, 14 premiers jours d'un mode, données manquantes | Jours 6, 7, 13 et 14 ; une raison distincte par blocage | 04 | Q12 |

### C. Données et santé
| PR | Contenu | Vérification | Dépend de | Questions |
| --- | --- | --- | --- | --- |
| 10 | Schéma Room version 1 : les six tables, avec identifiant utilisateur partout, DAO, export du schéma | Tests des DAO ; schéma JSON versionné, base des futurs tests de migration | 01 | Q2, Q4, Q5 |
| 11 | Dépôts et conversions vers `core/domain`, paramètres modifiés lus dans `user_profile` | Un paramètre absent prend sa valeur par défaut | 04, 10 | – |
| 12 | Interface `HealthSource` et implémentation factice, déterministe, avec scénarios (sèche normale, données manquantes, perte rapide) | Tests des scénarios ; `dev` fonctionne sans Health Connect | 01 | – |
| 13 | Health Connect : disponibilité, trois permissions de lecture, écran de justification exigé par Android | Absent, à mettre à jour, permission refusée ou partielle | 12 | Q3 |
| 14 | Health Connect : lecture nutrition, pas agrégés, première pesée du jour | Essai sur téléphone avec Yazio ; regroupement par jour, fuseau et changement d'heure, pagination | 13 | Q6 |
| 15 | Synchronisation vers `daily_metrics`, correction manuelle d'une journée, date de dernière synchronisation | Relancer ne crée pas de doublon ; une correction ou suppression à la source est reprise | 11, 12 | Q3, Q7 |
| 16 | Écran Connexion santé | Tous les états de la PR 13, synchronisation manuelle | 03, 13, 15 | – |

### D. Parcours sèche
| PR | Contenu | Vérification | Dépend de | Questions |
| --- | --- | --- | --- | --- |
| 17 | Réglages : taille, date de naissance, sexe | Saisie invalide refusée ; valeurs conservées après redémarrage | 03, 11 | – |
| 18 | Démarrer la sèche : rythme visé, poids de référence, cible de départ | La phase et la cible sont enregistrées avec raison, version et paramètres | 07, 08, 15, 17 | Q8, Q10 |
| 19 | Règle sèche selon le rythme : garder, baisser, remonter | Tests à chaque seuil du tableau | 07, 09 | Q13, Q14 |
| 20 | Cas d'usage du bilan : rassemble les données, appelle la règle, enregistre le résultat | Rejouer un bilan ne crée pas de doublon ; données insuffisantes expliquées | 18, 19 | Q4 |
| 21 | Écran Aujourd'hui, avec accepter ou garder l'ancienne cible | États complet, sans phase, données manquantes, jamais synchronisé | 16, 20 | Q4 |

**Jalon 1 :** sèche utilisable, bilan hebdomadaire expliqué.

### E. Séances et alertes
| PR | Contenu | Vérification | Dépend de | Questions |
| --- | --- | --- | --- | --- |
| 23 | Écran Ajouter une séance et son enregistrement | Séries par muscle, ressenti de 1 à 10, commentaire facultatif | 03, 11 | Q15 |
| 24 | Alertes sèche : pas, ressenti, volume | Chaque alerte seule, puis combinées ; données d'alerte absentes | 20, 23 | Q16, Q17 |

### F. Autres modes
| PR | Contenu | Vérification | Dépend de | Questions |
| --- | --- | --- | --- | --- |
| 25 | Maintien : règle, choix du mode, suggestion de pause au plancher ou sur alerte | Écart de 1 % dans les deux sens ; aucun changement de mode sans action | 20, 24 | Q10, Q18 |
| 26 | Reverse diet : règle, choix du mode, retour direct au maintien | Hausse sous et au-dessus de 0,25 % ; fin du mode | 25 | Q10, Q12, Q19, Q20 |
| 27 | Prise de masse : règle, choix du mode | Trop lent, proche, au-dessus du maximum | 25 | Q21 |

**Jalon 2 :** les quatre modes sont disponibles.

### G. Finitions
| PR | Contenu | Vérification | Dépend de | Questions |
| --- | --- | --- | --- | --- |
| 28 | Réglages : tous les paramètres des règles, retour aux valeurs par défaut | Bornes de saisie ; les cibles passées gardent leurs anciens paramètres | 17, 27 | Q22 |
| 29 | Évolution : courbes de poids, calories, pas (Vico) | Aucune donnée, jours manquants, longue période | 03, 15 | – |
| 30 | Évolution : courbes de volume et de ressenti | Aucune séance, plusieurs séances le même jour | 23, 29 | – |
| 31 | Export de la base vers un fichier choisi par l'utilisateur | Le fichier se relit ; annulation et manque de place gérés | 10, 17 | Q23 |
| 32 | Recette sur téléphone en `staging`, corrections mineures, version `prod` | Liste de recette suivie avec Health Connect réel | Toutes | Q24 |

**Jalon 3 :** V1 terminée.

## Hors V1
Import CSV Hevy, serveur, IA, gestion de plusieurs utilisateurs à l'écran. Les notifications ne figurent pas dans la spécification et ne sont donc pas prévues.

## Réponses et questions

### Réponses reçues
| Question | Réponse |
| --- | --- |
| Q1. Nom de la spécification | Renommée en `docs/SPEC.md` |
| Q2. Dépendances ajoutées | Acceptées : Navigation Compose, KSP, kotlinx.serialization, JUnit, coroutines-test, Room testing, Robolectric |
| Q3. Permissions santé | Trois lectures seulement, synchronisation à l'ouverture. L'ancienne PR 22 est supprimée |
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
Aucune ne bloque avant la PR 23. Répondre « OK » suffit pour retenir la proposition.
- **Q15. Séances.** Plusieurs séances le même jour sont-elles possibles ? Peut-on modifier ou supprimer une séance ? *Proposition : oui aux deux.*
- **Q22. Bornes des paramètres.** Peut-on tout régler librement, y compris désactiver le plancher ? *Proposition : des bornes raisonnables pour chaque valeur ; le plancher n'est pas désactivable.*
- **Q23. Export.** Quel format, et faut-il un import ? *Proposition : une copie du fichier SQLite, sans import en V1. La sauvegarde automatique Android est désactivée pour que les données de santé ne quittent pas le téléphone.*
- **Q24. Installation.** L'application sera-t-elle installée directement ou publiée sur le Play Store ? La publication impose des démarches propres à Health Connect. *Proposition : APK installé directement, clé de signature gardée hors du dépôt.*
