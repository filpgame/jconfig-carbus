# How it works

The Desay SV head unit runs Android 11 with a set of vendor system services (`com.desaysv.ivi.vds.*`)
that sit between Android apps and the car's networks (CAN, the cluster, the cabin LAN). The
vendor's own apps reach them through a client library that each of them bundles. This library
ships a copy of that client (`vdbus-client`) and a Kotlin layer over it (`carbus`). An app must
ship both: on the Jaecoo 7 firmware there is no copy of the client on the device that an app
can load (see [Safety and pitfalls](safety-and-pitfalls.md#ship-the-vendor-client-with-your-app)).

There are two protocols, both carried by the same binder client, plus a small reader for the
head unit's media sources built on the first.

```
 your app
   │
   ├── CarEventClient ─┐                      CarInfoProxy facade ─┐
   │   (VDBus events)  │                      (module + item)      │
   │                   ▼                                           ▼
   │        com.desaysv.ivi.vdb.client.VDBus  ◄──────── vendor CarInfoProxy
   │                   │  binder: com.desaysv.ivi.vdb.IVDBus
   ▼                   ▼
 vendor services:  vds.carlan   vds.navi   vds.bt   vds.carinfo   …
                        │                               │
                    cabin LAN / cluster             vehicle CAN
```

## 1. VDBus events

### Events, ids and domains

Every message is a `VDEvent`: an `int` id and a `Bundle` payload (plus a thread hint and a
timestamp). The id encodes its **domain** in the high 16 bits: `id >> 16` is the
`ServiceType` value of the service that owns it.

| Domain | `ServiceType` | Value | Example id | Example |
|---|---|---:|---:|---|
| vehicle | `VEHICLE_HAL` | 0 | 519 | `PERF_VEHICLE_SPEED` |
| bt | `BT` | 4 | 262145 | — |
| carinfo | `CAR_INFO` | 5 | 327684 | `MODULE_READONLY_INFO` |
| navi | `NAVI` | 9 | 589828 | navigation speed |
| carlan | `CAR_LAN` | 11 | 721397 | `MUSIC_ID3_INFO` |
| cabin | `CABIN_LAN` | 17 | 1114113 | — |

The full list is in [VDBus events](vdbus-events.md). The constants live in
`com.desaysv.ivi.vdb.event.id.<domain>.VDEvent*` (`vdbus-client`). Each event class also marks
where every functional group of its domain starts and stops, so an id the catalog does not name
still falls in a named band ([Id bands](id-bands.md)).

### Binding a domain

Before any call on a domain's ids, its service must be bound:
`VDBus.getDefault().bindService(ServiceType.CAR_LAN)`. The client resolves the service either
from `ServiceManager` (system services) or by starting the vendor package's service with an
action such as `action.desaysv.ivi.vds.carlan.SERVICE`, and reports the result to every
registered `VDBindListener` (`onVDConnected` / `onVDDisconnected`).

`ConnectionManager` wraps this:

- **States**: `DISCONNECTED → CONNECTING → CONNECTED`, or `FAILED`.
- **Leases**: one process-wide `ConnectionManagers.default(context)` counts owners per
  domain, so two parts of your app binding `carlan` share one vendor bind and the last
  `unbind()` releases it.
- **Pre-flight**: before touching VDBus it asks `PackageManager` whether the domain's
  service is exported to your uid. If not, the state goes straight to `FAILED`
  (see [Safety and pitfalls](safety-and-pitfalls.md#a-refused-bind-kills-your-process)).
- **Listener order**: the listener is registered *before* `bindService`, because a system
  service can report `onVDConnected` synchronously inside the call.

### Get, set, subscribe

| Call | Meaning |
|---|---|
| `getOnce(VDEvent(id))` | Synchronous read; returns the service's last `VDEvent` for that id, or `null`. |
| `get(id, timeout, VDGetListener)` | Asynchronous read. |
| `set(VDEvent(id, payload))` | Write or command. |
| `subscribe(VDEvent(id), IVDBusNotify.Stub)` then `subscribeCommit()` | Push notifications for that id. |

`subscribeCommit()` sends the batch to the service; nothing arrives until it is called.
There is no unsubscribe in this library.

### Payloads

The payload is a `Bundle`. Common keys are in `VDKey`: `value`, `status`, `data`, `type`,
`action`, `enable`, `info`. Scalar events usually carry `value` or `status`. What a number in a
payload stands for, and a domain's own keys, are in its `VDValue*` class: see
[Vocabulary](vocabulary.md).

`CarEventClient` turns a payload into an `EventValue`: it reads `value`, then `status`, then
the first scalar entry, and gives `IntValue`, `BoolValue` or `StringValue`. Any other shape is
`RawValue` (the whole map, read-only). There is no `Long` or `Float` variant: those show as
`RawValue`. A contained failure is `EventValue.Error`.

**Structured payloads** travel as a `Parcelable` under `data`, for example
`VDMusicID3Info.createEvent(id, bean)` on `carlan`. The receiving service unmarshals the bean
**by its class name**, so the beans keep their `com.desaysv.*` names and field order; R8 must
not rename or optimise them (the consumer rules in `vdbus-client` keep them).

## 2. CAR_INFO items (`CarInfoProxy`)

Most vehicle values are not separate events but **items** inside a CAR_INFO **module**:

| Module | Value | What is in it |
|---|---:|---|
| `MODULE_CAR_SETTING` | 327681 | Settings: ADAS, seats, mirrors, locks, lights |
| `MODULE_NEW_ENERGY` | 327682 | Battery, drive mode, hybrid strategy, EPB |
| `MODULE_HUD` | 327683 | Head-up display |
| `MODULE_READONLY_INFO` | 327684 | Speed, gear, power mode, odometer, trip counters |
| `MODULE_DOANOSE` | 327687 | End-of-line (EOL) vehicle configuration bytes |
| `MODULE_HVAC` | 327690 | Climate |
| `MODULE_VR` | 327696 | Voice-command targets (sunroof, sunshade) |

All modules are in `VDEventCarInfo`; items are in the vendor's `HvacID`, `NewEnergyID`,
`ReadOnlyID`, `CarSettingID`, `HUDID`… classes and in [CAR_INFO items](carinfo-items.md).

On the wire an item call is an ordinary VDBus event whose id is the **module** and whose
payload names the **item**:

```
read:  VDBus.getOnce(VDEvent(module, { "CMD_ID": id }))            → payload "VALUE": int[]
write: VDBus.set    (VDEvent(module, { "CMD_ID": id, "VALUE": int[] }))
```

A bare `getOnce(VDEvent(module))` without `CMD_ID` returns `{}`. Most items are one int
(`VALUE[0]`); counters and configuration bytes are arrays (`getItemValues`).

### Why this path

The VDBus `vehicle` domain is blocked by SELinux for `untrusted_app` (every third-party app),
and subscribing to `carinfo/MODULE_*` ids raises NPEs in the service. CAR_INFO reached through
the vendor proxy works from an ordinary app, so it is the path for climate, battery, gear,
speed and settings.

### The facade

`app.jconfig.carbus.carinfo.CarInfoProxy` implements the `CarBus` interface by reflection over
the vendor `com.desaysv.ivi.extra.project.carinfo.proxy.CarInfoProxy` singleton:

- `init(context)` binds CAR_INFO. **Call it on the main thread**: the connect callback is
  delivered through a main-looper handler, and an init from another thread leaves the proxy
  disconnected forever (every read returns 0).
- `registerServiceConnectListener {}` fires on each (re)connect; read after it.
- `getItemValueOrNull(module, id)` reads `VALUE[0]` directly, so a failed read is `null`
  rather than the vendor getter's synthetic 0.
- `sendItemValue` / `sendItemValues` write.
- There is **no subscribe** on this path: poll.
- A missing vendor class (off the car) latches the facade to "unavailable" and every call
  returns a safe default. A failing individual call is logged and only that call returns
  its default.

### Command codes are not status codes

Many items take one set of codes when written and report another when read back. For
example the air recirculation item is written `1` (on) / `2` (off) but reads `0` when on.
The [item table](carinfo-items.md) lists both where known. Always read back after a write and
compare against the *status* code.

## 3. Media sources (`CarMedia`)

The head unit's own sources (Bluetooth audio, USB, CarPlay, Android Auto, the built-in online
apps, radio) are published by the vendor media service on the `media` domain. They never have
an Android `MediaSession`, so a session listener sees nothing while one of them plays. A
third-party player installed on the head unit is the opposite: it has a session, and the media
service only reports an "unsupported source" for it. An app that wants "what is playing" needs
both feeds.

`app.jconfig.carbus.media.VdbusCarMedia.create(context)` wraps the service:

- `bind()` binds the domain (main thread, once). `connected` says whether it is up.
- `read()` returns the current source, its track (title, artist, album, cover as a URL or as
  encoded bytes), play status and position/duration in ms; `null` when there is nothing to
  show. It makes several synchronous binder calls: keep it off the main thread, and poll,
  because a subscribe does not replay the current state.
- `send(state, action)` sends play, pause, previous or next to that source.

On the wire:

| Event | Get | Set |
|---|---|---|
| `CURRENT_SOURCE_TYPE` | no request payload; `type` → `VDMediaType` | – |
| `MEDIA_SOURCE_INFO` | request `info` → `VDMediaItem` with the type set; reply carries `VDMediaInfo` | – |
| `MEDIA_SOURCE_PLAY_STATUS` | request `status` → `VDMediaPlay` with the type set | the command channel: `VDMediaPlay` with `playAction` 1 play, 2 pause, 4 previous, 5 next |
| `MEDIA_SOURCE_PLAY_TIME` | request `value` → `VDMediaPlayTime` with the type set | – |

Things the service does not forgive:

- Every get except the source type must carry its request bean with the media type; the
  service dereferences it.
- Types 1 (unknown), 30, 31 (unsupported, which is also what a third-party app holding audio
  focus maps to) and 33 have no handler. `CarMediaSource.of` returns `null` for them and
  nothing is asked.
- CarPlay, HiCar and Android Auto take a command as a key press: one set with
  `VDMediaPlayActionInfo.reason` 10 (down), then one with 11 (up). Without the action info
  the service fails. Other sources take one set without it.
- Radio and DAB keep their text and state on the `tuner` domain, in beans this library does
  not carry. They are reported as a source without a track, and get no commands.

The media beans in `vdbus-client` follow the layout of the Jaecoo 7 (T1EJ) media service:
`VDMediaPlay` has a `long actions` before its action info and `VDMediaType` a second int. An
older service lays `VDMediaPlay` out without that field and would misread it.

`MockCarMedia` is the emulator stand-in.

## 4. Logging

`CarBusLog.logger` receives every line. The default discards them; `CarBusLogger.ANDROID`
sends them to logcat. Bus calls are traced under the tag `io` as `-> Op inputs`,
`<- Op ok outputs (Nms)` and `x Op failed (Nms)`; arrays are logged by size only.
`CarEventClient.pollRawValue` skips the trace for high-rate polling.
