# Publier sur Google Play

Pas à pas pour Kevin, avec toutes les réponses à copier. On commence par le **test interne** : jusqu'à
100 personnes, pas d'examen par Google, le groupe installe depuis le Play Store et reçoit les mises à jour
tout seul. Pour une publication publique, un compte personnel récent doit d'abord faire un **test fermé
avec au moins 12 testeurs pendant 14 jours** ; on verra ça plus tard.

Pages web exigées par Google (hébergées avec la page de connexion) :

- Confidentialité : <https://yankamkevin.github.io/xperience-music-connexion/confidentialite.html>
- Suppression de compte : <https://yankamkevin.github.io/xperience-music-connexion/suppression-compte.html>

## 1. La clé et le fichier de l'appli

Pas de nouvelle clé à créer : XperienceMusic est signée avec **la clé commune de Kevin**
(`~/.kevin-android/kevin-apps.keystore`, alias `kevin`), celle de kevlegende et de ses autres applis.
Le fichier pour Google (`.aab`) est construit par GitHub (workflow « Google Play »), pas sur le Mac.

Une seule fois, sur le Mac, depuis le dossier de kevlegende (les scripts y vivent) :

```bash
bash mobile/creer-cle.sh XperienceMusic    # la clé commune -> secrets ANDROID_KEYSTORE_*
bash mobile/play-secret.sh XperienceMusic  # l'accès à l'API Google Play -> PLAY_SERVICE_ACCOUNT_JSON
```

Il faut aussi les secrets `SUPABASE_URL` et `SUPABASE_PUBLISHABLE_KEY` ([`supabase-setup.md`](supabase-setup.md),
étape 7) : sans eux l'appli serait la démo, et le workflow refuse de l'envoyer.

Ensuite, chaque fusion dans `main` construit l'AAB signé, lui donne un `versionCode` plus grand que le
précédent (100 + numéro du run) et l'envoie en **test interne** avec la fiche de `fastlane/metadata/android`.
Le fichier est aussi téléchargeable sur la page du run (Actions › Google Play › artefact
`xperiencemusic-aab`).

**La toute première fois**, l'API de Google ne sait pas créer l'appli : il faut envoyer ce premier AAB à
la main (étape 5), en le prenant dans l'artefact du dernier run. Ensuite tout est automatique.

## 2. Créer l'appli dans la Play Console

<https://play.google.com/console> › **Créer une application** :

| Champ | Réponse |
| --- | --- |
| Nom de l'application | Xperience Music |
| Langue par défaut | Français (France) – fr-FR |
| Application ou jeu | Application |
| Gratuite ou payante | Gratuite |
| Déclarations | cocher les deux |

## 3. « Configurer votre application » (tableau de bord)

**Politique de confidentialité** : l'adresse de confidentialité ci-dessus.

**Accès à l'application** : « Tout ou partie de la fonctionnalité est restreinte ». Google ne peut pas
lire nos e-mails pour recevoir un code : un seul compte, `revue-stores@xperiencemusic.app`, se connecte
donc par mot de passe (l'appli demande le mot de passe au lieu d'envoyer un code quand on tape cette
adresse). Tous les vrais membres gardent le code. Pour le préparer, une fois :

1. Supabase, Authentication, Users, « Add user », « Create new user » : l'adresse ci-dessus, un long mot
   de passe que tu inventes, et « Auto Confirm User » coché. Garde le mot de passe dans ton gestionnaire.
2. Dans l'appli, en super admin, invite `revue-stores@xperiencemusic.app` comme simple membre.
3. Play Console, « Accès à l'application », « Ajouter des instructions » : nom « Compte de vérification »,
   l'adresse, le mot de passe, et « Taper l'adresse, toucher la flèche, puis entrer le mot de passe. ».

Le test interne n'est pas examiné par Google ; le test fermé et la publication publique le sont.

**Annonces** : Non, l'application ne contient pas d'annonces.

**Classification du contenu** : catégorie « Toutes les autres catégories d'applications ». Violence,
sexualité, langage grossier, substances, jeux d'argent : Non partout. « Les utilisateurs peuvent-ils
interagir ou échanger du contenu ? » : Oui (les membres voient le profil des autres et envoient leurs
enregistrements de voix au responsable). Partage de la position : Non. Achats numériques : Non.

**Public cible** : 18 ans et plus. Si des membres du groupe ont moins de 18 ans, cocher aussi 13-15 et
16-17 ans (jamais moins de 13 ans) : Google pose alors quelques questions de plus.

**Application d'actualités** : Non. **Applications gouvernementales, santé, finance, VPN** : Non.

**Sécurité des données** :

| Question | Réponse |
| --- | --- |
| Collecte ou partage de données | Oui |
| Données chiffrées en transit | Oui |
| Moyen de demander la suppression | Oui : dans l'appli, et l'adresse « Suppression de compte » ci-dessus |
| Partage avec des tiers | Non (Supabase et Brevo sont des prestataires, ça ne compte pas comme un partage) |

