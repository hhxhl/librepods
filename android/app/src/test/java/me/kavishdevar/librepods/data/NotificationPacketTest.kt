package me.kavishdevar.librepods.data

import org.junit.Assert.*
import org.junit.Test

class NotificationPacketTest {
    private fun packet(vararg records: Battery): ByteArray =
        records.fold(byteArrayOf(4, 0, 4, 0, 4, 0, records.size.toByte())) { bytes, record ->
            bytes + byteArrayOf(record.component.toByte(), 0, record.level.toByte(), record.status.toByte(), 0)
        }

    @Test fun partialReportsPreserveOtherComponents() {
        val battery = AirPodsNotifications.BatteryNotification()
        battery.setBattery(packet(
            Battery(BatteryComponent.LEFT, 76, BatteryStatus.NOT_CHARGING),
            Battery(BatteryComponent.RIGHT, 82, BatteryStatus.CHARGING),
            Battery(BatteryComponent.CASE, 53, BatteryStatus.NOT_CHARGING)
        ))
        battery.setBattery(packet(Battery(BatteryComponent.RIGHT, 90, BatteryStatus.CHARGING)))
        assertEquals(listOf(76, 90, 53), battery.getBattery().map { it.level })
        battery.setBatteryDirect(null, null, 0, false, 255, false)
        battery.setBattery(packet(Battery(BatteryComponent.LEFT, 0, BatteryStatus.DISCONNECTED)))
        assertEquals(listOf(76, 90, 53), battery.getBattery().map { it.level })
    }

    @Test fun chargingZeroIsAccepted() {
        val battery = AirPodsNotifications.BatteryNotification()
        battery.setBatteryDirect(70, false, 80, false, 90, false)
        battery.setBatteryDirect(0, true, null, null, null, null)
        assertEquals(listOf(0, 80, 90), battery.getBattery().map { it.level })
        assertEquals(BatteryStatus.CHARGING, battery.getBattery().first().status)
    }

    @Test fun rejectsTruncatedAndWrongHeaderPackets() {
        val battery = AirPodsNotifications.BatteryNotification()
        val data = packet(Battery(BatteryComponent.LEFT, 80, BatteryStatus.NOT_CHARGING))
        assertTrue(battery.isBatteryData(data))
        assertFalse(battery.isBatteryData(data.copyOf(data.size - 1)))
        assertFalse(battery.isBatteryData(data.copyOf().apply { this[0] = 0 }))
        assertFalse(battery.isBatteryData(byteArrayOf()))
    }

    @Test fun ancAcceptsPacketAndControlValue() {
        val anc = AirPodsNotifications.ANC()
        val data = byteArrayOf(4, 0, 4, 0, 9, 0, 13, 3, 0, 0, 0)
        assertTrue(anc.isANCData(data))
        anc.setStatus(data)
        assertEquals(3, anc.status)
        anc.setStatus(byteArrayOf(4, 0, 0, 0))
        assertEquals(4, anc.status)
        assertFalse(anc.isANCData(data.copyOf(10)))
        assertFalse(anc.isANCData(data.copyOf().apply { this[6] = 0 }))
    }

    @Test fun earDetectionChecksLengthAndHeader() {
        val ear = AirPodsNotifications.EarDetection()
        val data = byteArrayOf(4, 0, 4, 0, 6, 0, 1, 2)
        assertTrue(ear.isEarDetectionData(data))
        ear.setStatus(data)
        assertEquals(listOf<Byte>(1, 2), ear.status)
        assertFalse(ear.isEarDetectionData(data.copyOf(7)))
    }
}
