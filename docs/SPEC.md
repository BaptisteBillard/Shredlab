# Shredlab : spécification V1

## But
Donner un objectif calorique qui s'ajuste selon l'évolution du poids, avec une raison claire, selon le mode choisi. Un seul utilisateur en V1, mais chaque table porte un identifiant utilisateur.

**Deux données seulement :** le poids, lu dans Health Connect ou saisi à la main, et le volume d'entraînement par muscle, saisi à la main. Seul le poids sert au calcul de la cible. Le volume est enregistré et affiché, pour archive et pour de futures fonctionnalités : il n'entre dans aucune règle.

**Hypothèse de base :** la nourriture consommée n'est ni saisie ni lue. Chaque jour, l'application considère que les calories consommées sont égales à la cible acceptée en vigueur ce jour-là. La répartition en macronutriments n'est pas prise en compte.

## Pile technique
Kotlin, Jetpack Compose, Material 3, MVVM, Hilt, Coroutines/Flow, Room, DataStore, Vico (graphiques), `androidx.health.connect:connect-client` 1.1, Navigation Compose, KSP, kotlinx.serialization. Tests : JUnit, coroutines-test, Room testing, Robolectric. `minSdk` 28, `compileSdk` et `targetSdk` 36. Flavors `dev`, `staging`, `prod` avec des identifiants distincts ; `dev` utilise la source de santé factice, `staging` et `prod` utilisent Health Connect. Pas de serveur ni d'IA en V1.

## Données
| Donnée | Source | Traitement |
| --- | --- | --- |
| Calories consommées | Aucune source : égales à la cible en vigueur | Par jour, déduites de `calorie_target` |
| Poids | Health Connect (`WeightRecord`) ou saisie manuelle | Première pesée du jour ; le poids saisi l'emporte |
| Séances | Saisie manuelle (import CSV Hevy plus tard) | Nombre de séries par muscle |

Muscles : pectoraux, dos, biceps, triceps, épaules, abdominaux, jambes.
Poids saisi : un seul par jour, pour aujourd'hui ou un jour passé. Il remplace le poids lu ce jour-là dans tous les calculs, et aucune synchronisation ne l'efface. Le supprimer fait revenir le poids lu, s'il existe. Shredlab n'écrit jamais dans Health Connect.

La lecture Health Connect remonte par défaut à 30 jours avant l'autorisation.
Permissions : lecture du poids uniquement. Synchronisation à l'ouverture de l'application et à la demande, jamais en arrière-plan.

## Écrans
- Connexion santé : disponibilité de Health Connect, permissions, état et dernière synchronisation.
- Aujourd'hui : cible, poids et tendance, date du prochain bilan, raison de la cible.
- Saisir un poids : date, poids. Ajouter, modifier ou supprimer le poids saisi d'un jour ; accessible depuis Aujourd'hui.
- Ajouter une séance : date, séries par muscle. Plusieurs séances le même jour sont possibles ; une séance peut être modifiée ou supprimée.
- Évolution : courbes de poids, cible calorique, volume par muscle.
- Réglages : mode, tous les paramètres, taille, date de naissance, sexe, export de la base. Tous les paramètres des règles sont réglables, chacun dans des bornes raisonnables ; le plancher de sécurité ne peut pas être désactivé.

Export : copie du fichier SQLite, sans import en V1. La sauvegarde automatique Android est désactivée.

Installation : APK installé directement, clé de signature gardée hors du dépôt.

## Modes
| Mode | Cible de départ | Fin |
| --- | --- | --- |
| Sèche | Dernière cible − 200 kcal | L'utilisateur indique que le physique voulu est atteint |
| Reverse diet | Dernière cible de sèche | La cible rejoint la dépense estimée et le poids est stable |
| Maintien | Dépense estimée (sans assez de données : Q27 dans `docs/BACKLOG.md`) | Décision de l'utilisateur |
| Prise de masse | Dernière cible + 200 kcal | Décision de l'utilisateur |

Seul l'utilisateur change de mode, avec un bouton. L'application peut suggérer, jamais changer seule. L'utilisateur juge lui-même que son objectif est atteint et passe alors en reverse diet : aucun poids visé ni date de fin n'est enregistré. Une phase se termine quand la suivante commence.

Au bilan, l'application propose une cible ; l'utilisateur l'accepte ou garde l'ancienne.

