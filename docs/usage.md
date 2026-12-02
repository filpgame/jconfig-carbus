# Usage

All snippets are Kotlin. Read [Safety and pitfalls](safety-and-pitfalls.md) before writing to
a car.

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

Check the bean's setters in `vdbus-client` (`com.desaysv.ivi.vdb.event.id.carlan.bean`).

## Run without a car

The mocks behave like a parked car:

```kotlin
val bus: CarBus = MockCarBus()                                // seeded gear P, 22 °C, speed 0
val events = CarEventClient(MockCarEventTransport())          // every domain CONNECTED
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
./gradlew :sample:assembleDebug -Pcarbus.mock=false     # for the head unit
```

It shows CAR_INFO telemetry, the state of the `carlan` bind and the catalog counts.
