# Shredlab : spécification V1

## But
Proposer chaque semaine une cible calorique expliquée, selon le mode choisi. Un seul utilisateur en V1, mais chaque table porte un identifiant utilisateur.

## Pile technique
Kotlin, Jetpack Compose, Material 3, MVVM, Hilt, Coroutines/Flow, Room, DataStore, Vico (graphiques), `androidx.health.connect:connect-client` 1.1, Navigation Compose, KSP, kotlinx.serialization. Tests : JUnit, coroutines-test, Room testing, Robolectric. `minSdk` 28, `compileSdk` et `targetSdk` 36. Flavors `dev`, `staging`, `prod` avec des identifiants distincts ; `dev` utilise la source de santé factice, `staging` et `prod` utilisent Health Connect. Pas de serveur ni d'IA en V1.

## Données
| Donnée | Source | Traitement |
| --- | --- | --- |
| Calories, protéines, lipides, glucides | Health Connect (`NutritionRecord`) | Total par jour |
| Pas | Health Connect (`StepsRecord`) | Total par jour, agrégé sans doublons |
| Poids | Health Connect (`WeightRecord`) | Première pesée du jour |
| Séances | Saisie manuelle (import CSV Hevy plus tard) | Séries par muscle, ressenti 1 à 10, commentaire |

Muscles : pectoraux, dos, biceps, triceps, épaules, abdominaux, jambes.
La lecture Health Connect remonte par défaut à 30 jours avant l'autorisation.
La nutrition est saisie dans Yazio, qui la transmet à Health Connect.
Permissions : lecture de la nutrition, des pas et du poids uniquement. Synchronisation à l'ouverture de l'application et à la demande, jamais en arrière-plan.

## Écrans
- Connexion santé : disponibilité de Health Connect, permissions, état et dernière synchronisation.
- Aujourd'hui : cible et macros, consommé, pas, poids et tendance, date du prochain bilan, raison de la cible.
- Ajouter une séance : date, séries par muscle, ressenti, commentaire. Plusieurs séances le même jour sont possibles ; une séance peut être modifiée ou supprimée.
- Évolution : courbes de poids, calories, pas, volume, ressenti.
- Réglages : mode, rythme visé, tous les paramètres, taille, date de naissance, sexe, export de la base. Tous les paramètres des règles sont réglables, chacun dans des bornes raisonnables ; le plancher de sécurité ne peut pas être désactivé.

Export : copie du fichier SQLite, sans import en V1. La sauvegarde automatique Android est désactivée.

Installation : APK installé directement, clé de signature gardée hors du dépôt.

## Modes
| Mode | Cible de départ | Fin |
| --- | --- | --- |
| Sèche | Dépense − déficit | L'utilisateur indique que le physique voulu est atteint |
| Reverse diet | Dernière cible de sèche | La cible rejoint la dépense estimée et le poids est stable |
| Maintien | Dépense estimée | Décision de l'utilisateur |
| Prise de masse | Dépense + surplus | Décision de l'utilisateur |

Seul l'utilisateur change de mode, avec un bouton. L'application peut suggérer, jamais changer seule. L'utilisateur juge lui-même que son objectif est atteint et passe alors en reverse diet : aucun poids visé ni date de fin n'est enregistré. Une phase se termine quand la suivante commence.

Au bilan, l'application propose une cible ; l'utilisateur l'accepte ou garde l'ancienne.

## Calculs communs
1. Poids tendance : moyenne des 5 derniers jours, au moins 3 pesées.
2. Rythme observé : évolution de la tendance sur 14 jours.
3. Dépense estimée : calories moyennes − (évolution de la tendance en kg × 7700 ÷ 14). Au moins 10 jours de nutrition complets sur 14.
4. Cible : dépense estimée + (variation visée en kg par semaine × 7700 ÷ 7), négative en sèche, positive en prise de masse.
5. Variation limitée à 200 kcal par bilan. Jamais sous le plancher de sécurité.
6. Sèche et prise de masse : au début du mode, l'application propose aussitôt de bouger la cible de 200 kcal par rapport à la précédente (la formule du point 4 ne sert que s'il n'y en a pas). Ensuite l'application vérifie chaque jour, et ne propose un changement qu'au moins 5 jours après le précédent.
7. Reverse diet : bilan tous les 7 jours. Maintien : bilan tous les 7 jours, aucun changement pendant les 14 premiers jours.
8. Aucun changement si les données manquent, ou si la cible n'a pas été respectée : au moins 4 des 5 derniers jours terminés à ± 5 % de la cible en calories.

