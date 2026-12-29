# Shredlab : spécification V1

## But
Proposer chaque semaine une cible calorique expliquée, selon le mode choisi. Un seul utilisateur en V1, mais chaque table porte un identifiant utilisateur.

## Pile technique
Kotlin, Jetpack Compose, Material 3, MVVM, Hilt, Coroutines/Flow, Room, DataStore, WorkManager, Vico (graphiques), `androidx.health.connect:connect-client` 1.1. `minSdk` 28, `compileSdk` et `targetSdk` 36. Flavors `dev`, `staging`, `prod` avec des identifiants distincts ; `dev` utilise la source de santé factice, `staging` et `prod` utilisent Health Connect. Pas de serveur ni d'IA en V1.

## Données
| Donnée | Source | Traitement |
| --- | --- | --- |
| Calories, protéines, lipides, glucides | Health Connect (`NutritionRecord`) | Total par jour |
| Pas | Health Connect (`StepsRecord`) | Total par jour, agrégé sans doublons |
| Poids | Health Connect (`WeightRecord`) | Première pesée du jour |
| Séances | Saisie manuelle (import CSV Hevy plus tard) | Séries par muscle, ressenti 1 à 10, commentaire |

Muscles : pectoraux, dos, biceps, triceps, épaules, abdominaux, jambes.
La lecture Health Connect remonte par défaut à 30 jours avant l'autorisation.

## Écrans
- Connexion santé : disponibilité de Health Connect, permissions, état et dernière synchronisation.
- Aujourd'hui : cible et macros, consommé, pas, poids et tendance, date du prochain bilan, raison de la cible.
- Ajouter une séance : date, séries par muscle, ressenti, commentaire.
- Évolution : courbes de poids, calories, pas, volume, ressenti.
- Réglages : mode, rythme visé, tous les paramètres, taille, date de naissance, sexe, export de la base.

## Modes
| Mode | Cible de départ | Fin |
| --- | --- | --- |
| Sèche | Dépense − déficit | L'utilisateur indique que le physique voulu est atteint |
| Reverse diet | Dernière cible de sèche | La cible rejoint la dépense estimée et le poids est stable |
| Maintien | Dépense estimée | Décision de l'utilisateur |
| Prise de masse | Dépense + surplus | Décision de l'utilisateur |

Seul l'utilisateur change de mode, avec un bouton. L'application peut suggérer, jamais changer seule. Un poids visé peut être saisi comme simple repère.

## Calculs communs
1. Poids tendance : moyenne des 5 derniers jours, au moins 3 pesées.
2. Rythme observé : évolution de la tendance sur 14 jours.
3. Dépense estimée : calories moyennes − (évolution de la tendance en kg × 7700 ÷ 14). Au moins 10 jours de nutrition complets sur 14.
4. Cible : dépense estimée + (variation visée en kg par semaine × 7700 ÷ 7), négative en sèche, positive en prise de masse.
5. Variation limitée à 200 kcal par bilan. Jamais sous le plancher de sécurité.
6. Bilan tous les 7 jours. Aucun changement pendant les 14 premiers jours d'un mode ou si les données manquent.

Plancher de sécurité : métabolisme de base estimé (Mifflin-St Jeor). Homme : 10 × poids(kg) + 6,25 × taille(cm) − 5 × âge + 5. Femme : même formule avec − 161 au lieu de + 5. Au plancher, proposer une pause au maintien.

Macros : protéines 2 g/kg, lipides 0,8 g/kg, le reste en glucides (4, 9 et 4 kcal/g).

## Sèche
Perte visée : 0,7 % du poids par semaine.
| Situation au bilan | Proposition |
| --- | --- |
| Rythme à ± 0,15 point de la cible | Garder les calories |
| Perte trop lente | Baisser |
| Perte de plus de 1 % par semaine | Remonter |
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
Hausse visée : 0,25 % du poids par semaine, maximum 0,5 %. Trop lent : ajouter. Au-dessus du maximum : retirer. Proche de la cible : garder.

## Composant des règles
`core/rules` reçoit les données et les paramètres, renvoie une cible et sa raison. Il ne connaît ni l'écran, ni la base, ni Health Connect. Chaque règle est une classe distincte. Toutes les valeurs ci-dessus sont des paramètres : valeurs par défaut dans un seul fichier, modifications de l'utilisateur dans `user_profile`.

## Modèle de données
| Table | Champs principaux |
| --- | --- |
| `user_profile` | utilisateur, taille, date de naissance, sexe, paramètres des règles |
| `daily_metrics` | date, calories, protéines, lipides, glucides, pas, poids, journée complète |
| `workout_session` | date, ressenti, commentaire |
| `session_volume` | séance, muscle, séries |
| `phase` | mode, début, rythme visé, poids de référence |
| `calorie_target` | date, calories, macros, raison, version des règles, paramètres |

## Points à préciser avant de coder la règle concernée
- Définition d'une « journée de nutrition complète ».
- Fenêtres de comparaison pour les alertes pas, volume et ressenti.
- Marge définissant un « poids stable ».