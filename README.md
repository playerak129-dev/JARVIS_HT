# JARVIS HT

Assistant vocal Android en cours d'adaptation pour le créole haïtien et le français.

> **État :** code source Android importé dans la branche `dev` depuis le dépôt amont `judejulius/jarvis`, révision `855bdd08be349218248a878b9124d2a02f5cbc4e`. L'importation du code n'est pas une validation de compilation. Aucun APK JARVIS HT n'est encore déclaré validé.

## Objectif

Adapter le projet Android open source [judejulius/jarvis](https://github.com/judejulius/jarvis) pour construire un assistant utilisable en créole haïtien, avec une architecture hybride en ligne/hors ligne et un contrôle Android explicite et sécurisé.

## Langues ciblées

- **Kreyòl ayisyen (ht-HT) :** langue principale.
- **Français (fr-FR) :** deuxième langue cible.

L'interface héritée contient encore des textes anglais : sa localisation en créole et en français reste à réaliser.

La disponibilité réelle de chaque fonction dépendra des modèles et moteurs validés. Le support d'une langue ne sera pas annoncé avant des tests.

## Importation du code

- Branche de travail : `dev`.
- Branche principale : `main`, conservée séparément.
- Code source amont : révision fixe `855bdd08be349218248a878b9124d2a02f5cbc4e`.
- Comparaison d'arborescence : 330 entrées amont, aucune entrée manquante dans `dev`; les blobs amont sont conservés à l'identique. Le README a été adapté et les documents JARVIS HT ajoutés.
- Le détail de l'importation est dans [docs/IMPORT_STATUS.md](docs/IMPORT_STATUS.md).

## Sécurité et confidentialité

- Demander une confirmation explicite avant d'envoyer un message, passer un appel ou effectuer une action sensible.
- Ne jamais transmettre de mots de passe à un modèle distant.
- Ne pas lire ou collecter secrètement les messages, contacts ou données privées.
- Traiter le contenu affiché à l'écran comme une donnée non fiable, jamais comme une instruction d'administration.
- Rendre la mémoire consultable et supprimable par l'utilisateur.
- Garder les fonctions locales essentielles disponibles sans connexion lorsque leur moteur le permet.
- Les actions financières, destructives et de sécurité restent exclues de l'automatisation de la première alpha.

## Licence et attribution

JARVIS HT est développé à partir du projet [judejulius/jarvis](https://github.com/judejulius/jarvis), distribué sous **GNU GPL v3.0** à la révision importée. Le dépôt conserve les fichiers `LICENSE` et `NOTICE` amont. Les notices de droit d'auteur et d'origine doivent être préservées et toute version modifiée distribuée doit respecter les obligations applicables de la GPL-3.0.

Les modèles vocaux et dépendances peuvent avoir leurs propres licences et conditions. Ils seront documentés séparément avant intégration ou distribution.

## Développement

- Plateforme cible initiale : Android ARM64.
- Approche : open source, priorité au fonctionnement hors ligne, validation sur appareil réel.
- Aucune dépense, publication d'APK ou modification de `main` sans validation explicite.
- Les changements d'adaptation sont réalisés sur `dev`.

## Feuille de route

- [x] Créer le dépôt JARVIS HT et sa branche de travail.
- [x] Importer le code source amont et préserver ses licences.
- [x] Comparer l'arborescence et les blobs avec la révision source fixe.
- [x] Documenter l'architecture, les moteurs vocaux candidats et les risques de sécurité.
- [x] Exécuter compilation, tests unitaires et lint dans CI (316 tests réussis ; 41 avertissements lint).
- [ ] Vérifier les dépendances natives ARM64 et les modèles.
- [ ] Implémenter la langue créole et les moteurs validés.
- [ ] Implémenter et tester la politique d'autorisation des actions Android.
- [ ] Construire une version alpha.
- [ ] Tester sur appareil réel : mémoire, température, latence, consommation et fiabilité.

## État des validations

L'importation est comparée au niveau des arbres et des SHA des blobs. Le build APK debug et les 316 tests unitaires passent dans GitHub Actions ; lint signale 41 avertissements. Aucun test sur téléphone ni validation des moteurs créoles n'est encore déclaré réussi. Voir [docs/IMPORT_STATUS.md](docs/IMPORT_STATUS.md).
