# Typewriter Keyboard

A typewriter keyboard for Android 7.0 and up. Round keys sink, typebars swing, and every sound is a recording of a real typewriter.

- Three machines: Olivetti Lettera 22, Hermes Precisa 305, Smith Corona
- Three colours: Porcelain, Noir, Oxblood
- Offline suggestions that know everyday Hinglish
- No internet permission. See [PRIVACY.md](PRIVACY.md)

## Install
Download `Typewriter-Keyboard.apk` from Releases, open it, and follow the two steps in the app.

## Build
On Ubuntu or Debian, install the packages listed in `build.sh`, then run `./build.sh`. It creates your own signing key in `signing/` the first time. That folder is ignored by git and must stay private.

`tests/run.sh` checks the privacy rules.

## Credits
- Recordings (CC0): Olivetti by keithpeter, Hermes by Joseph Sardin, Smith Corona by escritor1. Prepared from cuts by the Nostos and SoundType projects.
- Words: [wordfreq](https://github.com/rspeer/wordfreq) by Robyn Speer, CC BY-SA 4.0. `assets/words.txt` is a filtered and extended version under the same licence.
- Emoji list: unicode-emoji-json.
- Fonts: PT Serif, Courier Prime, Instrument Serif (SIL Open Font License). Licence texts are in `licenses/`.
