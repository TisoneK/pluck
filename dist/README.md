# Debug APK archive

Local debug builds produced by [`scripts/export-apk.sh`](../scripts/export-apk.sh),
named `Pluck-debug-v<versionName>-vc<versionCode>.apk`.

```bash
scripts/export-apk.sh        # build + archive here + copy latest to ~/Desktop
```

Notes:
- Run it **locally** (e.g. Claude Code on your Mac). The Desktop copy only works
  there — a cloud session has no access to your Desktop.
- Builds are debug-signed (v1 + v2 + v3) and installable via sideload; they are
  **not** release builds.
- The `.apk` files here are **git-ignored** (via the root `.gitignore` `*.apk`)
  to keep the repo lean. injectx tracks its `dist/*.apk` as build history — if
  you want the same here, add an exception (`!dist/*.apk`) or, better for large
  binaries, use GitHub Releases or `git lfs track 'dist/*.apk'`.
