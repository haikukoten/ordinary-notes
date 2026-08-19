# Privacy Policy — comfort notes

Canonical host (what to paste into Play Console → "Privacy policy"):

```
https://github.com/insightsip/android-apps-policy/blob/main/privacy-policy.txt
```

Raw URL (for previews / direct fetches):

```
https://raw.githubusercontent.com/insightsip/android-apps-policy/main/privacy-policy.txt
```

---

## Policy text (mirrored from upstream; canonical version is upstream)

> This application does not collect or store personal data. If you installed this
> application from Google Play, then Google Play does collect some personal data.
> Please see the privacy policy for Google Play Services here:
> https://policies.google.com/privacy

If the upstream policy ever changes, update this section and re-paste the URL into
Play Console. The raw URL is stable because it always points to `main`.

## Data Safety mapping

Play Console "Data Safety" answers for comfort notes:

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | **N/A** — no data leaves the device |
| Do you provide a way for users to request that their data is deleted? | **N/A** — no data is collected |
| Are you providing a way for users to request that their data is deleted? | **N/A** |
| Is your account creation supported? | **No** |
| Does your app use any third-party SDKs? | **No** |

comfort notes is a single-Activity, fully-offline, single-process Android app.
All user content is stored exclusively in the app's private files directory at
`/data/data/com.asmody.ordinarynotes/`. There is no network permission in the
manifest, no analytics SDK, no sign-in, no crash reporting, no remote config.
