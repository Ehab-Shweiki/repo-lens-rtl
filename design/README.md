[Root](../README.md)

# Design values

The colours of the Android app, the Windows app and the viewer come from one place (P4.57):

| File | What | Written by |
| --- | --- | --- |
| [palettes.json](palettes.json) | each palette's name and main colour, light and dark; the paper palette's page colours; the page background shared by the apps and the viewer | hand |
| [tokens.json](tokens.json) | every Material 3 colour role of every palette, light and dark | `npm run design` in `web/` |
| `core/.../DesignTokens.kt` | the same roles for Kotlin, with `ColorTheme`, used by Android and the Compose desktop app | `npm run design` |
| `web/static/palettes.css` | the paper palette's page colours for the viewer | `npm run design` |

The roles are derived from each palette's main colour with Google's Material colour utilities
(`SchemeFidelity`, which keeps the colour as vivid as it was written, where the default tonal scheme makes
it pale). The main colour itself is kept exactly as written, and the page background of every palette is
the viewer's, so no edge shows between the document and the screen around it.

To change a colour or add a palette: edit `palettes.json`, run `npm run design` in `web/`, and commit the
three files it writes. CI runs `npm run design:check` and fails when they are not up to date.

The native Windows app of [phase 6](../docs/roadmap/phase-6-native-windows.md) reads `tokens.json` too.
