package app.jconfig.carbus.cluster

import app.jconfig.carbus.vdbus.ConnectionState
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ClusterNavigationTest {
    private class FakeGateway : ClusterGateway {
        val calls = mutableListOf<String>()
        override fun displayArea(area: Int) { calls += "area($area)" }
        override fun displayToCluster(show: Boolean) { calls += "toCluster($show)" }
    }

    @Test
    fun `to the cluster sends the area every time and the two one-off signals once`() {
        val gateway = FakeGateway()
        val navigation = ClusterNavigation(gateway, { ConnectionState.CONNECTED }, {})
        assertThat(navigation.toCluster()).isTrue()
        assertThat(navigation.toCluster()).isTrue()
        assertThat(navigation.toCenter()).isTrue()
        assertThat(gateway.calls).containsExactly("toCluster(false)", "area(10)", "toCluster(true)", "area(10)", "area(0)").inOrder()
    }

    @Test
    fun `nothing is sent unless the domain is connected`() {
        for (state in listOf(ConnectionState.FAILED, ConnectionState.CONNECTING, ConnectionState.DISCONNECTED)) {
            val gateway = FakeGateway()
            val navigation = ClusterNavigation(gateway, { state }, {})
            assertThat(navigation.toCluster()).isFalse()
            assertThat(navigation.toCenter()).isFalse()
            assertThat(gateway.calls).isEmpty()
        }
    }
}