## Calculs communs
1. Poids tendance : moyenne des 5 derniers jours, au moins 3 pesées.
2. Rythme observé : évolution de la tendance sur 14 jours.
3. Dépense estimée : moyenne des cibles en vigueur − (évolution de la tendance en kg × 7700 ÷ 14), sur les 14 derniers jours, journée en cours exclue. Au moins 10 jours avec une cible sur 14. Un écart entre la cible et ce qui est réellement mangé se retrouve dans cette estimation : elle sert à régler la cible, pas à mesurer la dépense réelle.
4. Variation limitée à 200 kcal par bilan. Jamais sous le plancher de sécurité.
5. Sèche et prise de masse : au début du mode, l'application propose aussitôt de bouger la cible de 200 kcal par rapport à la précédente (voir le point 8 s'il n'y en a pas). Ensuite l'application vérifie chaque jour, et ne propose un changement qu'au moins 5 jours après le précédent.
6. Reverse diet : bilan tous les 7 jours. Maintien : bilan tous les 7 jours, aucun changement pendant les 14 premiers jours.
7. Aucun changement si les données manquent. Le respect de la cible n'est pas vérifié : il est supposé.
8. Premier lancement : l'utilisateur saisit sa première cible, quel que soit le mode. Elle s'applique telle quelle, sans baisse ni hausse immédiate, mais jamais sous le plancher. Les règles du mode prennent ensuite le relais.

Aucune variation de la cible ne s'applique sans la validation de l'utilisateur, y compris au début d'un mode. S'il refuse, l'ancienne cible reste et le délai avant la proposition suivante repart du jour du refus.

Poids stabilisé : droite ajustée sur les pesées des 5 derniers jours (au moins 3), en écartant celles à plus de 1 kg de la droite tracée avec les autres ; le poids est stabilisé si la droite varie de moins de 0,25 kg par semaine. Le seuil et le nombre de jours sont des paramètres.

Plancher de sécurité : métabolisme de base estimé (Mifflin-St Jeor). Homme : 10 × poids(kg) + 6,25 × taille(cm) − 5 × âge + 5. Femme : même formule avec − 161 au lieu de + 5. Au plancher, proposer une pause au maintien.

## Sèche
| Situation | Proposition |
| --- | --- |
| Poids stabilisé ou en hausse | Baisser de 200 kcal |
| Perte d'au moins 0,25 kg et d'au plus 1 % du poids par semaine | Garder les calories |
| Perte de plus de 1 % par semaine | Remonter de 200 kcal |

## Reverse diet
- Ajouter 100 kcal par semaine (réglable jusqu'à 150).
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
| `daily_metrics` | date, poids lu, poids saisi |
| `workout_session` | date |
| `session_volume` | séance, muscle, séries |
| `phase` | mode, début, poids de référence |
| `calorie_target` | date, calories, statut (proposée, acceptée, refusée), raison, version des règles, paramètres |

## Décisions provisoires
Ces choix complètent les règles ci-dessus et l'emportent en cas d'écart. Ils seront revus plus tard. Chacun vit dans un composant séparé de `core/rules`, derrière une interface, et ses valeurs sont dans le fichier des paramètres par défaut. Un seul fichier assemble les composants : en changer un ne touche ni les autres, ni la base, ni les écrans. Toute modification augmente la version des règles.

| Composant | Décision provisoire | Appui |
| --- | --- | --- |
| `WeightTrendEstimator` | Rythme en % par semaine : évolution sur 14 jours ÷ 2, rapportée à la tendance du début de la fenêtre. Le poids tendance sert aussi au plancher. | Arbitraire. Les deux moyennes couvrent les mêmes jours de la semaine, ce qui limite l'effet du week-end [1] |
| `ExpenditureEstimator` | Calories consommées = cible en vigueur. Sans assez de données : aucune estimation, et affichage de ce qui manque. La toute première cible est saisie par l'utilisateur. | Choix de l'utilisateur ; principe du bilan énergétique [2] |
| `TargetLimiter` | La limite de 200 kcal ne vaut qu'entre deux bilans, pas pour la cible de départ d'un mode ni le retour direct au maintien. Le plancher l'emporte toujours. | Arbitraire |
| `ReviewSchedule` | Le blocage des 14 premiers jours ne vaut que pour le maintien. | Choix de l'utilisateur |
| `CuttingRule` | Applique le tableau de la sèche par pas de 200 kcal, sans calcul de dépense. La perte par semaine se mesure sur la même droite de 5 jours que « Poids stabilisé », rapportée au poids tendance. | Choix de l'utilisateur |
| `StableWeightRule` | Voir « Poids stabilisé ». Sur 5 jours, l'erreur est fréquente (environ 4 fois sur 10 sur des pesées simulées). | Choix de l'utilisateur |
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
