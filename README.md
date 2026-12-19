# Screed

A quiet home screen for Android, drawn in lines. Your apps are a short list, the rest of them sit along the edge of the screen from A to Z, and something small is usually moving in the corner.

A screed is the straight bar you drag across wet concrete to level it.

<p>
<img src="images/home.png" width="200" alt="Home screen with a line drawing of a sailing boat, a clock and a list of apps">
<img src="images/lens.png" width="200" alt="Choosing a drawing to go around the front camera">
<img src="images/themes.png" width="200" alt="Theme choices">
<img src="images/search.png" width="200" alt="Typing a search with suggestions">
</p>

## What it does

- Up to 12 apps on home. Drag the letters at the edge to reach all the others.
- Eight line animations beside the clock: a boat, kites over the rooftops, an auto, a crane, incense, a cat, an umbrella, a planet.
- Fifteen drawings that use the front camera hole, from a ringed planet to an octopus.
- Six battery drawings, or plain text.
- Every colour comes from one: your wallpaper's, a photo's, or your own.
- App icons become line drawings that match.
- Search Google from home. Swipe left for the last ten apps.

## Install

Needs Android 8 or newer. Download the APK from Releases, open it, then tap **Set as home app**.

Some phones restrict other launchers. On Xiaomi's HyperOS you may not be able to make one the default, and some ColorOS versions pause briefly on the way home.

## Privacy

There are no accounts, ads or analytics. Screed goes online for one thing: while you type in the Google search bar, the text is sent to Google to fetch suggestions. Turn that off under **Search bar** in settings. Results open in your browser.

| Permission | Why |
| --- | --- |
| Internet | Google suggestions, as above |
| Vibrate | Touch feedback |
| Set wallpaper | Only when you ask it to use your photo as the phone wallpaper |
| Expand status bar | Swipe down on home for notifications |
| Request delete packages | Opens Android's uninstall dialog |
| Usage access | Optional and off at first. Lets Recent apps include apps opened outside Screed. The list stays on the phone |

## Build

Plain Java and the Android SDK tools. No Gradle and no libraries.

```
ANDROID_HOME=/path/to/sdk ./build.sh
```

You need JDK 11 or newer, an SDK platform 34 or newer and build-tools 34 or newer. The APK lands in `dist/screed.apk`. The first build makes a signing key in `signing/`, which git ignores. Keep it, because updates only install over builds signed with the same key.

To sign with a key of your own, set `SCREED_KEY` to its path and `SCREED_KEY_PASS` to its password.

`test.sh` runs the app through its screens on a booted emulator.

## Credits

Screed is inspired by list-style launchers such as Niagara Launcher. It is an independent project, not affiliated with or endorsed by Niagara Launcher, Google, or any app whose name or icon appears on your home screen. Its code and drawings were made for this project with the help of Claude.

The typeface is [Albert Sans](https://github.com/usted/Albert-Sans), under the SIL Open Font License. See `OFL-AlbertSans.txt`.

## License

MIT. See `LICENSE`.
