# RigCheck

Offline Android app that estimates whether a PC can run a PC game, with FPS range, verdict, bottleneck and upgrade ideas.

## Get the APK (no software to install)
1. Create a free account at github.com and make a new empty repository (Private is fine).
2. Upload all files of this folder to it. The `.github/workflows/build.yml` file must be included.
   If the hidden `.github` folder does not upload, choose "Add file > Create new file", type
   `.github/workflows/build.yml` as the name and paste the contents of `build-workflow.yml`.
3. Open the repository's **Actions** tab, choose **Build RigCheck APK**, press **Run workflow**.
   After about 5 minutes open the **Releases** section on the repository front page and download `RigCheck.apk`.
4. Copy it to your phone and install it (allow "install unknown apps" when asked).

## Data honesty
- Hardware tiers and game requirements are hand-entered and approximate. They are not verified against store pages.
- No measured benchmark data is bundled. Every FPS figure is a calculated estimate and is labelled as one.
- The estimation engine is in `data/FpsEngine.kt`. Real benchmark data can be added through the `curve` inputs.
- The databases are `app/src/main/assets/db_hardware.txt` and `db_games.txt`. They can also be extended inside the app (Settings > Import).

## Signing
`rigcheck.jks` is a sideload signing key (password `rigcheck-sideload`). Keep it if you want future updates to install over this version.