Aucune variation de la cible ne s'applique sans la validation de l'utilisateur, y compris au début d'un mode. S'il refuse, l'ancienne cible reste et le délai avant la proposition suivante repart du jour du refus.

Poids stabilisé : droite ajustée sur les pesées des 5 derniers jours (au moins 3), en écartant celles à plus de 1 kg de la droite tracée avec les autres ; le poids est stabilisé si la droite varie de moins de 0,25 kg par semaine. Le seuil et le nombre de jours sont des paramètres.

Plancher de sécurité : métabolisme de base estimé (Mifflin-St Jeor). Homme : 10 × poids(kg) + 6,25 × taille(cm) − 5 × âge + 5. Femme : même formule avec − 161 au lieu de + 5. Au plancher, proposer une pause au maintien.

Macros : protéines 2 g/kg, lipides 1 g/kg, le reste en glucides (4, 9 et 4 kcal/g). Ils sont indicatifs : seules les calories consommées comptent dans les règles.

## Sèche
| Situation | Proposition |
| --- | --- |
| Poids stabilisé ou en hausse | Baisser de 200 kcal |
| Perte d'au moins 0,25 kg et d'au plus 1 % du poids par semaine | Garder les calories |
| Perte de plus de 1 % par semaine | Remonter de 200 kcal |
| Pas en baisse de plus de 20 % | Retrouver les pas avant de baisser |
| Ressenti en baisse de 2 points ou volume en baisse de 20 % | Ne pas baisser, envisager une pause au maintien |

