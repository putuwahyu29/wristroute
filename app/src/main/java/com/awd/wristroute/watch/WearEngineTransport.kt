package com.awd.wristroute.watch

import android.content.Context
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import kotlin.coroutines.resume

/**
 * Configuration for the Huawei Wear Engine P2P channel.
 *
 * [peerFingerprint] is the SHA-256 signing fingerprint of the watch app
 * (`com.awd.wristroute.watch`), injected at build time through the
 * `wearPeerFingerprint` Gradle property (see app/build.gradle.kts).
 * It is empty until a signing certificate for the watch app is configured;
 * empty means "not configured", never a guessed value.
 */
data class WearEngineConfig(
    val peerPackage: String = "com.awd.wristroute.watch",
    val peerFingerprint: String = ""
)

/** Outcome of preparing the transport; [ready] false always carries a reason. */
data class WearTransportResult(val ready: Boolean, val message: String)

/**
 * Phone side of Huawei Wear Engine P2P, behind an interface so the bridge
 * logic stays testable and the SDK binding can be swapped once the official
 * SDK version/signatures are verified.
 */
interface WearEngineTransport {
    /** True when the Wear Engine SDK classes are present in this APK. */
    fun isSdkPresent(): Boolean

    /** Auth (DEVICE_MANAGER) + pick a bonded device + ping. Cached after success. */
    suspend fun ensureReady(): WearTransportResult

    /** Sends one message; caller guarantees <= 1 KB. */
    suspend fun sendMessage(json: String): Boolean

    /** Sends one file; caller guarantees <= 4 MB and a meaningful file name. */
    suspend fun sendFile(file: File): Boolean

    /** Registers the receive channel; [onMessage] gets raw JSON from the watch. */
    fun registerReceiver(onMessage: (String) -> Unit)
}

/**
 * Reflective binding to the Huawei Wear Engine SDK (`HiWear`).
 *
 * Why reflection: the current SDK version, its Maven repository, and the
 * exact signatures of `getBondedDevices`/the phone receiver are NOT yet
 * verified against official docs (only an older official codelab is:
 * `com.huawei.hms:wearengine:5.0.0.300`, `HiWear.getAuthClient(context)
 * .requestPermission(callback, Permission.DEVICE_MANAGER)`,
 * `getP2pClient`/`getDeviceClient`, `setPeerPkgName`, `setPeerFingerPrint`,
 * `ping` 204 = peer app missing / 205 = peer app installed,
 * `Message.Builder().setPayload(...).build()`, `send(device, message,
 * sendCallback)`, `registerReceiver`/`unregisterReceiver`).
 * Guessing a dependency version could break CI, so no HMS dependency is
 * added yet: if the SDK is absent at runtime this transport degrades
 * honestly (not ready + false) and never crashes. Once Wear Engine
 * access is approved and the SDK is added deliberately, this class
 * lights up without bridge changes; replace it with a direct binding then.
 *
 * Binding strategy: duck-typing by method name, dynamic proxies for SDK
 * callback interfaces, and support for both callback-style and
 * Task-style (`addOnSuccessListener`) async APIs, because which one the
 * current SDK uses is part of what is unverified.
 */
