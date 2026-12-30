# Architecture des interfaces JARVIS HT

**Date :** 2026-12-30  
**Statut :** spécification de conception, non implémentée.

## 1. Règle de conception

Ne pas réécrire le moteur vocal existant. Le projet source possède déjà une interface `VoiceEngine` pour la synthèse, une classe `Speaker`, un pipeline `VoiceInput`, un routeur de commandes rapides et un exécuteur d'actions Android.

JARVIS HT doit ajouter des implémentations et des adaptateurs autour de ces composants, en limitant les changements transversaux.

## 2. Interfaces proposées

### 2.1 Reconnaissance vocale

Le pipeline actuel de capture et de détection du mot d'activation doit rester propriétaire de la capture micro. Le moteur STT reçoit des blocs PCM déjà capturés afin d'éviter deux accès concurrents au microphone.

Contrat conceptuel :

```kotlin
interface SpeechRecognizer {
    val languageTag: String
    suspend fun transcribe(
        pcm16kMono: FloatArray,
        sampleRateHz: Int = 16_000
    ): RecognitionResult
    fun close()
}

data class RecognitionResult(
    val text: String,
    val languageTag: String,
    val confidence: Float?,
    val engineId: String
)
```

Ce contrat est une proposition. Avant codage, vérifier le modèle de concurrence du service et choisir entre suspend functions et callbacks selon les dépendances Coroutine réellement présentes.

Oswald sera un adaptateur optionnel, non une dépendance obligatoire du cœur de l'application. Son runtime exact doit être validé avant de figer les signatures JNI.

### 2.2 Synthèse vocale

Le dépôt source possède déjà :

```kotlin
interface VoiceEngine {
    fun speak(text: String, onDone: () -> Unit)
    fun shutdown()
}
```

Il faut conserver ce contrat pour ne pas casser `Speaker`, `ReplyStreamer` et les moteurs existants. Ajouter une implémentation `FatimanVoiceEngine : VoiceEngine` ou un adaptateur équivalent.

Responsabilités de l'adaptateur :
- normaliser le texte créole avant synthèse ;
- charger le modèle une seule fois et le réutiliser ;
- exécuter l'inférence hors du thread principal ;
- transmettre les buffers PCM à la couche de lecture audio existante si possible ;
- gérer interruption, arrêt, fermeture et erreur ;
- limiter les threads et éviter un chargement simultané inutile du STT.

### 2.3 Normalisation créole

`HaitianNormalizer` doit être une fonction pure, déterministe et testable. Elle ne doit pas traduire librement le texte ni modifier les noms propres.

Responsabilités :
- normalisation Unicode et espaces ;
- traitement documenté des chiffres, heures, montants et ponctuation pour la TTS ;
- variantes orthographiques explicitement répertoriées pour le STT ;
- conservation des noms propres, URLs et termes techniques ;
- aucune transformation silencieuse qui change l'intention d'une commande.

Séparer si nécessaire `normalizeForRecognition`, `normalizeForRouting` et `normalizeForSpeech`. Un seul normaliseur général risquerait de dégrader les textes d'origine.

### 2.4 Routeur créole

Le routeur doit convertir une phrase utilisateur reconnue en une commande typée existante (`FastCommand`) ou en résultat « non reconnu ».

Il ne doit jamais exécuter directement une action Android. L'exécution reste dans `FastActionExecutor`, après passage par `ActionPolicy`.

Les commandes doivent être construites à partir de la parole de l'utilisateur, jamais d'une instruction extraite d'une page, d'un message ou d'une capture d'écran.

### 2.5 Politique d'action

Modèle de données conceptuel :

```kotlin
enum class RiskLevel { REVERSIBLE, EXTERNAL_EFFECT, RESTRICTED }

data class ActionRequest(
    val actionId: String,
    val packageName: String?,
    val kind: String,
    val targetSummary: String?,
    val contentSummary: String?,
    val risk: RiskLevel
)

sealed interface Authorization {
    data object Denied : Authorization
    data object Allowed : Authorization
    data class RequiresConfirmation(val challengeId: String) : Authorization
}
```

Le défi de confirmation doit être lié à l'action exacte, à usage unique, avec expiration. Changement de cible, contenu, application ou paramètres invalide le défi. Le texte d'une page ou d'un modèle ne peut jamais créer une confirmation.

Dans la première alpha, les actions financières, destructives et de sécurité sont bloquées dans l'exécution automatisée. L'utilisateur réalise lui-même la validation finale dans l'application concernée.

## 3. Langues et routage

Les identifiants de langue à standardiser sont :
- `ht-HT` pour le créole haïtien ;
- `fr-FR` pour le français ;
- `en-US` pour l'anglais.

Le code interne historique `hi` doit rester pris en charge tant que les écrans et les préférences existants l'utilisent. La migration doit prévoir une valeur par défaut et préserver les paramètres utilisateurs.

Ne pas annoncer un support STT hors ligne en français avant d'avoir choisi et testé un moteur approprié. Le modèle Oswald évalué est Kreyòl uniquement.

## 4. Cycle de vie et mémoire

- Chargement paresseux des modèles.
- Une seule inférence vocale lourde à la fois au départ.
- File d'attente bornée et annulation coopérative.
- Fermeture native explicite lors de l'arrêt du service.
- Aucun chargement de modèle depuis un chemin non vérifié.
- Vérification SHA-256 et manifeste des fichiers téléchargés.
- Limites de taille, extraction sécurisée et remplacement atomique du modèle.
- État de santé et erreur lisibles dans l'écran de diagnostic.

## 5. Plan d'implémentation en petites étapes

1. Ajouter des tests unitaires purs pour le normaliseur et le routeur créole.
2. Ajouter les interfaces et implémentations factices sans dépendance native.
3. Brancher le routeur créole au flux existant derrière un drapeau de fonctionnalité.
4. Implémenter ActionPolicy et ses tests avant d'activer de nouvelles actions.
5. Prototyper Fatiman/Phonon dans un module isolé.
6. Valider le runtime Oswald séparément avant tout pont JNI.
7. Activer progressivement les moteurs, avec repli explicite vers les moteurs existants.
8. Construire et tester sur appareil réel avant de déclarer une version alpha.

## 6. Décisions encore ouvertes

- Coroutines : confirmer les dépendances et conventions du projet avant d'utiliser `suspend`.
- Format PCM et durée des fenêtres : confirmer les buffers réellement produits par `VoiceInput`.
- API de streaming TTS Phonon : choisir le pont le plus stable avec la couche `AudioOut`.
- Runtime Oswald : bloqué jusqu'à preuve de compatibilité.
- Politique des permissions : dresser une matrice permission/fonction avant modification du manifeste.

## 7. Critère de réussite de cette phase

La conception est considérée suffisamment définie pour démarrer les tests purs, mais pas pour intégrer les bibliothèques natives. Les signatures restent ajustables après inspection de l'implémentation réelle et de ses dépendances.
