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

## Créer la clé du groupe (une seule fois)

C'est Kevin qui le fait, sur son Mac : personne d'autre ne doit connaître les mots de passe.

```bash
keytool -genkeypair -v -keystore ~/xperience-music-release.jks \
  -alias xperiencemusic -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` demande un mot de passe et quelques renseignements (nom, ville, pays). Ensuite :

1. **Sauvegarder** le fichier `.jks` et son mot de passe hors du Mac (gestionnaire de mots de passe,
   clé USB). Une clé perdue ne se refait pas : sans elle, plus aucune mise à jour possible hors Play.
2. Ajouter quatre lignes à `local.properties` (jamais versionné) :

   ```properties
   release.storeFile=/Users/<toi>/xperience-music-release.jks
   release.storePassword=…
   release.keyAlias=xperiencemusic
   release.keyPassword=…
   ```

   Le chemin peut être absolu, ou relatif à la racine du dépôt. En CI, les mêmes valeurs se lisent dans
   `XM_RELEASE_STORE_FILE`, `XM_RELEASE_STORE_PASSWORD`, `XM_RELEASE_KEY_ALIAS`, `XM_RELEASE_KEY_PASSWORD`.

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

Avec un compte Google Play Developer : créer l'app (`com.xperiencemusic.app`), envoyer l'AAB dans
« Tests internes », inviter les adresses e-mail du groupe. Play signe ensuite lui-même les mises à jour
(Play App Signing) ; la clé ci-dessus devient la clé d'envoi.

## iPhone

Rien n'est encore branché : il faut un compte Apple Developer pour TestFlight. La version iOS se règle
dans `iosApp/iosApp/Info.plist` (`CFBundleShortVersionString`, `CFBundleVersion`), à aligner sur
`gradle.properties` ce jour-là.
