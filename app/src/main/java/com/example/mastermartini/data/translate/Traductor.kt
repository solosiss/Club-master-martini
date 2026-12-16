package com.example.mastermartini.data.translate

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Traduce entre inglés y español. Si no puede traducir, devuelve el texto original: la pantalla nunca queda vacía. */
interface Traductor {
    suspend fun aEspanol(texto: String): String
    suspend fun aIngles(texto: String): String
}

/** No traduce: para pruebas y como valor por defecto del repositorio. */
object SinTraduccion : Traductor {
    override suspend fun aEspanol(texto: String) = texto
    override suspend fun aIngles(texto: String) = texto
}

/**
 * Traducción en el teléfono con ML Kit (sin servidor ni claves). La primera vez descarga el modelo de cada idioma
 * (unos 30 MB, necesita internet); después funciona sin conexión. Las traducciones ya hechas se recuerdan mientras la app está abierta.
 */
class TraductorMlKit : Traductor {
    private val alEspanol: Translator by lazy { crear(TranslateLanguage.ENGLISH, TranslateLanguage.SPANISH) }
    private val alIngles: Translator by lazy { crear(TranslateLanguage.SPANISH, TranslateLanguage.ENGLISH) }
    private val recuerdo = ConcurrentHashMap<String, String>()

    private fun crear(origen: String, destino: String): Translator = Translation.getClient(
        TranslatorOptions.Builder().setSourceLanguage(origen).setTargetLanguage(destino).build()
    )

    override suspend fun aEspanol(texto: String) = traducir(alEspanol, "es|", texto)
    override suspend fun aIngles(texto: String) = traducir(alIngles, "en|", texto)

    private suspend fun traducir(t: Translator, prefijo: String, texto: String): String {
        if (texto.isBlank()) return texto
        recuerdo[prefijo + texto]?.let { return it }
        return try {
            t.downloadModelIfNeeded(DownloadConditions.Builder().build()).esperar()
            // Cada línea por separado: así se conservan los párrafos de las instrucciones.
            texto.lines().map { if (it.isBlank()) it else t.translate(it).esperar() }.joinToString("\n")
                .also { recuerdo[prefijo + texto] = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            texto
        }
    }
}

private suspend fun <T> Task<T>.esperar(): T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { c.resume(it) }
    addOnFailureListener { c.resumeWithException(it) }
    addOnCanceledListener { c.cancel() }
}
