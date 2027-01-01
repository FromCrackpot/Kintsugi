package fromcrackpot.kintsugi.gameengine

import fromcrackpot.kintsugi.audio.Clip
import fromcrackpot.kintsugi.audio.PcmSink
import fromcrackpot.kintsugi.audio.Voice

// More than ever overlap: a voice this many plays old has ended.
private const val RECENT_VOICES = 32

/**
 * [Game]'s audio output: opens the sink at the first sound, uploads each distinct [Sound] once, and closes the sink
 * and stays silent for good at the sink's first failure. [muted] skips the sounds and stops those still playing.
 */
internal class Speaker(private val open: () -> PcmSink = ::PcmSink) : AutoCloseable {
    private var sink: PcmSink? = null
    private var silent = false
    private val clips = HashMap<Sound, Clip>()
    private val voices = ArrayDeque<Voice>()

    var muted = false
        set(value) {
            field = value
            if (!value) return
            voices.forEach { it.stop() }
            voices.clear()
        }

    fun play(sounds: Collection<Sound>) {
        if (sounds.isEmpty() || silent || muted) return
        try {
            val out = sink ?: open().also { sink = it }
            for (sound in sounds) {
                voices += clips.getOrPut(sound) { out.load(sound.pcm) }.play()
                if (voices.size > RECENT_VOICES) voices.removeFirst()
            }
        } catch (_: Exception) {
            close()
        }
    }

    override fun close() {
        silent = true
        clips.clear()
        voices.clear()
        sink?.close()
        sink = null
    }
}
