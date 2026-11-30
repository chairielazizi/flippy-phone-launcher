# Flippy Phone Launcher

An open-source, pure native Android (Kotlin + Jetpack Compose) cover-screen launcher for Samsung Galaxy Z Flip phones (`minSdk 34`, Android 14+).

Forked from [`tyejaedon/Cover-Screen-OS`](https://github.com/tyejaedon/Cover-Screen-OS) (MIT), with plans to incorporate Power Flip Cover-style screen mirroring, floating dock, exported intent API, and F-Droid / Obtainium distribution.

## Documentation

* [Architecture](docs/ARCHITECTURE.md)
* [Roadmap](docs/ROADMAP.md)

## Build

Requires Android Studio / Android SDK (`compileSdk` 37, `minSdk` 34) and JDK 21+.

```sh
./gradlew :app:assembleDebug
```

## License

[MIT](LICENSE)
