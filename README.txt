LYRICS HUD (Fabric 1.20.1, kliens oldali mod - SMP szerveren is megy)

A gepen (Spotify asztali app) szolo zene szovege a hotbar felett.
- Windows kell hozza. Spotify nelkul az aktualis Windows-media (pl. bongeszo) is jo.
- A szoveget az LRCLIB (lrclib.net) adatbazisbol tolti le, internet kell.

BUILD:  gradle wrapper --gradle-version 8.5   (egyszer)
        ./gradlew build  ->  build/libs/lyricshud-1.0.0.jar  => mods mappa (Fabric API kell!)

L billentyu: menu (R/G/B szin + szinkron eltolas ms-ben, ha kesik/siet a szoveg).
