package app.jconfig.carbus.vdbus

import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType

/** Maps a catalog domain name to the VDBus [ServiceType] that must be bound
 *  before calling get/set/subscribe on any of that domain's event ids.
 *  Built directly from VDServiceDef.createServiceList's id-range table;
 *  only covers domains actually present in catalog.tsv. */
object DomainService {

    private val DOMAIN_TO_SERVICE = mapOf(
        "bt" to ServiceType.BT,
        "cabin" to ServiceType.CABIN_LAN,
        "carinfo" to ServiceType.CAR_INFO,
        "carlan" to ServiceType.CAR_LAN,
        "carstate" to ServiceType.CAR_STATE,
        "device" to ServiceType.VEHICLE_DEVICE,
        "dsp" to ServiceType.DSP,
        "log" to ServiceType.LOG,
        "media" to ServiceType.MEDIA,
        "navi" to ServiceType.NAVI,
        "phonelink" to ServiceType.PHONELINK,
        "projection" to ServiceType.PROJECTION,
        "rvc" to ServiceType.RVC,
        "sms" to ServiceType.SMS,
        "tsp" to ServiceType.TSP,
        "tuner" to ServiceType.TUNER,
        "upgrade" to ServiceType.UPGRADE,
        "vehicle" to ServiceType.VEHICLE_HAL,
        "vr" to ServiceType.VR
    )

    fun serviceTypeFor(domain: String): ServiceType? = DOMAIN_TO_SERVICE[domain]
}
