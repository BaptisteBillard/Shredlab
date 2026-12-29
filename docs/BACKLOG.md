# Shredlab : plan de la V1

Ce plan découpe `docs/SPECS.md` en 32 petites PR. Une ligne = une issue = une PR.
Les références Q1 à Q24 renvoient aux [questions](#questions) en fin de document. Une PR qui cite une question ne démarre pas avant sa réponse.

## Principes de découpage
- **La sèche d'abord.** L'application est utilisable de bout en bout dès la PR 21, avec un seul mode. Les autres modes s'ajoutent ensuite, un par PR.
- **Les règles avant les écrans.** `core/rules` ne dépend d'aucun autre module. `core/domain` l'appelle et fait la conversion avec les données stockées.
- **Chaque PR de règle ajoute ses propres valeurs** au fichier unique des paramètres par défaut, avec ses tests aux limites.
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
| 04 | Types d'entrée et de sortie, raison de la cible, version des règles, fichier des paramètres par défaut | Tests des types ; le module n'a aucune dépendance Android | 01 | – |
| 05 | Poids tendance et rythme observé | 2 et 3 pesées sur 5 jours, jours manquants, historique trop court | 04 | Q9 |
| 06 | Dépense estimée ; chaque journée arrive déjà marquée complète ou non | 9 et 10 jours complets sur 14, poids en hausse et en baisse | 05 | – |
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
| 14 | Health Connect : lecture nutrition, pas agrégés, première pesée du jour | Regroupement par jour, fuseau et changement d'heure, pagination | 13 | Q6 |
| 15 | Synchronisation vers `daily_metrics`, marquage des journées complètes, date de dernière synchronisation | Relancer ne crée pas de doublon ; une correction ou suppression à la source est reprise | 11, 12 | Q7 |
| 16 | Écran Connexion santé | Tous les états de la PR 13, synchronisation manuelle | 03, 13, 15 | – |

### D. Parcours sèche
| PR | Contenu | Vérification | Dépend de | Questions |
| --- | --- | --- | --- | --- |
| 17 | Réglages : taille, date de naissance, sexe | Saisie invalide refusée ; valeurs conservées après redémarrage | 03, 11 | – |
| 18 | Démarrer la sèche : rythme visé, poids de référence, cible de départ | La phase et la cible sont enregistrées avec raison, version et paramètres | 07, 08, 15, 17 | Q8, Q10 |
| 19 | Règle sèche selon le rythme : garder, baisser, remonter | Tests à chaque seuil du tableau | 07, 09 | Q13, Q14 |
| 20 | Cas d'usage du bilan : rassemble les données, appelle la règle, enregistre le résultat | Rejouer un bilan ne crée pas de doublon ; données insuffisantes expliquées | 18, 19 | Q4 |
| 21 | Écran Aujourd'hui | États complet, sans phase, données manquantes, jamais synchronisé | 16, 20 | Q4 |
| 22 | Synchronisation périodique avec WorkManager | Comportement testé sans permission et sans réseau | 15 | Q3 |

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
| 26 | Reverse diet : règle, choix du mode, retour direct au maintien | Hausses de 0,25 % et 0,5 %, une puis deux semaines ; fin du mode | 25 | Q10, Q12, Q19, Q20 |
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

## Questions
Chaque question porte une proposition. Répondre « OK » suffit pour la retenir. Les réponses seront reportées dans la spécification.

### À trancher en premier
- **Q1. Nom de la spécification.** `CLAUDE.md` cite `docs/SPEC.md`, mais le fichier s'appelle `docs/SPECS.md`. *Proposition : renommer le fichier en `docs/SPEC.md` dans la PR 01.*
- **Q2. Dépendances absentes de la pile.** *Proposition : autoriser Navigation Compose, KSP, kotlinx.serialization (paramètres enregistrés en JSON), et pour les tests JUnit, coroutines-test, Room testing et Robolectric.* Robolectric permet de tester Room avec `./gradlew test`, sans émulateur.
- **Q3. Permissions santé.** Seules les lectures nutrition, pas et poids découlent de la spécification. Lire Health Connect en arrière-plan demande une permission de plus. *Proposition : s'en passer en V1, synchroniser à l'ouverture de l'application et supprimer la PR 22.* L'historique au-delà de 30 jours, lui aussi soumis à permission, n'est pas nécessaire : le calcul du rythme demande 19 jours.
- **Q4. Cible proposée ou appliquée ?** La spécification parle de « proposition » sans dire si l'utilisateur valide. *Proposition : le bilan propose, l'utilisateur accepte ou garde l'ancienne cible.* Cela ajoute un statut à `calorie_target`. Un bilan sans changement est aussi enregistré, avec sa raison.
- **Q5. Champs manquants dans le modèle.** Le poids visé et la fin d'une phase ne sont dans aucune table ; le rythme visé est à la fois dans `phase` et dans les réglages. *Proposition : ajouter `poids visé` et `fin` à `phase`. Le réglage donne la valeur par défaut, `phase` celle utilisée.*
- **Q6. Source de nutrition.** Quelle application écrit la nutrition dans Health Connect, et y écrit-elle bien calories et macros ? Plusieurs applications écrivent-elles la même donnée ? Sans ces données, aucune cible ne peut être calculée. *À vérifier sur le téléphone avant la PR 14.*
- **Q7. Journée de nutrition complète** (point ouvert de la spécification). *Proposition : journée terminée, avec un total d'au moins 50 % du métabolisme de base, et que l'utilisateur peut corriger à la main.*

### Avant les règles communes et la sèche
- **Q8. Démarrage sans assez de données.** Que faire si la dépense n'est pas calculable ? *Proposition : ne donner aucune cible, et afficher les jours manquants.*
- **Q9. Base des pourcentages.** Le rythme en % par semaine se rapporte à quel poids ? *Proposition : évolution sur 14 jours ÷ 2, rapportée à la tendance du début de la fenêtre. Le poids tendance sert aussi au plancher et aux macros.*
- **Q10. Limite de 200 kcal et changement de mode.** Passer de la sèche au maintien peut demander un saut de plus de 200 kcal ; de même pour le retour direct après une sèche. *Proposition : la limite ne concerne que les bilans, pas la cible de départ d'un mode ni le retour direct. Le plancher l'emporte toujours sur la limite.*
- **Q11. Glucides négatifs.** Pour un poids élevé, protéines et lipides peuvent dépasser la cible. Exemple : femme de 130 kg, 160 cm, 50 ans, plancher à 1 889 kcal pour 1 976 kcal de protéines et lipides. *Proposition : glucides à 0, puis réduire les lipides, et le signaler.*
- **Q12. Quatorze premiers jours.** Le blocage s'applique-t-il au reverse diet, qui doit ajouter 100 kcal chaque semaine ? *Proposition : non, exception pour ce mode.*
- **Q13. Zone non couverte en sèche.** Avec une cible de 0,7 % ± 0,15, rien n'est prévu entre 0,85 % et 1 % de perte. *Proposition : garder les calories.*
- **Q14. Montant de la baisse ou de la hausse.** Le tableau donne un sens, la formule donne un montant. Ils peuvent se contredire, par exemple si l'utilisateur mange plus que sa cible. *Proposition : le tableau décide du sens, la formule du montant. En cas de contradiction, garder les calories et l'expliquer.*

### Avant les séances et les alertes
- **Q15. Séances.** Plusieurs séances le même jour sont-elles possibles ? Peut-on modifier ou supprimer une séance ? *Proposition : oui aux deux.*
- **Q16. Fenêtres des alertes** (point ouvert de la spécification). *Proposition : moyenne des 7 derniers jours comparée aux 7 précédents pour les pas, le ressenti et le total de séries. Pas d'alerte sans données dans les deux fenêtres.*
- **Q17. Priorité des situations.** Que faire si plusieurs lignes du tableau s'appliquent ? *Proposition : perte trop rapide, puis ressenti ou volume, puis pas, puis rythme. Une alerte empêche une baisse, jamais une remontée.*

### Avant les autres modes
- **Q18. Maintien.** L'ajustement de 100 kcal s'ajoute-t-il à la dépense estimée ou à la dernière cible ? *Proposition : à la dépense estimée, dans la limite de 200 kcal au total.*
- **Q19. Poids stable** (point ouvert de la spécification). *Proposition : évolution de la tendance d'au plus 0,25 % par semaine, en hausse ou en baisse.*
- **Q20. Zones non couvertes en reverse diet.** Rien n'est prévu entre 0,25 % et 0,5 % de hausse, ni pour une seule semaine au-dessus de 0,5 %. *Proposition : garder les calories dans les deux cas, ce qui rend inutile la condition « deux semaines de suite ».*
- **Q21. Prise de masse.** Quelle marge définit « proche de la cible » ? *Proposition : garder entre 0,15 % et 0,5 %, ajouter en dessous, retirer au-dessus.*

### Avant les finitions
- **Q22. Bornes des paramètres.** Peut-on tout régler librement, y compris désactiver le plancher ? *Proposition : des bornes raisonnables pour chaque valeur ; le plancher n'est pas désactivable.*
- **Q23. Export.** Quel format, et faut-il un import ? *Proposition : une copie du fichier SQLite, sans import en V1. La sauvegarde automatique Android est désactivée pour que les données de santé ne quittent pas le téléphone.*
- **Q24. Installation.** L'application sera-t-elle installée directement ou publiée sur le Play Store ? La publication impose des démarches propres à Health Connect. *Proposition : APK installé directement, clé de signature gardée hors du dépôt.*
