// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.nehuatl.llamacpp.LlamaAndroid
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class DialogueInputLine(
    val sourceText: String,
    val sourceLangHint: String,
    val speakerLabel: String,
    val rmsEnergy: Float
)

data class TranslatedDialogueLine(
    val sourceText: String,
    val hindiText: String,
    val emotion: DubEmotion
)

/**
 * 100% Offline Context-Aware Japanese / Multilingual -> Hindi Anime Dialogue Translator.
 *
 * Features:
 * - Maintains a rolling 6-line dialogue context window so pronouns, character names, anime terms,
 *   sarcasm, humor, and emotional continuity are preserved instead of translating words in isolation.
 * - Supports both requested Hindi registers:
 *     A) Normal Conversational Hindi (सामान्य बोलचाल की हिंदी) — Default
 *     B) Shuddh Hindi (शुद्ध हिंदी)
 * - Uses on-device Gemma 3 1B IT Q4_K_M GGUF via `llamacpp-kotlin` when downloaded and device RAM
 *   allows (>= 3.5 GB), with automatic seamless fallback to on-device ML Kit offline neural models
 *   plus a Hindi register & anime terminology adapter so offline dubbing always works even on
 *   low-RAM phones.
 */
class HindiDubTranslator(private val context: Context) {

    private val mutex = Mutex()
    private val contextMemory = ArrayDeque<Pair<String, String>>(6)
    private val mlTranslators = ConcurrentHashMap<String, Translator>()

    private var llama: LlamaAndroid? = null
    private var llamaContextId: Int? = null
    private val genBuf = StringBuilder()
    @Volatile private var stopRequested = false