class ReflectiveWearEngineTransport(
    private val context: Context,
    private val config: WearEngineConfig
) : WearEngineTransport {

    private val mutex = Mutex()
    private var hiWearClass: Class<*>? = null
    private var p2pClient: Any? = null
    private var device: Any? = null
    private var deviceName: String = ""
    private var authorized = false
    private var receiverRegistered = false
    @Volatile private var onMessage: ((String) -> Unit)? = null

    override fun isSdkPresent(): Boolean = hiWear() != null

    private fun hiWear(): Class<*>? {
        hiWearClass?.let { return it }
        val found = HIWEAR_CANDIDATES.firstNotNullOfOrNull { name ->
            runCatching { Class.forName(name) }.getOrNull()
        }
        hiWearClass = found
        return found
    }

    override suspend fun ensureReady(): WearTransportResult = mutex.withLock {
        runCatching { ensureReadyLocked() }
            .getOrElse { WearTransportResult(false, "Wear Engine error: ${it.message}") }
    }

    private suspend fun ensureReadyLocked(): WearTransportResult {
        val hiWear = hiWear()
            ?: return WearTransportResult(
                false,
                "SDK Wear Engine belum ada di APK (dependensi HMS belum diaktifkan)"
            )
        if (config.peerFingerprint.isBlank()) {
            return WearTransportResult(
                false,
                "Fingerprint aplikasi jam belum diisi (wearPeerFingerprint)"
            )
        }
        val appContext = context.applicationContext

        if (!authorized) {
            val authClient = callStatic(hiWear, "getAuthClient", appContext)
                ?: return WearTransportResult(false, "HiWear.getAuthClient tidak ditemukan")
            val permission = deviceManagerPermission()
                ?: return WearTransportResult(false, "Permission.DEVICE_MANAGER tidak ditemukan")
            val granted = requestPermission(authClient, permission)
            if (!granted) {
                return WearTransportResult(
                    false,
                    "Izin DEVICE_MANAGER belum diberikan pengguna / Wear Engine belum disetujui"
                )
            }
            authorized = true
        }

        if (p2pClient == null) {
            val client = callStatic(hiWear, "getP2pClient", appContext)
                ?: return WearTransportResult(false, "HiWear.getP2pClient tidak ditemukan")
            call(client, "setPeerPkgName", config.peerPackage)
            call(client, "setPeerFingerPrint", config.peerFingerprint)
            p2pClient = client
        }

        if (device == null) {
            val deviceClient = callStatic(hiWear, "getDeviceClient", appContext)
                ?: return WearTransportResult(false, "HiWear.getDeviceClient tidak ditemukan")
            val devices = bondedDevices(deviceClient)
            val picked = devices.firstOrNull { isConnected(it) } ?: devices.firstOrNull()
                ?: return WearTransportResult(
                    false,
                    "Tidak ada jam Huawei terhubung (cek Huawei Health)"
                )
            device = picked
            deviceName = deviceDisplayName(picked)
        }

        // Ping distinguishes "watch reachable but app missing" (204) from
        // "peer app installed" (205) in the official codelab.
        val pingCode = ping()
        return when (pingCode) {
            205 -> WearTransportResult(true, deviceName.ifBlank { "Huawei Watch" })
            204 -> WearTransportResult(
                false,
                "Jam terhubung tetapi aplikasi WristRoute belum terpasang di jam (ping 204)"
            )
            null -> WearTransportResult(true, deviceName.ifBlank { "Huawei Watch" })
            else -> WearTransportResult(false, "Ping Wear Engine gagal (kode $pingCode)")
        }
    }

    override suspend fun sendMessage(json: String): Boolean {
        val message = buildMessage(json.toByteArray(Charsets.UTF_8), json) ?: return false
        return send(message)
    }

    override suspend fun sendFile(file: File): Boolean {
        val message = buildMessage(file, null) ?: return false
        return send(message)
    }

    override fun registerReceiver(onMessage: (String) -> Unit) {
        this.onMessage = onMessage
        if (receiverRegistered) return
        val client = p2pClient ?: return // retried after ensureReady via bridge
        val method = client.javaClass.methods.firstOrNull {
            it.name == "registerReceiver" && it.parameterCount in 1..2 &&
                it.parameterTypes.last().isInterface
        } ?: return
        val receiverType = method.parameterTypes.last()
        val proxy = Proxy.newProxyInstance(
            receiverType.classLoader, arrayOf(receiverType)
        ) { _, invoked, args ->
            if (invoked.name.contains("eceive", ignoreCase = true)) {
                extractPayloadText(args?.firstOrNull())?.let { text ->
                    runCatching { this.onMessage?.invoke(text) }
                }
            }
            defaultReturn(invoked.returnType)
        }
        runCatching {
            if (method.parameterCount == 1) method.invoke(client, proxy)
            else device?.let { method.invoke(client, it, proxy) }
            receiverRegistered = true
        }
    }

    // ---- SDK calls -------------------------------------------------------

    private suspend fun requestPermission(authClient: Any, permission: Any): Boolean {
        val method = authClient.javaClass.methods.firstOrNull {
            it.name == "requestPermission"
        } ?: return false
        // Signature per codelab: requestPermission(callback, Permission...).
        val callbackType = method.parameterTypes.firstOrNull { it.isInterface }
            ?: return false
        val result = withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine<Boolean> { cont ->
                val proxy = Proxy.newProxyInstance(
                    callbackType.classLoader, arrayOf(callbackType)
                ) { _, invoked, args ->
                    val granted = when {
                        invoked.name.contains("uccess", ignoreCase = true) ->
                            args?.firstOrNull() as? Boolean ?: true
                        invoked.name.contains("ail", ignoreCase = true) -> false
                        else -> null
                    }
                    if (granted != null && cont.isActive) cont.resume(granted)
                    defaultReturn(invoked.returnType)
                }
                val permissionArray = java.lang.reflect.Array.newInstance(
                    permission.javaClass, 1
                ).also { java.lang.reflect.Array.set(it, 0, permission) }
                val invokedOk = runCatching {
                    when (method.parameterCount) {
                        2 -> method.invoke(authClient, proxy, permissionArray)
                        1 -> method.invoke(authClient, proxy)
                        else -> null
                    }
                }.isSuccess
                if (!invokedOk && cont.isActive) cont.resume(false)
            }
        }
        return result ?: false
    }

    private fun deviceManagerPermission(): Any? {
        for (name in PERMISSION_CANDIDATES) {
            val clazz = runCatching { Class.forName(name) }.getOrNull() ?: continue
            val constants = runCatching { clazz.enumConstants }.getOrNull()
            constants?.firstOrNull { (it as Enum<*>).name == "DEVICE_MANAGER" }
                ?.let { return it }
            runCatching { clazz.getField("DEVICE_MANAGER").get(null) }
                .getOrNull()?.let { return it }
        }
        return null
    }

    private suspend fun bondedDevices(deviceClient: Any): List<Any> {
        val method = listOf("getBondedDevices", "getConnectedDevices", "hasAvailableDevices")
            .firstNotNullOfOrNull { name ->
                deviceClient.javaClass.methods.firstOrNull { it.name == name }
            } ?: return emptyList()
        val raw: Any? = when {
            method.parameterCount == 0 ->
                runCatching { method.invoke(deviceClient) }.getOrNull()
            // Callback-parameter shape is unverified; without a known
            // interface we cannot bind it honestly yet.
            method.parameterTypes.first().isInterface -> null
            else -> null
        }
        val resolved = if (raw != null && isTaskLike(raw)) awaitTask(raw) else raw
        return when (resolved) {
            is List<*> -> resolved.filterNotNull()
            is Array<*> -> resolved.filterNotNull()
            null -> emptyList()
            else -> listOf(resolved)
        }
    }

    private suspend fun ping(): Int? {
        val client = p2pClient ?: return null
        val dev = device ?: return null
        val method = client.javaClass.methods.firstOrNull {
            it.name == "ping" && it.parameterCount == 2
        } ?: return null
        val callbackType = method.parameterTypes[1]
        if (!callbackType.isInterface) return null
        return withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine<Int?> { cont ->
                val proxy = Proxy.newProxyInstance(
                    callbackType.classLoader, arrayOf(callbackType)
                ) { _, invoked, args ->
                    val code = (args?.firstOrNull() as? Number)?.toInt()
                    if (code != null && cont.isActive) cont.resume(code)
                    defaultReturn(invoked.returnType)
                }
                val ok = runCatching { method.invoke(client, dev, proxy) }.isSuccess
                if (!ok && cont.isActive) cont.resume(null)
            }
        }
    }

    private fun buildMessage(payload: Any, textFallback: String?): Any? {
        val messageClass = MESSAGE_CANDIDATES.firstNotNullOfOrNull { name ->
            runCatching { Class.forName(name) }.getOrNull()
        } ?: return null
        val builder = runCatching {
            val builderClass = messageClass.declaredClasses.firstOrNull {
                it.simpleName == "Builder"
            } ?: Class.forName(messageClass.name + "\$Builder")
            builderClass.getDeclaredConstructor().newInstance()
        }.getOrNull() ?: return null
        val setPayload = builder.javaClass.methods.firstOrNull {
            it.name == "setPayload" && it.parameterCount == 1 &&
                it.parameterTypes[0].isAssignableFrom(payload.javaClass)
        } ?: textFallback?.let {
            builder.javaClass.methods.firstOrNull { m ->
                m.name == "setPayload" && m.parameterCount == 1 &&
                    m.parameterTypes[0] == String::class.java
            }
        } ?: return null
        val arg: Any = if (setPayload.parameterTypes[0] == String::class.java) {
            textFallback ?: return null
        } else {
            payload
        }
        runCatching { setPayload.invoke(builder, arg) }.getOrElse { return null }
        val build = builder.javaClass.methods.firstOrNull {
            it.name == "build" && it.parameterCount == 0
        } ?: return null
        return runCatching { build.invoke(builder) }.getOrNull()
    }

    private suspend fun send(message: Any): Boolean {
        val client = p2pClient ?: return false
        val dev = device ?: return false
        val method = client.javaClass.methods.firstOrNull {
            it.name == "send" && it.parameterCount in 2..3
        } ?: return false
        if (method.parameterCount == 2) {
            val raw = runCatching { method.invoke(client, dev, message) }.getOrNull()
                ?: return false
            return if (isTaskLike(raw)) awaitTask(raw) != TASK_FAILED else true
        }
        val callbackType = method.parameterTypes[2]
        if (!callbackType.isInterface) return false
        val code = withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine<Int?> { cont ->
                val proxy = Proxy.newProxyInstance(
                    callbackType.classLoader, arrayOf(callbackType)
                ) { _, invoked, args ->
                    // onSendResult(code); progress callbacks carry a Long and
                    // must not complete the send.
                    if (invoked.name.contains("esult", ignoreCase = true)) {
                        val resultCode = (args?.firstOrNull() as? Number)?.toInt()
                        if (cont.isActive) cont.resume(resultCode ?: -1)
                    }
                    defaultReturn(invoked.returnType)
                }
                val ok = runCatching { method.invoke(client, dev, message, proxy) }
                    .isSuccess
                if (!ok && cont.isActive) cont.resume(null)
            }
        }
        // Result-code semantics beyond the ping 204/205 family are unverified;
        // treat the 2xx family as delivered, anything else as failure.
        return code != null && code in 200..299
    }

    // ---- reflection helpers ----------------------------------------------

    private fun callStatic(clazz: Class<*>, name: String, arg: Any): Any? {
        val method = clazz.methods.firstOrNull {
            it.name == name && it.parameterCount == 1 &&
                it.parameterTypes[0].isAssignableFrom(arg.javaClass)
        } ?: return null
        return runCatching { method.invoke(null, arg) }.getOrNull()
    }

    private fun call(target: Any, name: String, arg: String) {
        val method = target.javaClass.methods.firstOrNull {
            it.name == name && it.parameterCount == 1 &&
                it.parameterTypes[0] == String::class.java
        } ?: return
        runCatching { method.invoke(target, arg) }
    }

    private fun isConnected(device: Any): Boolean {
        val method = device.javaClass.methods.firstOrNull {
            (it.name == "isConnected" || it.name == "getConnected") &&
                it.parameterCount == 0 && it.returnType == Boolean::class.javaPrimitiveType
        } ?: return false
        return runCatching { method.invoke(device) as? Boolean }.getOrNull() ?: false
    }

    private fun deviceDisplayName(device: Any): String {
        val method = device.javaClass.methods.firstOrNull {
            (it.name == "getName" || it.name == "getDeviceName") && it.parameterCount == 0
        } ?: return ""
        return runCatching { method.invoke(device) as? String }.getOrNull().orEmpty()
    }

    private fun extractPayloadText(message: Any?): String? {
        if (message == null) return null
        if (message is String) return message
        if (message is ByteArray) return String(message, Charsets.UTF_8)
        for (name in listOf("getPayload", "getData", "getMessage")) {
            val method = message.javaClass.methods.firstOrNull {
                it.name == name && it.parameterCount == 0
            } ?: continue
            val value = runCatching { method.invoke(message) }.getOrNull() ?: continue
            when (value) {
                is String -> return value
                is ByteArray -> return String(value, Charsets.UTF_8)
            }
        }
        return null
    }

    private fun isTaskLike(value: Any): Boolean =
        value.javaClass.methods.any { it.name == "addOnSuccessListener" }

    private suspend fun awaitTask(task: Any): Any? {
        val success = task.javaClass.methods.firstOrNull {
            it.name == "addOnSuccessListener" && it.parameterCount == 1 &&
                it.parameterTypes[0].isInterface
        } ?: return TASK_FAILED
        val failure = task.javaClass.methods.firstOrNull {
            it.name == "addOnFailureListener" && it.parameterCount == 1 &&
                it.parameterTypes[0].isInterface
        }
        return withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine<Any?> { cont ->
                val successProxy = Proxy.newProxyInstance(
                    success.parameterTypes[0].classLoader,
                    arrayOf(success.parameterTypes[0])
                ) { _, _, args ->
                    if (cont.isActive) cont.resume(args?.firstOrNull())
                    null
                }
                runCatching { success.invoke(task, successProxy) }
                if (failure != null) {
                    val failureProxy = Proxy.newProxyInstance(
                        failure.parameterTypes[0].classLoader,
                        arrayOf(failure.parameterTypes[0])
                    ) { _, _, _ ->
                        if (cont.isActive) cont.resume(TASK_FAILED)
                        null
                    }
                    runCatching { failure.invoke(task, failureProxy) }
                }
            }
        } ?: TASK_FAILED
    }

    private fun defaultReturn(type: Class<*>): Any? = when (type) {
        Boolean::class.javaPrimitiveType -> false
        Int::class.javaPrimitiveType -> 0
        Long::class.javaPrimitiveType -> 0L
        else -> null
    }

    companion object {
        private const val TIMEOUT_MS = 5_000L
        private val TASK_FAILED = Any()

        // Candidate class names from the older official codelab era; the
        // current SDK layout is unverified, hence several candidates.
        private val HIWEAR_CANDIDATES = listOf(
            "com.huawei.wearengine.HiWear",
            "com.huawei.hms.wearengine.HiWear"
        )
        private val PERMISSION_CANDIDATES = listOf(
            "com.huawei.wearengine.auth.Permission",
            "com.huawei.hms.wearengine.auth.Permission"
        )
        private val MESSAGE_CANDIDATES = listOf(
            "com.huawei.wearengine.p2p.Message",
            "com.huawei.hms.wearengine.p2p.Message"
        )
    }
}
