# CAR_INFO items

**These tables are the T1EJ's**: Jaecoo, Tiggo and Omoda. A Jetour (T1J) reuses several of these
numbers for something else, and its tables are in [Platforms](platforms.md).

Every value below is read with `CarBus.getItemValue(module, id)` (or `getItemValues` for
arrays) and written with `sendItemValue(module, id, value)`. Module numbers are in
`VDEventCarInfo`; vendor constant names are in `com.desaysv.ivi.extra.project.carinfo.*ID`.

**Confidence**

- **confirmed** — read or written on a real car and checked against the car's own display.
- **inferred** — the id is confirmed, the meaning of some values is not.
- **static** — from the firmware's own code (the vendor service and settings app), not yet
  seen on a car.
- **unverified** — taken from the vendor constant name alone.

Unless noted, "confirmed" means a Jaecoo 7 PHEV (G7PH T1EJ, SOP6 firmware). A wrong id reads
`0`: confirm an id on your car before you trust it ([Contributing](../CONTRIBUTING.md)).

**Multi-byte items.** Each element of a `VALUE` array is one byte, and `getItemValue` keeps only
the first: read these with `getItemValues` and their decoder (`*Spec`), or through the
ready-made `CarSignals`. A decoder not marked confirmed is inferred; the probe confirmed the
ones marked so on 2026-11-20 and 2026-11-21, with the car's arrays pinned in their tests.

## Modules

| Constant | Value |
|---|---:|
| `MODULE_CAR_SETTING` | 327681 |
| `MODULE_NEW_ENERGY` | 327682 |
| `MODULE_HUD` | 327683 |
| `MODULE_READONLY_INFO` | 327684 |
| `MODULE_EXTERNAL_AMPLIFIER` | 327685 |
| `MODULE_CLUSTER` | 327686 |
| `MODULE_DOANOSE` | 327687 |
| `MODULE_AVM` | 327688 |
| `MODULE_RADAR` | 327689 |
| `MODULE_HVAC` | 327690 |
| `MODULE_RVC` | 327691 |
| `MODULE_AUTO_PARKING` | 327692 |
| `MODULE_MALFUNTION` | 327693 |
| `MODULE_OTA` | 327694 |
| `MODULE_ACCOUNT` | 327695 |
| `MODULE_VR` | 327696 |
| `MODULE_METER_MALFUNCTION` | 327697 |
| `MODULE_QUERY` | 327698 |
| `MODULE_AMBIENT_LIGHT` | 327699 |
| `MODULE_DVR` | 327700 |
| `MODULE_CAR_COMPUTER` | 327701 |

`CAR_COMPUTER`, `CLUSTER` and `QUERY` returned only zeros for ids 0..255 on the test car.

## Driving state — `READONLY_INFO` (327684)

| Id | Constant | Value | Confidence |
|---:|---|---|---|
| 0 | `ID_CAR_SPEED` | km/h; 0 at rest | confirmed |
| 13 | `ID_CAR_POWER_MODE` | 1 = off (head unit and cluster on), 2 = ACC, 4 = READY (`PowerStateSpec`) | confirmed |
| 26 | `ID_GEARBOX_STATE` | 1 = P, 2 = R, 3 = N, 4 = D (`Gear`) | confirmed |
| 62 | `ID_ENGINE_RPM` | one byte × 10 that wraps at 2560 (`EngineRpmSpec`); changes only every ~5 s | inferred |
| 68 | `ID_FUEL_PERCENT` | 2 bytes, tenths of a percent (`FuelLevelSpec`, `RangeCodec.fuelPercent`) | confirmed |
| 72 | `ID_ENDURANCE_KM` | fuel range, 2 bytes big-endian km (`FuelRangeSpec`, `RangeCodec.fuelRangeKm`); `[240, 0]` (`0xF000`) or 0 = no value. A single-int read returns only the high byte. The firmware's total range is this plus `NEW_ENERGY` 42 | confirmed |
| 93, 94 | `ID_ICMT_DISTANCE`, `ID_ICMT_DAY` | next service, km and days (`ServiceDueSpec`) | confirmed |
| 110 | `ID_IBS_VOLTAGE` | 12 V battery, `(high × 256 + low) / 1024 + 3` V (`Battery12vSpec`) | confirmed |
| 119 | `ID_SPEED_GAUGE_DISPLAY` | the speedometer, 2 bytes big-endian km/h (`GaugeSpeedSpec`), ~4 % above the counters | inferred |
| 120 | `ID_TOTAL_RANGE` | total range, same 2-byte format as 72; always `[0, 0]` on the J7 PHEV (`TotalRangeSpec`) | not usable |
| 140 | tyres | four pressures, 1.373 kPa a count (`TyrePressureSpec`) | inferred |
| 74 | `ID_ENGINE_STATE` | 1 = engine running | unverified |
| 75 | `ID_HANDBRAKE_STATE` | 1 = applied | confirmed |
| 80 | `ID_BRAKE_PEDAL` | brake pedal pressed | unverified |

