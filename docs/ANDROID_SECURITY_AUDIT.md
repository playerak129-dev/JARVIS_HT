# Audit de sécurité du contrôle Android

**Date :** 2026-12-31  
**Dépôt source :** [judejulius/jarvis](https://github.com/judejulius/jarvis)  
**Branche consultée :** `master`  
**Type :** revue statique ciblée. Aucun test dynamique, build ou test sur appareil n'a été effectué.

## 1. Architecture de contrôle observée

- `PhoneAgent` orchestre les outils du modèle.
- `JarvisAccessibilityService` lit les éléments visibles, prend des captures d'écran si activées, effectue des clics, gestes et saisies.
- `SensitiveActions` classe quelques libellés comme sensibles.
- L’ancien réglage `Settings.confirmSensitive` a été supprimé : il ne permettait pas de désactiver les barrières de sécurité.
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

### S3 — `tapByText` traitait l'ordre de toucher comme une confirmation

La méthode `tapByText` ne doit pas traiter « tap [label] » comme une confirmation d'un effet externe. Le correctif actuel appelle désormais `tap(..., confirmed = false)` ; l'action sensible reste soumise au contrôle existant.

Risques :
- « touche Envoyer » n'établit pas nécessairement que l'utilisateur a vu et validé le destinataire et le texte exacts ;
- l'ordre peut provenir d'une reconnaissance vocale erronée.

**Priorité : critique.** Le correctif retire cette confirmation implicite. Une confirmation structurée, liée à l'action exacte, reste à implémenter.

### S4 — `long_press` est désormais bloqué en automatisation

L'outil `long_press` renvoie désormais la consigne de revue manuelle au lieu d'exécuter le geste. Certaines applications exposent des menus ou actions de suppression après un appui long. Le geste pourra être réactivé après mise en place d'une politique centrale.

**Priorité : élevée.** Le blocage temporaire réduit le risque ; une politique centrale et une réinspection restent nécessaires.

### S5 — Détection sensible dépendante du texte visible (durcie partiellement)

Le chemin `tap_point` recherche le plus petit élément de la capture d'accessibilité sous les coordonnées. Si l'application ne fournit pas de libellé fiable, la chaîne peut être vide. Le chemin d'exécution renvoie maintenant vers une revue manuelle lorsque le libellé est vide, y compris pour `tap` par identifiant.

**Priorité : élevée.** Les points sans libellé fiable sont maintenant bloqués en automatisation. Les contrôles ambigus ou mal étiquetés restent un risque tant que la politique centrale n'existe pas.

### S6 — Captures d'écran : désactivées par défaut dans JARVIS HT

Le défaut de `Settings.allowScreenshots` est maintenant `false`. L'utilisateur doit activer explicitement les captures dans les paramètres avant qu'un modèle puisse en demander une.

**Priorité : élevée pour la confidentialité.** Le défaut est corrigé. Le contrôle au cas par cas et l'isolation stricte des captures restent à vérifier.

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


## 8. Correctifs de durcissement appliqués le 2026-12-31

- `tapByText` ne transforme plus la demande de toucher un libellé en confirmation implicite.
- Les actions `tap` et `tap_point` sans libellé d'accessibilité fiable sont renvoyées vers une revue manuelle.
- `long_press` est temporairement bloqué pour l'agent automatisé, car le menu révélé peut contenir une action destructive.
- Les captures d'écran sont désactivées par défaut ; l'utilisateur doit les activer explicitement.

Ces changements sont un durcissement partiel, pas une politique d'autorisation complète. Le booléen de confirmation générique `userConfirmed` reste un risque majeur : il n'est pas lié au destinataire, au contenu ou à l'action exacte. Il doit être remplacé avant d'activer des actions externes en alpha.


## 9. Correctifs vérifiés dans la branche dev — 2027-01-01

- Les captures d'écran sont désactivées par défaut.
- `tapByText` ne transforme plus l'ordre de navigation en confirmation d'une action sensible.
- `PhoneAgent` ne réutilise plus un « oui » vocal comme autorisation persistante. Les taps sensibles par identifiant attendent désormais l'appui physique de l'utilisateur dans le service d'accessibilité ; les taps par coordonnées sur une cible sensible ou non identifiée sont bloqués.
- Les appuis longs sont bloqués pour l'agent. La touche Entrée n'est acceptée que pour un champ reconnu comme recherche.
- `ActionPolicy` centralise la décision : libellé absent = blocage ; contrôle sensible = revue physique ; contrôle ordinaire étiqueté = automatisation permise.
- La détection couvre des libellés fréquents en anglais, français et créole haïtien, même si le mot sensible n'est pas au début du libellé.
- Le chemin rapide d'appel ne lance plus `ACTION_CALL` : il prépare le composeur natif et laisse l'utilisateur appuyer lui-même sur Appeler.
- Les permissions `CALL_PHONE` et `READ_PHONE_STATE` ont été retirées du manifeste ; seul l'accès aux contacts est conservé pour la résolution de nom.

Limites restantes : la classification reste lexicale et ne comprend pas parfaitement le contexte d'un écran. Un bouton mal étiqueté ou un libellé générique (« OK », « Continue ») peut masquer un effet externe. Les chemins d'actions directes supplémentaires et les applications spécifiques doivent encore être audités. Les actions financières, destructives et de sécurité restent interdites à l'automatisation alpha.
