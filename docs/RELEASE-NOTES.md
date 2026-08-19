# Play Store release notes — comfort notes

Append a new entry at the top each time you ship. Keep entries short
(≤ 500 chars recommended; Google allows up to 500 per locale).

---

## v1.0.0 — Initial release  *(this one ships as the first upload)*

**Release name (short, shown in Play Console "Release" list):**

```
Notes for your eyes only
```

**Release notes (paste into Play Console → Release → "Release notes" textarea):**

```
ordinary notes — your private, fully-offline notes app.

• Sidebar-first Notion-style layout with workspaces, pages, and sub-pages.
• Block-based editor: paragraph, headings, lists, todos, quotes, code, dividers.
• "/" slash menu to insert block types without leaving the keyboard.
• Emoji icons per page (100+ curated glyphs).
• Lightning-fast auto-save (250 ms debounce, written straight to your device).
• Full-text search across page titles and body content.
• 7-day Trash with restore and delete-forever.

NO SIGN-UP. NO CLOUD. NO ANALYTICS. NO TRACKING.

Everything you type lives only on this device, in the app's private
storage. If you uninstall ordinary notes, your notes go with it — zero
servers, zero leaks.

Made with care for your most private thoughts.
```

(~700 chars — comfortably under the limit.)

**Why we ship it under the version label "1.0.0":**

- Application id: `com.asmody.ordinarynotes` (immutable on Play Store).
- versionCode: 2, versionName: 1.0.0.
- Signed with our own upload keystore (RSA-2048, valid until 2051-07-14).

---

## Release artifact

The signed production AAB lives at:

```
/Users/saumyabratadutt/AndroidStudioProjects/notesapp/app/build/outputs/bundle/release/app-release.aab
```

File size and SHA-256 of the current build (regenerate by running
`./gradlew :app:bundleRelease`):

| Field | Value |
|---|---|
| Size | 3.0 – 3.1 MB (varies slightly after icon swaps) |
| SHA-256 | `64e2b4f44a85ae534004afe5a5695744b0f5aaff03ecf528c8e1792e554aedec` *(regenerate after every release)* |
| Built at | `Jul 20 12:50:37 2026` |
| minSdk | 24 (Android 7.0) |
| targetSdk | 36 |
| Signer (alias) | `upload` |
| Signer (SHA-256) | `B243C98EB3D28DDDA8B01FCE378E62FFC067C067A6876DA25893B01F720328F9` |

> [!CAUTION]
> The SHA-256 above is the *file* hash — that one changes every time
> you rebuild. The signer SHA-256 above (`B243C9…`) is stable: it
> only changes if the keystore is regenerated. Don't conflate them.

---

## Build / upload workflow (copy-paste into your runbook)

```bash
cd /Users/saumyabratadutt/AndroidStudioProjects/notesapp

# 1. Refresh the bundle (R8 + signed, picks up the current source)
./gradlew clean :app:bundleRelease

# 2. Confirm + capture hash for the audit log
sha256sum app/build/outputs/bundle/release/app-release.aab

# 3. Drop the AAB into Play Console → Release → your release track
#    (Internal testing first; promote to Production once verified.)
```

When the upload completes, paste the new `versionName`, release name,
and release notes into the table at the top of this doc.
