# Security+ Trainer

A phone-first study app for the CompTIA Security+ **SY0-701** exam. It's built around three learning techniques that research supports: retrieval practice, spaced repetition and elaborative interrogation (asking why an answer is right).

**Use it:** https://slickhoz-bit.github.io/secplus-trainer/

## What's in it

- **Today:** a daily spaced-review queue. Items you get right come back after 1, 3, 7, 14 and 30 days; items you miss come back tomorrow. Questions and cards from all domains are mixed together.
- **Practice:** 133 original multiple-choice questions. After each one you're asked to explain why the answer is right before you see the explanation.
- **Flashcards:** 72 key concepts. Recall each one before you flip it.
- **Acronyms:** 135 acronyms. Type the full name, or pick it from four choices.
- **Brain dump:** write down everything you remember about a domain, then check what you missed.
- **Mock exam:** 90 questions weighted by the official domain percentages, with a 90-minute timer. You can flag questions, and the exam survives a page reload.

Progress is stored in your browser on this device only. Questions are original practice items, not real exam content.

## Install on your phone

- **Android (Chrome):** open the link, tap ⋮, then **Install app** or **Add to Home screen**.
- **iPhone (Safari):** open the link, tap Share, then **Add to Home Screen**.

Once installed, it works offline. When a new version is published, the app shows an **Update** banner, then a **What's new** list after you update.

## Releasing an update

1. Make your changes in `index.html`.
2. Bump `APP_VERSION` in `index.html`, and add an entry at the top of `CHANGES` in the same file.
3. Set the same version in `version.json`.
4. Commit and push to `main`. GitHub Pages redeploys within about a minute. Open copies of the app spot the new `version.json` and offer the update.

The service worker (`sw.js`) is registered as `sw.js?v=<version>`, so each release gets a fresh offline cache automatically.

## Saved progress

Progress is keyed by permanent IDs, never by position in a list:

- questions use their `id` (`q001` and so on)
- flashcards use `c:<term>`
- acronyms use `a:<ACRONYM>`

Always give a new question the next unused `id`, and never reuse or renumber an existing one. If you rename a flashcard term or an acronym, history for that one item resets.
