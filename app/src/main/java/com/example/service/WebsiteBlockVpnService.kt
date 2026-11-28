package com.example.service

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.data.preferences.RemotePolicyCache
import com.example.util.ProtectionNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

/**
 * Local-only DNS packet inspection VPN Service.
 * Routes ONLY DNS queries sent to 10.88.0.1 through the TUN interface,
 * returning NXDOMAIN locally for Admin-blocked websites and forwarding all
 * other DNS queries to 8.8.8.8 on a protected UDP socket.
 */
class WebsiteBlockVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var policyCache: RemotePolicyCache
    private var tunInterface: ParcelFileDescriptor? = null
    private var vpnJob: Job? = null

    @Volatile
    private var blockedDomains: Set<String> = emptySet()

    override fun onCreate() {
        super.onCreate()
        policyCache = RemotePolicyCache(applicationContext)
        scope.launch {
            policyCache.policyFlow.collect { policy ->
                blockedDomains = policyCache.getActiveBlockedDomainsNow(policy)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            return START_NOT_STICKY
        }

        val notif = ProtectionNotificationManager.buildVpnForegroundNotification(
            applicationContext,
            blockedDomains.size
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                ProtectionNotificationManager.NOTIF_ID_VPN,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(ProtectionNotificationManager.NOTIF_ID_VPN, notif)
        }

        if (vpnJob?.isActive != true) {
            startTunnel()
        }
        return START_STICKY
    }

    private fun startTunnel() {
        runCatching {
            val builder = Builder()
                .setSession("Reels Block Website Filter")
                .addAddress("10.88.0.2", 32)
                .addRoute("10.88.0.1", 32)
                .addDnsServer("10.88.0.1")
                .setMtu(1500)

            tunInterface?.close()
            tunInterface = builder.establish()
        }.onFailure {
            Log.e(TAG, "Failed to establish local DNS VPN: ${it.message}", it)
            stopVpn()
            return
        }

        val pfd = tunInterface ?: run {
            stopVpn()
            return
        }

        _isRunning.value = true
        vpnJob = scope.launch {
            val input = FileInputStream(pfd.fileDescriptor)
            val output = FileOutputStream(pfd.fileDescriptor)
            val packet = ByteArray(32767)

            while (true) {
                val length = try {
                    input.read(packet)
                } catch (_: Exception) {
                    break
                }
                if (length <= 0) continue

                handlePacket(packet, length, output)
            }
        }
    }

    private fun handlePacket(packet: ByteArray, length: Int, output: FileOutputStream) {
        if (length < 28) return
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return

        val ihl = (packet[0].toInt() and 0x0F) * 4
        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17 || length < ihl + 8) return // UDP only

        val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
        if (dstPort != 53) return

        val dnsOffset = ihl + 8
        val dnsLength = length - dnsOffset
        if (dnsLength < 12) return

        val dnsPayload = packet.copyOfRange(dnsOffset, length)
        val queriedDomain = extractDnsDomain(dnsPayload)?.lowercase().orEmpty()

        val activePolicy = runCatching {
            // Re-evaluate time-scheduled rules dynamically
            blockedDomains
        }.getOrDefault(blockedDomains)

        val responseDns: ByteArray = if (queriedDomain.isNotBlank() && isDomainBlocked(queriedDomain, activePolicy)) {
            Log.i(TAG, "Blocked DNS query for restricted site: $queriedDomain")
            _blockedAttemptsCount.value = _blockedAttemptsCount.value + 1
            buildNxDomainResponse(dnsPayload)
        } else {
            forwardDnsUpstream(dnsPayload) ?: return
        }

        val responseIpPacket = buildIpv4UdpReply(
            requestPacket = packet,
            ihl = ihl,
            udpPayload = responseDns
        )
        synchronized(output) {
            runCatching { output.write(responseIpPacket) }
        }
    }

    private fun isDomainBlocked(domain: String, blockedSet: Set<String>): Boolean {
        val clean = domain.trimEnd('.').lowercase()
        return blockedSet.any { blocked ->
            clean == blocked || clean.endsWith(".$blocked")
        }
    }

    private fun forwardDnsUpstream(query: ByteArray): ByteArray? {
        return runCatching {
            val socket = DatagramSocket()
            protect(socket)
            socket.soTimeout = 2500
            socket.use { s ->
                val upstream = InetAddress.getByName("8.8.8.8")
                s.send(DatagramPacket(query, query.size, upstream, 53))
                val respBuf = ByteArray(4096)
                val respPacket = DatagramPacket(respBuf, respBuf.size)
                s.receive(respPacket)
                respBuf.copyOf(respPacket.length)
            }
        }.getOrNull()
    }

    private fun buildNxDomainResponse(query: ByteArray): ByteArray {
        val resp = query.copyOf()
        if (resp.size >= 12) {
            // QR = 1 (Response), preserve Opcode/RD, set RA=1 and RCODE=3 (NXDOMAIN)
            resp[2] = ((resp[2].toInt() and 0x79) or 0x80).toByte()
            resp[3] = ((resp[3].toInt() and 0x70) or 0x83).toByte()
            // ANCOUNT = 0, NSCOUNT = 0, ARCOUNT = 0
            resp[6] = 0; resp[7] = 0
            resp[8] = 0; resp[9] = 0
            resp[10] = 0; resp[11] = 0
        }
        return resp
    }

    private fun extractDnsDomain(dns: ByteArray): String? {
        if (dns.size < 13) return null
        val sb = StringBuilder()
        var idx = 12
        while (idx < dns.size) {
            val len = dns[idx].toInt() and 0xFF
            if (len == 0) break
            if (len > 63 || idx + 1 + len > dns.size) return null
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(String(dns, idx + 1, len, Charsets.US_ASCII))
            idx += 1 + len
        }
        return sb.toString()
    }

    private fun buildIpv4UdpReply(
        requestPacket: ByteArray,
        ihl: Int,
        udpPayload: ByteArray
    ): ByteArray {
        val ipHeaderLen = 20
        val udpLen = 8 + udpPayload.size
        val totalLen = ipHeaderLen + udpLen
        val out = ByteArray(totalLen)
        val buf = ByteBuffer.wrap(out)

        // IPv4 Header
        out[0] = 0x45.toByte()
        out[1] = 0x00
        buf.putShort(2, totalLen.toShort())
        buf.putShort(4, (System.nanoTime() and 0xFFFF).toShort())
        buf.putShort(6, 0x4000.toShort()) // Don't fragment
        out[8] = 64 // TTL
        out[9] = 17 // UDP
        // Swap src and dst IP
        System.arraycopy(requestPacket, 16, out, 12, 4)
        System.arraycopy(requestPacket, 12, out, 16, 4)
        buf.putShort(10, computeIpChecksum(out, ipHeaderLen).toShort())

        // UDP Header (swap src/dst ports)
        out[ipHeaderLen] = requestPacket[ihl + 2]
        out[ipHeaderLen + 1] = requestPacket[ihl + 3]
        out[ipHeaderLen + 2] = requestPacket[ihl]
        out[ipHeaderLen + 3] = requestPacket[ihl + 1]
        buf.putShort(ipHeaderLen + 4, udpLen.toShort())
        buf.putShort(ipHeaderLen + 6, 0) // Optional UDP checksum over IPv4 = 0

        System.arraycopy(udpPayload, 0, out, ipHeaderLen + 8, udpPayload.size)
        return out
    }

    private fun computeIpChecksum(header: ByteArray, len: Int): Int {
        var sum = 0
        var i = 0
        while (i < len) {
            if (i == 10) {
                i += 2
                continue
            }
            val word = ((header[i].toInt() and 0xFF) shl 8) or (header[i + 1].toInt() and 0xFF)
            sum += word
            if ((sum and 0xFFFF0000.toInt()) != 0) {
                sum = (sum and 0xFFFF) + (sum ushr 16)
            }
            i += 2
        }
        return (sum.inv()) and 0xFFFF
    }

    private fun stopVpn() {
        _isRunning.value = false
        vpnJob?.cancel()
        runCatching { tunInterface?.close() }
        tunInterface = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        _isRunning.value = false
        vpnJob?.cancel()
        runCatching { tunInterface?.close() }
        scope.cancel()
    }

    companion object {
        private const val TAG = "WebsiteBlockVpn"
        const val ACTION_START = "com.example.action.START_WEBSITE_VPN"
        const val ACTION_STOP = "com.example.action.STOP_WEBSITE_VPN"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _blockedAttemptsCount = MutableStateFlow(0)
        val blockedAttemptsCount: StateFlow<Int> = _blockedAttemptsCount.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, WebsiteBlockVpnService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WebsiteBlockVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