### Trip and lifetime counters

Arrays, read with `getItemValues`; decode with `ReadOnlyCounters`.

| Id | Constant | Format | Confidence |
|---:|---|---|---|
| 71 | `ID_GRAND_TOTAL_KM` | 4 bytes big-endian, km | static |
| 24 | `ID_SUM_FUEL` | 4 bytes big-endian × 0.1 L | static |
| 25 | `ID_SUM_PLG_CHRG_EGY` | 4 bytes big-endian × 0.1 kWh, **external charging**, not driving | static |
| 40 | `ID_GRAND_TOTAL_KM_AFTER_CLEAR` | 4 bytes big-endian × 0.1 km | static |
| 49 | `ID_GRAND_TOTAL_KM_AFTER_RUNNING` | 4 bytes big-endian × 0.1 km | static |
| 81 | `ID_AVERAGE_POWER_CONSUMPTION_AFTER_CLEAR` | bytes 0-1 magnitude × 0.1 kWh/100 km, byte 3 sign | static |
| 82 | `ID_AVERAGE_POWER_CONSUMPTION_AFTER_RUNNING` | same | static |

`0xFFFFFFFF` (counters) and `0xFFFF` (consumption) mean unavailable. Ids 38, 39 and 54 are
fuel-equivalent averages, 52 is an older variant and 70 (instantaneous) read 255 at rest; none
of them is an electric consumption.

## Battery and hybrid — `NEW_ENERGY` (327682)

