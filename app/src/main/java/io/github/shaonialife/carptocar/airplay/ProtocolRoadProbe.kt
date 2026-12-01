package io.github.shaonialife.carptocar.airplay

import io.github.shaonialife.carptocar.iap2.Iap2LinkEngine

/** Test-APK-only wire counters; deliberately excluded from the two fix branches. */
internal class ProtocolRoadProbe(
    private val log: (String) -> Unit,
) {
    private var controlSession = 10
    private var fileSession = 12
    private var maxLength = 65535
    private var noAck = false
    private var sent = 0L
    private var controlFrames = 0L
    private var fileFrames = 0L
    private var bareAcks = 0L
    private var oversized = 0L

    fun negotiated(peer: Iap2LinkEngine.SynchronizationPayload) {
        controlSession = peer.sessions.firstOrNull { it.kind == 0 }?.id ?: 10
        fileSession = peer.sessions.firstOrNull { it.kind == 1 }?.id ?: 12
        maxLength = peer.maxLength
        noAck =
            peer.retransmissionTimeoutMillis == 0 &&
            peer.acknowledgementTimeoutMillis == 0 &&
            peer.maxRetransmissions == 0 && peer.maxAcknowledgements == 0
        sent = 0
        controlFrames = 0
        fileFrames = 0
        bareAcks = 0
        oversized = 0
        log(
            "PROTO-R1: NEGOTIATED noAck=$noAck maxLength=$maxLength " +
                "control=$controlSession file=$fileSession " +
                "sessions=${peer.sessions.joinToString { "${it.id}/k${it.kind}/v${it.version}" }}",
        )
    }

    fun sent(
        control: Int,
        sequence: Int,
        acknowledgement: Int,
        session: Int,
        payloadBytes: Int,
    ) {
        sent++
        if (payloadBytes > 0 && session == controlSession) controlFrames++
        if (payloadBytes > 0 && session == fileSession) fileFrames++
        if (control == 0x40 && payloadBytes == 0) {
            bareAcks++
            log("PROTO-R1: BARE_ACK noAck=$noAck seq=$sequence ack=$acknowledgement count=$bareAcks")
        }
        if (control and 0xB0 == 0 && payloadBytes > 0 && payloadBytes + 10 > maxLength) {
            oversized++
            log("PROTO-R1: OVERSIZE session=$session bytes=${payloadBytes + 10} max=$maxLength")
        }
        if (sent == 1L || sent % 64 == 0L) {
            log(
                "PROTO-R1: TX total=$sent control=$controlFrames file=$fileFrames " +
                    "bareAck=$bareAcks oversized=$oversized noAck=$noAck " +
                    "seq=$sequence ack=$acknowledgement",
            )
        }
    }
}
