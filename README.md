# XperienceMusic

Application du groupe de louange **Xperience Music** : Android et iPhone, en Kotlin
Multiplatform et Compose Multiplatform.

## Ce que fait l'app

- **Cette semaine** : la setlist de la répétition (mardi) et de la prestation (dimanche),
  téléchargeable pour écouter hors connexion.
- **Chants** : paroles et accords en chiffres (Nashville), Do-Ré-Mi ou C-D-E, transposables ;
  jusqu'à 3 versions enregistrées par chant (une référence) et des pistes par voix ;
  mode scène plein écran avec défilement automatique.
- **Écoute** : mini-lecteur qui suit d'un écran à l'autre, écran éteint compris.
- **Ma progression** : parcours des chantres avec exercices validés au micro (justesse et
  tenue de note analysées sur le téléphone, rien n'est enregistré).
- **Accordeur** : guitare (standard, drop D, un demi-ton plus bas) et basse ; le micro reconnaît la corde,
  l'aiguille dit trop bas, juste ou trop haut, et chaque corde tenue juste reçoit une coche. Tout est analysé
  sur le téléphone (Mon compte › Accordeur).
- **Rôles** : membre (lecture), admin contenu (setlists, chants, versions), Admin++
  (en plus : membres et invitations).

## Structure

| Module | Rôle |
|---|---|
| `core/music` | Théorie musicale en Kotlin pur : accords, Nashville, transposition, détection de hauteur (YIN), son de référence, accordeur (accordages, lecture stable de la corde) |
| `shared` | L'app : `domain` (règles), `data` (Supabase, mode démo, copies hors ligne), `presentation` (ViewModels), `ui` (Compose) |
| `androidApp`, `iosApp` | Points d'entrée Android et iOS |
| `supabase` | Schéma de la base, règles d'accès et leurs tests |

## Lancer l'app

- Android : `./gradlew :androidApp:installDebug`
- iOS : ouvrir `iosApp/iosApp.xcodeproj` dans Xcode

Guides d'utilisation : [pour les membres](docs/aide/membres.md) et
[pour le responsable des chants](docs/aide/responsable.md). Ces deux fichiers sont aussi la source de
l'écran « Aide » de l'app (Mon compte › Aide) : `:shared:generateHelpPages` les compile dans l'app à
chaque build. Un membre lit sa page ; les responsables lisent la leur et celle des membres. On ne les
modifie qu'à cet endroit, en Markdown simple (le haut de chaque fichier dit ce qui est lu).

Sans configuration, l'app tourne en **mode démo** (données locales, code de connexion
`123456`). Pour la brancher sur le vrai serveur : [docs/supabase-setup.md](docs/supabase-setup.md).

Gradle tourne avec Java 21 (`gradle/gradle-daemon-jvm.properties`), récupéré
automatiquement si besoin.

## Tests

```bash
./gradlew :core:music:allTests :shared:testAndroidHostTest
```

Les règles d'accès de la base se testent sur un Postgres jetable : voir
[docs/supabase-setup.md](docs/supabase-setup.md#ce-que-garantit-le-serveur). Les deux
tournent à chaque push via GitHub Actions (`.github/workflows/ci.yml`).

## Limites du mode hors connexion

Les chants, setlists et pistes déjà téléchargées restent consultables sans réseau.
La progression des exercices et les jours d’entraînement sont sauvegardés localement après une
écriture serveur réussie. Les nouvelles validations nécessitent une connexion : en cas d’échec,
l’exercice peut être recommencé ; aucune réussite non sauvegardée n’est annoncée comme acquise.
Le planning, les demandes de niveau, les validations et les prises envoyées nécessitent le réseau
au premier chargement. Une bannière permet de relancer un chargement échoué.

Les exercices automatiques évaluent la hauteur et la tenue des notes ; ils ne constituent pas
une évaluation complète du chant. Le responsable reste décisionnaire du passage de niveau.

## Apprentissage guidé

Cinq modules piano associent séances courtes, leçons, écoutes, clavier sonore, rythme et prises audio privées pour le responsable.
Voir [le fonctionnement et les limites](docs/guided-learning.md).
