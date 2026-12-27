# Usage

All snippets are Kotlin. Read [Safety and pitfalls](safety-and-pitfalls.md) before writing to
a car.

Item constants (`TelemetryIds`, `HvacID`…), `*Spec` decoders and `CarSignals` are the T1EJ's
(Jaecoo, Tiggo, Omoda). For an app that may also run on a Jetour, start from the next section.

## Support Jaecoo, Tiggo and Jetour

```kotlin
val profile = CarProfile.current()                       // from the build's name
val bus: CarBus = GuardedCarBus(CarInfoProxy)            // drops T1EJ commands on a Jetour
bus.init(applicationContext)                             // main thread

val telemetry = TelemetryController(bus).read()          // follows the car
val state = profile.signals.powerState.read(bus)
val speed = CarSignals.observe(bus, profile.signals.gaugeSpeedKmh, periodMs = 200)   // null on a Jetour

val fan = profile.fan
bus.sendItemValue(fan.module, fan.writeItem, 4)          // fan.minLevel..fan.maxLevel

if (profile.motionGate.isStationary(bus) == true) {
    profile.mirrorFold.send(bus, on = true)
}
```

`ToggleSpec.send` reads the state first and sends nothing when the control is already there. The
tables, the seat and regeneration commands and the speed on a Jetour are in
[Platforms](platforms.md).

## Logging

```kotlin
CarBusLog.logger = CarBusLogger.ANDROID   // or your own CarBusLogger
```

## Read telemetry (CAR_INFO)

```kotlin
val bus: CarBus = CarInfoProxy
bus.init(applicationContext)                      // main thread

bus.registerServiceConnectListener {
    val soc = bus.getItemValueOrNull(VDEventCarInfo.MODULE_NEW_ENERGY, TelemetryIds.ITEM_BATTERY_SOC)
    val gear = Gear.fromCode(
        bus.getItemValueOrNull(VDEventCarInfo.MODULE_READONLY_INFO, TelemetryIds.ITEM_GEAR)
    )
    val speed = bus.getItemValueOrNull(VDEventCarInfo.MODULE_READONLY_INFO, TelemetryIds.ITEM_CAR_SPEED)
}
```

`TelemetryController(bus).read()` returns the common values in one `Telemetry` snapshot.
CAR_INFO has no subscribe; poll on a `Handler` or a coroutine at the rate you need.

## Decoded signals as flows

`CarSignals` holds ready-made signals that read the whole `VALUE` array and decode it, so a
multi-byte item never reads as its high byte and a failed read is `null`, never `0`:

```kotlin
val speed: Flow<Int?> = CarSignals.observe(bus, CarSignals.gaugeSpeedKmh, periodMs = 200)
val state: PowerState? = CarSignals.powerState.read(bus)          // OFF, ACC, READY
val soc: Double? = CarSignals.displaySocPercent.read(bus)         // the cluster's SoC
```

`observe` is cold: it polls only while collected, on `Dispatchers.IO`, and emits changes only.
Build your own with `CarSignal(module, item) { values -> … }`.

## Write a setting

```kotlin
val module = VDEventCarInfo.MODULE_HVAC
val gear = Gear.fromCode(bus.getItemValueOrNull(VDEventCarInfo.MODULE_READONLY_INFO, 26))

bus.sendItemValue(module, HvacID.ID_AC_DRIVER_SET_TEMPERATURE, CabinTempSpec.toRaw(22))

val readBack = bus.getItemValueOrNull(module, HvacID.ID_AC_TEMPERATURE_DRIVER)
val applied = readBack?.let(CabinTempSpec::toCelsius) == 22
```

Read back after every write. Some items report a status code different from the command
code ([CAR_INFO items](carinfo-items.md)), and the car may refuse a write without any error.

Items that take an array:

```kotlin
bus.sendItemValues(VDEventCarInfo.MODULE_CAR_SETTING, CarSettingID.ID_CAR_SPD_LIMIT_WARN_SET, intArrayOf(1, 1))
```

## Trip counters

```kotlin
val odometer = ReadOnlyCounters.odometerKm(bus)                 // km or null
val tripKm = ReadOnlyCounters.distanceAfterRunningKm(bus)
val kwhPer100 = ReadOnlyCounters.powerAfterRunning(bus)
```

## Range and energy

