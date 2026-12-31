# Audit technique initiale

**Date :** 2026-12-30  
**Dépôt source audité :** [judejulius/jarvis](https://github.com/judejulius/jarvis)  
**Révision source figée et importée :** `855bdd08be349218248a878b9124d2a02f5cbc4e`  
**État :** audit statique du code amont importé. Aucun fichier Kotlin n'a été modifié pour l'adaptation créole. Le build APK et les tests unitaires du socle amont ont depuis réussi dans CI ; aucun test sur appareil réel n'a été effectué.

## 1. Architecture Android repérée

Le projet source est une application Android Kotlin organisée autour de plusieurs composants :

- `service/JarvisService.kt` : service principal, orchestration de l'écoute, des commandes et des réponses.
- `voice/VoiceInput.kt` : capture micro, détection du mot d'activation et reconnaissance vocale hors ligne via sherpa-onnx.
- `router/FastCommandRouter.kt` : interprétation locale des commandes simples.
- `agent/PhoneAgent.kt` et `accessibility/JarvisAccessibilityService.kt` : exécution d'actions sur le téléphone.
- `ai/AiRouter.kt` : routage entre les modes IA.
- `persona/ReplyLanguage.kt` et `Settings.kt` : langue de reconnaissance et consignes de réponse.

## 2. Routeur réellement utilisé

Deux fichiers portent le nom `FastCommandRouter.kt` :

- `router/FastCommandRouter.kt`
- `agent/FastCommandRouter.kt`

Le service principal importe explicitement `com.jarvis.assistant.router.FastCommandRouter`. C'est donc le routeur du package `router` qui est appelé dans le flux principal observé. Le fichier du package `agent` ne doit pas être modifié avant d'avoir vérifié ses autres références.

Le routeur actif reconnaît actuellement l'anglais, le Hinglish et le hindi en devanagari. Les expressions régulières et le lexique sont largement orientés vers ces langues. Il ne fournit pas encore de prise en charge du créole haïtien.

## 3. Limitation linguistique actuelle

Dans `Settings.kt` :

- `speechLanguage` ne conserve que `en` ou `hi`.
- Toute valeur autre que `hi` est ramenée à `en`.

Dans `ReplyLanguage.kt` :

- le mode hindi demande au modèle de répondre en anglais ;
- le mode anglais impose également une réponse en anglais ;
- le tag de reconnaissance est `hi-IN` ou une variante anglaise.

Dans `JarvisService.kt` :

- la reconnaissance hors ligne intégrée n'est utilisée que si le modèle est installé et si la langue choisie est `en` ;
- le mode hindi utilise le service de reconnaissance Google ;
- le texte système du modèle est construit à partir de la langue sélectionnée.

**Conséquence :** ajouter simplement une option `ht` dans les paramètres ne suffira pas. Il faudra relier un moteur STT créole, son cycle de vie, la normalisation du texte, le routeur de commandes et les consignes de réponse.

## 4. Voix et reconnaissance existantes

`VoiceInput.kt` utilise sherpa-onnx pour :

- détecter les mots d'activation anglais « Hey Jarvis » et « Jarvis » ;
- reconnaître les commandes en anglais avec un modèle streaming Zipformer ;
- gérer l'interruption vocale, la détection de « stop », l'annulation de l'écho et la capture audio autour du mot d'activation.

Le modèle d'activation et le modèle de reconnaissance sont distincts. Il faudra préserver ce comportement et introduire la reconnaissance créole derrière une interface claire, plutôt que remplacer toute la capture micro.

## 5. Permissions et surface de sécurité

Le manifeste source déclare notamment :

- accès Internet et microphone ;
- démarrage de service micro au premier plan ;
- lecture des contacts et permission d'appel ;
- démarrage après redémarrage ;
- permission d'exécuter une commande Termux ;
- service d'accessibilité exporté avec permission de liaison Android.

Le service d'accessibilité est une capacité puissante : il peut observer une partie du contenu affiché et effectuer des gestes. Les fonctions devront être limitées, visibles et soumises à confirmation avant toute action sensible. Les permissions non nécessaires aux fonctions activées devront être retirées lors de l'adaptation.

## 6. Décisions techniques provisoires

1. Conserver le pipeline micro et le détecteur de réveil sherpa-onnx jusqu'à ce qu'un remplacement soit démontré meilleur.
2. Étudier Oswald-mini-V1 comme candidat STT créole, sans présumer de sa compatibilité avec le runtime Android.
3. Étudier Fatiman-mini-V1 avec Phonon comme candidat TTS créole, après vérification du build ARM64 et de la mémoire.
4. Ajouter `ht` comme langue explicite, sans casser les modes `en` et `hi` existants.
5. Ajouter des tests unitaires de normalisation et de commandes créoles avant d'activer l'exécution.
6. Faire passer les actions téléphone par une politique d'autorisation déterministe, et non par une simple instruction au modèle.

## 7. Inconnues à lever avant l'implémentation

- Compatibilité réelle d'Oswald-mini-V1 avec la version Android de Cactus disponible.
- Besoins mémoire et latence des moteurs STT/TTS sur le téléphone cible.
- Références complètes du routeur `agent.FastCommandRouter`.
- Flux exact de confirmation et permissions autour de chaque action sensible.
- Compilation reproductible de la version source sur un environnement Android/Gradle propre.

## 8. État du travail

- [x] Dépôt JARVIS HT initialisé séparément.
- [x] Licence GPL-3.0 présente.
- [x] Branche `dev` créée depuis `main`.
- [x] Audit documentaire initial des composants clés.
- [x] Code source Android importé dans JARVIS HT et comparé intégralement à la révision source figée.
- [ ] Modifications créoles implémentées.
- [x] Tests unitaires du socle amont exécutés dans CI (292 réussis).
- [x] APK debug du socle amont compilé dans CI.\n- [ ] APK testé sur appareil réel.

Aucun élément non exécuté n'est présenté comme terminé.