| Id | Constant | Value | Confidence |
|---:|---|---|---|
| 4 | `ID_DRIVE_MODE` | 0 = Eco, 1 = Normal, 2 = Sport (read and write) | confirmed |
| 8 | `ID_ENERGY_FLOW` | energy-flow mode 0..20 (`EnergyFlowModeSpec`, `CarSignals.energyFlowMode`); `EnergyFlowSpec` reads it with the drive form (177) into the native animation's scene, the battery's direction and the engine's class. 2WD: 1 standing, 2 electric, 13 regeneration, engine on in 4, 5, 8, 11 and 12, read on a J7 SHS; 10, 15, 16 and every 4WD mode never read | confirmed |
| 9 | `ID_HCU_POWER_MODE` | EV = 1, HEV = 2 (read and write). `EnergyFlowIds` reads the same id as the display speed for the power-flow animation; which meaning applies on your car is open | unverified |
| 10 | `ID_BMSH_SOC_REMANING` | driver-facing SoC % (matches the cluster) | confirmed |
| 25 | `ID_BATTERY_HEALTH` | % | confirmed |
| 26 | `ID_OBC_CC_CONNECT` | charging cable: 0 unplugged, 1 plugged in (`ChargePlugSpec`) | confirmed |
| 37 | `ID_ENERGY_RECYCLE_LEVEL` | regeneration Low / Medium / High: write 1 / 2 / 3; reads 0 = high, 1 = medium, 2 (or any other value) = low; 255 = unavailable, keep the last value. The stock settings writes it without any gear or speed check | static |
| 42 | `ID_DISPLAY_MILEAGE` | electric range, 2 bytes big-endian km (`EvRangeSpec`, `RangeCodec.electricRangeKm`); 1023 = unavailable, values above 1023 are clamped | confirmed |
| 44 | `ID_DISPLAY_SOC` | the SoC the cluster shows, 2 bytes big-endian in hundredths (`DisplaySocSpec`): `[4, 68]` = 10.92 % with the cluster at 11 %. The scalar is only the high byte | confirmed |
| 50, 54 | `ID_HEV_MILEAGE`, `ID_EV_MILEAGE` | hybrid and electric km, every byte big-endian (`HevMileageSpec`, `EvMileageSpec`) | confirmed |
| 55 | `ID_SOC_MANAGER_TYPE` | battery mode Initial / Smart / Forced: write 1 / 2 / 4; reads 0 or 255 = Initial, 1 = Smart, 3 = Forced (2 is ignored) | static |
| 61 | `ID_VCU_CHARGING_STOP_SOC` | charge limit % | inferred |
| 64 | `ID_VCU_EGY_REGEN_LEVEL` | subscribed by the stock settings but never displayed; use 37 | static |
| 85 | `ID_IHU_EPBSWTSTS` | EPB: write 2 = apply, 1 = release; reads 0 released, 1 applied, 2 releasing, 3 applying, 4 unknown, 5 error-applied | static |
| 92 | `ID_SETSOCSTEP1` | battery-hold target %, 30..80, raw value; only meaningful in Forced (55 = 3). The stock slider writes on every step | static |
| 108 | none | power into the traction battery from any source, tenths of a kW (`RegenPowerSpec`); 0 while the battery gives power | confirmed |

## Climate — `HVAC` (327690)

