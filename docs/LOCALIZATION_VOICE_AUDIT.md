# Audit de localisation et de la voix

Dernière mise à jour : 2027-01-02  
Branche de travail : `dev`  
Langues produit : créole haïtien (`ht`) et français (`fr`) uniquement.

## État du code

### Réponses et reconnaissance vocale

- `ReplyLanguage.instruction()` demande maintenant une réponse en créole haïtien ou en français, en suivant la langue de l'utilisateur et en prenant le créole comme langue de repli.
- Les anciens modèles ASR anglais ne sont plus chargés par `VoiceInput.load()`.
- Les chemins de reconnaissance Google en anglais/hindi ont été retirés du service. Une commande ne doit plus être envoyée silencieusement à un moteur dans une langue non certifiée.
- `VoiceLanguageCatalog` ne contient que `ht` et `fr`. Les deux packs restent `IN_TEST` pour STT et TTS et aucun pack n'est téléchargeable.
- La commande vocale est bloquée tant qu'un pack certifié et son moteur de reconnaissance ne sont pas présents. Le détecteur local « Hey Jarvis » reste indépendant et peut continuer à fonctionner. La saisie texte est le chemin de commande utilisable entre-temps.
- La locale de synthèse Android n'est plus forcée à l'anglais. Cela ne certifie pas pour autant la qualité de la voix système, de Kokoro ou d'une voix cloud en créole/français.
- Le téléchargement de l'ancien modèle de reconnaissance anglaise a été retiré des lignes visibles des paramètres. Les anciens fichiers éventuellement déjà présents ne sont pas supprimés.

### Localisation Android

- Ressources ajoutées : `app/src/main/res/values-fr/strings.xml` et `app/src/main/res/values-ht/strings.xml`.
- Couverture mesurée sur les ressources de base : **94 clés traduites sur 245** dans chaque langue (environ 38 %).
- Les clés restantes retombent encore sur les chaînes anglaises. La localisation de l'application est donc partielle, pas complète.
- Le dossier hérité `values-hi` est encore présent. Il ne doit pas être supprimé avant vérification des références et de la configuration de langues Android.
- Des textes codés en dur, exemples, erreurs et descriptions de fournisseurs restent à inventorier et localiser.
- Kokoro et certaines voix cloud restent visibles comme moteurs génériques de synthèse. Leur disponibilité ne doit pas être interprétée comme une certification ht/fr.

## CI et limites

- Le workflow 89 a réussi la compilation APK debug et le job de vérification ARM64.
- Le job tests/lint du run 89 n'a pas atteint l'exécution des tests : Maven Central a renvoyé HTTP 429 lors du téléchargement de `org.robolectric:nativeruntime-dist-compat:1.0.16`. C'est une limitation de résolution de dépendance sur le runner, pas un échec de test constaté.
- Le workflow CI a été modifié pour réessayer uniquement les échecs HTTP 429. Les autres erreurs de tests ou de lint restent bloquantes.
- Une compilation CI ne remplace pas l'installation et les essais sur un appareil Android ARM64 réel. Aucun test vocal physique ne permet encore de certifier les packs.

## Prochaines étapes

1. Compléter les 151 clés restantes dans les ressources françaises et créoles, puis vérifier automatiquement la parité des clés et les paramètres de format.
2. Localiser les textes codés en dur et les exemples de commandes.
3. Vérifier la configuration Android 13+ des langues proposées et neutraliser proprement les ressources hindi héritées.
4. Repasser les tests/lint après la modification du workflow.
5. Reprendre l'évaluation de moteurs STT/TTS ht et fr. Aucun moteur ne sera marqué validé sans essais reproductibles sur ARM64.
6. Effectuer les essais sur téléphone avant toute activation de la commande vocale.

## Règles de validation

- Ne pas annoncer une reconnaissance ou une synthèse créole/française fonctionnelle sans validation réelle.
- Ne pas réactiver un ASR anglais/hindi comme solution de secours cachée.
- Ne pas confondre détecteur de mot de réveil, reconnaissance de commande et synthèse vocale.
- Conserver la saisie texte tant que la reconnaissance ht/fr n'est pas certifiée.