    private fun hasEnoughRamForLocalLlm(): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return true
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            // Require >= 3.4 GB total RAM and not currently in low-memory state
            info.totalMem >= 3_400_000_000L && !info.lowMemory
        }.getOrDefault(true)
    }

    suspend fun translateBatch(
        lines: List<DialogueInputLine>,
        style: HindiLanguageStyle,
        preferLocalLlm: Boolean
    ): List<TranslatedDialogueLine> = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext emptyList()

        val useLlm = preferLocalLlm &&
            HindiDubModelManager.isGemma3LlmReady(context) &&
            hasEnoughRamForLocalLlm()

        val translatedStrings: List<String> = if (useLlm) {
            val llmOut = translateBatchWithLocalLlm(lines, style)
            if (llmOut != null && llmOut.size == lines.size) {
                llmOut
            } else {
                translateBatchWithMlKitOffline(lines, style)
            }
        } else {
            translateBatchWithMlKitOffline(lines, style)
        }

        val results = lines.indices.map { i ->
            val input = lines[i]
            val hindi = postProcessHindi(translatedStrings[i], style)
            val emotion = inferEmotion(input.sourceText, hindi, input.rmsEnergy)
            synchronized(contextMemory) {
                if (contextMemory.size >= 6) contextMemory.removeFirst()
                contextMemory.addLast(input.speakerLabel to hindi)
            }
            TranslatedDialogueLine(
                sourceText = input.sourceText,
                hindiText = hindi,
                emotion = emotion
            )
        }
        results
    }

    fun clearContext() {
        synchronized(contextMemory) { contextMemory.clear() }
    }

    fun release() {
        releaseLlm()
        mlTranslators.values.forEach { runCatching { it.close() } }
        mlTranslators.clear()
        clearContext()
    }

    private fun releaseLlm() {
        runCatching {
            llamaContextId?.let { llama?.releaseContext(it) }
        }
        llamaContextId = null
        llama = null
    }

    // ---- Primary: Local GGUF Context-Aware LLM (Gemma 3 1B Q4_K_M) ----

    private fun ensureLlmLoaded(): Boolean {
        val modelFile = HindiDubModelManager.gemma3GgufFile(context)
        if (!modelFile.isFile) return false
        if (llama != null && llamaContextId != null) return true
        releaseLlm()
        return try {
            val engine = llama ?: LlamaAndroid(context.contentResolver).also { llama = it }
            val modelUri = Uri.fromFile(modelFile)
            val pfd = context.contentResolver.openFileDescriptor(modelUri, "r") ?: return false
            val fd = pfd.detachFd()
            val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)
            val cfg = mapOf<String, Any>(
                "model" to modelUri.toString(),
                "model_fd" to fd,
                "use_mmap" to true,
                "use_mlock" to false,
                "n_ctx" to 2048,
                "n_batch" to 256,
                "n_threads" to threads,
                "n_gpu_layers" to 0,
                "embedding" to false,
                "vocab_only" to false
            )
            val res = engine.startEngine(cfg) { tok ->
                if (tok.isNotEmpty()) {
                    var shouldStop = false
                    synchronized(genBuf) {
                        genBuf.append(tok)
                        if (!stopRequested) {
                            val cur = genBuf.toString()
                            if ("<end_of_turn>" in cur || "<eos>" in cur) {
                                stopRequested = true
                                shouldStop = true
                            }
                        }
                    }
                    if (shouldStop) {
                        val curId = llamaContextId
                        if (curId != null) {
                            CoroutineScope(Dispatchers.IO).launch {
                                runCatching { engine.stopCompletion(curId) }
                            }
                        }
                    }
                }
            } ?: return false
            val id = (res["contextId"] as? Number)?.toInt() ?: return false
            llamaContextId = id
            true
        } catch (t: Throwable) {
            releaseLlm()
            false
        }
    }

    /**
     * Runs one prompt through the local GGUF model and returns the generated text.
     * Tokens are delivered through the callback registered in [ensureLlmLoaded] into [genBuf].
     */
    private suspend fun generateWithLlama(
        engine: LlamaAndroid,
        ctxId: Int,
        prompt: String,
        maxTokens: Int
    ): String? {
        synchronized(genBuf) {
            genBuf.setLength(0)
            stopRequested = false
        }
        val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)
        val params = mapOf<String, Any>(
            "prompt" to prompt,
            "n_predict" to maxTokens,
            "n_threads" to threads,
            "temperature" to 0.25,
            "top_k" to 40,
            "top_p" to 0.88,
            "min_p" to 0.05,
            "penalty_repeat" to 1.08,
            "emit_partial_completion" to true,
            "stop" to listOf("<end_of_turn>", "<eos>")
        )
        return try {
            engine.launchCompletion(ctxId, params)
            val raw = synchronized(genBuf) { genBuf.toString() }
            raw.substringBefore("<end_of_turn>")
                .substringBefore("<eos>")
                .trim()
                .takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                runCatching { engine.stopCompletion(ctxId) }
            }
            throw e
        }
    }

    private suspend fun translateBatchWithLocalLlm(
        lines: List<DialogueInputLine>,
        style: HindiLanguageStyle
    ): List<String>? = mutex.withLock {
        if (!ensureLlmLoaded()) return null
        val engine = llama ?: return null
        val ctxId = llamaContextId ?: return null

        val styleRules = when (style) {
            HindiLanguageStyle.CONVERSATIONAL ->
                "Use Normal Conversational Hindi (सामान्य बोलचाल की हिंदी): natural everyday spoken Hindi, expressive anime tone, common everyday words, never textbook-stiff or literal."
            HindiLanguageStyle.SHUDDH ->
                "Use Shuddh Hindi (शुद्ध हिंदी): pure, grammatically rich standard Hindi vocabulary in Devanagari, avoid unnecessary English words, keep natural dramatic cadence."
        }

        val recentCtx = synchronized(contextMemory) {
            if (contextMemory.isEmpty()) ""
            else contextMemory.joinToString("\n") { (spk, text) -> "$spk: $text" }
        }

        val numberedInput = lines.mapIndexed { idx, line ->
            "${idx + 1}. [${line.speakerLabel}] ${line.sourceText.trim()}"
        }.joinToString("\n")

        val prompt = buildString {
            append("<start_of_turn>user\n")
            append("You are an expert anime Hindi dubbing scriptwriter.\n")
            append(styleRules).append('\n')
            append("Preserve character names, anime terminology, humor, sarcasm, and emotion. Keep each line natural to speak aloud and concise for lip-sync.\n")
            append("Output ONLY numbered Devanagari Hindi lines (1. ... 2. ...), one per input line, with NO extra commentary.\n")
            if (recentCtx.isNotBlank()) {
                append("\nRecent scene context:\n").append(recentCtx).append("\n")
            }
            append("\nDialogue to dub into Hindi:\n").append(numberedInput)
            append("\n<end_of_turn>\n<start_of_turn>model\n")
        }

        return runCatching {
            val raw = generateWithLlama(engine, ctxId, prompt, (lines.size * 56).coerceIn(128, 512))
            if (raw.isNullOrBlank()) null else parseNumberedHindiOutput(raw, lines.size)
        }.getOrNull()
    }

    private fun parseNumberedHindiOutput(raw: String, expected: Int): List<String>? {
        val map = LinkedHashMap<Int, String>()
        val lineRegex = Regex("""^\s*(\d+)[.):\-]\s*(.+)$""")
        for (rawLine in raw.lines()) {
            val m = lineRegex.find(rawLine.trim()) ?: continue
            val idx = m.groupValues[1].toIntOrNull() ?: continue
            if (idx in 1..expected) {
                val cleaned = m.groupValues[2]
                    .replace(Regex("""^\[[^\]]+]\s*"""), "")
                    .trim()
                if (cleaned.isNotBlank()) map[idx] = cleaned
            }
        }
        if (map.size < expected) return null
        return (1..expected).map { map[it].orEmpty() }
    }

    // ---- Fast Offline Fallback: ML Kit Neural Models + Anime/Hindi Register Adapter ----

    private suspend fun translateBatchWithMlKitOffline(
        lines: List<DialogueInputLine>,
        style: HindiLanguageStyle
    ): List<String> {
        val results = ArrayList<String>(lines.size)
        for (line in lines) {
            val cleanedSrc = line.sourceText.trim()
            if (cleanedSrc.isBlank()) {
                results.add("")
                continue
            }
            val srcLang = resolveMlKitSourceLang(cleanedSrc, line.sourceLangHint)
            if (srcLang == TranslateLanguage.HINDI) {
                results.add(cleanedSrc)
                continue
            }
            val translated = runCatching {
                val tr = getOrCreateMlTranslator(srcLang, TranslateLanguage.HINDI)
                awaitTask(tr.translate(cleanedSrc))
            }.getOrElse {
                // Pivot through English if direct pair wasn't cached
                runCatching {
                    val toEn = getOrCreateMlTranslator(srcLang, TranslateLanguage.ENGLISH)
                    val en = awaitTask(toEn.translate(cleanedSrc))
                    val toHi = getOrCreateMlTranslator(TranslateLanguage.ENGLISH, TranslateLanguage.HINDI)
                    awaitTask(toHi.translate(en))
                }.getOrDefault(cleanedSrc)
            }
            results.add(adaptRegister(translated, style))
        }
        return results
    }

    private suspend fun resolveMlKitSourceLang(text: String, hint: String): String {
        val normalizedHint = hint.lowercase().substringBefore('-')
        when (normalizedHint) {
            "ja", "jp" -> return TranslateLanguage.JAPANESE
            "en" -> return TranslateLanguage.ENGLISH
            "ko" -> return TranslateLanguage.KOREAN
            "zh" -> return TranslateLanguage.CHINESE
            "hi" -> return TranslateLanguage.HINDI
            "es" -> return TranslateLanguage.SPANISH
            "fr" -> return TranslateLanguage.FRENCH
            "de" -> return TranslateLanguage.GERMAN
        }
        // Quick script heuristic before ML Kit language ID
        if (text.any { it in '\u3040'..'\u30FF' }) return TranslateLanguage.JAPANESE
        if (text.any { it in '\u0900'..'\u097F' }) return TranslateLanguage.HINDI
        if (text.any { it in '\uAC00'..'\uD7AF' }) return TranslateLanguage.KOREAN
        val identified = runCatching {
            awaitTask(LanguageIdentification.getClient().identifyLanguage(text))
        }.getOrNull()
        return TranslateLanguage.fromLanguageTag(identified.orEmpty()) ?: TranslateLanguage.JAPANESE
    }

    private fun getOrCreateMlTranslator(src: String, dst: String): Translator {
        val key = "$src->$dst"
        return mlTranslators.getOrPut(key) {
            val opts = TranslatorOptions.Builder()
                .setSourceLanguage(src)
                .setTargetLanguage(dst)
                .build()
            Translation.getClient(opts)
        }
    }

    /**
     * Adapts phrasing register cleanly between Shuddh Hindi and Normal Conversational Hindi
     * while preserving anime honorifics & natural spoken Devanagari punctuation.
     */
    private fun adaptRegister(text: String, style: HindiLanguageStyle): String {
        var out = text.trim()
        if (style == HindiLanguageStyle.CONVERSATIONAL) {
            val replacements = listOf(
                "कृपया " to "प्लीज़ ",
                "धन्यवाद" to "शुक्रिया",
                "अत्यधिक" to "बहुत ज़्यादा",
                "शीघ्रता करें" to "जल्दी करो",
                "क्या आप ठीक हैं" to "क्या तुम ठीक हो",
                "मुझे क्षमा करें" to "सॉरी",
                "प्रतीक्षा करें" to "रुको ज़रा",
                "अविश्वसनीय" to "यकीन नहीं होता",
                "संभवतः" to "शायद",
                "परन्तु" to "लेकिन",
                "तथापि" to "फिर भी",
                "किन्तु" to "पर"
            )
            for ((formal, casual) in replacements) {
                out = out.replace(formal, casual)
            }
        } else {
            val replacements = listOf(
                "प्लीज़" to "कृपया",
                "सॉरी" to "क्षमा कीजिए",
                "थैंक्स" to "धन्यवाद",
                "ओके" to "ठीक है",
                "बॉस" to "प्रमुख",
                "टेंशन" to "चिंता",
                "प्रॉब्लम" to "समस्या",
                "फ़्रेंड" to "मित्र",
                "फ्रेंड" to "मित्र",
                "फ़ाइट" to "युद्ध",
                "पावर" to "शक्ति",
                "टाइम" to "समय",
                "रियली" to "सचमुच"
            )
            for ((casual, shuddh) in replacements) {
                out = out.replace(casual, shuddh)
            }
        }
        return out
    }

    private fun postProcessHindi(raw: String, style: HindiLanguageStyle): String {
        var cleaned = raw
            .replace(Regex("""^\s*["'「『]|["'」』]\s*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        cleaned = adaptRegister(cleaned, style)
        return cleaned
    }

    private fun inferEmotion(source: String, hindi: String, rmsEnergy: Float): DubEmotion {
        val combined = "$source $hindi"
        return when {
            combined.contains("?!") || combined.contains("!?") || combined.contains("？！") ->
                DubEmotion.SURPRISED
            source.trimEnd().endsWith("?") || source.trimEnd().endsWith("？") || hindi.trimEnd().endsWith("?") ->
                DubEmotion.QUESTION
            rmsEnergy in 0.001f..0.025f && (source.contains("...") || source.contains("…")) ->
                DubEmotion.WHISPER
            rmsEnergy > 0.16f && (combined.contains("!") || combined.contains("！")) ->
                if (Regex("""(कुत्ते|बकवास|मार|रुको|खत्म|चुप|बंद|ばか|くそ|てめ|やろ|許さ)""").containsMatchIn(combined)) {
                    DubEmotion.ANGRY
                } else {
                    DubEmotion.EXCITED
                }
            Regex("""(रो|दुख|दर्द|माफ़|सॉरी|अलविदा|ごめん|悲し|泣|さよなら)""").containsMatchIn(combined) ->
                DubEmotion.SAD
            Regex("""(डर|बचाओ|भागो|खतरा|こわ|助け|逃げ)""").containsMatchIn(combined) ->
                DubEmotion.FEARFUL
            combined.contains("!") || combined.contains("！") ->
                DubEmotion.EXCITED
            else -> DubEmotion.NEUTRAL
        }
    }

    private suspend fun <T> awaitTask(task: com.google.android.gms.tasks.Task<T>): T =
        suspendCancellableCoroutine { cont ->
            task.addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
        }
}
