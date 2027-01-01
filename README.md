# StandBy Android (Apple iOS 17/18 StandBy Mode)

Application Android complète (Kotlin + Jetpack Compose) reproduisant fidèlement **tous les styles, widgets et fonctionnalités du mode *En veille* (StandBy) d'Apple iOS 17/18**, sur fond noir pur OLED (`#000000`) en mode paysage.

L'écran par défaut reproduit à l'identique la configuration de référence :
- **Gauche** : Horloge analogique Apple (fond noir pur, 60 graduations nettes, chiffres blancs droits `1–12`, aiguilles sculptées blanches à lame arrondie, trotteuse fluide orange `#FF9F0A` avec anneau central creux).
- **Droite** : Widget Météo Apple (nom de ville + flèche de localisation blanche inclinée, température grand format légère, icône soleil rayonnante dessinée sur `Canvas`, condition et plage `H:/L:`).

---

## Fonctionnalités incluses

### 1. Écran Widgets — Deux Piles Intelligentes (Smart Stacks)
Balayage vertical indépendant sur la moitié gauche et droite, rotation intelligente automatique (ex. affiche le Minuteur quand actif, ou la Musique quand une lecture est en cours), et **appui long** pour réorganiser, ajouter ou supprimer des widgets :
- Horloge analogique (4 cadrans : Classique, Minimal, Romain, Chrono + couleur de trotteuse)
- Horloge numérique
- Météo actuelle (en direct via Open-Meteo, sans clé API)
- Météo horaire (bandeau 5 heures)
- Calendrier (événements Android réels des prochaines 48h)
- Calendrier mensuel (grille avec pastille rouge sur aujourd'hui)
- Rappels interactifs (cases à cocher Apple + ajout rapide)
- Batterie & Charge (anneau de progression, source AC/USB/Sans-fil, température)
- Lecture en cours / Musique (contrôles universels sans permission via `AudioManager` media keys)
- Minuteur / Pomodoro (presets 5m, 15m, 25m + anneau de progression)
- Horloge mondiale (3 villes comparées avec cadrans miniatures)
- Bourse / Watchlist (courbes sparkline vert/rouge)

### 2. Écran Photos (Diaporama & Thèmes)
Balayage horizontal vers la page centrale :
- Galerie personnelle via le sélecteur Android Photo Picker (`PickMultipleVisualMedia`) avec fondu enchaîné et effet Ken Burns
- 4 thèmes intégrés procéduraux : **Nature**, **Coucher de soleil**, **Aurore**, **Minuit**
- Horloge et date Apple superposées en haut à droite

### 3. Écran Horloges plein écran (6 styles complets)
Balayage vertical entre les styles + **appui long** pour ouvrir la palette de couleurs d'accent Apple :
1. **Numérique** (chiffres géants arrondis + date + météo)
2. **Analogique** (cadran pleine hauteur + date + météo)
3. **Monde** (carte du monde pointillée avec terminateur solaire jour/nuit en temps réel + fuseaux interactifs)
4. **Solaire** (faisceaux lumineux verticaux animés)
5. **Flottante** (chiffres 3D flottants avec ombre douce)
6. **À volets (Flip)** (cartes mécaniques animées)

### 4. Fonctionnalités système, confidentialité & confort OLED
- **Mode nuit rouge OLED** : filtre matriciel de luminance rouge pur (`G=0, B=0`) activable automatiquement via le capteur de lumière ambiante (avec hystérésis anti-scintillement), par horaire programmé, toujours actif ou désactivé.
- **Protection anti-marquage OLED** : décalage imperceptible périodique des pixels (±5dp).
- **Écran de veille Android (`DreamService`)** : sélectionnable dans *Paramètres → Affichage → Écran de veille*.
- **Activités en direct (Live Activities)** : pilule Dynamic Island en haut + carte agrandie (Minuteur / Musique) + animation circulaire MagSafe au branchement.
- **Bannières de notification plein écran (aperçu)** avec option de confidentialité *Aperçu au toucher uniquement*.
- **Compatibilité Google Play Protect (`v1.0.1`)** : aucune permission sensible (`NotificationListenerService`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE_SPECIAL_USE`, `ACCESS_FINE_LOCATION` supprimées) — uniquement 4 permissions minimales (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_COARSE_LOCATION`, `READ_CALENDAR`) et APK signé avec un certificat Release dédié (`CN=StandBy Android`).
- **Localisation complète** : Anglais (`values`) et Français (`values-fr`).

---

## Architecture

```text
app/src/main/java/com/standby/ios/
├── data/
│   ├── model/StandByModels.kt              # Modèles, enums, valeurs par défaut
│   ├── preferences/StandByPreferencesRepository.kt  # DataStore (toutes préférences + cache météo)
│   ├── weather/WeatherRepository.kt        # Open-Meteo (météo + recherche de ville + localisation approx.)
│   └── system/
│       ├── SystemDataProviders.kt          # ClockGeometry, SolarCalculator, NightModeEvaluator, Batterie, Capteur lux, Calendrier
│       └── MediaControlHelper.kt           # Contrôle média sans permission (AudioManager) & aperçu bannières
├── service/
│   ├── DreamLifecycleOwner.kt              # Pont Lifecycle/SavedState pour Compose dans DreamService
│   └── StandByDreamService.kt              # Écran de veille Android interactif
├── viewmodel/StandByViewModel.kt           # Ticker horloge 30fps/4fps, météo, minuteur, état global
└── ui/
    ├── theme/StandByTheme.kt               # OLED black, filtre rouge nuit, décalage anti-burn-in
    ├── widgets/                            # Analogique, Météo, Extra widgets, Dual Smart Stacks
    ├── clocks/FullScreenClocksScreen.kt    # 6 horloges plein écran
    ├── photos/PhotosStandByScreen.kt       # Galerie + 4 thèmes procéduraux
    ├── components/StandByOverlays.kt       # Live Activity, MagSafe, Notifications, Éditeurs
    ├── settings/SettingsScreen.kt          # Réglages style iOS + recherche de villes
    └── StandByRootScreen.kt                # Pager horizontal [Widgets, Photos, Horloges] + HUD
```

---

## Compiler et installer

Prérequis : JDK 17+, Android SDK 35.

```bash
git clone https://github.com/souleymane-zie/StandBy-Android.git
cd StandBy-Android

# Exécuter les tests unitaires
./gradlew testDebugUnitTest

# Générer l'APK de debug
./gradlew assembleDebug
```

L'APK généré se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.
Chaque push sur `main` ou `feat/*` lance également le workflow GitHub Actions **Android CI** qui teste et publie l'APK en artefact téléchargeable.

### Activer l'écran de veille Android (StandBy automatique en charge)
1. Installez et ouvrez **StandBy**.
2. Touchez l'écran → **Réglages** → **Définir comme écran de veille Android**.
3. Sélectionnez **StandBy Display** dans les réglages système Android.
4. Optionnel : activez **Accès Musique & Notifications** et les permissions **Localisation** (météo locale) et **Calendrier**.
