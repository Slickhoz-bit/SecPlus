# Security+ Trainer

A phone-first study app for the CompTIA Security+ **SY0-701** exam. It's built around three learning techniques that research supports: retrieval practice, spaced repetition and elaborative interrogation (asking why an answer is right).

**Android app:** [download the latest release](https://github.com/Slickhoz-bit/SecPlus/releases/latest)  
**Web version:** https://slickhoz-bit.github.io/SecPlus/

## What's in it

- **Today:** a daily spaced-review queue. Items you get right come back after 1, 3, 7, 14 and 30 days; items you miss come back tomorrow. Questions and cards from all domains are mixed together.
- **Practice:** 133 original multiple-choice questions. After each one you're asked to explain why the answer is right before you see the explanation.
- **Flashcards:** 72 key concepts. Recall each one before you flip it.
- **Acronyms:** 135 acronyms. Type the full name, or pick it from four choices.
- **Brain dump:** write down everything you remember about a domain, then check what you missed.
- **Mock exam:** 90 questions weighted by the official domain percentages, with a 90-minute timer. You can flag questions, and the exam survives a page reload.

Progress is stored in your browser on this device only. Questions are original practice items, not real exam content.

## Android app

Download the latest `SecPlusTrainer-x.y.z.apk` from [Releases](https://github.com/Slickhoz-bit/SecPlus/releases/latest) and open it. Android will ask you to allow installs from your browser or file manager the first time.

The app works fully offline. It checks this repo's latest release when you open it, and at most once a day after that. You can also tap **Check for updates** at the bottom of the app. When a newer version is out, it downloads and installs it, and your progress is kept. The first time, Android asks you to allow Sec+ Trainer to install updates.

## Web version

Use it in any browser. On Android Chrome, tap ⋮ then **Install app**. On iPhone Safari, tap Share then **Add to Home Screen**. The web version also works offline and shows an **Update** banner when a new version is published.

## Releasing an update

1. Make your changes in `index.html`.
2. Bump `APP_VERSION` in `index.html`, and add an entry at the top of `CHANGES` in the same file.
3. Set the same version in `version.json`, and as `versionName` in `android/version.properties`. Increase `versionCode` there by 1.
4. Write the release notes in `android/release-notes.md`. Installed apps show them in the update prompt.
5. Commit and push to `main`. The **Build Android app** workflow builds a signed APK and publishes release `v<version>`. GitHub Pages also redeploys the web version, if Pages is turned on.

### Signing key

Updates only install if every APK is signed with the same key. The workflow reads the key from the repository secret `ANDROID_KEYSTORE_B64`, a base64-encoded PKCS12 file with alias `secplus` and password `secplus-trainer`. Keep a private backup of the key file. If it's lost, future versions can't update existing installs; people would have to uninstall and reinstall, which wipes their progress. Never commit the key to this repo.

The service worker (`sw.js`) is registered as `sw.js?v=<version>`, so each release gets a fresh offline cache automatically.

## Saved progress

Progress is keyed by permanent IDs, never by position in a list:

- questions use their `id` (`q001` and so on)
- flashcards use `c:<term>`
- acronyms use `a:<ACRONYM>`

Always give a new question the next unused `id`, and never reuse or renumber an existing one. If you rename a flashcard term or an acronym, history for that one item resets.

## In-depth content, diagrams and photos

- `deep.js`: the “Go deeper” content for every question, flashcard and acronym. It's keyed by permanent ID and includes a fuller explanation, why each wrong option is wrong, and a real case or a labeled scenario.
- `figs.js`: 27 original SVG diagrams. They use the app's color variables, so they work in light and dark mode.
- `photos/`: free-licensed photos from Wikimedia Commons. The **Fetch photos** workflow runs `photos/fetch.py`. It keeps a photo only if Commons lists it as public domain, CC0, CC BY or CC BY-SA, and it records the author and license in `photos/credits.json`. The app shows that credit under every photo. To change photos, edit `photos/sources.json` and push.
