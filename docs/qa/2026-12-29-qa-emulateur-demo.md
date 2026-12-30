# QA écran par écran, émulateur en mode démo (29 décembre 2026)

- **Version** : branche `claude/project-thread-f8tioi` (`01a5568`, PR 39), build démo (sans clés Supabase), installé avec `install -r`.
- **Appareil** : émulateur `XperienceMusic_QA` (écran 1080×2400, Android récent), son coupé. Aucun téléphone n'a été utilisé.
- **Méthode** : pilotage `adb`, lecture de l'arbre `uiautomator` pour taper les éléments, une capture par écran. Rien n'a été enregistré en vidéo : les animations ne sont pas jugées ici.
- **Portée** : première passe sur les écrans lisibles et sans écriture. Ce n'est pas encore la QA complète.

## Bilan

| Écran | Verdict |
|---|---|
| Semaine : en-tête, dates, annonce, setlist de 4 chants | OK. Au lancement à froid, l'écran reste vide quelques secondes : c'est voulu (`LoadingIndicator` attend 300 ms avant d'afficher son rond, pour ne jamais le faire clignoter), et l'émulateur, très chargé, allongeait l'attente. Non reproduit comme défaut |
| Chants : onglets Répertoire / Tout, recherche, liste | OK. Les chants de « Prochain service » reviennent aussi dans « De A à Z » (voulu : la liste A–Z couvre tout le répertoire) |
| Fiche d'un chant : tonalité, notations 1·4·5 / Do·Ré·Mi / C·D·E, paroles seules, accords | OK |
| Mode scène : plein écran, défilement automatique, vitesse, A+ / A−, précédent / suivant | OK. Au premier passage, Android affiche son aide « Viewing full screen » (propre au système) qui masque le haut de l'écran jusqu'à « Got it » |
| Lecteur : « Écouter la référence » | Le rond de chargement tourne puis le mini-lecteur apparaît. Pas de son vérifié (émulateur muet, démo sans vraie piste) |
| Planning : mois, « Planning validé », services | OK |
| Progrès : anneau, « Tout est à jour », Objectifs, Parcours, fiche d'un objectif | OK |
| À écouter, À valider | OK : commentaire, « À retravailler », « Valider », « Confirmer » |
| Mon compte : profil, avatar, accès responsables | OK |
| Mon profil | OK : « Enregistrer » inactif tant que rien n'a changé |
| Changer d'avatar : 16 avatars, import de photo, retrait | OK |
| Membres du groupe | OK, et **l'avatar choisi s'affiche maintenant** (PR 39) ; initiale pour qui n'a rien choisi |
| Accordeur : choix d'accordage, cases des cordes, jauge | S'ouvre et active le micro. Aucune note jouée : justesse non vérifiée |
| Aide | OK : onglets « Responsables » et « Membres » |

## Deuxième passe (même jour, mode démo)

| Parcours | Verdict |
|---|---|
| Déposer la répétition : liste des chants, « + » d'une prise, formulaire « Ajouter une version » | OK jusqu'au choix du fichier (sélecteur système non essayé) |
| Modifier la setlist : dates, message, monter / descendre / retirer, ajout depuis le répertoire, « Publier » | OK : ajout d'un chant puis publication donne « Setlist · 5 chants » et « Publiée par Grace » |
| Semaine : « Télécharger », « Déposer la répétition », « Modifier la setlist », « Préparer une autre semaine » | Présents et cohérents avec l'aide |
| Se déconnecter | OK : confirmation qui prévient de la perte des essais non synchronisés |
| Connexion (e-mail, code à 6 chiffres) | OK en démo (code 123456) |
| Accueil : prénom, rôle, voix, niveau, « Commencer » | OK : arrive sur Semaine, avatar « T » (initiale) |
| Grande police (échelle 1,6), Semaine | OK : pas de chevauchement ; « It Is Well With My… » est coupé avec des points de suspension |

L'émulateur (2,5 Go de mémoire, Mac très chargé) a affiché une fois « Process system isn't responding » puis « Xperience Music isn't responding » en pleine saisie. La journalisation montre des images sautées dues à la charge du système, rien qui désigne l'app : non retenu comme défaut, à revoir sur téléphone.

## Troisième passe (mode avion, paysage, clair, grande police)

| Parcours | Verdict |
|---|---|
| Mode avion : Semaine, Chants, Planning, Progrès, puis relance de l'app | OK. Le contenu déjà chargé reste lisible. La démo n'utilise pas le réseau : le comportement avec un vrai serveur coupé (bandeau, nouvelle tentative) reste à voir avec la vraie base |
| Rotation en paysage : Chants, fiche d'un chant | OK : une barre d'onglets verticale à gauche, la liste et la fiche utilisent la largeur. Semaine, Planning, Progrès et mode scène n'ont pas été capturés en paysage (l'émulateur lent a pris des captures avant la rotation) |
| Mode clair | Sans objet : l'app n'a qu'un thème sombre (`darkColorScheme` seul), quel que soit le réglage du système |
| Grande police (1,6) : Semaine, Chants, Planning, Progrès | OK, sauf un défaut léger : sur Chants, l'onglet « Notre répertoire · 6 » est coupé en « Notre répertoi… » |

## À corriger

1. Chants, police agrandie : le libellé de l'onglet « Notre répertoire » est tronqué. Permettre deux lignes ou raccourcir (« Répertoire »).

## Non couvert (à faire, plusieurs exigent un vrai téléphone)

- Grande police sur Mon compte, fiche d'un chant, mode scène, Aide, formulaires ; paysage sur Semaine, Planning, Progrès, mode scène.
- Sélecteur de fichier audio du dépôt de répétition, import d'une photo d'avatar.
- **Téléphone requis** : micro réel (accordeur avec une guitare, exercices, « Ta voix sur le chant de la semaine »), son réel, notifications push, bandeau hors connexion avec un vrai serveur, iPhone (PHPicker, notifications à l'ouverture).
