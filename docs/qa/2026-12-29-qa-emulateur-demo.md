# QA écran par écran, émulateur en mode démo (29 décembre 2026)

- **Version** : branche `claude/project-thread-f8tioi` (`01a5568`, PR 39), build démo (sans clés Supabase), installé avec `install -r`.
- **Appareil** : émulateur `XperienceMusic_QA` (écran 1080×2400, Android récent), son coupé. Aucun téléphone n'a été utilisé.
- **Méthode** : pilotage `adb`, lecture de l'arbre `uiautomator` pour taper les éléments, une capture par écran. Rien n'a été enregistré en vidéo : les animations ne sont pas jugées ici.
- **Portée** : première passe sur les écrans lisibles et sans écriture. Ce n'est pas encore la QA complète.

## Bilan

| Écran | Verdict |
|---|---|
| Semaine : en-tête, dates, annonce, setlist de 4 chants | OK. Au lancement à froid, le contenu met environ 1 à 2 s à apparaître : seule la barre d'onglets est visible, sans indicateur de chargement (à reprendre, voir plus bas) |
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

## Non couvert (à faire)

- Publier la setlist, déposer la répétition, ajout rapide d'un chant, édition d'un chant et de ses versions.
- Connexion par code, accueil (4 questions), déconnexion, suppression de compte.
- Exercices au micro, « Ta voix sur le chant de la semaine », notifications, mode hors connexion.
- Grande police, mode clair, rotation, tablette.
- Micro et sons réels, iPhone.

## À reprendre

1. Lancement à froid : écran vide pendant 1 à 2 s. Afficher un indicateur ou la structure de l'écran.
