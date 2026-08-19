# Play Store Listing — comfort notes

Drop the **Short description** and **Long description** below straight into
Play Console → Store presence → Main store listing.

> **Listing title:** `ordinary notes`
> **Package name (immutable):** `com.asmody.ordinarynotes`
> **App category:** Productivity
> **Content rating:** Everyone (see below)

---

## Short description (≤ 80 chars)

```
A lightweight, fully-offline notes app. Block-based editor, sidebar of pages,
no sign-up, no cloud — everything stays on your device.
```

(78 characters.)

## Long description (≤ 4000 chars)

```
ordinary notes is a private, lightweight, fully-offline notes app for Android.
Built for people who don't want a notebook that phones home.

WHAT YOU GET

• Sidebar-first, Notion-style layout. Top-level pages, sub-pages, drag-style
  kebab menu for add / rename / move-to-trash.
• Block-based editor: paragraph, heading 1/2/3, bulleted list, numbered list,
  todo, quote, code block, divider. Type "/ " to summon a block-picker.
• Slash-menu block picker — change block types without leaving the editor.
• Emoji icons per page (100+ curated glyphs).
• Live auto-save — typing is debounced 250 ms, then written to disk.
• Full-text search across page titles and body.
• Trash: 7-day soft delete with restore + permanent-delete options.
• Edge-to-edge UI, light + dark theme (follows system), Material 3.

PRIVACY-FIRST BY DESIGN

No sign-up.
No account.
No cloud sync.
No analytics.
No crash reporting.
No remote config.
No network permission.
No third-party SDKs.

Everything you type lives in the app's private internal storage. If you
uninstall the app, your notes go with it — that's the trade-off and the
upside: zero servers, zero leaks.

LIGHT + FAST

• Single-Activity Compose UI. No nav-graph bloat.
• Room/SQLite for indexing and search; kotlinx.serialization for blocks.
• Minimal dependencies — the debug APK is around 16 MB; release is smaller.
• minSdk 24 (Android 7.0); targetSdk 36.

WHO THIS IS FOR

• Writers, students, developers, and anyone who wants a scratchpad that
  doesn't ship their thoughts to a marketing CDN.
• People who tried Notion / Obsidian and wanted just the editor and tree —
  without the SaaS.

NO NETWORK NEEDED

The app declares no internet permission. You can verify this in
Settings → Apps → ordinary notes → Permissions.

PRIVACY POLICY

https://github.com/insightsip/android-apps-policy/blob/main/privacy-policy.txt

QUESTIONS / FEEDBACK

Open an issue on the project's GitHub repository.
```

(~1,900 chars — well under the 4,000 cap.)

---

## Content rating (IARC questionnaire)

Answer "Yes" or "No" to each, then submit. comfort notes is **Everyone**.

| Category | Answer |
|---|---|
| Violence | No |
| Sexual content | No |
| Language | No |
| User-generated content shared publicly (UGC where the app exposes user content to others) | **No** (notes stay local) |
| Ads | **No** |
| In-app purchases | **No** |
| Location data collected | No |
| Personal info collected | No |
| Financial info collected | No |
| Health & fitness collected | No |

---

## Data Safety answers (Play Console "Data safety" form)

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | N/A |
| Do you provide a way for users to request that their data is deleted? | N/A |
| Is your account creation supported? | **No** |

> All user content (notes, page titles, icons) is stored **only** in the app's
> private files directory at `/data/data/com.asmody.comfortnotes/`. No network
> permission is declared in the manifest, so the app cannot transmit that
> data anywhere.

---

## App access

> The app's primary function is creating/editing notes. There is no
> sign-in flow, no restricted functionality, and no part of the app requires
> authentication to operate. Testers can verify by launching the app — a
> "Welcome" page is auto-seeded on first run.

---

## "About this app" single-line summary

> A private, offline, block-based notes app for Android.
