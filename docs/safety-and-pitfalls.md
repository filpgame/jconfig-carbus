# Safety and pitfalls

Each item here cost a crash, a silent failure or a day of debugging on a real car.

## Writes reach the car

`sendItemValue` and `VDBus.set` change the car immediately. The library adds **no** gate of
its own. Before a write:

- Check the gear (`ReadOnlyID.ID_GEARBOX_STATE`, decode with `Gear`) and the speed
  (`READONLY_INFO / 0`) when the item moves something (sunroof, windows, EPB) or changes a
  driving aid (ADAS items).
- Read the item back and compare against its **status** code, which can differ from the
  command code you wrote (see [CAR_INFO items](carinfo-items.md)).
- Prefer items marked *confirmed on-car*. Unverified ids may address something else on your
  model.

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

## The vendor jar on the device wins

On the car, `com.desaysv.*` classes resolve from `/system/framework/vdbus.jar` (the boot
classpath) before the copy in your APK. A member that differs between the two only fails at
runtime, as `IllegalAccessError`, `NoSuchFieldError` or `NoSuchMethodError`. `CarEventClient`
and the `CarInfoProxy` facade catch `LinkageError` and turn it into an error value; if you
call `VDBus` directly, catch it yourself.

## R8 must not optimise `com.desaysv.**`

The device's `vdbus.jar` can declare fields `private` where the bundled copy says `public`. If
R8 inlines a bundled getter, it becomes a direct field read that throws `IllegalAccessError`
on the head unit. The consumer rules shipped with `vdbus-client` keep every vendor class and
member; never add `allowoptimization` for them.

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

## Installing on the car

The head unit's adbd (`desaysv_adber`) closes any adb command line that contains the
substring `install`, so `adb install` and `pm install` both fail with `error: closed`. Push
the APK and run the install from a script on the device, or use the Android
`PackageInstaller` session API through `app_process`.
