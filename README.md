# jconfig-carbus

An Android library for talking to the **Desay SV head unit** used in Chery-group cars
(Jaecoo 7, Tiggo 8/9, Omoda, Jetour and siblings): read live vehicle data, change car settings and
exchange events with the head unit's own services, from an ordinary sideloaded app.

It is the car-communication layer of [jconfig](https://jconfig.app), extracted and documented
so other apps can use it.

> **Writes reach the real car.** A wrong id or value can change a setting you did not mean to
> change, and some items (EPB, ADAS, sunroof) affect safety. Gate every write on the car's
> state (gear, speed) and test parked. See [Safety and pitfalls](docs/safety-and-pitfalls.md).

## What is inside

| Module | What it gives you |
|---|---|
| `vdbus-client` | The head unit's client API (`com.desaysv.ivi.*`): the `VDBus` binder client, `VDEvent`, the event-id constants of every domain, the Parcelable payload beans and the CAR_INFO `CarInfoProxy`. Keeps the vendor's class names on purpose: the head unit unmarshals payloads by class name. |
| `carbus` | A Kotlin layer on top: `CarEventClient` (VDBus events with failure containment), `ConnectionManager` (shared, crash-safe domain binds), `CarInfoProxy` facade (CAR_INFO module/item reads and writes), documented item ids and decoders (climate, energy, range, driver assist), `CarProfile` (the same signals and commands on a Jaecoo or a Jetour) with an optional write guard, `CarMedia` (the head unit's own media sources), `ClusterMedia` and `ClusterNavigation` (the instrument cluster), and mocks for an emulator. |
| `catalog` | Pure-JVM index of 700 VDBus events in 19 domains (`CatalogRegistry`), and the vendor vocabulary beside it (`EventVocabulary`): the bands of each domain's id space and the value enums and payload keys. |
| `sample` | A one-screen app that reads telemetry, binds a domain and lists the catalog. |

## Two ways to talk to the car

1. **VDBus events** — numbered events in 19 domains (`carlan`, `navi`, `media`, `bt`…). Bind
   the domain's service, then `get`, `set` or `subscribe`. Payloads are `Bundle`s.
2. **CAR_INFO items** — vehicle values addressed by a *module* (HVAC, NEW_ENERGY,
   READONLY_INFO, CAR_SETTING…) and an *item id*: `getItemValue(module, id)` /
   `sendItemValue(module, id, value)`. This is the path for climate, battery, gear, speed and
   most settings, because the raw `vehicle` VDBus domain is blocked by SELinux for third-party
   apps.

[How it works](docs/how-it-works.md) explains both in detail.

## Install

Add JitPack and the modules you need:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

// app/build.gradle.kts
dependencies {
    implementation("com.github.filpgame.jconfig-carbus:carbus:0.5.0")
    implementation("com.github.filpgame.jconfig-carbus:catalog:0.5.0")
}
```

`carbus` brings `vdbus-client` with it, including the R8 rules it needs.

### The vendor client goes inside your APK

The head unit does **not** give apps its client library. There is no
`/system/framework/vdbus.jar` on the Jaecoo 7 firmware, nothing on the boot classpath and no
shared library to declare with `<uses-library>`: each of the vendor's own apps bundles its own
copy. So there is nothing on the car to link against or load at runtime, and your APK has to
carry the client itself. `vdbus-client` is that client, kept in this repository with a version,
and it must be packaged with your app (`implementation`, never `compileOnly`).

If you use the AAR files instead of JitPack, add **both** of them, since a plain file
dependency does not pull in `vdbus-client` for you:

```kotlin
dependencies {
    implementation(files("libs/carbus-0.5.0.aar", "libs/vdbus-client-0.5.0.aar"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")  // carbus's own dependency
}
```

An APK without `vdbus-client` builds and starts, then reads nothing: the `CarInfoProxy` facade
finds no vendor class and reports itself unavailable, without an error. Check the APK:

```bash
unzip -p app-release.apk 'classes*.dex' | grep -c 'com/desaysv/ivi/extra/project/carinfo/proxy/CarInfoProxy'
```

A count of 0 means the client is missing.

## Quick start

```kotlin
class MainActivity : Activity() {
    private val telemetry = TelemetryController(CarInfoProxy)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CarBusLog.logger = CarBusLogger.ANDROID
        telemetry.init(this)                     // main thread, always

        CarInfoProxy.registerServiceConnectListener {
            val t = telemetry.read()
            Log.i("demo", "SoC=${t.batterySoc}% gear=${Gear.fromCode(t.gearCode)}")
        }

        val events = CarEventClient.create(this)
        events.bindDomain("carlan")
        val state = events.connectionState("carlan")   // StateFlow<ConnectionState>
    }
}
```

The snippet follows the car it runs on. Item constants such as `TelemetryIds` do not: for an app
that may also run on a Jetour, read [Platforms](docs/platforms.md) first.

More recipes in [Usage](docs/usage.md).

## Documentation

- [How it works](docs/how-it-works.md) — the two protocols, payloads, binding, ids.
- [Usage](docs/usage.md) — recipes for reads, writes, subscriptions and the emulator.
- [Safety and pitfalls](docs/safety-and-pitfalls.md) — what crashes the app or misleads you.
- [Platforms](docs/platforms.md) — T1EJ and T1J (Jetour): telling them apart, `CarProfile`, the Jetour tables.
- [CAR_INFO items](docs/carinfo-items.md) — modules, item ids, encodings and how sure we are.
- [VDBus events](docs/vdbus-events.md) — the 700 catalogued events, per domain, with the band each falls in.
- [Vocabulary](docs/vocabulary.md) — the [id bands](docs/id-bands.md) and the [value enums and payload keys](docs/values.md).
- [ADAS objects](docs/adas-objects.md) — experimental: where the ADAS controller's objects and lane markings go, their payload, and `AdasObjects`.
- [Contributing](CONTRIBUTING.md) — how to confirm an id on your car.

## Tested hardware

| Car | Head unit firmware | Notes |
|---|---|---|
| Jaecoo 7 PHEV | G7PH T1EJ SOP6 | Main test car; every "confirmed on-car" note in the docs comes from it. |
| Tiggo 8 / 9 | T18T28 SOP8 | The `bt` VDBus service is not exported to third-party apps; the library detects this and refuses the bind instead of crashing. |
| Jetour S06, T1H, T1N | G7PH T1J, T1H, T1N | **Not read on a car.** Ids and encodings come from the firmware's own apps; see [Platforms](docs/platforms.md). |

Other Desay SV G7PH cars probably work; ids can differ between models and firmware.

## Build

JDK 21 and an Android SDK (`local.properties` with `sdk.dir=…`):

```bash
./gradlew build
```

The sample runs on an emulator with mocks by default; `-Pcarbus.platform=t1j` mocks a Jetour, and
`-Pcarbus.mock=false` builds it for a head unit.

## Release

Versions are published on JitPack. To release one:

1. Raise `VERSION_NAME` in `gradle.properties` and merge it into `main`.
2. Tag that commit with `v` and the version, and push the tag:

   ```bash
   git tag -a v0.5.0 -m "0.5.0"
   git push origin v0.5.0
   ```

The `release` workflow refuses a tag that is not `v` + `VERSION_NAME`, builds and tests, asks
JitPack to build the version, waits until `carbus`, `vdbus-client` and `catalog` are served, and
then creates the GitHub Release with the AAR and JAR files. Consumers use the version without the
`v` (`0.5.0`).

## License

Apache License 2.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).

Not affiliated with, endorsed by or supported by Desay SV, Chery, Jaecoo, Omoda or Jetour. Those
names are trademarks of their owners and are used only to identify the hardware.