```kotlin
val t = TelemetryController(bus).read()
val totalKm = listOfNotNull(t.rangeKm, t.electricRangeKm).sum()   // fuel + electric, as the head unit shows

val fuel = RangeCodec.fuelPercent(
    bus.getItemValues(VDEventCarInfo.MODULE_READONLY_INFO, TelemetryIds.ITEM_FUEL_PERCENT),
    bus.getItemValueOrNull(VDEventCarInfo.MODULE_READONLY_INFO, TelemetryIds.ITEM_FUEL_PERCENT),
)

val regen = RegenLevel.fromStatus(bus.getItemValueOrNull(NEW_ENERGY, NewEnergyIds.ITEM_ENERGY_RECYCLE_LEVEL))
bus.sendItemValue(NEW_ENERGY, NewEnergyIds.ITEM_ENERGY_RECYCLE_LEVEL, RegenLevel.HIGH.command)

val mode = BatteryMode.fromStatus(bus.getItemValueOrNull(NEW_ENERGY, NewEnergyIds.ITEM_SOC_MANAGER_TYPE))
```

(`NEW_ENERGY` is `VDEventCarInfo.MODULE_NEW_ENERGY`.) Range items are byte arrays: read them
with `getItemValues`, since a single-int read returns only the high byte.

## Climate switches

```kotlin
val hvac = VDEventCarInfo.MODULE_HVAC
val acOn = ClimateSwitch.AC.isOn(bus.getItemValueOrNull(hvac, ClimateSwitch.AC.item))
bus.sendItemValue(hvac, ClimateSwitch.AC.item, ClimateSwitch.AC.command(on = true))

bus.sendItemValue(hvac, FanSpec.ITEM_WRITE, 4)                    // blower level, FanSpec.MIN..MAX
bus.sendItemValue(hvac, CabinTempSpec.ITEM_WRITE, CabinTempSpec.toRaw(21))
```

Move the fan and the temperature one step per command, and never write the fan on
`FanSpec.ITEM_READ`: that item is the stock climate panel's own control, and the car raises
the panel when an app writes it.

The car may still raise its own climate panel in answer to a write. To dismiss it, watch
`ClimatePanelSpec.ITEM_DISPLAY_ACTIVE` for a short while and, when
`ClimatePanelSpec.isShowing(raw)`, write `ClimatePanelSpec.COMMAND_CLOSE` to it.

## Driver assist

Safety functions: the library adds no gate, so apply the stock UI's (see `AssistIds`) yourself,
and only on an explicit user action.

```kotlin
val module = AssistIds.MODULE
val ignition = AssistIds.ignitionOn(bus.getItemValueOrNull(VDEventCarInfo.MODULE_READONLY_INFO, AssistIds.ITEM_POWER_MODE))
val speed = bus.getItemValueOrNull(VDEventCarInfo.MODULE_READONLY_INFO, TelemetryIds.ITEM_CAR_SPEED)
val aebOn = AssistIds.isOn(AssistIds.ITEM_AEB, bus.getItemValueOrNull(module, AssistIds.ITEM_AEB))

if (ignition && speed != null && speed < AssistIds.AEB_MAX_SPEED_KMH && userConfirmedSwitchOff) {
    bus.sendItemValue(module, AssistIds.ITEM_AEB, AssistIds.command(on = false))
}

// Forward collision warning: one item, two values [switch, sensitivity].
val fcw = FcwLevel.of(bus.getItemValues(module, FcwLevel.ITEM))
bus.sendItemValues(module, FcwLevel.ITEM, FcwLevel.NEAR.command(current = fcw))
```

## VDBus events

```kotlin
val events = CarEventClient.create(applicationContext)
events.bindDomain("navi")

lifecycleScope.launch {
    events.connectionState("navi").collect { state ->
        if (state == ConnectionState.CONNECTED) {
            when (val v = events.getValue(589828)) {
                is EventValue.IntValue -> Log.i("navi", "speed=${v.value}")
                is EventValue.RawValue -> Log.i("navi", "payload=${v.payload}")
                is EventValue.Error -> Log.w("navi", v.message)
                else -> Unit
            }
        }
    }
}

events.subscribe(589828) { value -> /* every push */ }
events.setValue(someId, EventValue.IntValue(1))
events.dispatchRaw(someId, mapOf("value" to 1, "type" to 2))

override fun onDestroy() {
    events.unbindDomain("navi")
    super.onDestroy()
}
```

Look ids up by name with the catalog:

```kotlin
val catalog = CatalogRegistry.loadDefault()
val id = catalog.byName("PERF_VEHICLE_SPEED")?.id
val carlanEvents = catalog.domain("carlan")
```

Read a value or place an id with the vocabulary (see [Vocabulary](vocabulary.md)):

