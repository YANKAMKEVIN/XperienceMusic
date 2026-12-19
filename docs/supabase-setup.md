# Brancher XperienceMusic sur Supabase

Sans configuration, l'app tourne en **mode démo** : données locales, code de connexion `123456`.
Ces étapes la branchent sur un vrai projet Supabase partagé par tout le groupe.

## 1. Créer le projet

1. Crée un compte sur [supabase.com](https://supabase.com) et un nouveau projet
   (région **Europe (Paris ou Frankfurt)**, plan gratuit pour commencer).
2. Garde le mot de passe de la base de données dans un gestionnaire de mots de passe.

## 2. Créer les tables et les règles d'accès

Dans le tableau de bord : **SQL Editor → New query**, colle tout le contenu de
[`supabase/migrations/20261010000000_initial_schema.sql`](../supabase/migrations/20261010000000_initial_schema.sql)
puis **Run**.

Cela crée les tables (membres, invitations, chants, versions, setlists, progression), les règles
par rôle et le stockage privé `audio`.

Puis, de la même façon, exécute **dans l'ordre** les autres fichiers de
[`supabase/migrations/`](../supabase/migrations/) (un fichier = une requête). Quand l'app évolue,
seuls les nouveaux fichiers sont à exécuter :

| Fichier | Ce qu'il change |
| --- | --- |
| `20261012000000_setlists_per_week.sql` | une setlist par dimanche : on peut publier les semaines suivantes à l'avance, republier un dimanche le remplace, et un admin peut supprimer une semaine |
| `20261013000000_practice_days.sql` | les jours d'entraînement de chaque chantre, pour la série affichée dans « Ma progression » |
| `20261014000000_voice_submissions.sql` | les voix envoyées par les chantres sur les chants de la semaine, que l'Admin++ valide ou renvoie « à retravailler » |
| `20261015000000_service_planning.sql` | le planning des vendredis et dimanches : mois ouverts par les admins, réponses de chacun |
| `20261016000000_growth_path.sql` | le parcours Débutant → Confirmé → Pro : demandes de passage, objectifs des musiciens, et seul l'Admin++ change un niveau après l'accueil |
| `20261018000000_recording_integrity_and_private_audio.sql` | protège les prises personnelles contre les écritures des admins contenu et impose une référence unique même lors des écritures directes |
| `20261018010000_learning_attempts.sql` | essais privés et immuables du parcours guidé piano |
| `20261018020000_learning_feedback_and_recordings.sql` | variantes, indices et prises audio privées rattachées aux compétences |
| `20261018030000_objective_recording_history.sql` | garde l'historique de toutes les prises envoyées ; un membre ne peut plus les effacer |
| `20261019000000_objective_recordings_any_objective.sql` | les prises peuvent appuyer n'importe quel objectif du programme (pas seulement piano-c1 à c5), et renvoyer la même prise ne plante plus |
| `20261121000000_song_themes.sql` | les thèmes des chants (colonne `themes`, vide par défaut) pour le filtre par thème : voir l'[étape 6](#6-thèmes-des-chants) |
| `20261204000000_keepalive.sql` | la fonction `keepalive()` appelée deux fois par semaine pour que le projet ne se mette pas en pause : voir l'[étape 7](#7-garder-le-projet-actif) |
| `20261207000000_account_deletion.sql` | « Supprimer mon compte » dans l'app (exigé par Google Play) : sans elle, le bouton répond par une erreur |

## 3. T'inviter comme Admin++

Toujours dans le SQL Editor, avec **ton** adresse e-mail :

```sql
insert into public.invitations (email, role) values ('ton.email@exemple.com', 'SUPER_ADMIN');
```

C'est la seule invitation à faire en SQL. Ensuite, tout se passe dans l'app :
**Ma progression → Gérer les membres** (Admin++ seulement). Tu y invites les autres par leur
adresse e-mail, tu changes leur rôle (Membre par défaut, Admin contenu pour la personne qui gère
les chants), tu annules une invitation en attente ou tu retires quelqu'un du groupe.

## 4. Configurer la connexion par code e-mail

1. **Authentication → Emails → SMTP Settings** : branche l'envoi des codes sur
   [Brevo](https://www.brevo.com/) (offre gratuite, 300 e-mails par jour). Sans SMTP
   personnalisé, les modèles ne sont pas modifiables. Réglages en place depuis le 10 novembre 2026 :

   | Champ | Valeur |
   |---|---|
   | Sender email | l'adresse de l'admin, validée dans Brevo (**Expéditeurs**) |
   | Sender name | `Xperience Music` |
   | Host | `smtp-relay.brevo.com` |
   | Port | `587` |
   | Username | le login affiché dans Brevo, **SMTP et API → SMTP** (`…@smtp-brevo.com`) |
   | Password | une **clé SMTP** Brevo (pas une clé API), sans expiration |

   Côté Brevo, le téléphone du compte doit être vérifié avant tout envoi. N'active pas le blocage
   des adresses IP non autorisées pour les clés SMTP : Supabase envoie depuis des adresses qui
   changent. Si un code n'arrive pas, Brevo garde chaque envoi dans **Transactionnel → Logs**.
   Sans nom de domaine, Brevo remplace l'adresse Gmail de l'expéditeur par une adresse à lui ; si
   les codes finissent en spam, il faudra un domaine.
2. **Authentication → Providers → Email** : mets **Email OTP Length** à **6** (l'app attend 6 chiffres).
3. **Authentication → Email Templates** : mets le **même** contenu dans **Confirm signup**
   (première connexion) et **Magic Link** (connexions suivantes), avec l'objet
   « Ton code Xperience Music » :

```html
<h2>Ton code Xperience Music</h2>
<p style="font-size:32px;font-weight:bold;letter-spacing:6px">{{ .Token }}</p>
<p><a href="https://yankamkevin.github.io/xperience-music-connexion/#email={{ .Email }}&code={{ .Token }}">Ouvrir Xperience Music</a></p>
<p>Le code expire dans une heure. Si tu n'as rien demandé, ignore ce message.</p>
```

Le lien passe par une page relais en https
([dépôt `xperience-music-connexion`](https://github.com/YANKAMKEVIN/xperience-music-connexion)) car
Gmail retire les liens `xperiencemusic://`. La page rouvre l'app avec le code rempli ; l'adresse et
le code sont après « # » et ne sont jamais envoyés au serveur.

## 5. Donner les clés à l'app

**Project Settings → API** : copie l'**URL du projet** et la **clé publishable**
(`sb_publishable_…`, ou l'ancienne clé `anon`). Ne copie **jamais** la clé `service_role` / secret.

Ajoute-les dans `local.properties` à la racine du projet (ce fichier n'est pas versionné) :

```properties
supabase.url=https://xxxxxxxx.supabase.co
supabase.publishableKey=sb_publishable_xxxxxxxx
```

Reconstruis l'app : elle passe automatiquement du mode démo à Supabase.

## 6. Thèmes des chants

L'app montre un filtre par thème dans Chants dès qu'au moins un chant a un thème. Avant la
migration, ou tant que rien n'est importé, le filtre reste caché et l'app marche comme avant.
Rien de tout cela n'a été exécuté sur la base : c'est à toi de le faire, dans cet ordre.

1. **Migration.** SQL Editor → New query : colle
   [`supabase/migrations/20261121000000_song_themes.sql`](../supabase/migrations/20261121000000_song_themes.sql)
   puis **Run**. Elle ajoute la colonne `themes` (liste de textes, vide par défaut) à `songs` ;
   les règles d'accès des chants s'y appliquent (membres en lecture, admins contenu en écriture).
2. **Fichier d'étiquettes.** Le dépôt ne contient pas d'export des étiquettes de Rephi : prépare
   un CSV, un JSON ou un JSON Lines avec, par chant, son lien ou code accords.app (par exemple
   `accords.app/JEM414`, comme dans la section « Source » des chants importés) et ses étiquettes.
   Exemple de CSV :

   ```csv
   source;tags
   https://accords.app/JEM414;Adoration, Louange
   ```

   Pour les chants saisis à la main (sans lien accords.app), une colonne de titre suffit, avec
   `--match title` (et `--artist-column` pour départager deux titres identiques).
3. **Préparer le SQL**, sur ton ordinateur (Python 3, sans dépendance ; le script ne se connecte à
   aucune base) :

   ```bash
   python3 supabase/scripts/song_themes_import.py etiquettes.csv --output themes.sql
   ```

   Options utiles : `--source-column`, `--tags-column`, `--tag-separator "|"`,
   `--only adoration,louange` pour ne garder que certains thèmes, `--rename louanges=louange`,
   `--replace` pour remplacer les thèmes déjà posés (par défaut, ils s'ajoutent). Le script
   affiche le nombre de chants et la liste des thèmes : relis-la avant d'aller plus loin.
4. **Exécuter `themes.sql`** dans le SQL Editor. Tout se fait dans une transaction ; à la fin,
   deux résultats : le nombre de chants qui ont un thème, et les lignes du fichier qui n'ont
   trouvé aucun chant (à corriger dans le fichier puis relancer : c'est sans risque, les thèmes
   déjà posés ne sont pas dupliqués).
5. Dans l'app, tire la liste des chants vers le bas pour recharger : les thèmes apparaissent sous
   les onglets.

Pour retirer tous les thèmes : `update public.songs set themes = '{}';` (le filtre disparaît).

Le script a ses tests : `python3 -m unittest discover -s supabase/scripts`.

## 7. Garder le projet actif

L'offre gratuite de Supabase met un projet en pause après environ une semaine sans activité (par
exemple pendant des vacances où personne n'ouvre l'app). Une tâche GitHub
([`.github/workflows/supabase-keepalive.yml`](../.github/workflows/supabase-keepalive.yml)) pose
une question sans conséquence à la base chaque matin. Deux réglages, une seule fois :

1. **Migration.** SQL Editor → New query : colle
   [`supabase/migrations/20261204000000_keepalive.sql`](../supabase/migrations/20261204000000_keepalive.sql)
   puis **Run**, et de même
   [`20261219000000_keepalive_real_activity.sql`](../supabase/migrations/20261219000000_keepalive_real_activity.sql).
   Elles créent la fonction `keepalive()`, qui lit une table, écrit une ligne dans un petit tableau
   dédié et renvoie l'heure. (Un simple `select now()` ne suffisait pas : Supabase a quand même
   annoncé une pause.)
2. **Secrets GitHub.** Sur le dépôt : Settings → Secrets and variables → Actions → New repository
   secret, deux fois, avec les mêmes valeurs que dans `local.properties` :
   `SUPABASE_URL` (l'adresse `https://….supabase.co`) et `SUPABASE_PUBLISHABLE_KEY`
   (la clé `sb_publishable_…`, jamais la clé secrète).
3. **Essai.** Onglet Actions → « Supabase keep-alive » → Run workflow : la tâche doit finir en vert.

Si la tâche échoue, GitHub t'envoie un e-mail : son message dit quoi faire (projet en pause à
relancer depuis Supabase, ou migration manquante). GitHub désactive les tâches planifiées après
60 jours sans aucun commit sur le dépôt ; il prévient par e-mail et « Enable workflow » la relance.

## Ce que garantit le serveur

Les règles sont appliquées par la base elle-même, pas seulement cachées dans l'app :

- un compte non invité peut se connecter mais **ne voit rien** ;
- un membre lit tout mais ne peut rien modifier ni supprimer ;
- un admin contenu gère setlists, chants et versions, dans la limite de **3 versions par chant**
  (une référence + deux alternatives, toujours exactement une référence) ;
- seul l'Admin++ invite, change les rôles et peut renvoyer un exercice « à retravailler ».

Ces règles sont vérifiées par [`supabase/tests/rls_test.sql`](../supabase/tests/rls_test.sql) :

```bash
docker run -d --name xm-pg -e POSTGRES_PASSWORD=pg postgres:16-alpine
for f in supabase/tests/supabase_stubs.sql supabase/migrations/*.sql supabase/tests/rls_test.sql; do docker exec -i xm-pg psql -U postgres -v ON_ERROR_STOP=1 -q < "$f"; done
docker rm -f xm-pg
```

## Bon à savoir

- Sur l'offre gratuite, Supabase met le projet **en pause** après une semaine sans activité.
  Les données restent intactes : **Resume project** sur le tableau de bord le relance en quelques
  minutes. Tant que le groupe utilise l'app chaque semaine, ça n'arrive pas.
