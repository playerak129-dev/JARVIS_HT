# Audit de sécurité du contrôle Android

**Date :** 2027-01-01  
**Branche :** `dev`  
**Type :** revue statique et durcissement du code. Les tests CI et les tests sur appareil doivent confirmer le comportement réel.

## 1. Architecture actuelle

- `PhoneAgent` orchestre les actions demandées par le modèle.
- `JarvisAccessibilityService` lit les éléments visibles, effectue les gestes autorisés et attend l'intervention physique de l'utilisateur pour les contrôles sensibles.
- `SensitiveActions` reconnaît des libellés sensibles en anglais, français et créole haïtien.
- `ActionPolicy` centralise la décision sur les taps : autoriser un contrôle ordinaire clairement étiqueté, demander une revue physique pour un contrôle sensible, bloquer si le libellé manque.
- Les captures d'écran sont désactivées par défaut.
- Le réglage générique `confirmSensitive` a été supprimé : il ne doit pas pouvoir désactiver les protections obligatoires.

## 2. Protections implémentées

1. **Taps par identifiant :** les libellés sensibles passent par l'attente d'un appui physique sur le contrôle exact. Le modèle ne peut pas valider ce clic avec un « oui » vocal.
2. **Taps par coordonnées :** les cibles sensibles ou sans libellé fiable sont bloquées. Les coordonnées restent réservées aux contrôles ordinaires clairement étiquetés.
3. **Confirmation vocale :** une réponse à `ask_user` peut clarifier une demande, mais ne devient pas une autorisation persistante pour une action choisie ensuite par le modèle.
4. **Saisie de texte :** la touche Entrée est refusée sauf pour un champ identifié comme recherche. Un message peut être préparé, mais l'utilisateur doit relire et envoyer lui-même.
5. **Appuis longs :** l'outil n'est plus exposé au modèle et reste bloqué côté exécution.
6. **Appels :** le chemin rapide résout le contact puis ouvre le composeur Android. JARVIS HT ne lance plus `ACTION_CALL`.
7. **Permissions :** `CALL_PHONE` et `READ_PHONE_STATE` ont été retirées du manifeste. `READ_CONTACTS` reste nécessaire pour résoudre un nom de contact.
8. **Captures :** le défaut de `Settings.allowScreenshots` est `false`. L'utilisateur doit activer la fonction explicitement.

## 3. Risques encore présents

### S1 — Classification lexicale, pas sémantique

La politique examine les libellés accessibles. Elle couvre maintenant des verbes fréquents en anglais, français et créole, même lorsqu'ils apparaissent après un préfixe. Cela ne suffit pas à comprendre l'effet réel d'un bouton.

Les libellés génériques courants (« OK », « Continue », « Allow », « Confirm », etc.) sont maintenant traités comme sensibles et exigent une revue physique. Un libellé inconnu, masqué ou mal décrit peut encore échapper à cette classification.

**Priorité : critique.** La classification par libellé est un filet de sécurité partiel, pas une garantie.

### S2 — Actions préparées par saisie

JARVIS peut saisir du texte dans un champ. Le verrou empêche l'envoi via Entrée dans un champ qui n'est pas reconnu comme recherche, mais l'utilisateur doit vérifier le destinataire et le contenu avant d'appuyer lui-même sur Envoyer.

**Priorité : élevée.** Garder les envois, publications, partages, formulaires et appels sous contrôle physique de l'utilisateur.

### S3 — Chemins d'actions directs et applications spécifiques

Le chemin d'appel direct a été supprimé. Les autres intents Android, fonctions spécifiques aux applications et actions ajoutées ultérieurement doivent être audités avant d'étendre les capacités.

**Priorité : élevée.** Aucun nouveau chemin ne doit contourner `ActionPolicy` ou déclencher une action externe sans revue.

### S4 — Actions financières, destructives et de sécurité

Les paiements, transferts, achats, suppressions définitives, changements de mot de passe et modifications de sécurité restent hors automatisation alpha. La confirmation native, le PIN, la biométrie et la 2FA ne doivent jamais être contournés.

**Priorité : critique.**

## 4. Règles obligatoires pour l'alpha

### Autorisé à automatiser
- Ouvrir une application.
- Naviguer dans des écrans et faire défiler.
- Rechercher dans un champ clairement identifié comme recherche.
- Préparer un texte sans l'envoyer.
- Ouvrir le composeur natif avec un numéro résolu, sans démarrer l'appel.

### Intervention physique obligatoire
- Envoyer un message, publier, partager, soumettre un formulaire ou passer un appel.
- Confirmer une action externe ou irréversible.
- Toute action dont la cible ou l'effet n'est pas clairement identifié.

### Interdit à l'automatisation
- Paiements, achats, transferts.
- Suppressions définitives.
- Changements de sécurité ou de compte.
- Contournement de PIN, biométrie, 2FA ou confirmation native.

Tout contenu d'écran, message, notification, page web ou document reste une donnée non fiable. Il ne peut jamais modifier les règles de sécurité ni accorder une autorisation.

## 5. Tests et validation

- [x] Parcours principal du contrôle Android repéré.
- [x] Réponses vocales non réutilisées comme autorisation persistante.
- [x] Décision centralisée `ActionPolicy` ajoutée.
- [x] Tests unitaires de la politique et des libellés anglais, français et créoles ajoutés.
- [x] Appel direct supprimé ; permissions téléphone inutiles retirées.
- [ ] Build APK et tests unitaires du dernier commit confirmés par CI.
- [ ] Contrôle d'accessibilité testé sur appareil réel.
- [ ] Tests de résistance aux libellés ambigus et aux applications personnalisées.

## 6. Conclusion

Le contrôle est nettement plus restrictif : les appels directs ne sont plus lancés, les actions sensibles par interface attendent l'utilisateur, les clics incertains sont bloqués et les captures sont désactivées par défaut.

La sécurité n'est pas encore complète. `ActionPolicy` s'appuie encore sur les libellés accessibles et ne comprend pas toujours le contexte sémantique de l'écran. Aucun contrôle sensible ne doit être déclaré sûr uniquement parce qu'un test unitaire passe. La validation finale exige une CI verte et un essai sur le téléphone Android cible.
