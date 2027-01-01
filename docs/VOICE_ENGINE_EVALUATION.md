# Évaluation des moteurs vocaux créoles

**Date :** 2027-01-01  
**Statut :** audit documentaire actualisé. Aucun modèle créole n'est encore intégré ou exécuté sur le Samsung cible.

## Décision de travail

- **STT prioritaire à prototyper : Oswald-ASR-0.6-V2-GGUF**, sous réserve d'un test audio bout en bout sur le binaire Android ARM64 actuellement épinglé.
- **TTS prioritaire à prototyper : Fatiman-TTS-v2-onnx**, sous réserve d'un test de chargement ONNX, des opérateurs quantifiés et de la mémoire Android.
- **Ne pas activer le créole dans les paramètres utilisateur** tant que reconnaissance, synthèse, interruptions, commandes et tests natifs ne sont pas validés.
- Garder l'APK léger et télécharger les modules vocaux pendant la configuration initiale, uniquement après choix de langue.
- Ne proposer aucun téléchargement tant que le pack complet (STT + TTS) n'est pas certifié par la porte de validation décrite dans [VOICE_MODEL_RELEASE_GATE.md](VOICE_MODEL_RELEASE_GATE.md).
- Le catalogue actuel bloque volontairement les packs créole et français : ils restent en test.

## 1. Reconnaissance vocale — Oswald-ASR-0.6-V2

