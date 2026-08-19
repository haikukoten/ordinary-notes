# Upload keystore — for open-source consumers

This repo ships **source only**. The signing key (`app/keystore/comfort-notes-upload.jks`)
and the matching credentials (`keystore.properties` at the project root) are **not** committed —
both are excluded by `.gitignore`.

## Why?

The keystore is what authenticates updates to the Play Store listing. If it ever
leaked, anyone with the file could publish a malicious "update" of `ordinary notes`
on the Play Store. By keeping the key out of the public repository, only the
project owner (who has the file locally and in a private password manager) can
sign and ship updates.

## For developers who want to build the app themselves

If you fork this repo and want to install the result on your own device, run
`./gradlew :app:assembleDebug` (or `installDebug`). The debug variant is signed
with Android Studio's auto-generated debug key, not the upload key, so the
Play Store will treat your install as a different app. **You won't be able to
"update over" an official install of `ordinary notes` from the Play Store** —
that's by design.

## To become the official publisher

Contact the project owner (`@haikukoten` on GitHub) and request a signed
co-maintainer invitation. The upload keystore stays in 1Password under the
project owner's account; you do not need a copy to develop locally.
