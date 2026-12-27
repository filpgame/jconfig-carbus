# Platforms: T1EJ and T1J (Jetour)

Desay SV's G7PH head units speak one of two CAR_INFO families. They share the protocol, the
modules and many ids, but the same item can carry something else, or the same thing in another
encoding.

| Platform | Cars | Evidence |
|---|---|---|
| **T1EJ** | Jaecoo 7, Tiggo 8 and 9, Omoda and the other Chery models | read on cars; see [CAR_INFO items](carinfo-items.md) |
| **T1J** | Jetour S06 (T1J), T1H and T1N | **static**: from the firmware's own apps, never read on a car |

Everything in this page about the T1J has *static* confidence. If you have a Jetour, the
[checklist](#what-to-check-on-the-first-jetour) at the end is the most useful contribution you
can make.

## Which one is this car

The build's name decides: `CarBuild` looks for `T1J`, `T1H` or `T1N` in `Build.DISPLAY`, then in
`Build.PRODUCT`, in any case. Everything else is T1EJ, unknown builds included.

| `Build.DISPLAY` | Platform | Model |
|---|---|---|
| `G7PH_JETOUR_T1J_PHEV_INT_SOP2_03_19741_251112_T` | T1J | T1J (S06) |
| `G7PH_018T_T1H_PHEV_INT_SOP2_03_24959_260329_R` | T1J | T1H |
| `G7PH_JETOUR_T1N_FL5_SOP_03_17696_250909_R` | T1J | T1N |
| `G7PH_CHERY_T1EJ_INT_VS_SOP6_03_24851_260326_R` | T1EJ | — |
| `G7PH_CHERY_T18T28_INT_AD_SOP8_03_28858_260625_R` | T1EJ | — |

```kotlin
CarBuild.current().platform        // T1EJ or T1J
```

Let the driver correct it in your settings: `CarProfile.of(platform, CarBuild.current())`.

## Reading and writing through a `CarProfile`

`CarProfile` holds everything the platform decides: the items to read, the encodings and the
commands. Code written against it works on both.

```kotlin
val profile = CarProfile.current()
val bus: CarBus = GuardedCarBus(CarInfoProxy)

val soc = profile.signals.displaySocPercent.read(bus)
val state = profile.signals.powerState.read(bus)

val temp = profile.cabinTemp
bus.sendItemValue(temp.module, temp.writeItem, temp.toRaw(22))

profile.climateSwitch(ClimateSwitch.AC).send(bus, on = true)
```

- **`signals`** is a `CarSignalSet`. `gaugeSpeedKmh`, `regenPowerKw`, `battery12vVolts` and
  `driveForm` are `null` on the T1J, which has no item for them. `CarSignals.observe` takes a
  `null` signal and emits one `null`. On a T1J the set is a `T1jSignals`, with more: the odometer,
  the tyre temperatures, the trip computer and the charging figures.
- **`CarSignals`** is the T1EJ's set whatever the car. So are the item constants and `*Spec`
  decoders of the `carinfo` package.
- **`TelemetryController(bus).read()`** follows the car by itself.
- **`GuardedCarBus`** is optional and drops what a T1J is not known to take. It is described in
  [Safety and pitfalls](safety-and-pitfalls.md#a-jetour-reuses-the-t1ejs-numbers).

Two controls have a different shape on each platform, so they are sealed types:

```kotlin
when (val seats = profile.seatClimate) {
    is SeatClimateEncoding.Separate ->                       // T1EJ: an item for heat, one for ventilation
        bus.sendItemValue(seats.module, seats.leftHeat, 2)
    is SeatClimateEncoding.Combined ->                       // T1J: one item per seat
        bus.sendItemValue(seats.module, seats.leftItem, seats.code(SeatClimateMode.HEAT, 2))
}

when (val regen = profile.phev.regeneration) {
    is RegenerationEncoding.Levels ->                        // T1EJ: write the level
        bus.sendItemValue(profile.phev.module, regen.item, regen.command(RegenLevel.HIGH))
    is RegenerationEncoding.Steps -> {                       // T1J: one level per command
        val current = regen.level(bus.getItemValueOrNull(profile.phev.module, regen.item))
        val step = current?.let { regen.stepTowards(RegenLevel.HIGH, it) }
        if (step != null) bus.sendItemValue(profile.phev.module, regen.item, step)
    }
}
```

## Speed on a Jetour

No CAR_INFO speed is known on the T1J. The `navi` VDBus service publishes it on both platforms, as
event 589828: a number under the payload key `value`, in km/h.

```kotlin
val events = CarEventClient.create(applicationContext)
events.bindDomain("navi")
events.subscribe(589828) { value -> /* km/h */ }
```

As on any domain, make no direct vendor call on it while its state is `FAILED`
([why](safety-and-pitfalls.md#a-refused-bind-kills-your-process)).

## T1J signals

All decoded by `T1jSpecs` and ready to read in `T1jSignals`. Multi-byte values are big-endian.

| Signal | Item | Encoding |
|---|---|---|
| Power | `READONLY_INFO` 14 | 2 or 3 = on, 1 = accessory |
| Ready to drive | `READONLY_INFO` 154, 133, 174 | any of them 1 |
| Gear, engine state, brake pedal, engine rpm | `READONLY_INFO` 26, 74, 80, 62 | as on the T1EJ |
| Drive mode, energy flow, battery health, charging cable | `NEW_ENERGY` 4, 8, 25, 26 | as on the T1EJ |
| Charge | `NEW_ENERGY` 10 | 2 bytes, hundredths of a percent, rounded up. The T1EJ has a plain percentage here |
| Electric range | `READONLY_INFO` 152 | 2 bytes, km × a factor; above 1022 = no value |
| Range type | `NEW_ENERGY` 81 | 1 = the electric range needs no factor |
| Fuel range | `READONLY_INFO` 153 | 2 bytes, km |
| Fuel level | `READONLY_INFO` 68 | 2 bytes; tenths of a percent is **assumed** from the T1EJ. 0 is treated as no reading |
| Odometer | `READONLY_INFO` 71 | 4 bytes, km; a first byte above 0 = no value |
| Tyre pressure | `READONLY_INFO` 118 | 4 bytes (FL, FR, RL, RR) × 0.0275 bar; above 3.5 = no value |
| Tyre temperature | `READONLY_INFO` 117 | 4 bytes − 60 °C |
| Outside temperature | `HVAC` 19 | raw / 2 − 40 °C (the T1EJ's is − 55) |
| Trip distance | `READONLY_INFO` 158 | 4 bytes, tenths of a km, up to 10 000 km |
| Average energy | `READONLY_INFO` 160 | 2 bytes, tenths − 100, kWh/100 km |
| Average fuel | `READONLY_INFO` 161 | 2 bytes, tenths, L/100 km |
| Combined average | `READONLY_INFO` 166 | 2 bytes, tenths − 25; above 50 = no value |
| AC charging state | `READONLY_INFO` 146 | 0 waiting, 1 heating, 2 cooling, 3 charging, 4 done, 5 error |
| Charging voltage, current | `READONLY_INFO` 149, 150 | 2 bytes × 0.05 V; 2 bytes × 0.05 − 1600 A |
| Trip charts | `CAR_COMPUTER` 2, 3, 4 | 200 bytes: 100 samples of 2 bytes, in tenths |

The electric range factor is 1 for an international T1J or T1H plug-in hybrid (`_PHEV_` and `_INT_`
in the build's name), 1.374 for any other T1H plug-in hybrid and 1.26 for the rest.

**Not on the T1J**: the speedometer (119), the power into the battery (108), the 12 V battery (110),
the total range (120), the electric and hybrid km (`NEW_ENERGY` 54, 50), the drive form
(`CAR_SETTING` 177) and any cumulative counter of litres or kWh. `ReadOnlyCounters` works for the
odometer only.

## T1J commands

| Control | Item | Write | Reads |
|---|---|---|---|
| Climate power | `HVAC` 18 | 1 on, 2 off | **0 = on** |
| A/C, AUTO, SYNC | `HVAC` 1, 4, 91 | **2 on, 1 off** | 1 = on |
| Recirculation | `HVAC` 8 | 1 on, 2 off | 1 = on |
| Rear defrost | `HVAC` 80 | 2 on, 1 off | 1 = on |
| Air direction | `HVAC` 6 | 0..3; 4 = front defrost | same |
| Cabin temperature, driver and passenger | `HVAC` 10, 13 | °C × 2, 16..30 °C | same item |
| Fan | `HVAC` 12 | 0..7 | same item |
| Front seats, left and right | `CAR_SETTING` 200, 211 | 1 off, 2..4 heat, 5..7 ventilation | same |
| Rear seats, left and right | `CAR_SETTING` 237, 238 | 1 off, 2..4 heat | same |
| Steering wheel heating | `CAR_SETTING` 160 | 1 on, 2 off | 1 = on |
| Mirrors | `CAR_SETTING` 62 | 1 fold, 2 unfold | same |
| Seat memory recall, driver and passenger | `CAR_SETTING` 201, 218 | the slot alone, 1..10. **The seat moves** | — |
| Seat adjustment enabled | `CAR_SETTING` 52 | never written | 1 = enabled |
| Sunroof | `VR` 123 | 11 open, 1 close, 12 tilt | `CAR_SETTING` 6: 1 = closed |
| Sunshade | `VR` 124 | 11 open, 1 close; **6 leaves it half open** | `CAR_SETTING` 10: 1 closed, 6 half, 11 open |
| HUD | `HUD` 0 | 1 on, 2 off | 1 = on |
| HUD navigation | `HUD` 11 | 2 on, 1 off | 2 = on |
| Battery mode | `NEW_ENERGY` 11 | 1 initial, 2 smart, 4 forced | 0, 1, 3; 2 = automatic |
| Forced-mode target | `NEW_ENERGY` 0 | 1..6 for 20..70 % | 0..5 |
| Keep the forced mode | `NEW_ENERGY` 38 | 1 on, 2 off | 1 = on |
| Hybrid mode | `NEW_ENERGY` 70 | 1 EV, 2 HEV, 3 EV Max | same |
| Regeneration | `NEW_ENERGY` 71 | 1 one level stronger, 2 one weaker | 0 high, 1 medium, 2 low |

The drive mode, auto hold and the driver-assist switches 37, 56, 107, 108, 110, 111, 112, 113, 152
and 195 take the same commands as on the T1EJ. So does the parking brake (`NEW_ENERGY` 85) in this
library, but no T1J app writes it: only its name matches. Item 36, the collision warning's
sensitivity, has no T1J evidence and `GuardedCarBus` refuses it.

## Same number, another meaning

What an app written for the T1EJ would hit on a Jetour:

| Item | On the T1EJ | On the T1J |
|---|---|---|
| `READONLY_INFO` 119 | speedometer | differential lock |
| `READONLY_INFO` 140 | tyre pressures | a battery cell |
| `READONLY_INFO` 24 | fuel used, in litres | CO sensor |
| `CAR_SETTING` 201 | speed limit warning | **driver's seat memory: the seat moves** |
| `CAR_SETTING` 203, 204 | an unlock state, mirror fold | **driver's seat motors** |
| `CAR_SETTING` 200 | a companion of another setting | left front seat heating and ventilation |
| `CAR_SETTING` 191 | child presence detection | rear doors' child lock |
| `CAR_SETTING` 177 | drive form | drive mode memory |
| `HVAC` 90, 91 | rapid cool, rapid heat | A/C max, SYNC |

## Run without a car

```kotlin
val bus: CarBus = MockCarBus(CarPlatform.T1J)      // a parked Jetour plug-in hybrid
val profile = CarProfile.of(CarPlatform.T1J)
```

`./gradlew :sample:assembleDebug -Pcarbus.platform=t1j` builds the sample on it.

## What to check on the first Jetour

Parked, in this order. The first four only read.

1. `NEW_ENERGY` 10 against the cluster's charge, and `READONLY_INFO` 152 against its electric range.
2. `READONLY_INFO` 14 with the car off, in accessory and ready, with 154, 133 and 174.
3. `HVAC` 10 and 19 against the climate panel's temperatures.
4. `READONLY_INFO` 118, 68, 153 and 71 against the cluster: tyres, fuel level, fuel range, odometer.
5. Whether event 589828 fires while driving, with someone else at the wheel.
6. The climate commands, then the front seats' codes, reading each item back.
7. Last, with nobody in the seat: the seat memory, the sunroof and the sunshade.

Report what you find as [Contributing](../CONTRIBUTING.md) describes, with the full
`Build.DISPLAY`.