```kotlin
val vocabulary = EventVocabulary.loadDefault()
vocabulary.band("carlan", 721708)?.name          // "NAVIGATION_MESSAGE"
vocabulary.nameOf("media", "MediaType", 9)       // "FM"
vocabulary.payloadKeys("cabin")["MSG_TYPE"]      // "msgType"
```

Every `CarEventClient` call contains `RuntimeException` and `LinkageError` and returns an
`EventValue.Error` (or `null`, or nothing for `subscribe`), so you need no try/catch.

## Send a Parcelable bean

Structured events (media metadata, navigation data for the cluster) carry a vendor bean. Bind
the domain through a `ConnectionManager` and **skip the send while it is `FAILED`**:

```kotlin
val carLan = ConnectionManagers.default(context).forService(VDServiceDef.ServiceType.CAR_LAN)
VDBus.getDefault().init(context.applicationContext)
carLan.bind()

fun publish(title: String, artist: String) {
    if (carLan.state.value == ConnectionState.FAILED) return
    val info = VDMusicID3Info().apply {
        songName = title
        songArtist = artist
    }
    try {
        VDBus.getDefault().set(VDMusicID3Info.createEvent(VDEventCarLan.MUSIC_ID3_INFO, info))
    } catch (e: RuntimeException) {
        CarBusLog.error("media", "ID3 send failed", e)
    } catch (e: LinkageError) {
        CarBusLog.error("media", "ID3 send failed", e)
    }
}
```

Check the bean's setters in `vdbus-client` (`com.desaysv.ivi.vdb.event.id.carlan.bean`). For the
cluster's media card, `ClusterMedia` below already does this.

## The head unit's media sources

Bluetooth, USB, CarPlay, Android Auto and the built-in online apps have no Android
`MediaSession`; read them from the vendor media service:

```kotlin
val media: CarMedia = VdbusCarMedia.create(applicationContext)   // MockCarMedia() on an emulator
media.bind()                                                      // main thread, once

// on a background thread, polled
val state = media.read() ?: return               // null: nothing the car plays itself
Log.i("media", "${state.source} ${state.track?.title} ${state.status} ${state.positionMs}/${state.durationMs}")
media.send(state, CarMediaAction.NEXT)
```

Radio and DAB come back with no track and take no commands. Details in
[How it works](how-it-works.md#3-media-sources-carmedia).

## Instrument cluster

Put your own track on the cluster's media card (the car only fills it from its own sources):

```kotlin
val cluster = ClusterMedia.create(applicationContext)
cluster.bind()                                                    // main thread, once

val cover = ClusterMedia.encodeCover(bitmap)                      // off the main thread
cluster.showTrack(ClusterTrack(title = "Song", artist = "Artist", cover = cover))
cluster.showProgress(playing = true, positionMs = 30_000, durationMs = 200_000)
cluster.clear()                                                   // when playback stops
```

Each call returns `false` (and makes no vendor call) until `carlan` is `CONNECTED`. The car
overwrites the card whenever its own source or audio focus changes.

`ClusterNavigation` hands the cluster's navigation area to your app and back
(`toCluster()` / `toCenter()`). It only sends the signals; starting your activity on the
cluster's display is up to you.

## Run without a car

The mocks behave like a parked car:

```kotlin
val bus: CarBus = MockCarBus()                                // seeded gear P, 22 °C, speed 0
val jetour: CarBus = MockCarBus(CarPlatform.T1J)              // a Jetour, on its own items
val events = CarEventClient(MockCarEventTransport())          // every domain CONNECTED
val media: CarMedia = MockCarMedia()                          // a Bluetooth source with two tracks
```

`MockBus` answers an unset id with `abs(id) % 100` and echoes what you set. `MockCarBus`
translates command codes into the status codes the car reports, so read-back logic can be
tested.

In unit tests, `CarBus` is an interface: mock it with MockK or use `MockCarBus`. Set
`testOptions.unitTests.isReturnDefaultValues = true` if a test reaches `android.util.Log`.

## R8

Nothing to add: `vdbus-client` ships consumer rules that keep `com.desaysv.**`. If you merge
your own rules, do not add `allowoptimization` for those classes.

## The sample app

```bash
./gradlew :sample:assembleDebug                         # mocks, runs on any emulator
./gradlew :sample:assembleDebug -Pcarbus.platform=t1j   # mocks a Jetour
./gradlew :sample:assembleDebug -Pcarbus.mock=false     # for the head unit
```

It shows CAR_INFO telemetry, the platform's signals, the state of the `carlan` bind and the catalog
and vocabulary counts.
