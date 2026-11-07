package app.jconfig.carbus.carinfo

/**
 * Module numbers of the CAR_INFO service, as in
 * `com.desaysv.ivi.vdb.event.id.carinfo.VDEventCarInfo`. Every [CarBus] call names one module
 * and one item id inside it. `MALFUNTION` keeps the vendor's spelling.
 */
object VDEventCarInfo {
    const val EXTRA_MIN = 371370
    const val MAX = 393215
    const val MIN = 327680
    const val MODULE_ACCOUNT = 327695
    const val MODULE_AMBIENT_LIGHT = 327699
    const val MODULE_AUTO_PARKING = 327692
    const val MODULE_AVM = 327688
    const val MODULE_CAR_COMPUTER = 327701
    const val MODULE_CAR_SETTING = 327681
    const val MODULE_CLUSTER = 327686
    const val MODULE_DOANOSE = 327687
    const val MODULE_DVR = 327700
    const val MODULE_EXTERNAL_AMPLIFIER = 327685
    const val MODULE_HUD = 327683
    const val MODULE_HVAC = 327690
    const val MODULE_MALFUNTION = 327693
    const val MODULE_METER_MALFUNCTION = 327697
    const val MODULE_NEW_ENERGY = 327682
    const val MODULE_OTA = 327694
    const val MODULE_QUERY = 327698
    const val MODULE_RADAR = 327689
    const val MODULE_READONLY_INFO = 327684
    const val MODULE_RVC = 327691
    const val MODULE_VR = 327696
}
