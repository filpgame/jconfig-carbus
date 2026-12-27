# Contributing

The most useful contribution is **evidence from a car**: an item id confirmed, a value table
filled in, a model or firmware that behaves differently. Nobody has read a Jetour yet: its tables
come from the firmware alone, and [Platforms](docs/platforms.md#what-to-check-on-the-first-jetour)
lists what to check first.

## Confirming a CAR_INFO item

A wrong id reads `0`, so an id is confirmed only when its value matches something the car
shows by itself.

1. Park, ACC on, handbrake up. Note the car's own readings (cluster, climate panel, settings).
2. Sweep a module and log every non-zero item:

   ```kotlin
   Handler(Looper.getMainLooper()).post {
       CarInfoProxy.init(context)
       CarInfoProxy.registerServiceConnectListener {
           val module = VDEventCarInfo.MODULE_READONLY_INFO
           for (id in 0..255) {
               val value = CarInfoProxy.getItemValueOrNull(module, id)
               if (value != null && value != 0) Log.i("Sweep", "$module/$id = $value")
           }
       }
   }
   ```

3. Change one thing on the car (gear, climate, a setting) and sweep again. The item that
   follows the change is your id.
4. For writes, write one value, read it back, and check the car's own display.

`init` must run on the main thread, or every read returns 0.

On a Jetour, leave `CAR_SETTING / 203` out of the sweep (`CarProfile.current().blocksRead`): it is a
seat motor there.

## Reporting

Open an issue or a pull request with:

- the car model, year and drivetrain (EV, PHEV, ICE);
- the head unit firmware (Settings → About, or `adb shell getprop ro.build.display.id`), complete:
  its name is how the library tells the platforms apart;
- module, item id, the values you saw and what the car showed at the same time;
- whether you read, wrote, or both.

In [CAR_INFO items](docs/carinfo-items.md), or [Platforms](docs/platforms.md) for a Jetour, move the item's confidence to **confirmed** and
name the car in the pull request.

## Code

- `./gradlew build` must pass (tests run on the JVM with JUnit 5, MockK and Truth).
- `scripts/check-clean.sh` must pass.
- Keep the `com.desaysv.*` package and class names in `vdbus-client` unchanged: the head unit
  unmarshals payloads by class name.
- After editing `catalog.tsv`, `ranges.tsv` or `values.tsv`, run `python3 scripts/gen-event-docs.py`
  and commit the docs.

## Installing on the car

The head unit's adbd closes any command line that contains the word `install`. Push the APK
and install it from a shell script on the device, or through a `PackageInstaller` session.
