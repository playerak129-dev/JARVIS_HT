# Audit de localisation et de la voix

Date de l'audit : 2027-01-01  
Branche de travail : `dev`  
Périmètre produit confirmé : créole haïtien (`ht`) et français (`fr`) uniquement.

## État vérifié

### Ce qui est déjà correctement verrouillé

- `VoiceLanguageCatalog` ne contient que `HAITIAN_CREOLE` et `FRENCH`.
- Les deux packs sont `IN_TEST` pour la reconnaissance et la synthèse. Aucun n'est téléchargeable.
- `AssistantSection` n'expose plus les anciens choix de reconnaissance anglais et hindi. Il affiche un statut indiquant que les packs créole et français sont en validation.
- L'onboarding ne télécharge plus que le détecteur de mot de réveil. Son texte précise que les packs de reconnaissance et de synthèse créole/français seront proposés séparément après validation.
- `Setup.remaining()` exclut les anciens téléchargements anglais de reconnaissance et Kokoro.
- Le texte de statut précise que les anciens moteurs anglais/hindi ne sont pas des langues prises en charge.

### Écarts encore présents

1. **Ressources de l'interface** : `values/strings.xml` contient encore l'interface de base en anglais. Aucune ressource `values-fr` ni `values-ht` n'existe actuellement. La décision de langue produit n'est donc pas encore appliquée à l'ensemble de l'interface.
2. **Hindi résiduel** : le dossier `values-hi` existe encore et expose des ressources hindi héritées. Il faut le retirer ou le neutraliser après vérification de toutes ses références.
3. **Reconnaissance anglaise héritée** : `VoiceInput.load()` charge encore le modèle Kroko anglais si ses fichiers sont présents dans le stockage privé. Le fait de masquer le choix dans l'interface ne suffit pas à empêcher un ancien modèle déjà installé d'être utilisé.
4. **Téléchargements hérités dans les paramètres** : `SettingsFragment` lie encore une ligne de téléchargement de reconnaissance vocale et une ligne Kokoro. Ces lignes ne sont pas alignées sur la disponibilité réelle des packs créole/français.
5. **Synthèse vocale** : Kokoro et les voix cloud restent proposées dans les paramètres. Leur présence ne prouve pas qu'une voix créole ou française fonctionne correctement. Il faut distinguer les moteurs génériques, leurs langues réellement disponibles et les packs certifiés.
6. **Réponses encore forcées en anglais** : \`ReplyLanguage.instruction()\` demande explicitement aux modèles de répondre en anglais, et \`Settings.speechLanguage\` ne stocke que \`en\` ou \`hi\`. Le réglage de langue produit et la logique réelle de réponse sont donc encore contradictoires.
7. **Texte dynamique et contenu produit** : les libellés XML ne couvrent pas les textes codés en dur dans les activités, services, messages d'erreur et exemples de commandes. Une traduction des seuls fichiers XML ne suffira pas.

## Décisions de mise en œuvre

- Ne pas marquer un pack comme disponible tant que STT et TTS n'ont pas passé ensemble les tests de la porte de validation.
- Ne pas conserver une reconnaissance anglaise ou hindi comme choix utilisateur caché ou de secours silencieux.
- Ne pas demander aux modèles de répondre systématiquement en anglais : la politique de réponse devra accepter le créole haïtien et le français, avec une langue de repli explicite et testée.
- Garder le détecteur local « Hey Jarvis » séparé de la reconnaissance des commandes : ce détecteur n'est pas un moteur STT.
- Conserver la saisie texte comme solution utilisable tant que les packs vocaux ne sont pas certifiés.
- Ne pas supprimer les anciens fichiers de modèle déjà installés sans migration explicite ; cesser d'abord de les charger et de les proposer.
- Créer des ressources Android complètes `values-fr` et `values-ht`, puis auditer les textes codés en dur et les paramètres de langue Android 13+.
- Tester le comportement réel sur ARM64 avant de publier un pack. Les tests unitaires et la compilation CI ne remplacent pas ce test appareil.

## Ordre des prochaines étapes

1. Neutraliser les anciens téléchargements anglais/hindi dans l'interface, empêcher le chargement automatique de l'ancien ASR anglais, supprimer le repli implicite vers la reconnaissance Google en anglais et remplacer la politique de réponse forcée en anglais. Tant qu'aucun pack ht/fr n'est certifié, garder la commande vocale désactivée plutôt que de prétendre comprendre la mauvaise langue.
2. Vérifier les ressources localisées hindi et les références associées avant retrait.
3. Traduire l'ensemble des ressources communes en français et en créole haïtien, en conservant exactement les clés et les paramètres de format (`%1$s`, `%1$d`, etc.).
4. Inventorier puis traduire les textes codés en dur et les exemples de commandes.
5. Repasser CI, vérifier la configuration de langues Android et auditer les régressions.
6. Reprendre séparément la validation technique des moteurs Oswald-ASR et Fatiman-TTS, puis la recherche d'un couple français STT/TTS.

## Validation CI

Le workflow CI 75, sur le commit `37f80504b6c6bc713dc37e1b23598783b8827edd`, est terminé avec succès. Les jobs `build` et `native-runtime-arm64` sont tous deux en succès. Cela valide le code compilé par ce workflow, pas l'installation ni le scénario vocal sur un téléphone physique.
