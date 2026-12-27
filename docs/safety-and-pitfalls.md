# Safety and pitfalls

Each item here cost a crash, a silent failure or a day of debugging on a real car.

## Writes reach the car

`sendItemValue` and `VDBus.set` change the car immediately. The library adds **no** gate of
its own. Before a write:

- Check the gear (`ReadOnlyID.ID_GEARBOX_STATE`, decode with `Gear`) and the speed
  (`READONLY_INFO / 0`) when the item moves something (sunroof, windows, EPB) or changes a
  driving aid (ADAS items). On a Jetour that speed is not known to exist: use
  `CarProfile.motionGate` (below).
- Read the item back and compare against its **status** code, which can differ from the
  command code you wrote (see [CAR_INFO items](carinfo-items.md)).
- Prefer items marked *confirmed on-car*. Unverified ids may address something else on your
  model.

## A Jetour reuses the T1EJ's numbers

Jetour head units (T1J, T1H, T1N) run the same protocol with other ids, and some numbers do
something else there: `CAR_SETTING / 201`, the T1EJ's speed limit warning, recalls the driver's
seat memory and **moves the seat**; `/ 203` and `/ 204` are seat motors. The full list is in
[Platforms](platforms.md#same-number-another-meaning).

**Upgrading the library does not protect an app by itself.** `CarInfoProxy` still sends whatever
it is given, and the constants of the `carinfo` package are still the T1EJ's. An app that may run
on a Jetour should:

1. take every item, encoding and command from `CarProfile.current()`;
2. wrap the bus once, `GuardedCarBus(CarInfoProxy)`, so a T1EJ number left behind is dropped and
   logged instead of sent;
3. gate on `CarProfile.motionGate`, never on `READONLY_INFO / 0`. The T1J has no known CAR_INFO
   speed and an item a car lacks reads 0, so a "speed is 0" check **passes while driving**. The gate
   reads the gear there: P or N. Neutral does not prove the car is still, so ask for P before
   anything that moves a seat.

The guard compares the item and the value with what the T1J is known to take. It cannot tell what
the caller meant: the T1EJ's rapid heat, `HVAC / 91` = 1, is a valid T1J command that switches SYNC
off, and it passes. It also passes everything on a T1EJ, and a Jetour whose build names none of its
models is taken for one.

None of the T1J numbers has been checked on a car yet.

## A wrong id reads 0

CAR_INFO answers an unknown item with `0` or an empty array, not an error. A reading of 0
proves nothing; confirm a new id against the car's own screen (the cluster, the climate panel)
before trusting it. Use `getItemValueOrNull` so at least a *failed* read is `null`.

## `CarInfoProxy.init()` must run on the main thread

The vendor proxy delivers its connect callback through a main-looper handler. An init from a
background thread leaves `isServiceConnected()` false forever and every read returns 0. Call
`init` from `Activity.onCreate`, a `Service.onCreate`, or `Handler(Looper.getMainLooper())`.

## A refused bind kills your process

On some head units a domain service is not exported to third-party apps (for example `bt` on
the Tiggo 8/9 T18T28 firmware: `exported=false`, system uid). The vendor client then:

1. calls `startForegroundService`, which throws `SecurityException`;
2. retries from a 3-second main-thread timer, and again from its `REBOOT` broadcast receiver,
   **with no try/catch**.

The exception escapes on the main thread and the process dies. `ConnectionManager.bind()`
avoids this with a `PackageManager` pre-flight (`VdbusServiceAvailability`): a service that
resolves but is not exported to your uid, or needs a permission you lack, goes straight to
`ConnectionState.FAILED` without any vendor call.

**A domain in `FAILED` must receive no vendor call at all.** `VDBus.set`, `setOnce`, `get`
and `getOnce` call `bindService()` themselves when the domain is unbound, so a single `set` on
a refused domain arms the same fatal retry, even if the service never answers.
`addSubscribe` + `subscribeCommit()` is a second trigger (the commit sends the vendor "check
boot" broadcast, and the service's `REBOOT` reply re-enters `bindService()`). Check
`connectionState(domain).value != FAILED` before every direct VDBus call.

Unresolvable services and system services (obtained from `ServiceManager`, never started) are
left unrestricted, because the probe cannot prove anything about them.

## Ship the vendor client with your app

`carbus` reaches the car through the `com.desaysv.*` classes in `vdbus-client`. The head unit
does not provide them to other apps: on the Jaecoo 7 (T1EJ) firmware there is no
`/system/framework/vdbus.jar`, no copy on the boot classpath and none declared as a shared
library, because every vendor app carries its own. Linking against the device at runtime is
therefore not an option; `vdbus-client` is a versioned copy of the client, and it has to be
packaged into your APK.

An app that packages `carbus` without `vdbus-client` (easy to do when consuming the AARs as
files instead of through Gradle metadata, or when declaring it `compileOnly`) builds and runs,
and then reads nothing: the facade finds no vendor class and latches to "unavailable". Check
that `com.desaysv.ivi.extra.project.carinfo.proxy.CarInfoProxy` is in your APK (the
[README](../README.md#the-vendor-client-goes-inside-your-apk) has a one-line check).

The beans are unmarshalled field by field against the *service's* copy, so a bean whose layout
differs from the service on your head unit misreads silently or throws
`BadParcelableException`. Should a head unit put its own copy of these classes ahead of
yours, a member that differs fails only at runtime, as `IllegalAccessError`,
`NoSuchFieldError` or `NoSuchMethodError`. `CarEventClient`, `VdbusCarMedia` and the
`CarInfoProxy` facade catch `LinkageError` and runtime failures and turn them into an error
value; if you call `VDBus` directly, catch them yourself.

## R8 must not optimise `com.desaysv.**`

A head unit that loads its own copy of these classes can declare fields `private` where the
bundled copy says `public`. If R8 inlines a bundled getter, it becomes a direct field read that
throws `IllegalAccessError` there, and the beans are found by class name in any case. The
consumer rules shipped with `vdbus-client` keep every vendor class and member; never add
`allowoptimization` for them.

## Listener before bind

Register the `VDBindListener` **before** `bindService()`: a system service can report
`onVDConnected` synchronously inside the call. Filter callbacks by `ServiceType`: the router
fans every connect out to every registered listener. `ConnectionManager` does both.

## No subscribe on CAR_INFO

Subscribing to `carinfo/MODULE_*` VDBus ids raises NPEs in the service, and the proxy facade
has no subscribe. Poll items instead. For a fixed-rate poll use
`CarEventClient.pollRawValue` (no trace) on VDBus, or a `Handler` loop on CAR_INFO.

## Dead events

Some catalogued events never fire on the tested cars, for example `carstate/POWER_STATUS`
and `carstate/ENERGY_MODE_LEVEL`. Their CAR_INFO equivalents work (`READONLY_INFO / 13` power
mode). Treat every catalogued event as unverified until you see it.

## Ignition is not one value

`READONLY_INFO / 13` (power mode, 4 = on) says the head unit is awake, not that the engine
runs. `READONLY_INFO / 74` (engine state) is the engine. On an EV the right check is
power mode `== 4`; on a combustion car or a PHEV, engine state `== 1`. Neither PHEV case is
fully confirmed on a car yet.

A Jetour has no item 13: its power mode is `READONLY_INFO / 14`, with other values.
`CarProfile.signals.powerState` reads the right one, and `AssistIds.ignitionOn` is for the T1EJ.

## Installing on the car

The head unit's adbd (`desaysv_adber`) closes any adb command line that contains the
substring `install`, so `adb install` and `pm install` both fail with `error: closed`. Push
the APK and run the install from a script on the device, or use the Android
`PackageInstaller` session API through `app_process`.
