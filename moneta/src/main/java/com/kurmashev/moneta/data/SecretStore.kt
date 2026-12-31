package com.kurmashev.moneta.data

import android.content.SharedPreferences
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/*
 * ZENI 1.6.7. Защищённое хранение ключа Gemini.
 * Ключ шифруется AES-256-GCM (аутентифицированное шифрование) ключом из Android Keystore: сам ключ шифрования
 * не покидает защищённое хранилище телефона и не может быть извлечён. Устаревший androidx.security-crypto не используется.
 * В SharedPreferences лежит только шифротекст: «v1:» + Base64(IV 12 байт + шифротекст с тегом).
 * Открытый ключ из старых версий удаляется только после того, как зашифрованная копия расшифровалась в то же значение.
 * Ключ не пишется в журналы, резервную копию, Google Таблицу и отчёты.
 */
object SecretStore {
    private const val ALIAS = "zeni_secret_v1"
    private const val PREFIX = "v1:"
    const val ENC = "geminiKeyEnc"
    const val PLAIN = "geminiKey"   // старое незашифрованное значение (до 1.6.7)

    /** Источник ключа шифрования. В приложении — Android Keystore; в тестах подменяется (в Robolectric Keystore нет). */
    var keyProvider: () -> SecretKey = ::keystoreKey

    private fun keystoreKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(android.security.keystore.KeyGenParameterSpec.Builder(ALIAS,
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build())
        return gen.generateKey()
    }

    fun encrypt(plain: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, keyProvider())   // IV генерирует сам Keystore — случайный на каждое шифрование
        val out = c.iv + c.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PREFIX + java.util.Base64.getEncoder().encodeToString(out)
    }

    /** null — нет значения, чужой формат или подделка (GCM проверяет целостность) */
    fun decrypt(stored: String): String? {
        if (!stored.startsWith(PREFIX)) return null
        return try {
            val b = java.util.Base64.getDecoder().decode(stored.removePrefix(PREFIX))
            if (b.size < 13) return null
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(128, b, 0, 12))
            String(c.doFinal(b, 12, b.size - 12), Charsets.UTF_8)
        } catch (_: Exception) { null }
    }

    /** Состояние для экрана «Состояние»: где сейчас ключ */
    enum class State { NONE, ENCRYPTED, PLAIN_FALLBACK, UNREADABLE }

    fun state(p: SharedPreferences): State {
        val enc = p.getString(ENC, null)
        val plain = p.getString(PLAIN, "").orEmpty()
        return when {
            enc != null && decrypt(enc) != null -> State.ENCRYPTED
            enc != null -> State.UNREADABLE
            plain.isNotEmpty() -> State.PLAIN_FALLBACK
            else -> State.NONE
        }
    }

    /** Последний расшифрованный шифротекст — чтобы не обращаться к Keystore при каждом чтении (только в памяти) */
    @Volatile private var cache: Pair<String, String>? = null

    fun read(p: SharedPreferences): String {
        p.getString(ENC, null)?.let { e ->
            cache?.let { if (it.first == e) return it.second }
            decrypt(e)?.let { cache = e to it; return it }
        }
        return p.getString(PLAIN, "").orEmpty()
    }

    /**
     * Сохранить ключ. Пустая строка — удалить. Если Keystore недоступен (неисправное хранилище на устройстве),
     * ключ остаётся в прежнем виде, чтобы не потерять его; экран «Состояние» это показывает.
     * Возвращает true, если ключ хранится зашифрованным.
     */
    fun write(p: SharedPreferences, value: String): Boolean {
        val v = value.trim()
        if (v.isEmpty()) { p.edit().remove(ENC).remove(PLAIN).commit(); return true }
        val enc = try { encrypt(v) } catch (_: Exception) { null }
        if (enc != null && decrypt(enc) == v) {
            // сначала надёжно записать шифротекст, потом проверить чтением и только затем убрать открытое значение
            if (p.edit().putString(ENC, enc).commit() && decrypt(p.getString(ENC, null).orEmpty()) == v) {
                p.edit().remove(PLAIN).commit()
                return true
            }
        }
        p.edit().putString(PLAIN, v).remove(ENC).commit()
        return false
    }

    /** Осталось ли открытое значение старых версий (без обращения к Keystore) */
    fun needsMigration(p: SharedPreferences): Boolean = p.getString(PLAIN, "").orEmpty().isNotBlank()

    /** Перенос ключа из старых версий: при запуске, один раз. Открытое значение стирается только после проверки. */
    fun migrate(p: SharedPreferences): State {
        val plain = p.getString(PLAIN, "").orEmpty().trim()
        val enc = p.getString(ENC, null)
        if (plain.isEmpty()) return state(p)
        if (enc != null && decrypt(enc) == plain) { p.edit().remove(PLAIN).commit(); return State.ENCRYPTED }
        write(p, plain)
        return state(p)
    }
}
