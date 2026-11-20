# Reference web app

`repbook-web.html` is the working web version of Repbook (single file, vanilla JavaScript). It is **not** part of the Android build. Use it to answer "how should this behave?" when the spec doesn't say.

Useful functions inside it:
- `validate()`: program validation rules and the exact error messages to reuse
- `exerciseCard()`, `toggleSet()`: workout card layout, hints and tick-to-fill
- `finish()`: which sets and exercises are saved
- `lastFor()`: "last time" lookup
- `backupView()`: the version 1 backup format

To try it, open it in a browser inside a page with a viewport meta tag, or ask the owner for the live link.