| Id | Constant | Value | Confidence |
|---:|---|---|---|
| 10 | `ID_AC_TEMPERATURE_DRIVER` | read: raw + 15 = °C (`CabinTempSpec`); raw 0 = LO | confirmed (3 points) |
| 76 | `ID_AC_DRIVER_SET_TEMPERATURE` | write: °C − 15; range 16..30 °C | read offset confirmed, write unverified |
| 13 | `ID_AC_TEMPERATURE_COPILOT` | passenger temperature read: raw + 15 = °C, as item 10 | inferred (the stock climate bar reads it with the driver's offset) |
| 78 | `ID_AC_PASSENGER_SET_TEMPERATURE` | passenger write: °C − 15; used by the stock climate bar while the zones are split | inferred |
| 12 | `ID_AC_BLOW_SPEED_LEVEL` | blower level 1..10 (read). The stock climate panel's own control: a write here sets the level but makes the car raise that panel | read inferred; panel on write seen on the car |
| 77 | `ID_AC_SET_BLOW_LEVEL` | blower level 1..10 (write, `FanSpec`), one level per command | inferred; quiet single-step write not yet checked on the car |
| 18 | `ID_AC_WORKING` | write 1 = on, 2 = off; reads 1 = on, 0 or 2 = off | inferred |
| 8 | `ID_AC_CIRCULATION_MODE` | write 1 = recirculate, 2 = fresh; reads 0 = recirculate | inferred |
| 19 | `ID_AC_TEMPERATURE_CELSIUS_OUTSIDE` | raw = (°C + 55) × 2 (`OutsideTempSpec`): raw 157 with the cluster at 23.5 °C | confirmed |
| 90 | `ID_AC_CLM_SUP_COOL` | rapid cool (also used for fast seat ventilation), write 1 | unverified |
| 91 | `ID_AC_CLM_SUP_HEAT` | rapid heat (also used for fast seat heating), write 1 | unverified |

Compare the outside temperature only after decoding it: comparing the raw value with a
Celsius threshold makes every realistic temperature pass a minimum and fail a maximum.

## Settings — `CAR_SETTING` (327681)

Toggles: write 1 = on, 2 = off unless noted.

| Id | Constant | Value | Confidence |
|---:|---|---|---|
| 6 | `ID_CAR_SPF_POSI` | sunroof position; 1 = closed, 255 = no sunroof | inferred |
| 10 | `ID_CAR_SUNSHADE` | sunshade; 1 = closed, 255 = unavailable | inferred |
| 37 | `ID_CAR_AEB` | automatic emergency braking; reads 1 = on | static (read) |
| 52 | `ID_CAR_SELECT_SEAT_MIRROR_POSI` | recall memory slot n: `sendItemValues([n, n])`, n = 1..3 | unverified |
| 56 | `ID_CAR_LDW` | lane departure warning | unverified |
| 57 | `ID_CAR_LOCK_ID` | physical key in use, 1..4 (read) | unverified |
| 93 / 94 | `ID_CAR_DRIVER_SEAT_VENTILATION` / `COPILOT` | level, 0 = off (swapped on right-hand drive) | unverified |
| 95 / 96 | `ID_CAR_DRIVER_SEAT_HEAT` / `COPILOT` | level, 0 = off (swapped on right-hand drive) | unverified |
| 107 | `ID_CAR_FCM_EMERGENCY_KEEY` | emergency lane keeping; reads 1 = on | static (read) |
| 108 | `ID_CAR_FCM_INHIBIT` | ADAS inhibit | unverified |
| 110 | `ID_CAR_FCM_FRM_DAI_ON_OF` | driver attention | unverified |
| 111 | `ID_CAR_FCM_IES_ON_OFF` | intelligent evasive steering | unverified |
| 112 | `ID_CAR_FCM_TJAICA_TEXT_INFO` | traffic jam assist | unverified |
| 113 | `ID_CAR_RLCR_RCTB_STATE` | rear cross-traffic brake | unverified |
| 152 | `ID_CAR_ISS` | start-stop: 1 = on, **0** = off | unverified |
| 153 | `ID_CAR_AUTO_HOLD` | write 1 = on, 2 = off; reads 1 or 2 = on, 0 = off | static |
| 160 | `ID_CAR_STEER_WHEEL_HEAT` | steering wheel heating | unverified |
| 168 | `ID_CAR_WINDOW_PROHIBIT` | window lock; write 1 toggles | unverified |
| 177 | — | drive form: {0,1,5,7} = 2WD, {2,3,4,6} = 4WD (`DriveFormSpec`, `CarSignals.driveForm`) | confirmed |
| 191 | `ID_CAR_CIR_ENA_STS` | — | unverified |
| 195 | `ID_CAR_OPPOSITION_SWITCH` | — | unverified |
| 201 | `ID_CAR_SPD_LIMIT_WARN_SET` | speed limit warning: `sendItemValues([1, 1])` on, `[2, 2]` off; a single-value write is ignored | unverified |

## Sunroof and sunshade — `VR` (327696)

These are the voice-command targets, which accept direct open/close commands.

| Id | Item | Commands | Confidence |
|---:|---|---|---|
| 123 | sunroof | 11 = open, 1 = close | confirmed |
| 124 | sunshade | 5 = open, 6 = close | inferred |
| 131 | sunshade position | 11 = open, 1 = close (fallback when 124 is unavailable) | unverified |

## Head-up display — `HUD` (327683)

| Id | Item | Value | Confidence |
|---:|---|---|---|
| 0 | display | read 1 = on; write 2 = on, 1 = off | unverified |
| 11 | navigation | — | unverified |
| 200 | interconnect | — | unverified |

## Vehicle configuration — `DOANOSE` (327687)

The end-of-line (EOL) configuration is a set of byte arrays read with `getItemValues` from
ids 100, 101, 102, 130, 131, 134 and 136. Bit fields inside them describe the equipment:
sunroof, seat heating and ventilation, HUD, AWD, drivetrain (2 = EV, 3 = HEV), right-hand
drive and more. The vendor's `com.desaysv.ivi.extra.project.carconfig` constants name the
fields.
