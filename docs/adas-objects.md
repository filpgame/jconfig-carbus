# ADAS objects (experimental)

What the ADAS controller sees ahead (cars, trucks, pedestrians, cones, lane markings) is on the
head unit, but not where an app would look for it. This page says where it goes, what the
payload holds, and how `AdasObjects` tries to read it. **Nothing here is confirmed on a car yet.**

## Where the data goes

The `carlan` service (`com.desaysv.ivi.vds.carlan`) receives two lists from the ADAS
controller over SOME/IP, at most one of each per 200 ms:

- `AdasObjectInfo[]`: tracked objects;
- `AdasLaneInfo[]`: lane markings.

It converts each list to `VDAdasObjectInfo` / `VDAdasLaneInfo` beans, serialises the list with
Gson and forwards it to the QNX side (instrument cluster, AR-HUD) as a `VDCLCommonMessage`:

| | Objects | Lanes |
|---|---|---|
| Event | `CABIN_LAN_MSG_COMMON` (1114113, domain `cabin`) | same |
| How | `VDBus.set` | same |
| `msgType` | 4105 (`AR_HUD_TYPE_ANDROID2QNX`) | 4105 |
| `CabinLanMessageData_SubType` | 2 | 1 |
| `CabinLanMessageData_Content` | `{"ObjectList":[…]}` | `{"LaneList":[…]}` |

`carlan` never publishes `ADAS_DISPLAY_OBJECT_INFO` (721797) or `ADAS_DISPLAY_LANE_INFO`
(721798): the ids and the beans exist, but no code sends them. That is why subscribing to them
gets nothing.

`VDCLCommonMessage` is a `VDBundleParcelable`: it travels as plain bundle keys (`msgType`,
`CabinLanMessageData_SubType`, `CabinLanMessageData_Content`), so `CarEventClient.subscribeRaw`
and `getRawValue` can read it without the bean class.

## The payload

### Objects (`VDAdasObjectInfo`)

| Key | Filled from | Type | Meaning |
|---|---|---|---|
| `TV` | `Object_1_target_object_detected` | int | 1 = detected, 0 = not |
| `TVT` | `Object_1_Type` | int | object type, below |
| `TCL` | `Object_1_Location_Lane` | int | lane, below |
| `TLC` | `Object_1_Postion_X` | float | position X (probably lateral, m) |
| `THC` | `Object_1_Postion_Y` | float | position Y (probably ahead, m) |
| `TRLaV` | `Object_1_VEL_X` | float | relative lateral velocity |
| `TRLoV` | `Object_1_VEL_Y` | float | relative longitudinal velocity |
| `TTW` | `Object_1_WIDTH` | float | width |
| `TTH` | `Object_1_HEIGHT` | float | height |
| `TDD` | `Object_1_T0_T1` (cast to int) | int | unknown |

The axes are inferred from the names (`TRLaV` / `TRLoV` = lateral / longitudinal, filled from
`VEL_X` / `VEL_Y`). Confirm them with a car ahead at a known distance.

Type (`TVT`): 0 none, 1 car, 2 truck, 3 bus, 4 pedestrian, 5 motorbike or bicycle, 6 tricycle,
7 cone.

Lane (`TCL`): 0 none, 1 ego, 2 left, 3 right, 4 left close, 5 right close, 6 cut-in,
7 cut-out. These are the SOME/IP integer codes; the `AdasObjectLane` entries in
[values](values.md) are the string names of the same eight values.

### Lane markings (`VDAdasLaneInfo`)

| Key | Filled from | Type |
|---|---|---|
| `C0` | `Lane_1_Position_C0` | float |
| `C1` | `Lane_1_Heading_C1` | float |
| `C2` | `Lane_1_Curvature_C2` | float |
| `C3` | `Lane_1_Curvature_Rate_C3` | float |
| `LT` | `Lane_1_Type` | int |
| `LQ` | `Lane_1_Quality` | int |
| `LC` | `Lane_1_COLOR` | int |
| `LCPx` | `Lane_1_CLOSE_POINT_X` (cast to int) | int |
| `LFPx` | `Lane_1_FAR_POINT_X` (cast to int) | int |
| `LMW` | `Lane_1_Marking_Width` | float |
| `LP` | `Lane_1_Position` | int |
| `LDD` | `Lane_1_T0_T1` (cast to int) | int |

`C0`–`C3` look like the usual cubic lane model, `y = C0 + C1·x + C2·x² + C3·x³`.

## Reading it: `AdasObjects`

```kotlin
val adas = AdasObjects.create(context) // main thread
adas.bind()
// later, until it returns true (no vendor call is made before the domain connects):
adas.subscribe()

adas.objects.collect { objects -> /* List<AdasObject> */ }
adas.laneLines.collect { lines -> /* List<AdasLaneLine> */ }

// for a test drive: every cabin message, ADAS or not
adas.addRawListener { payload -> log(payload) }
```

`adas.poll()` tries the other route: a plain get of `CABIN_LAN_MSG_COMMON`, in case the
service keeps the last message but does not push it to subscribers.

It reads only; it never sets an event.

## Why it may not work

1. A `set` is a request to the service that owns the event (here `cabin`), not a broadcast.
   Whether that service hands the message to subscribers, or answers a get with it, is what a
   car has to show.
2. The messages only exist when the ADAS controller sends objects: a car with ACC, AEB or lane
   keeping, and possibly only trims with the AR-HUD. A car without ADAS sends none.
3. The `cabin` domain may refuse the bind for an ordinary app.

## What to report

On a car with ADAS, drive behind another car with ACC or lane keeping on, with a raw listener
logging every payload, and report:

- the car, year, trim and firmware (`adb shell getprop ro.build.display.id`);
- whether the `cabin` domain connected;
- `rawMessages` after a few minutes (0 = nothing reaches subscribers) and whether `poll()`
  returned anything;
- a few payloads with `msgType` 4105, and what was really ahead (distance, lane) at the time.
