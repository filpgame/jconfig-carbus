# Vocabulary: id bands and value enums

The [event catalog](vdbus-events.md) says which events exist and what their ids are. It does not
say what a **number inside a payload** means, which keys a payload carries, or what kind of
message an id the catalog does not name is. The vendor ships that next to the events, in the
head unit's stock DeSay SDK, and the `catalog` module bundles it as two more tables:

| Resource | Rows | What it holds | Pages |
|---|---:|---|---|
| `carbus/ranges.tsv` | 87 | the bands of each domain's event id space, over 23 domains | [Id bands](id-bands.md) |
| `carbus/values.tsv` | 1266 | the value enums and payload keys, over 13 domains | [Values](values.md) |

`EventVocabulary` reads both. It is pure JVM, like `CatalogRegistry`.

```kotlin
val catalog = CatalogRegistry.loadDefault()
val vocabulary = EventVocabulary.loadDefault()

// what kind of message an id is: the narrowest band that holds it
val event = catalog.byName("DIST_NAVI_CONTENT")!!
vocabulary.band(event.domain, event.id)?.name           // "NAVIGATION_MESSAGE"

// the constant that stands for a number in one enumeration
vocabulary.nameOf("bt", "AcceptCallType", 1)             // "HOLD"
vocabulary.nameOf("media", "MediaType", 9)                // "FM"

// the payload keys of a domain: constant name → Bundle key
vocabulary.payloadKeys("cabin")["MSG_TYPE"]               // "msgType"

// everything a domain declares
vocabulary.values("tuner").filter { it.owner == "VDValueDAB.SwitchStatus" }
```

## Id bands — `ranges.tsv`

Columns: `domain`, `rangeName`, `from`, `to`.

Every vendor event class marks the start and the end of each functional group inside its domain
with a `MIN_<name>` / `MAX_<name>` pair. An id between them is a `<name>` message and not
another, so an id the catalog does not name can still be placed:

```
carlan	NAVIGATION_MESSAGE	721696	721795
```

- The band with an **empty** name is the domain's whole id space
  (`IdBand.isWholeDomain`). Every catalogued event falls inside its domain's.
- `EXTRA` is the reserved band from `EXTRA_MIN` to the domain's end.
- `band(domain, id)` returns the **narrowest** band that holds the id, the most specific one. To
  label an event, leave out a whole-domain answer: it says nothing the domain does not.
- The bands are the vendor's. They say where a group of ids starts and stops, not what each id
  does: an id inside `NAVIGATION_MESSAGE` is a navigation message, and which one is what the
  catalog says.

`carlan`, for instance, has `MUSIC_MESSAGE`, `RADIO_MESSAGE`, `BLUETOOTH_PHONE_MESSAGE`,
`NAVIGATION_MESSAGE`, `ADAS_DISPLAY_MESSAGE`, `SYSTEM_MESSAGE`, `OTA_LOCAL_UPGRADE_MESSAGE`,
`OTA_REMOTE_UPGRADE_MESSAGE`, `HIGH_PRECISION_MAP_MESSAGE` and `SOUND_MESSAGE`; its `TBOX_*`
events sit in no named band. Each domain's [event page](vdbus-events.md) shows the band of every
event.

## Values — `values.tsv`

Columns: `domain`, `owner`, `constant`, `type`, `value`.

A `VDValue*` class holds a nested class per enumeration. Its constants name the numbers a
payload can carry:

- `owner` is the nested class, with its path when it sits inside another nested class
  (`VDValueDAB.SwitchStatus` in `tuner`), because two enumerations of one domain can share a
  simple name.
- `type` is `int` or `string` for a constant field (`ValueType.INT`, `ValueType.STRING`); `value`
  is the decimal number or the literal text. A hex constant past `Integer.MAX_VALUE` is written
  the way Java reads it, as a negative `int`.
- A Java enum (`VDValueCabinLan.CameraOpParams`, the only one) has `type` `enum` and its ordinal
  as the value. That is the only number a Java enum constant has; nothing says a payload carries
  it, so `ValueConstant.number` is `null` for it and `nameOf` never answers with it.

**Payload keys** are the `String` constants of the `VDValue*` class itself, the only owner with
no dot in its name: `payloadKeys(domain)` returns them. In this SDK only `cabin`'s
`VDValueCabinLan` declares them (`MSG_TYPE` = `msgType`, `CABIN_VALUE` = `value`, the touch
coordinates…). Other domains keep keys in nested classes whose names say so, such as `carlan`'s
`KEY` and `ADSDBServiceKey` (`ARRAY_DATA_key` = `arrayData`) or `vr`'s `VRStatusKey`: read those
with `values(domain)`. The common keys of every domain (`value`, `status`, `data`…) are in
`VDKey` ([How it works](how-it-works.md#payloads)).

## Limits

- **No event-to-enum link.** The vendor does not record which enumeration belongs to which
  event, so the tables are per domain. Reading them together means matching the names
  (`NAVIGATION_DISPLAY_AREA` and `NaviDisplayArea`); confirm on a car before trusting a match.
- **One SDK copy.** Both tables come from the stock SDK of the Jaecoo 7's T1EJ firmware. The
  `VDValue*` classes `vdbus-client` ships came from a newer copy and declare a few more
  constants: `VDValueVR` has `VRPosition`, `VRUserType` and `AsrCtrl.AUTO_RELEASE_FIVE_SECOND`,
  which `values.tsv` lacks. Every constant both declare has the same number. In
  `VDValueMedia.MediaType` and `VDValueCabinLan.CabinLanResult`, `vdbus-client` names the
  constants `f952FM`, `f951AM` and `f908OK`, where the vendor's names are `FM`, `AM` and `OK`.
- **Ids are not values.** A band says what kind of message an id is; whether the car sends it is
  a question for the car ([Safety and pitfalls](safety-and-pitfalls.md)).