Données collectées, toutes pour « Fonctionnement de l'application » et « Gestion du compte », jamais pour de
la publicité ni des statistiques, aucune traitée de façon éphémère :

| Catégorie | Type | Obligatoire ? |
| --- | --- | --- |
| Informations personnelles | Adresse e-mail | Oui |
| Informations personnelles | Nom | Oui |
| Informations personnelles | Identifiants utilisateur | Oui |
| Photos et vidéos | Photos (la photo de profil) | Non, facultatif |
| Fichiers audio | Enregistrements vocaux ou sonores | Non, facultatif |
| Activité dans l'application | Autres actions (planning, progression) | Oui |

**Service au premier plan** (déclaration des autorisations) : l'appli garde la musique en lecture écran
éteint. Type « Lecture multimédia ». Description : « Lecture des enregistrements de répétition quand
l'écran est éteint ou que l'utilisateur change d'application, avec les commandes dans la notification. »
Google demande un lien vers une courte vidéo qui le montre (lancer un chant, verrouiller l'écran, la
musique continue, les commandes sont sur l'écran verrouillé) : une vidéo YouTube « non répertoriée »
suffit.

## 4. La fiche du Play Store

| Champ | Texte |
| --- | --- |
| Nom (30 caractères max) | Xperience Music |
| Description courte (80 max) | Setlists, chants et planning de ton groupe de louange, même sans réseau. |
| Catégorie | Musique et audio |
| Adresse e-mail | kevin-creations-contact@googlegroups.com |

Description complète :

```
Xperience Music est l'application de ton groupe de louange. Tout ce qu'il faut pour préparer la semaine,
au même endroit, même à l'église sans réseau.

LA SEMAINE
• La setlist du dimanche dès qu'elle est publiée, avec une notification
• Les chants dans l'ordre, la tonalité, les enregistrements et les pistes par voix
• Les semaines passées en un glissement

LES CHANTS
• Paroles et accords, transposables, en Do Ré Mi ou en chiffres (Nashville)
• Mode scène plein écran : taille du texte, défilement automatique, chant suivant d'un glissement
• Écoute hors connexion des chants téléchargés

LE PLANNING
• Réponds « Je sers » ou « Pas dispo » pour chaque date du mois
• Rappels la veille de la répétition et la veille du service

PROGRESSER
• Un parcours Débutant, Confirmé, Pro pour chaque instrument
• Exercices de justesse au micro, analysés sur le téléphone
• Envoie ta voix sur un chant et reçois le retour du responsable

Application privée : on y entre sur invitation du responsable du groupe, avec un code reçu par e-mail.
Sans publicité.
```

Graphiques : icône 512 × 512, image de présentation 1024 × 500, au moins 2 captures d'écran de téléphone
(fichiers dans `fastlane/metadata/android/fr-FR/images/`, contrôlés par `tools/play/play-fiche.mjs`).
Les textes ci-dessus sont aussi dans ce dossier : c'est lui qui fait foi et qui part avec chaque version.

## 5. Le test interne

1. **Tester › Tests internes › Créer une release**. Accepter « Signature d'application par Google Play ».
2. Glisser le fichier `.aab`. Nom de la release : le numéro de version. Notes : ce qui change, en français.
3. Onglet **Testeurs** : ajouter le groupe Google `kevin-creations-testeurs@googlegroups.com` (commun aux
   applis de Kevin), ou une liste avec l'adresse Gmail (celle du Play Store) de chaque membre.
4. **Enregistrer**, **Vérifier la release**, **Lancer le déploiement**.
5. Copier le **lien d'inscription** des testeurs et l'envoyer au groupe : chacun l'ouvre sur son téléphone,
   accepte, puis installe depuis le Play Store.

Ceux qui ont l'ancienne version (APK envoyé à la main) doivent la désinstaller une fois avant : la
signature change (voir [`release.md`](release.md)). Rien n'est perdu côté serveur ; il faut se
reconnecter avec un code.

## 6. Les mises à jour chez les testeurs

- Chaque fusion dans `main` envoie une nouvelle version sur la piste interne : le `versionCode` vaut
  100 + le numéro d'exécution du workflow, et le nom de version devient « 0.2.0.<versionCode> ».
- L'app demande à Google Play, à chaque ouverture, si une version plus récente existe. Si oui, Play propose de
  la télécharger pendant que l'app reste utilisable ; une fois téléchargée, l'app propose « Redémarrer ».
  Hors installation par le Play Store (build de test, APK envoyé à la main), il ne se passe rien.
- Le Play Store met aussi à jour tout seul, quand « Mise à jour automatique » est activée sur le téléphone. Le
  tout premier téléchargement d'une nouvelle version peut prendre quelques minutes à apparaître sur Play.