## Reverse diet
- Ajouter 100 kcal par semaine (réglable jusqu'à 150), surtout en glucides.
- Continuer si la tendance monte de 0,25 % par semaine au plus.
- Garder les calories si la hausse dépasse 0,5 % deux semaines de suite.
- Proposer le maintien quand la cible atteint la dépense estimée et que le poids est stable.
- Option : retour direct au maintien estimé.

## Maintien
La cible suit la dépense estimée. Référence : poids tendance au début du mode. Au-delà de 1 % d'écart, ajuster de 100 kcal dans l'autre sens.

## Prise de masse
Poids stabilisé ou en baisse : ajouter 200 kcal. Hausse d'au moins 0,25 kg et d'au plus 0,5 % du poids par semaine : garder. Au-dessus : retirer 200 kcal.

## Composant des règles
`core/rules` reçoit les données et les paramètres, renvoie une cible et sa raison. Il ne connaît ni l'écran, ni la base, ni Health Connect. Chaque règle est une classe distincte. Toutes les valeurs ci-dessus sont des paramètres : valeurs par défaut dans un seul fichier, modifications de l'utilisateur dans `user_profile`.

`core/rules` reste un module à part :
- Kotlin pur, sans dépendance vers un autre module du projet.
- Développé dans des PR dédiées, qui ne touchent ni aux écrans, ni à la base, ni à Health Connect.
- Chaque composant a ses tests unitaires, à chaque seuil et avec des données manquantes.
- Aucun calcul de cible ailleurs : les autres modules appellent les règles et affichent leur résultat.

## Modèle de données
| Table | Champs principaux |
| --- | --- |
| `user_profile` | utilisateur, taille, date de naissance, sexe, paramètres des règles |
| `daily_metrics` | date, calories, protéines, lipides, glucides, pas, poids, correction manuelle de « journée complète » |
| `workout_session` | date, ressenti, commentaire |
| `session_volume` | séance, muscle, séries |
| `phase` | mode, début, rythme visé (prérempli depuis les réglages), poids de référence |
| `calorie_target` | date, calories, macros, statut (proposée, acceptée, refusée), raison, version des règles, paramètres |

## Décisions provisoires
Ces choix complètent les règles ci-dessus et l'emportent en cas d'écart. Ils seront revus plus tard. Chacun vit dans un composant séparé de `core/rules`, derrière une interface, et ses valeurs sont dans le fichier des paramètres par défaut. Un seul fichier assemble les composants : en changer un ne touche ni les autres, ni la base, ni les écrans. Toute modification augmente la version des règles.

| Composant | Décision provisoire | Appui |
| --- | --- | --- |
| `DayCompletenessRule` | Journée complète : terminée, avec au moins 50 % du métabolisme de base en calories. Une correction manuelle l'emporte. Le résultat est recalculé, pas stocké. | Arbitraire |
| `WeightTrendEstimator` | Rythme en % par semaine : évolution sur 14 jours ÷ 2, rapportée à la tendance du début de la fenêtre. Le poids tendance sert aussi au plancher et aux macros. | Arbitraire. Les deux moyennes couvrent les mêmes jours de la semaine, ce qui limite l'effet du week-end [1] |
| `ExpenditureEstimator` | Sans assez de données : aucune cible, et affichage de ce qui manque. | Principe du bilan énergétique [2] |
| `TargetLimiter` | La limite de 200 kcal ne vaut qu'entre deux bilans, pas pour la cible de départ d'un mode ni le retour direct au maintien. Le plancher l'emporte toujours. | Arbitraire |
| `MacroSplitter` | Si protéines et lipides dépassent la cible : glucides à 0, puis lipides réduits, avec un message. | Arbitraire |
| `ReviewSchedule` | Le blocage des 14 premiers jours ne vaut que pour le maintien. | Choix de l'utilisateur |
| `CuttingRule` | Applique le tableau de la sèche par pas de 200 kcal, sans calcul de dépense. | Choix de l'utilisateur |
| `CuttingAlerts` | Moyenne des 7 derniers jours comparée aux 7 précédents, pour les pas, le ressenti et le total de séries. Pas d'alerte sans données dans les deux fenêtres. | Arbitraire |
| `CuttingPriority` | Perte trop rapide, puis ressenti ou volume, puis pas, puis rythme. Une alerte empêche une baisse, jamais une remontée. | Arbitraire, choix prudent |
| `StableWeightRule` | Voir « Poids stabilisé ». Sur 5 jours, l'erreur est fréquente (environ 4 fois sur 10 sur des pesées simulées). | Choix de l'utilisateur |
| `AdherenceRule` | Jour respecté : calories à ± 5 % de la cible. 4 jours sur 5 requis. | Choix de l'utilisateur |
| `ReverseDietRule` | Hausse du poids au-dessus de 0,25 % par semaine : garder, dès la première semaine. | Arbitraire. Aucun avantage démontré face au retour direct au maintien [5], qui reste donc proposé |
| `MaintenanceRule` | L'ajustement de 100 kcal s'ajoute à la dépense estimée, dans la limite de 200 kcal par bilan. | Arbitraire |
| `BulkingRule` | Applique « Prise de masse » par pas de 200 kcal. | Choix de l'utilisateur ; 0,5 % maximum conseillé [6] |

Sources, consultées par leurs résumés :
1. [Weight Rhythms: Weight Increases during Weekends](https://karger.com/ofa/article-split/7/1/36/240088/Weight-Rhythms-Weight-Increases-during-Weekends)
2. [Validation of an intake-balance method](https://pubmed.ncbi.nlm.nih.gov/28651559/)
3. [Helms et al., 2014](https://pubmed.ncbi.nlm.nih.gov/24864135/)
4. [Stevens et al., 2006](https://www.nature.com/articles/0803175.pdf)
5. [Reverse dieting, essai randomisé, analyse préliminaire, 2025](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12381988/)
6. [Iraki et al., 2019](https://pubmed.ncbi.nlm.nih.gov/31247944/)
