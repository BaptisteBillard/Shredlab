# Shredlab

Application Android personnelle de coaching calorique : Kotlin, Jetpack Compose, Hilt, Room, Health Connect.
La spécification complète est dans `docs/SPEC.md`. La lire avant toute tâche.

## Langue
Interface de l'application, issues et pull requests en français. Code et identifiants en anglais.

## Modules
- `app/` : écrans Compose, navigation
- `core/rules/` : règles de calcul, Kotlin pur, sans dépendance Android
- `core/domain/` : modèles et cas d'usage
- `core/data/` : Room, synchronisation
- `core/health/` : interface `HealthSource`, implémentation Health Connect et implémentation factice

## Commandes (à passer avant toute PR)
./gradlew lintDevDebug test assembleDevDebug

## Règles
- La nourriture consommée n'est ni saisie ni lue : elle est supposée égale à la cible en vigueur. Pas de macronutriments.
- Données suivies en V1 : le poids (Health Connect ou saisie manuelle) et le volume d'entraînement par muscle (saisie). Rien d'autre sans accord.
- Seul le poids sert au calcul de la cible. Le volume est archivé et affiché, il n'entre dans aucune règle.
- Accès aux données de santé uniquement via `HealthSource`.
- Toute règle de calcul vit dans `core/rules`, avec tests unitaires. Aucun seuil écrit en dur ailleurs que dans le fichier des paramètres par défaut.
- Chaque cible calorique enregistre sa raison, la version des règles et les paramètres utilisés.
- Jamais de secret ni de donnée de santé réelle dans le dépôt ou les logs.
- Toute modification du schéma Room a une migration testée.
- Une PR = une issue. Petite, avec description et plan de test.
- En cas d'ambiguïté dans la spécification, poser la question dans l'issue ou la PR au lieu d'inventer.

## Interdit sans accord
Nouvelle permission santé, nouvelle dépendance hors de la pile ci-dessus, modification de `.github/` après la mise en place initiale.