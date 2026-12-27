package app.jconfig.carbus.mock

import android.content.Context
import app.jconfig.carbus.carinfo.CabinTempSpec
import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.NewEnergyIds
import app.jconfig.carbus.carinfo.VDEventCarInfo
import app.jconfig.carbus.carinfo.platform.CarPlatform
import com.desaysv.ivi.extra.project.carinfo.CarSettingID
import com.desaysv.ivi.extra.project.carinfo.HvacID
import com.desaysv.ivi.extra.project.carinfo.NewEnergyID
import com.desaysv.ivi.extra.project.carinfo.ReadOnlyID

/**
 * In-memory [CarBus] for an emulator or a test. Seeds a parked car (gear P, speed 0, 22 °C),
 * models the read/write id aliases (cabin temp write 76 reads back on 10, passenger write 78 on 13, blower write reads
 * back on 12) and translates command codes into the status codes the real car reports back
 * (recirculation, auto hold, EPB, regeneration, battery hold).
 *
 * With [CarPlatform.T1J] it is a parked Jetour plug-in hybrid instead, on that platform's own
 * items and encodings; read it through `CarProfile.of(CarPlatform.T1J)`.
 */
class MockCarBus @JvmOverloads constructor(
    platform: CarPlatform = CarPlatform.T1EJ
) : CarBus {
    private val t1j = MockT1jState().takeIf { platform == CarPlatform.T1J }
    private val values = HashMap<Long, Int>().apply {
        put(
            key(VDEventCarInfo.MODULE_HVAC, HvacID.ID_AC_TEMPERATURE_DRIVER),
            CabinTempSpec.toRaw(DEFAULT_CABIN_TEMP_CELSIUS)
        )
        put(
            key(VDEventCarInfo.MODULE_HVAC, HvacID.ID_AC_TEMPERATURE_COPILOT),
            CabinTempSpec.toRaw(DEFAULT_CABIN_TEMP_CELSIUS)
        )
        put(
            key(VDEventCarInfo.MODULE_HVAC, HvacID.ID_AC_BLOW_SPEED_LEVEL),
            DEFAULT_FAN_LEVEL
        )
        put(key(VDEventCarInfo.MODULE_HVAC, HvacID.ID_AC_WORKING), DEFAULT_AC_STATE)
        put(
            key(VDEventCarInfo.MODULE_HVAC, HvacID.ID_AC_CIRCULATION_MODE),
            DEFAULT_CIRCULATION_STATE
        )
        put(
            key(VDEventCarInfo.MODULE_CAR_SETTING, CarSettingID.ID_CAR_AUTO_HOLD),
            DEFAULT_AUTO_HOLD_STATE
        )
        put(
            key(VDEventCarInfo.MODULE_NEW_ENERGY, NewEnergyID.ID_IHU_EPBSWTSTS),
            DEFAULT_EPB_STATE
        )
        put(
            key(VDEventCarInfo.MODULE_READONLY_INFO, ReadOnlyID.ID_CAR_SPEED),
            DEFAULT_SPEED
        )
        put(
            key(VDEventCarInfo.MODULE_READONLY_INFO, ReadOnlyID.ID_GEARBOX_STATE),
            DEFAULT_GEAR_PARK
        )
        put(
            key(VDEventCarInfo.MODULE_CAR_SETTING, CarSettingID.ID_CAR_LOCK_ID),
            DEFAULT_KEY_SLOT
        )
    }
    private val arrays = HashMap<Long, IntArray>()
    private val listeners = mutableListOf<() -> Unit>()

    override fun sendItemValue(module: Int, id: Int, value: Int) {
        if (t1j != null) return t1j.send(module, id, value)
        val itemKey = key(module, readAlias(id))
        if (module == VDEventCarInfo.MODULE_CAR_SETTING &&
            id == CarSettingID.ID_CAR_WINDOW_PROHIBIT
        ) {
            if (value == 1) values[itemKey] = 1 - (values[itemKey] ?: 0)
            return
        }
        values[itemKey] = commandStatus(module, id)?.get(value) ?: value
    }

    override fun sendItemValues(module: Int, id: Int, values: IntArray) {
        if (t1j != null) return t1j.send(module, id, values)
        arrays[key(module, id)] = values.copyOf()
    }

    override fun getItemValue(module: Int, id: Int): Int =
        if (t1j != null) {
            t1j.read(module, id).firstOrNull() ?: 0
        } else {
            values[key(module, id)] ?: 0
        }

    /**
     * The array written by [sendItemValues], else the scalar as a one-element array, as the car's
     * `VALUE` array holds a scalar item.
     */
    override fun getItemValues(module: Int, id: Int): IntArray =
        t1j?.read(module, id)
            ?: arrays[key(module, id)]?.copyOf()
            ?: values[key(module, id)]?.let { intArrayOf(it) }
            ?: IntArray(0)

    override fun isServiceConnected(): Boolean = true

    override fun init(context: Context) = Unit

    override fun registerServiceConnectListener(onConnected: () -> Unit) {
        listeners += onConnected
        onConnected()
    }

    private fun commandStatus(module: Int, id: Int): Map<Int, Int>? = when (module) {
        VDEventCarInfo.MODULE_HVAC ->
            when (id) {
                HvacID.ID_AC_CIRCULATION_MODE -> RECIRCULATION_COMMAND_STATUS
                HvacID.ID_AC_DUAL_MODE -> SYNC_COMMAND_STATUS
                else -> null
            }
        VDEventCarInfo.MODULE_CAR_SETTING ->
            AUTO_HOLD_COMMAND_STATUS.takeIf { id == CarSettingID.ID_CAR_AUTO_HOLD }
        VDEventCarInfo.MODULE_NEW_ENERGY -> when (id) {
            NewEnergyID.ID_IHU_EPBSWTSTS -> EPB_COMMAND_STATUS
            NewEnergyIds.ITEM_ENERGY_RECYCLE_LEVEL -> RECYCLE_COMMAND_STATUS
            NewEnergyIds.ITEM_SOC_MANAGER_TYPE -> SOC_COMMAND_STATUS
            else -> null
        }
        else -> null
    }

    private fun readAlias(id: Int): Int = when (id) {
        HvacID.ID_AC_DRIVER_SET_TEMPERATURE -> HvacID.ID_AC_TEMPERATURE_DRIVER
        HvacID.ID_AC_PASSENGER_SET_TEMPERATURE -> HvacID.ID_AC_TEMPERATURE_COPILOT
        HvacID.ID_AC_SET_BLOW_LEVEL -> HvacID.ID_AC_BLOW_SPEED_LEVEL
        else -> id
    }

    private fun key(module: Int, id: Int): Long =
        (module.toLong() shl 32) or (id.toLong() and 0xffffffffL)

    private companion object {
        val RECYCLE_COMMAND_STATUS = mapOf(1 to 2, 2 to 1, 3 to 0)
        val SOC_COMMAND_STATUS = mapOf(1 to 0, 2 to 1, 4 to 3)
        val RECIRCULATION_COMMAND_STATUS = mapOf(1 to 0, 2 to 2)
        val SYNC_COMMAND_STATUS = mapOf(1 to 0, 2 to 1)
        val AUTO_HOLD_COMMAND_STATUS = mapOf(1 to 1, 2 to 0)
        val EPB_COMMAND_STATUS = mapOf(1 to 0, 2 to 1)
        const val DEFAULT_CABIN_TEMP_CELSIUS = 22
        const val DEFAULT_FAN_LEVEL = 3
        const val DEFAULT_AC_STATE = 2
        const val DEFAULT_CIRCULATION_STATE = 2
        const val DEFAULT_AUTO_HOLD_STATE = 0
        const val DEFAULT_EPB_STATE = 0
        const val DEFAULT_SPEED = 0
        const val DEFAULT_GEAR_PARK = 1
        const val DEFAULT_KEY_SLOT = 1
    }
}
