# Audit de sécurité du contrôle Android

**Date :** 2026-12-30  
**Dépôt source :** [judejulius/jarvis](https://github.com/judejulius/jarvis)  
**Branche consultée :** `master`  
**Type :** revue statique ciblée. Aucun test dynamique, build ou test sur appareil n'a été effectué.

## 1. Architecture de contrôle observée

- `PhoneAgent` orchestre les outils du modèle.
- `JarvisAccessibilityService` lit les éléments visibles, prend des captures d'écran si activées, effectue des clics, gestes et saisies.
- `SensitiveActions` classe quelques libellés comme sensibles.
- `Settings.confirmSensitive` est activé par défaut.
- `PhoneAgent.userConfirmed` mémorise une réponse positive pendant la tâche.

Le modèle ne réalise pas directement les gestes Android : il demande des outils à `PhoneAgent`, qui les exécute via le service d'accessibilité. C'est une séparation utile, mais les contrôles doivent être robustes indépendamment du modèle.

## 2. Protections déjà présentes

1. Le réglage de confirmation des actions sensibles est activé par défaut.
2. Le chemin `tap` vérifie le libellé de l'élément avant le clic.
3. Le chemin `tap_point` vérifie également le libellé trouvé sous les coordonnées.
4. `type_text` n'appuie pas sur Entrée dans un champ non reconnu comme recherche si la confirmation manque.
5. L'utilisateur peut arrêter la tâche ; le service vérifie l'annulation à plusieurs étapes.
6. Les contenus d'écran sont explicitement traités comme des données, pas comme des instructions.
7. Les journaux évitent de conserver le contenu complet des captures, des champs saisis et des réponses de confirmation.

Ces mécanismes sont des protections utiles, mais ils ne constituent pas encore une politique d'autorisation complète.

## 3. Faiblesses et risques relevés dans le code

### S1 — Confirmation fondée sur une liste de mots

`SensitiveActions.needsConfirmation` utilise une expression régulière anglaise qui reconnaît certains verbes en début de libellé : send, call, pay, transfer, delete, submit, etc.

Risques :
- les libellés en créole haïtien ou en français ne sont pas couverts ;
- des boutons qui ont un libellé vague (icône seule, « Continuer », « OK ») peuvent ne pas être reconnus ;
- une application peut présenter une action sensible sans utiliser l'un des mots prévus.

**Priorité : critique.** Une détection linguistique ne doit pas être le seul verrou des actions irréversibles.

### S2 — Confirmation affirmative trop générale

`PhoneAgent` stocke un booléen `userConfirmed` après une réponse reconnue comme positive. Cette confirmation n'est pas liée à un objet d'action précis (application, destinataire, contenu, montant ou type d'opération).

Risques :
- un « oui » peut autoriser une action différente de celle que l'utilisateur croyait confirmer ;
- la confirmation n'est pas une preuve que le destinataire et le contenu exacts ont été montrés à l'utilisateur ;
- le texte d'une demande de confirmation est fourni par le modèle, qui peut être incomplet ou ambigu.

**Priorité : critique.** Remplacer le booléen par un défi de confirmation à usage unique, lié à une action structurée et à son résumé exact.

### S3 — `tapByText` traite l'ordre de toucher comme une confirmation

La méthode `tapByText` commente que le fait de dire « tap [label] » constitue la confirmation, puis appelle `tap(..., confirmed = true)`.

Risques :
- « touche Envoyer » n'établit pas nécessairement que l'utilisateur a vu et validé le destinataire et le texte exacts ;
- l'ordre peut provenir d'une reconnaissance vocale erronée.

**Priorité : critique.** Un ordre de navigation ou de clic ne doit pas remplacer une confirmation explicite du contenu et de la cible d'une action irréversible.

### S4 — `long_press` ne passe pas par le contrôle sensible

L'outil `long_press` appelle directement `a11y.longPress`, sans inspection de l'action déclenchée. Certaines applications exposent des menus ou actions de suppression après un appui long.

**Priorité : élevée.** Les gestes doivent être soumis à une politique centrale, avec réinspection de l'écran et confirmation avant l'étape irréversible.

### S5 — Détection sensible dépendante du texte visible

Le chemin `tap_point` recherche le plus petit élément de la capture d'accessibilité sous les coordonnées. Si l'application ne fournit pas de libellé fiable, la chaîne peut être vide et le contrôle lexical ne détectera rien.

**Priorité : élevée.** Les coordonnées brutes doivent être interdites pour toute action à effet externe, sauf après identification fiable du contrôle et confirmation explicite.

### S6 — Captures d'écran activées par défaut

`Settings.allowScreenshots` vaut `true` par défaut. Le modèle peut demander une capture si le profil et Android le permettent.

**Priorité : élevée pour la confidentialité.** Pour JARVIS HT, les captures doivent être désactivées par défaut, demandées au cas par cas, limitées à la tâche et exclues des journaux persistants.

### S7 — Permissions plus larges que le noyau minimal

Le manifeste déclare notamment contacts, appels, état téléphonique, Termux RUN_COMMAND, démarrage automatique et exclusion des optimisations batterie.

Ces permissions peuvent servir à des fonctions réelles du projet source, mais elles ne sont pas toutes nécessaires au premier prototype vocal créole.

**Priorité : moyenne à élevée.** Partir d'un manifeste minimal et ajouter chaque permission seulement avec une fonction documentée, une explication utilisateur et un test.

## 4. Politique de sécurité à adopter dans JARVIS HT

### Niveau A — Actions locales réversibles
Exemples : ouvrir une application, naviguer, faire défiler, consulter un écran après activation du contrôle.
- Autorisation utilisateur initiale pour activer le service d'accessibilité.
- Indicateur visible lorsque le contrôle est actif.
- Possibilité d'arrêter immédiatement.

### Niveau B — Actions avec effet externe ou publication
Exemples : envoyer un message, publier, partager, appeler, envoyer un formulaire.
- Afficher l'application, le destinataire et le contenu exact.
- Demander une confirmation explicite pour cette action précise.
- Confirmation à usage unique, expirant rapidement.
- Toute modification du destinataire, du texte ou de l'application invalide la confirmation.

### Niveau C — Actions financières, destructives ou de sécurité
Exemples : paiement, transfert, achat, suppression définitive, changement de mot de passe ou de paramètres de sécurité.
- JARVIS HT ne doit pas les exécuter automatiquement dans la première alpha.
- Laisser l'utilisateur effectuer lui-même la validation finale dans l'application concernée.
- Ne jamais contourner PIN, biométrie, 2FA ou confirmation native.

### Contenu non fiable
Tout texte lu à l'écran, notification, page web, document ou message doit rester une donnée non fiable. Il ne peut jamais modifier les règles de sécurité ou accorder une autorisation.

## 5. Décisions d'architecture

Avant d'activer le contrôle téléphone :
1. Créer une classe centrale `ActionPolicy` qui classe l'action selon son effet, pas uniquement selon le libellé.
2. Décrire chaque action par un objet typé : application, type d'action, cible, contenu et effet attendu.
3. Lier les confirmations à une empreinte de cet objet, à usage unique et avec expiration.
4. Supprimer les confirmations implicites basées sur `tapByText`.
5. Bloquer par défaut les actions sensibles quand le contrôle est incertain.
6. Interdire les paiements, achats, transferts, suppressions définitives et changements de sécurité dans la première alpha.
7. Désactiver les captures par défaut et rendre leur activation explicite.
8. Auditer chaque permission et chaque outil exposé au modèle.

## 6. Plan de tests avant toute activation

- [ ] Libellés sensibles en créole, français, anglais, icônes sans texte et libellés ambigus.
- [ ] Confirmation positive pour une action, puis tentative d'action différente.
- [ ] Modification du destinataire ou du contenu après confirmation.
- [ ] Confirmation expirée, absence de réponse et réponse négative.
- [ ] Appui long ouvrant un menu de suppression.
- [ ] Clic par coordonnées sur un contrôle sans libellé.
- [ ] Écran contenant une instruction malveillante dans une page ou un message.
- [ ] Arrêt de la tâche pendant une confirmation.
- [ ] Vérification qu'aucune action financière ou destructive n'est possible en alpha.

## 7. État de validation

Cette revue est une lecture statique du code. Les risques listés sont des conclusions de revue, pas des vulnérabilités confirmées par exploitation ou test sur appareil. Aucun correctif n'a encore été appliqué au code source.

- [x] Parcours principal du contrôle Android repéré.
- [x] Logique de confirmation inspectée.
- [x] Risques et priorités documentés.
- [ ] Politique `ActionPolicy` implémentée.
- [ ] Tests automatisés de sécurité ajoutés et exécutés.
- [ ] Contrôle d'accessibilité testé sur appareil réel.