Source : [model card Oswald-ASR-0.6-V2](https://huggingface.co/jsbeaudry/Oswald-ASR-0.6-V2)  
GGUF : [Oswald-ASR-0.6-V2-GGUF](https://huggingface.co/jsbeaudry/Oswald-ASR-0.6-V2-GGUF)

### Faits publiés

- Reconnaissance du créole haïtien, fine-tune de Qwen3-ASR 0.6B.
- Licence déclarée : Apache-2.0.
- Les résultats publiés pour V2 annoncent WER 9,1 et CER 3,5 sur 1 316 extraits avec transcriptions humaines.
- Sur 441 extraits téléphoniques Datamio de locuteurs tenus à l'écart de l'entraînement : WER 5,2 pour V2.
- Sur le jeu YouTube, V2 est moins bon que V1 dans le tableau publié : WER 29,8 contre 24,6. Les résultats varient fortement selon le domaine.
- La carte signale un cas de répétition de phrase ; elle recommande de plafonner la génération à environ 6 tokens par seconde de parole et de supprimer les répétitions excessives.
- Le GGUF Q4_K_M du décodeur est annoncé à environ 397 MB. Le projecteur audio Q8 est un fichier séparé : il faut télécharger et associer le projecteur V2 correspondant, jamais celui de V1.

Ces chiffres sont ceux de l'auteur. Ils ne représentent pas une mesure indépendante sur notre appareil.

### Compatibilité avec le runtime JARVIS HT

Le dépôt épingle llama.cpp sur la référence `b12099`, résolue vers le commit `bee23322f1baa3d2dd16b8339bed6aff4a8eb663` du 2026-11-04. La documentation multimodale présente dans cette révision liste Qwen3-ASR. La documentation amont indique que `llama-server` accepte les entrées audio via son API `/chat/completions`.

Cela rend le couple modèle/runtime techniquement plausible sans ajouter un second moteur natif. Ce n'est toutefois pas encore une preuve que le serveur Android embarqué, sa configuration et le projecteur V2 fonctionnent ensemble.

### Décision d'intégration

Créer un service STT distinct du modèle de conversation :
1. enregistrer un court segment mono depuis le pipeline micro existant ;
2. convertir et normaliser l'audio au format attendu ;
3. transmettre le segment au moteur Oswald local, sans réseau ;
4. récupérer uniquement la transcription ;
5. appliquer un plafond de longueur et un filtre anti-répétition ;
6. libérer le moteur ou le mettre en veille avant de relancer le modèle conversationnel si la mémoire est faible.

Ne pas faire tourner simultanément Oswald et un grand modèle conversationnel sur le téléphone 4 GB. Ne pas autoriser une transcription à déclencher directement une action sensible sans revue utilisateur.

## 2. Synthèse vocale — Fatiman-TTS-v2-onnx

Source : [Fatiman-TTS-v2-onnx](https://huggingface.co/jsbeaudry/Fatiman-TTS-v2-onnx)

### Faits publiés

- Fine-tune Pocket TTS pour le créole haïtien, exporté pour ONNX Runtime et usage local.
- Licence déclarée : CC-BY-4.0. L'attribution doit être conservée dans l'application et les distributions.
- Les neuf voix publiées sont accompagnées d'un consentement signé de leurs locuteurs. Ne jamais utiliser ce modèle pour imiter une personne sans autorisation ni pour tromper.
- Les principaux fichiers annoncés : conditioner 16 MB, backbone Q4 190 MB, flow head 10 MB et décodeur Mimi 23 MB. Total indicatif : environ 239 MB, hors tokenizer, voix, runtime et mémoire de travail.
- Sortie audio annoncée : PCM 24 kHz, compatible en principe avec le format de sortie déjà utilisé par `AudioOut`.
- Les nombres et symboles doivent être convertis en mots créoles avant synthèse.
- Le contrôle publié de l'export ONNX contre V1 est limité à 3 voix × 8 phrases, avec CER moyen annoncé autour de 4,9 %. Ce n'est pas une évaluation exhaustive.

### Décision d'intégration

Le format ONNX et la taille des poids en font un candidat intéressant pour Android, mais il faut vérifier :
- la disponibilité et la version d'ONNX Runtime Android ;
- la prise en charge CPU de `MatMulNBits` et des tenseurs KV dynamiques ;
- la compatibilité exacte des entrées/sorties de chacun des quatre graphes ;
- le coût mémoire des caches de voix et de génération ;
- la latence du premier audio, la génération en flux et l'interruption immédiate.

Ne pas supposer que l'AAR sherpa-onnx déjà présent fournit automatiquement une API générique compatible avec ce modèle. Vérifier les dépendances natives avant d'ajouter un second runtime ONNX, afin d'éviter des conflits de bibliothèques.

## 3. Candidats non retenus pour la première intégration

### Whisper-medium-ht
- Licence annoncée Apache-2.0.
- Modèle basé sur Whisper Medium et entraîné sur environ 41 heures de données de conférences.
- L'auteur précise qu'il ne recommande pas ce modèle pour les autres langues.
- Taille et consommation probables trop élevées pour le premier prototype sur un téléphone 4 GB, comparées à Oswald V2.

### wav2vec2-HAT-1.4K-large
- Modèle de recherche intéressant, pré-entraîné sur plusieurs corpus haïtiens.
- Licence CC-BY-NC-SA-4.0 et accès soumis à approbation.
- Non retenu pour une application publique commerciale ou une redistribution sans analyse juridique distincte.

### SpeechT5_TTS_Haitian
- Modèle TTS créole publié, mais la page consultée ne déclare pas clairement une licence de redistribution pour le fine-tune.
- Pas de voie Android légère et reproductible démontrée.
- Ne pas embarquer avant clarification de licence et test d'inférence.

## 4. Architecture proposée

L'architecture produit retenue est hybride : interface, orchestration, sécurité et gestion des permissions dans l'APK ; moteurs et poids vocaux en modules téléchargeables à la configuration. Les modules doivent être versionnés, vérifiés par SHA-256, installés atomiquement dans le stockage privé et supprimables. Le mode texte doit rester utilisable sans télécharger de moteur vocal.

Le catalogue de sortie ne doit exposer qu'Haïtien et Français. Un pack n'est visible et téléchargeable que lorsque ses deux moteurs STT et TTS sont VALIDATED et qu'un manifeste de version est figé. Voir [VOICE_MODEL_RELEASE_GATE.md](VOICE_MODEL_RELEASE_GATE.md).



- Garder sherpa-onnx pour le mot d'activation et le chemin anglais existant.
- Ajouter une interface STT indépendante, avec un moteur Kreyòl optionnel Oswald.
- Ajouter une interface TTS indépendante, avec un moteur Kreyòl optionnel Fatiman.
- Garder le routage linguistique séparé de la sélection du modèle et du moteur audio.
- Charger un seul moteur lourd à la fois ; priorité à la stabilité et à la température plutôt qu'à la simultanéité.
- Ne jamais remplacer silencieusement la transcription anglaise existante par un moteur créole non testé.
- Prévoir une solution de repli vers la saisie texte si le modèle vocal est absent, indisponible ou en erreur.
- Stocker les modèles dans le répertoire privé de l'application, vérifier leur empreinte SHA-256 et permettre leur suppression depuis les paramètres.

## 5. Plan de validation obligatoire

### STT Oswald
- [ ] Récupérer les poids Q4 et le projecteur V2 exacts ; vérifier licences, tailles et empreintes.
- [ ] Vérifier que la révision llama.cpp épinglée accepte le projecteur V2 et l'audio sur ARM64 Android.
- [ ] Créer un test d'inférence CLI/API isolé avant d'intégrer le micro.
- [ ] Tester des voix de plusieurs régions, parole spontanée, bruit, noms, chiffres, adresses et commandes courtes.
- [ ] Mesurer latence, pic RAM, température, consommation batterie et erreurs.
- [ ] Tester la détection de répétitions et la limite de tokens.
- [ ] Vérifier arrêt, reprise et libération du moteur.

### TTS Fatiman
- [ ] Vérifier les licences et conserver l'attribution CC-BY-4.0.
- [ ] Vérifier les opérateurs ONNX sur Android ARM64, notamment MatMulNBits.
- [ ] Prototyper la génération sur quelques phrases, puis la sortie PCM 24 kHz vers AudioOut.
- [ ] Ajouter le normaliseur créole pour nombres, monnaie, dates et symboles.
- [ ] Tester les voix et le consentement, la latence, le pic RAM, la température et l'interruption.
- [ ] Vérifier qu'un échec bascule proprement vers la voix système.

### Appareil cible
- [ ] Installer sur le Samsung Galaxy XCover Pro Android 13, 4 GB RAM.
- [ ] Tester le fonctionnement en ligne et hors ligne.
- [ ] Tester le scénario complet : réveil, écoute créole, transcription, réponse créole, lecture vocale, interruption.
- [ ] Confirmer que l'application ne garde pas deux modèles lourds en mémoire.

## 6. Conclusion

Oswald-ASR-0.6-V2-GGUF est désormais le candidat STT prioritaire : il possède une licence Apache-2.0, des résultats publiés sur des voix téléphoniques et une voie GGUF qui peut réutiliser le llama.cpp déjà épinglé. Fatiman-TTS-v2-onnx est le candidat TTS prioritaire : export mobile documenté, taille des graphes raisonnable et licence CC-BY-4.0 avec attribution et consentement des voix.

**Aucun des deux n'est encore intégré, compilé ou validé sur le téléphone.** La prochaine étape est un prototype technique isolé, pas une activation prématurée de l'option Kreyòl dans l'application.
