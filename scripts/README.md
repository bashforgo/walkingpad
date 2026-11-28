# scripts

Vendor the app's icons and fonts from Google's GitHub repos. The output is checked in; no build runs
these.

## Icons

```sh
./gradlew :scripts:icons
```

Downloads the Material Symbols listed in `icons.files` ([`gradle.properties`](../gradle.properties))
into `app/src/main/res/drawable`, as `ic_<name>.xml`, Outlined, 24 px. Entries are `source:name`,
separated by `;`: `star/fill1:star_filled;bar_chart:bar_chart`. Rewrites AppCompat's tint to the
platform's.

Every entry is validated and every file downloaded before anything is written: a failure changes
nothing. Only listed files are touched. `-Picons.files=…` for a subset.

Material Symbols are [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0).

## Fonts

```sh
./gradlew :scripts:fonts
```

Downloads the files listed in `fonts.files` ([`gradle.properties`](../gradle.properties)) from
[google/fonts](https://github.com/google/fonts) into `app/src/main/res/font`. Entries are
`path:file name`, separated by `;`, since variable font names hold commas:
`ofl/bitcountgridsingle/BitcountGridSingle[CRSV,ELSH,ELXP,slnt,wght].ttf:bitcount_grid_single.ttf`.

Every entry is validated and every file downloaded before anything is written: a failure changes
nothing. Only listed files are touched. `-Pfonts.files=…` for a subset.

The Bitcount fonts are [SIL OFL 1.1](https://openfontlicense.org); the notice is in their metadata.

## Tests

```sh
./gradlew :scripts:jvmTest
```

Pure parts only. No network.
