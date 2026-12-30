# Évaluation des moteurs vocaux créoles

**Date :** 2026-12-30  
**Statut :** recherche documentaire, aucune compilation ni exécution sur téléphone.

## Résumé exécutif

- **STT : Oswald-mini-V1 est prometteur, mais son intégration Android n'est pas encore validée.** Son modèle est publié pour le runtime `cactus-needle`. Le runtime Cactus Compute 4.0.0 fournit bien des binaires Android ARM64 et une bibliothèque C statique, mais cela ne prouve pas que cette version sait charger ce modèle. Il faut une preuve de compatibilité avant de développer le pont JNI.
- **TTS : Fatiman-mini-V1 avec Phonon CPU est le chemin Android documenté le plus direct parmi les deux modèles étudiés.** Phonon fournit un wrapper Kotlin, mais il faut compiler sa bibliothèque native avec Rust/cargo-ndk/NDK. Le modèle et son runtime doivent être testés sur le téléphone cible.
- **Alternative TTS à évaluer : Fatiman-TTS-v2-onnx.** Il existe un export ONNX mobile, mais ses poids totalisent environ 239 MB avant les autres fichiers. L'intégration et la consommation mémoire ne sont pas encore validées.

## 1. Oswald-mini-V1 : reconnaissance vocale (STT)

### Faits publiés par l'auteur
- Modèle Kreyòl uniquement, code de langue `ht`.
- Archive quantifiée `.cact` d'environ 29 MB.
- Le modèle est explicitement prévu pour `cactus-needle`.
- Entrée : audio mono 16 kHz, jusqu'à 30 secondes.
- Résultat annoncé par l'auteur : WER 13,8 % et CER 5,3 % sur 1 700 clips avec transcriptions humaines. Ce sont des résultats rapportés par l'auteur, pas une validation indépendante sur notre téléphone.
- Licence annoncée : Apache 2.0.

### Risque d'intégration
Le runtime Cactus 4.0.0 publie un dossier Android ARM64 avec `cactus`, `libcactus.a` et `cactus.h`. La bibliothèque est statique, donc une intégration Kotlin nécessiterait un pont natif/JNI ou une autre interface native.

**Point non résolu :** les éléments publics consultés ne démontrent pas que le runtime Cactus 4.0.0 est interchangeable avec `cactus-needle` pour charger le fichier Oswald. La présence de l'extension `.cact` ne suffit pas à établir la compatibilité.

### Décision
Ne pas coder encore le pont JNI. Première étape : obtenir une confirmation explicite de compatibilité du mainteneur ou réaliser un test minimal de chargement sur un environnement Android ARM64. En cas d'échec, rechercher une version exacte du runtime Needle compatible ou un export alternatif du modèle.

## 2. Fatiman-mini-V1 : synthèse vocale (TTS)

### Faits publiés par l'auteur
- Modèle Kreyòl d'environ 65 MB en quantification Q8.
- Utilise le runtime Phonon.
- Recommande `lang="none"`, le normaliseur Kreyòl fourni, une température de 0,3 et un seul flow step.
- Les nombres et symboles doivent être normalisés en mots créoles.
- Licence annoncée : CC-BY-4.0. Attribution requise. Les voix publiées ont été fournies avec consentement ; ne pas les utiliser pour tromper quelqu'un.

### Android
La documentation Phonon décrit :
- une bibliothèque native CPU `libptts_ffi.so` ;
- un wrapper Kotlin `PhononTTS.kt` ;
- JNA 5.17.0 ;
- une compilation avec Rust, cargo-ndk et Android NDK ;
- une sortie ARM64 et x86_64, mais pas ARMv7 ;
- une sortie PCM float mono à 24 kHz dans l'exemple Android ;
- un réglage explicite du nombre de threads avant le premier chargement du runtime.

Le build ARM64 par défaut active dotprod/fp16 (ARMv8.2). Un build plus compatible est documenté avec `ARM64_FEATURES=`, au prix d'une vitesse potentiellement plus faible.

### Décision
Candidat TTS prioritaire pour un prototype, sous réserve de compiler la bibliothèque et de mesurer le temps de chargement, la latence, le pic RAM, la température et la stabilité. Ne pas charger le modèle à chaque phrase : garder une instance réutilisable et fermer proprement le moteur.

## 3. Alternative : Fatiman-TTS-v2-onnx

L'auteur publie un export ONNX pour téléphones. Les quatre principaux modèles annoncés font environ :
- text conditioner : 16 MB ;
- backbone Q4 : 190 MB ;
- flow head : 10 MB ;
- Mimi decoder : 23 MB.

Total indicatif : environ 239 MB de fichiers de modèles, hors runtime et mémoire de travail. Ce chiffre n'est pas une mesure de RAM. Cette voie mérite un prototype comparatif si l'intégration Phonon pose problème, mais elle n'est pas automatiquement plus légère en mémoire.

## 4. Compatibilité avec notre application

Le dépôt source utilise déjà sherpa-onnx pour le mot d'activation et la reconnaissance anglaise. La stratégie proposée reste :
- conserver sherpa-onnx pour le mot d'activation et le chemin anglais existant ;
- isoler le STT Kreyòl derrière une interface dédiée ;
- isoler le TTS Kreyòl derrière une interface dédiée ;
- éviter de charger simultanément STT et TTS sur un téléphone à mémoire limitée ;
- tester séparément les moteurs avant de les brancher au service principal.

L'application source déclare actuellement plusieurs ABI, dont ARMv7. Phonon CPU ne fournit pas de binaire ARMv7 dans son guide Android. Il faudra soit limiter la distribution de la première alpha à ARM64, soit fournir un TTS de remplacement pour ARMv7. Ne pas supprimer silencieusement le support ABI existant.

## 5. Plan de validation requis

### STT
- [ ] Confirmer la compatibilité Oswald avec un runtime Android exact.
- [ ] Charger le modèle depuis le stockage privé de l'application.
- [ ] Tester des clips créoles propres et bruités, accent/variantes et commandes courtes.
- [ ] Mesurer latence, pic RAM, température et erreurs.
- [ ] Vérifier arrêt, reprise et libération des ressources.

### TTS
- [ ] Compiler Phonon pour ARM64.
- [ ] Charger Fatiman-mini-V1 Q8 avec `lang="none"`.
- [ ] Appliquer le normaliseur créole avant synthèse.
- [ ] Tester les voix publiées, avec attribution et usage non trompeur.
- [ ] Mesurer latence du premier audio, RAM, température et stabilité.
- [ ] Vérifier le comportement en interruption et la libération du moteur.

## 6. Conclusion provisoire

**Ne pas intégrer Oswald dans le service principal tant que le couple modèle/runtime n'est pas validé.**  
**Prototyper Fatiman-mini-V1 + Phonon CPU en premier pour le TTS**, car le chemin Android est documenté, tout en gardant l'option ONNX comme comparaison.

Aucun moteur n'a été compilé, chargé ou testé sur le Samsung cible. Les performances annoncées par les auteurs sur Apple M3 Pro ou navigateur ne doivent pas être extrapolées au téléphone Android.
