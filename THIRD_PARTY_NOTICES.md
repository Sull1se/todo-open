# Third-party notices

The [MIT license](LICENSE) covers the original Todo code and the portions of design-0 authored by Sull1se and distributed here in [android/design0/](android/design0/) and [web/d0/](web/d0/). This grant applies only to the files included in this distribution. Third-party works retain the terms below.

## Both clients

[Lucide](https://github.com/lucide-icons/lucide) icons are distributed under the ISC license. Icons derived from Feather retain their MIT notice. The [Android](android/design0/vendor/licenses/lucide-LICENSE.txt) and [web](web/d0/licenses/lucide-LICENSE.txt) copies include both notices.

## Android

- [Google Material Icons](https://github.com/google/material-design-icons) are provided under the [Apache License 2.0](android/gradle/wrapper/LICENSE). Sull1se converted the 24 px [add](https://github.com/google/material-design-icons/blob/master/src/content/add/materialicons/24px.svg), [flag](https://github.com/google/material-design-icons/blob/master/src/content/flag/materialicons/24px.svg) and [radio_button_unchecked](https://github.com/google/material-design-icons/blob/master/src/toggle/radio_button_unchecked/materialicons/24px.svg) paths to widget drawables. The filled and [outlined](https://github.com/google/material-design-icons/blob/master/src/content/flag/materialiconsoutlined/24px.svg) flag paths were also adapted to Compose ImageVectors.
- AndroidX, Kotlin, kotlinx.coroutines and [Reorderable](https://github.com/Calvin-LL/Reorderable) use the Apache License 2.0. See the [catalog](android/gradle/libs.versions.toml) for dependency declarations and the [offline notices](android/app/src/main/assets/licenses.txt) for license texts.
- The Gradle Wrapper scripts and JAR are distributed under the [Apache License 2.0](android/gradle/wrapper/LICENSE).

## Web and optional service

- The web client retains the [original website's MIT notice](web/LICENSE.upstream). The [web notices](web/licenses.txt) are part of the static site.
- The optional service uses @simplewebauthn/browser and @simplewebauthn/server under the [MIT license](cloud-template/LICENSE.simplewebauthn.txt). The service includes this notice in the browser bundle response and adds it to the web notices. See the [lockfile](cloud-template/package-lock.json) for the pinned packages.
