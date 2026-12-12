# Night modes (Faucon Systems fork)

This fork is a modified version of ATAK-CIV 5.5.1.10. The changes were made by
Faucon Systems in December 2026 and are released under the same license as
ATAK-CIV (see `LICENSE.md`). It is not an official TAK Product Center release.

**Status: experimental. The night modes have only been run on an Android
emulator. They have not yet been viewed through a night vision device. Do not
rely on them for light discipline until that testing is done.**

## What we are testing

The goal is a display that gives off as little light as possible in the bands
that matter at night, while staying readable. Two modes, because the two
situations pull in opposite directions:

| Mode | What it does | Intended for |
|---|---|---|
| **Goggle** | Whole screen in green, red channel fully off | Use around image-intensifier night vision, which is most sensitive to red and near-infrared |
| **Dark-adapted** | Whole screen in red only, green and blue fully off | Preserving unaided night vision |

While either mode is on:

- **Everything is filtered:** the map, map widgets, toolbar, settings screens
  and ATAK dialogs are redrawn in the single colour.
- **System bars are hidden:** Android's status and navigation bars are hidden,
  because the app cannot recolour them.
- **Symbols become outlines:** 2525 symbols are drawn as a bright outline on a
  black body. The frame shape carries the affiliation, and brightness is
  tiered: hostile 100%, unknown 80%, friendly 65%, neutral 45%.
- **Lines get a bright core:** solid lines are drawn as a thin white core
  inside a wider dim band, so fewer pixels are fully lit.
- **Fills are thinned:** shape fills drop to 35% of their normal opacity.
- **Imagery is dimmed:** map imagery is darkened by 80% underneath the symbols
  and lines.

## Turning it on

Settings → Display Preferences → Basic Display Settings → **Night colour
filter** → Off, Goggle or Dark-adapted.

Switch it on for the first time in daylight: Android shows a one-time bright
"Viewing full screen" tip that the app cannot filter.

## Testers wanted: night vision devices

We are looking for people who can run this build and look at the screen
through a night vision device, or from a distance with one. An OLED screen is
the most useful case, since black pixels on OLED emit nothing.

What would help most:

1. **Bloom and washout:** in Goggle mode, at what screen brightness does the
   display stop blooming in the goggle at arm's length?
2. **Detection distance:** from how far away can an observer with a night
   vision device pick up the screen in Goggle mode, Dark-adapted mode and with
   the filter off, at the same brightness setting?
3. **Readability:** can you tell hostile, friendly, neutral and unknown
   symbols apart by shape and brightness alone? Are the lines easy to follow?
4. **Dark adaptation:** after several minutes in Dark-adapted mode, how does
   your unaided night vision compare with using the unfiltered app?
5. **Leaks:** anything that shows up in full colour or white while a mode is
   on.

Please include the device model and screen type (OLED or LCD), the night
vision device and whether it has a filtered objective, the screen brightness
setting, and photos through the eyepiece if you can take them.

Report results as a comment on the open pull request for this branch:
https://github.com/FauconDracon/atak-civ/pull/1

## Known limits

- Android's own pop-ups (permission prompts, the full-screen tip) appear in
  full colour.
- A newly opened dialog can appear unfiltered for up to 200 ms.
- On Android 9 and older, dialogs are not filtered.
- Light-coloured base maps still light the whole screen, even dimmed. Use dark
  or satellite imagery for now.
- Spot-map icons, custom icon sets, dashed and dotted lines, and labels are
  not restyled.
- Not yet run on a physical device; frame-rate cost has not been measured.
- Only an arm64 build has been produced.

## Where the changes are

New files, all in `atak/ATAK/app/src/main/java/com/atakmap/android/nightvision/`:
`NightFilterMode.java`, `NightFilterComponent.java`, `NightFilterOverlay.java`,
`NightMapDim.java`, `NightSymbols.java`.

Modified upstream files carry a `Modified by Faucon Systems` notice on their
first line (second line for XML). They cover the setting and its strings, the
2525 icon adapter, the polyline renderers, component registration, and three
fixes needed to build from source and start without crashing.
