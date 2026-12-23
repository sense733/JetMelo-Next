package com.rcmiku.ncmapi.utils

import java.util.Base64
import java.math.BigInteger
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.RSAPublicKey
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {

    private const val PRESET_KEY = "0CoJUm6Qyw8W8jud"
    private const val IV = "0102030405060708"
    private const val LINUXAPI_KEY = "rFgB&h#%2?^eDg:Q"
    private const val EAPI_KEY = "e82ckenh8dichen8"
    private const val PUBLIC_KEY_PEM = "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDgtQn2JZ34ZC28NWYpAUd98iZ37BUrX/aKzmFbt7clFSs6sXqHauqKWqdtLkF2KexO40H1YTX8z2lSgBBOAxLsvaklV8k4cBFK9snQXE9/DDaFt6Rr7iVZMldczhC0JNgTz+SHXT6CBHuX3e9SdB1Ua44oncaTWz7OBGLbCiK45wIDAQAB"
    private const val PIC_ID_KEY = "3go8&\$8*3*3h0k(2)2"
    private const val BASE62 = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    private val HEX_LOWER = "0123456789abcdef".toCharArray()
    private val HEX_UPPER = "0123456789ABCDEF".toCharArray()
    private val secureRandom = SecureRandom()

    private val presetKeySpec = SecretKeySpec(PRESET_KEY.toByteArray(Charsets.UTF_8), "AES")
    private val linuxApiKeySpec = SecretKeySpec(LINUXAPI_KEY.toByteArray(Charsets.UTF_8), "AES")
    private val eapiKeySpec = SecretKeySpec(EAPI_KEY.toByteArray(Charsets.UTF_8), "AES")
    private val ivParameterSpec = IvParameterSpec(IV.toByteArray(Charsets.UTF_8))

    private val rsaKeyParams: Pair<BigInteger, BigInteger> by lazy {
        val keyBytes = Base64.getDecoder().decode(PUBLIC_KEY_PEM)
        val keySpec = X509EncodedKeySpec(keyBytes)
        val pubKey = KeyFactory.getInstance("RSA").generatePublic(keySpec) as RSAPublicKey
        pubKey.modulus to pubKey.publicExponent
    }

    private val aesCbcCipher = ThreadLocal.withInitial { Cipher.getInstance("AES/CBC/PKCS5Padding") }
    private val aesEcbCipher = ThreadLocal.withInitial { Cipher.getInstance("AES/ECB/PKCS5Padding") }
    private val md5Digest = ThreadLocal.withInitial { MessageDigest.getInstance("MD5") }

    private fun getAesCbcCipher(): Cipher =
        aesCbcCipher.get() ?: Cipher.getInstance("AES/CBC/PKCS5Padding").also { aesCbcCipher.set(it) }

    private fun getAesEcbCipher(): Cipher =
        aesEcbCipher.get() ?: Cipher.getInstance("AES/ECB/PKCS5Padding").also { aesEcbCipher.set(it) }

    private fun getMd5Digest(): MessageDigest =
        md5Digest.get() ?: MessageDigest.getInstance("MD5").also { md5Digest.set(it) }

    /**
     * Derives the NetEase Cloud Music CDN image URL from a numeric [picId].
     *
     * @param picId Numeric image resource identifier from API responses.
     * @return Full HTTPS image URL, or `null` when [picId] is non-positive.
     */
    fun ncmPicUrl(picId: Long): String? {
        if (picId <= 0L) return null
        val idStr = picId.toString()
        val keyBytes = PIC_ID_KEY.toByteArray(Charsets.US_ASCII)
        val idBytes = idStr.toByteArray(Charsets.US_ASCII)
        for (i in idBytes.indices) {
            idBytes[i] = (idBytes[i].toInt() xor keyBytes[i % keyBytes.size].toInt()).toByte()
        }
        val md5Bytes = digestMd5(idBytes)
        val encoded = Base64.getUrlEncoder().encodeToString(md5Bytes)
        return "https://p1.music.126.net/$encoded/$idStr.jpg"
    }

    fun weapi(text: String): Map<String, String> {
        val secretKey = createSecretKey(16)
        val secretKeySpec = SecretKeySpec(secretKey.toByteArray(Charsets.UTF_8), "AES")
        val params = aesEncrypt(
            aesEncrypt(text, presetKeySpec),
            secretKeySpec
        )
        val encSecKey = rsaEncrypt(secretKey.reversed())

        return mapOf(
            "params" to params,
            "encSecKey" to encSecKey
        )
    }

    fun linuxapi(text: String): Map<String, String> {
        val eparams = aesEncryptHexEcb(text, linuxApiKeySpec)
        return mapOf("eparams" to eparams)
    }

    fun eapi(url: String, text: String): Map<String, String> {
        val message = "nobody${url}use${text}md5forencrypt"
        val digest = md5Hex(message)
        val data = "${url}-36cd479b6b5-${text}-36cd479b6b5-${digest}"
        val params = aesEncryptHexEcb(data, eapiKeySpec)
        return mapOf("params" to params)
    }

    fun eapiDecryptParams(paramsHex: String): String {
        val plain = aesDecryptHexEcb(paramsHex, eapiKeySpec)
        val delimiter = "-36cd479b6b5-"
        val firstIdx = plain.indexOf(delimiter)
        val lastIdx = plain.lastIndexOf(delimiter)
        if (firstIdx == -1 || lastIdx == -1 || firstIdx == lastIdx) return plain
        return plain.substring(firstIdx + delimiter.length, lastIdx)
    }

    private fun aesEncrypt(text: String, keySpec: SecretKeySpec): String {
        val cipher = getAesCbcCipher()
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivParameterSpec)
        val encryptedBytes = cipher.doFinal(text.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(encryptedBytes)
    }

    private fun aesEncryptHexEcb(text: String, keySpec: SecretKeySpec): String {
        val cipher = getAesEcbCipher()
        cipher.init(Cipher.ENCRYPT_MODE, keySpec)
        val encryptedBytes = cipher.doFinal(text.toByteArray(Charsets.UTF_8))
        return toHex(encryptedBytes, upperCase = true)
    }

    private fun aesDecryptHexEcb(hex: String, keySpec: SecretKeySpec): String {
        if (hex.isEmpty() || hex.length % 2 != 0 || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            throw IllegalArgumentException("Invalid EAPI params hex: length=${hex.length}")
        }
        return try {
            val bytes = ByteArray(hex.length / 2)
            var i = 0
            while (i < bytes.size) {
                val hi = Character.digit(hex[i * 2], 16)
                val lo = Character.digit(hex[i * 2 + 1], 16)
                bytes[i] = ((hi shl 4) or lo).toByte()
                i++
            }
            val cipher = getAesEcbCipher()
            cipher.init(Cipher.DECRYPT_MODE, keySpec)
            val decrypted = cipher.doFinal(bytes)
            decrypted.toString(Charsets.UTF_8)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid EAPI params hex: decryption failed", e)
        }
    }

    private fun rsaEncrypt(text: String): String {
        val (modulus, exponent) = rsaKeyParams
        val textBytes = text.toByteArray(Charsets.UTF_8)
        val bigIntData = BigInteger(1, textBytes)
        val encryptedBigInt = bigIntData.modPow(exponent, modulus)

        val hex = encryptedBigInt.toString(16)
        return if (hex.length >= 256) hex else "0".repeat(256 - hex.length) + hex
    }

    private fun createSecretKey(length: Int): String {
        val sb = StringBuilder(length)
        for (i in 0 until length) {
            sb.append(BASE62[secureRandom.nextInt(BASE62.length)])
        }
        return sb.toString()
    }

    private fun digestMd5(bytes: ByteArray): ByteArray {
        val md = getMd5Digest()
        md.reset()
        return md.digest(bytes)
    }

    private fun md5Hex(text: String): String {
        return toHex(digestMd5(text.toByteArray(Charsets.UTF_8)), upperCase = false)
    }

    private fun toHex(bytes: ByteArray, upperCase: Boolean): String {
        val table = if (upperCase) HEX_UPPER else HEX_LOWER
        val chars = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = table[v ushr 4]
            chars[i * 2 + 1] = table[v and 0x0F]
        }
        return String(chars)
    }
}
