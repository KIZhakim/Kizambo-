package com.example.security

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.AlgorithmParameters
import java.security.KeyFactory
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale

data class LicensePayload(
    val v: Int = 1,
    val id: String,
    val school: String,
    val iat: Long,
    val exp: Long,
)

sealed interface LicenseCheckResult {
    data class Ok(val payload: LicensePayload) : LicenseCheckResult
    data class Error(val reason: String, val message: String) : LicenseCheckResult
}

object LicenseManager {
    private const val MASTER_PUB_X = "ImOdnXUyhHoeN1bXc_XU1nA2Zso6P8CXg9ELInzq6kw"
    private const val MASTER_PUB_Y = "M5VFYihqO9kEO7EwqIZlugYHy09AjgPSMnsAAwEODhQ"
    private const val PREFIX = "KZ1"
    private const val MAX_CODE_LENGTH = 1200

    private val idRegex = Regex("^[a-f0-9]{8,32}$")
    private val b64UrlCheck = Regex("^[A-Za-z0-9_-]*$")

    fun normalizeCode(raw: String): String = raw.replace(Regex("\\s+"), "").trim()

    private fun toBase64Url(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private fun fromBase64Url(text: String): ByteArray {
        require(b64UrlCheck.matches(text)) { "Caractères invalides" }
        return Base64.getUrlDecoder().decode(text)
    }

    private fun p256Spec(): ECParameterSpec {
        val params = AlgorithmParameters.getInstance("EC")
        params.init(ECGenParameterSpec("secp256r1"))
        return params.getParameterSpec(ECParameterSpec::class.java)
    }

    private fun loadPublicKey(): ECPublicKey {
        val x = BigInteger(1, fromBase64Url(MASTER_PUB_X))
        val y = BigInteger(1, fromBase64Url(MASTER_PUB_Y))
        val pubSpec = ECPublicKeySpec(ECPoint(x, y), p256Spec())
        return KeyFactory.getInstance("EC").generatePublic(pubSpec) as ECPublicKey
    }

    private fun parsePayload(jsonText: String): LicensePayload? {
        return try {
            val obj = JSONObject(jsonText)
            if (obj.optInt("v", -1) != 1) return null
            val id = obj.optString("id", "")
            if (!idRegex.matches(id)) return null
            val school = obj.optString("school", "").trim()
            if (school.length < 2 || school.length > 100) return null
            if (!obj.has("iat") || !obj.has("exp")) return null
            val iat = obj.optLong("iat", -1L)
            val exp = obj.optLong("exp", -1L)
            if (iat < 0L || exp < 0L) return null
            LicensePayload(v = 1, id = id, school = school, iat = iat, exp = exp)
        } catch (_: Exception) {
            null
        }
    }

    fun verifyLicenseCode(rawCode: String, nowMs: Long = System.currentTimeMillis()): LicenseCheckResult {
        val code = normalizeCode(rawCode)
        if (code.isEmpty() || code.length > MAX_CODE_LENGTH) {
            return LicenseCheckResult.Error("format", "Code invalide.")
        }
        val parts = code.split('.')
        if (parts.size != 3 || parts[0] != PREFIX) {
            return LicenseCheckResult.Error("format", "Format de code invalide.")
        }
        val payloadBytes: ByteArray
        val rawSig: ByteArray
        try {
            payloadBytes = fromBase64Url(parts[1])
            rawSig = fromBase64Url(parts[2])
        } catch (_: Exception) {
            return LicenseCheckResult.Error("format", "Code incomplet ou mal copié.")
        }
        if (rawSig.size != 64) {
            return LicenseCheckResult.Error("format", "Code incomplet ou mal copié.")
        }

        val valid = try {
            val derSig = raw64ToDer(rawSig)
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(loadPublicKey())
            verifier.update(payloadBytes)
            verifier.verify(derSig)
        } catch (_: Exception) {
            return LicenseCheckResult.Error("unsupported", "Vérification impossible sur cet appareil.")
        }

        if (!valid) {
            return LicenseCheckResult.Error("signature", "Code non reconnu.")
        }

        val payload = parsePayload(String(payloadBytes, StandardCharsets.UTF_8))
            ?: return LicenseCheckResult.Error("format", "Contenu du code invalide.")

        if (payload.exp != 0L && payload.exp * 1000L < nowMs) {
            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date(payload.exp * 1000L))
            return LicenseCheckResult.Error("expired", "Ce code a expiré le $fmt.")
        }

        return LicenseCheckResult.Ok(payload)
    }

    // Converts IEEE P1363 raw 64-byte (r||s) to ASN.1 DER for Java ECDSA verification
    private fun raw64ToDer(raw: ByteArray): ByteArray {
        val r = toUnsignedDerInt(raw.copyOfRange(0, 32))
        val s = toUnsignedDerInt(raw.copyOfRange(32, 64))
        val totalLen = 2 + r.size + 2 + s.size
        val out = ByteArrayOutputStream()
        out.write(0x30)
        if (totalLen >= 0x80) out.write(0x81)
        out.write(totalLen)
        out.write(0x02)
        out.write(r.size)
        out.write(r)
        out.write(0x02)
        out.write(s.size)
        out.write(s)
        return out.toByteArray()
    }

    private fun toUnsignedDerInt(bytes: ByteArray): ByteArray {
        var start = 0
        while (start < bytes.size - 1 && bytes[start].toInt() == 0) start++
        val trimmed = bytes.copyOfRange(start, bytes.size)
        return if ((trimmed[0].toInt() and 0x80) != 0) {
            byteArrayOf(0) + trimmed
        } else {
            trimmed
        }
    }

    // Converts ASN.1 DER ECDSA signature to IEEE P1363 raw 64-byte (r||s)
    private fun derToRaw64(der: ByteArray): ByteArray {
        var idx = 0
        require(der[idx++].toInt() == 0x30) { "Invalid DER sequence" }
        val seqLen = der[idx++].toInt() and 0xFF
        if ((seqLen and 0x80) != 0) idx += (seqLen and 0x7F)
        require(der[idx++].toInt() == 0x02) { "Invalid DER integer r" }
        val rLen = der[idx++].toInt() and 0xFF
        val rBytes = der.copyOfRange(idx, idx + rLen)
        idx += rLen
        require(der[idx++].toInt() == 0x02) { "Invalid DER integer s" }
        val sLen = der[idx++].toInt() and 0xFF
        val sBytes = der.copyOfRange(idx, idx + sLen)

        val out = ByteArray(64)
        copyFixed32(rBytes, out, 0)
        copyFixed32(sBytes, out, 32)
        return out
    }

    private fun copyFixed32(src: ByteArray, dst: ByteArray, offset: Int) {
        var start = 0
        while (start < src.size - 1 && src[start].toInt() == 0) start++
        val len = src.size - start
        require(len <= 32) { "ECDSA component exceeds 32 bytes" }
        System.arraycopy(src, start, dst, offset + (32 - len), len)
    }
}
