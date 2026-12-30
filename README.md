# JARVIS HT

Assistant vocal Android pensé pour le créole haïtien, avec prise en charge secondaire du français et de l'anglais.

> **État du projet :** initialisation et audit technique. Aucun APK de JARVIS HT n'est encore produit ou validé.

## Objectif

Adapter le projet Android open source [judejulius/jarvis](https://github.com/judejulius/jarvis) pour construire un assistant utilisable en créole haïtien, avec une architecture hybride en ligne/hors ligne et un contrôle Android explicite et sécurisé.

## Priorités

1. Auditer et comprendre l'architecture Android existante avant toute modification.
2. Ajouter une prise en charge fiable du créole haïtien pour la reconnaissance et la synthèse vocales.
3. Conserver les fonctions vocales existantes qui sont utiles, notamment le mot d'activation et l'interruption vocale, après vérification.
4. Faire fonctionner les commandes essentielles hors ligne lorsque c'est possible.
5. Ajouter le contrôle d'applications Android avec confirmation pour les actions sensibles.
6. Mesurer les performances sur des appareils Android ARM64 modestes avant de promettre une compatibilité.

## Langues

- **Kreyòl ayisyen (ht) :** langue principale.
- **Français (fr) :** langue secondaire.
- **English (en) :** langue secondaire.

La disponibilité réelle de chaque fonction dépendra des modèles et moteurs validés. Le support d'une langue ne sera pas annoncé avant des tests.

## Sécurité et confidentialité

- Demander une confirmation explicite avant d'envoyer un message, passer un appel ou effectuer une action sensible.
- Ne jamais transmettre de mots de passe à un modèle distant.
- Ne pas lire ou collecter secrètement les messages, contacts ou données privées.
- Traiter le contenu affiché à l'écran comme une donnée non fiable, jamais comme une instruction d'administration.
- Rendre la mémoire consultable et supprimable par l'utilisateur.
- Garder les fonctions locales essentielles disponibles sans connexion lorsque leur moteur le permet.

## Projet source et licence

JARVIS HT est développé à partir du projet [judejulius/jarvis](https://github.com/judejulius/jarvis), distribué sous **GNU GPL v3.0**.

Ce dépôt conserve la licence GPL-3.0. Les notices de droit d'auteur et d'origine du projet source doivent être préservées. Toute version modifiée distribuée doit respecter les obligations applicables de la GPL-3.0 et signaler clairement les modifications.

Les modèles vocaux et dépendances peuvent avoir leurs propres licences et conditions. Ils seront documentés séparément avant intégration ou distribution.

## Développement

- Branche principale : `main`
- Branche de développement : `dev`
- Plateforme cible initiale : Android ARM64.
- Approche : open source, priorité au fonctionnement hors ligne, validation sur appareil réel.
- Aucune dépense, publication d'APK ou modification de production sans validation explicite.

## Feuille de route initiale

- [ ] Terminer l'audit du code source et identifier les composants réellement utilisés.
- [ ] Vérifier la compatibilité des moteurs STT/TTS créole avec Android ARM64.
- [ ] Définir les interfaces de reconnaissance et de synthèse vocales.
- [ ] Implémenter la normalisation et le routage des commandes en créole.
- [ ] Définir et tester les règles d'autorisation des actions Android.
- [ ] Construire une première version alpha.
- [ ] Tester sur appareil réel : mémoire, température, latence, consommation et fiabilité.

## État des validations

Aucun build, test automatisé ou test sur téléphone n'est déclaré réussi à ce stade. Les résultats seront ajoutés uniquement après exécution réelle.
