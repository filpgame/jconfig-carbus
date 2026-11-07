package app.jconfig.carbus.vdbus

import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class DomainServiceTest {

    @Test
    fun `given every catalog domain, when resolving service type, then maps to its service`() {
        assertThat(DomainService.serviceTypeFor("bt")).isEqualTo(ServiceType.BT)
        assertThat(DomainService.serviceTypeFor("cabin")).isEqualTo(ServiceType.CABIN_LAN)
        assertThat(DomainService.serviceTypeFor("carinfo")).isEqualTo(ServiceType.CAR_INFO)
        assertThat(DomainService.serviceTypeFor("carlan")).isEqualTo(ServiceType.CAR_LAN)
        assertThat(DomainService.serviceTypeFor("carstate")).isEqualTo(ServiceType.CAR_STATE)
        assertThat(DomainService.serviceTypeFor("device")).isEqualTo(ServiceType.VEHICLE_DEVICE)
        assertThat(DomainService.serviceTypeFor("dsp")).isEqualTo(ServiceType.DSP)
        assertThat(DomainService.serviceTypeFor("log")).isEqualTo(ServiceType.LOG)
        assertThat(DomainService.serviceTypeFor("media")).isEqualTo(ServiceType.MEDIA)
        assertThat(DomainService.serviceTypeFor("navi")).isEqualTo(ServiceType.NAVI)
        assertThat(DomainService.serviceTypeFor("phonelink")).isEqualTo(ServiceType.PHONELINK)
        assertThat(DomainService.serviceTypeFor("projection")).isEqualTo(ServiceType.PROJECTION)
        assertThat(DomainService.serviceTypeFor("rvc")).isEqualTo(ServiceType.RVC)
        assertThat(DomainService.serviceTypeFor("sms")).isEqualTo(ServiceType.SMS)
        assertThat(DomainService.serviceTypeFor("tsp")).isEqualTo(ServiceType.TSP)
        assertThat(DomainService.serviceTypeFor("tuner")).isEqualTo(ServiceType.TUNER)
        assertThat(DomainService.serviceTypeFor("upgrade")).isEqualTo(ServiceType.UPGRADE)
        assertThat(DomainService.serviceTypeFor("vehicle")).isEqualTo(ServiceType.VEHICLE_HAL)
        assertThat(DomainService.serviceTypeFor("vr")).isEqualTo(ServiceType.VR)
    }

    @Test
    fun `given unknown domain, when resolving service type, then returns null`() {
        assertThat(DomainService.serviceTypeFor("not_a_domain")).isNull()
    }
}
