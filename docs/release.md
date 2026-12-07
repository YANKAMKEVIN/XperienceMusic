# Diffuser une version Android

Deux sortes d'APK sortent du dépôt :

- **debug** (`./gradlew :androidApp:assembleDebug`) : signé par la clé de développement du Mac qui le
  compile. C'est ce qui a été partagé au groupe jusqu'ici (0.1.0).
- **release** (`./gradlew :androidApp:assembleRelease`) : signé par **la clé du groupe**, la seule
  acceptée par Google Play. Sans cette clé, le build sort non signé (c'est ce que vérifie la CI).

## Numéro de version

Un seul endroit : `gradle.properties`.

- `xm.versionName` : ce que les gens lisent (`0.2.0`).
- `xm.versionCode` : un entier qui **augmente de 1 à chaque version partagée**. Android et Google Play
  refusent une mise à jour dont le code n'est pas plus grand que celui installé.

## La clé (commune à toutes les applis de Kevin)

Pas de clé propre à XperienceMusic : on signe avec la clé commune de Kevin,
`~/.kevin-android/kevin-apps.keystore` (alias `kevin`, un seul mot de passe dans
`~/.kevin-android/mot-de-passe`), créée par `mobile/creer-cle.sh` dans le dépôt kevlegende. Le même script
la pose dans les secrets GitHub du dépôt : `bash mobile/creer-cle.sh XperienceMusic`.

Pour signer sur le Mac, quatre lignes dans `local.properties` (jamais versionné) :

```properties
release.storeFile=/Users/<toi>/.kevin-android/kevin-apps.keystore
release.storePassword=…
release.keyAlias=kevin
release.keyPassword=…
```

En CI, les mêmes valeurs se lisent dans `XM_RELEASE_STORE_FILE`, `XM_RELEASE_STORE_PASSWORD`,
`XM_RELEASE_KEY_ALIAS`, `XM_RELEASE_KEY_PASSWORD` (le workflow « Google Play » les remplit à partir des
secrets `ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD`).

Les fichiers `*.jks` et `*.keystore` sont ignorés par git, au cas où la clé serait posée dans le dépôt.

## Construire

```bash
./gradlew :androidApp:assembleRelease   # APK, pour un envoi direct
./gradlew :androidApp:bundleRelease     # AAB, pour Google Play
```

Sorties : `androidApp/build/outputs/apk/release/` et `androidApp/build/outputs/bundle/release/`.

## Passer du debug au release : à savoir

Un APK release **ne s'installe pas par-dessus** un APK debug : les deux signatures diffèrent, Android
refuse. Chaque membre devra désinstaller l'ancienne app une fois, puis installer la nouvelle. Rien n'est
perdu côté serveur (chants, setlists, planning, progression) ; seuls les téléchargements hors connexion
et les réglages du téléphone (taille du texte en mode scène, notation) sont à refaire, et il faut se
reconnecter avec un code.

## Google Play (test interne)

Automatique à chaque fusion dans `main` (workflow « Google Play »), voir [`google-play.md`](google-play.md).
Le `versionCode` y est fixé par le run (100 + numéro du run) ; celui de `gradle.properties` ne sert
qu'aux builds faits à la main. Play signe ensuite lui-même les mises à jour (Play App Signing) ; la clé
commune devient la clé d'envoi.

## iPhone

Rien n'est encore branché : il faut un compte Apple Developer pour TestFlight. La version iOS se règle
dans `iosApp/iosApp/Info.plist` (`CFBundleShortVersionString`, `CFBundleVersion`), à aligner sur
`gradle.properties` ce jour-là.
