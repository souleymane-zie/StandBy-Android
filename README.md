# StandBy Android (Apple iOS 17 → iOS 27.3 StandBy Mode)

Application Android complète (Kotlin + Jetpack Compose) reproduisant **tous les modèles officiels Apple StandBy (iOS 17, 18, 26 & 27.3)** et les cadrans iconiques Apple Watch, alimentée à **100 % par des données réelles en direct** (sans clé API et compatible **Google Play Protect**).

L'écran par défaut reproduit la configuration de référence :
- **Gauche** : Horloge analogique Apple (fond noir pur `#000000`, 60 graduations nettes, 6 cadrans officiels, aiguilles sculptées blanches, trotteuse fluide orange `#FF9F0A`, mode Sombre/Clair iOS 27).
- **Droite** : Widget Météo Apple (localisation auto réelle GPS ou IP GeoJS/ipwho.is, température en direct, icônes météo `Canvas`, condition et plage `H:/L:`).

---

## Les 5 Faces Apple StandBy (balayage horizontal)

1. **Widgets (Modular — 2 piles intelligentes / Smart Stacks)** :
   - Horloge analogique (6 cadrans : **Classique**, **Californie**, **Romain**, **Minimal**, **Chrono**, **Arabe-Indien**)
   - Horloge numérique
   - Météo actuelle (Open-Meteo en direct)
   - Météo horaire (bandeau 5h)
   - Calendrier (événements Android réels)
   - Calendrier mensuel (pastille rouge sur aujourd'hui)
   - Rappels interactifs (gérés par l'utilisateur, sans données factices)
   - Batterie & Charge (temps restant réel via `BatteryManager`, source AC/USB/Sans-fil, température)
   - Lecture en cours / Musique (contrôles universels sans permission via `AudioManager`)
   - Minuteur / Pomodoro (presets 5m, 15m, 25m)
   - Horloge mondiale (villes personnalisables via recherche Open-Meteo Geocoding + ville locale auto)
   - Bourse & Crypto (**cours réels en direct via Yahoo Finance v8 Chart API** + sparklines intrajournalières, symboles personnalisables dans les Réglages)
2. **Photos** : galerie personnelle via Android Photo Picker (diaporama + effet Ken Burns), 4 thèmes procéduraux (**Nature**, **Coucher de soleil**, **Aurore**, **Minuit**) et position de l'horloge personnalisable iOS 27 (**Haut droite**, **Haut gauche**, **Centrée**, **Masquée**).
3. **Horloges plein écran (10 modèles Apple — balayage vertical)** :
   1. **Numérique** (iOS 17–27.3 — chiffres géants + date + météo + prochaine alarme Android réelle)
   2. **Analogique** (iOS 17–27.3 — 6 cadrans + apparence **Sombre / Clair**)
   3. **Monde** (carte pointillée + terminateur solaire jour/nuit temps réel + villes personnalisées)
   4. **Solaire** (iOS 17–27.3 — rayons Sunburst / Solar Flare radiaux animés)
   5. **Flottante** (chiffres 3D flottants avec ombre douce)
   6. **Minimal Mono** *(nouveau 2026)* — chiffres ultrafins monochromes
   7. **Liquid Glass** *(iOS 26 / 27)* — effet verre translucide avec modes **Clair** et **Teinté**
   8. **Chiffres Duo** *(Apple Watch)* — heures/minutes bicolores géantes
   9. **Métropolitain** *(Apple Watch)* — typographie radiale étirée
   10. **À volets (`Flip`)** — cartes mécaniques animées
4. **Météo plein écran *(iOS 27.3)*** : fond ciel dynamique jour/nuit, température géante, ressenti, **UV**, **Humidité**, **Vent**, **Lever/Coucher du soleil**, **Qualité de l'air (AQI européen)**, prévisions 6 heures et **prévisions 5 jours** en direct.
5. **Calendrier plein écran *(iOS 27.3)*** : grille mensuelle complète + agenda réel Android des **7 prochains jours**.

---

## Sources de données réelles (aucune clé API requise)
- **Météo & 5 jours & UV & Lever/Coucher** : [Open-Meteo Forecast API](https://open-meteo.com/)
- **Qualité de l'air (AQI européen)** : [Open-Meteo Air Quality API](https://open-meteo.com/en/docs/air-quality-api)
- **Recherche de villes & fuseaux horaires** : [Open-Meteo Geocoding API](https://open-meteo.com/en/docs/geocoding-api)
- **Localisation auto (si GPS non accordé)** : Android `LocationManager` (`ACCESS_COARSE_LOCATION`) puis fallback IP via `get.geojs.io` / `ipwho.is`
- **Bourse & Crypto en direct + Sparklines** : Yahoo Finance v8 Chart API (`AAPL`, `NVDA`, `BTC-USD`, `EURUSD=X`, personnalisable)
- **Prochaine alarme système** : Android `AlarmManager.nextAlarmClock` (sans permission)
- **Calendrier** : Android `CalendarContract.Instances` (`READ_CALENDAR`)
- **Batterie & temps de charge restant** : Android `BatteryManager` (sans permission)

---

## Compatibilité Google Play Protect & Signature
- **Uniquement 4 permissions minimales** : `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_COARSE_LOCATION`, `READ_CALENDAR` (aucun `NotificationListenerService`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE_SPECIAL_USE`, `WAKE_LOCK` ni `ACCESS_FINE_LOCATION`).
- **Certificat Release RSA 2048 bits dédié** (`CN=StandBy Android`), stocké dans les Secrets GitHub Actions et appliqué automatiquement par [.github/workflows/release.yml](.github/workflows/release.yml).

## Compiler localement
```bash
git clone https://github.com/souleymane-zie/StandBy-Android.git
cd StandBy-Android
./gradlew testDebugUnitTest assembleRelease
```
