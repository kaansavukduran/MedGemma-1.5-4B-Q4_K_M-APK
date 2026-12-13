package tr.saglikdostum

import android.content.Context
import ai.onnxruntime.*
import java.io.DataInputStream
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.Locale
import kotlin.math.*

enum class Speaker(val label:String, val file:String) {
    EGE("Ege","ege"), SERDAR("Serdar","serdar"), AYSE("Ayşe","ayse"), DFKI("DFKI","dfki")
}

/** Local Turkish graphemes to the IPA alphabet used by Seslen. */
internal object Reading {
    private const val vowels="aeıioöuüâîû"
    private val digits="sıfır bir iki üç dört beş altı yedi sekiz dokuz".split(' ')
    private val tens="sıfır on yirmi otuz kırk elli altmış yetmiş seksen doksan".split(' ')
    private fun number(n:Int):String=when {
        n<10 -> digits[n]
        n<100 -> tens[n/10]+if(n%10==0) "" else " "+digits[n%10]
        n<1000 -> (if(n<200) "" else digits[n/100]+" ")+"yüz"+if(n%100==0) "" else " "+number(n%100)
        else -> (if(n<2000) "" else number(n/1000)+" ")+"bin"+if(n%1000==0) "" else " "+number(n%1000)
    }
    fun ipa(text:String):String {
        val clean=text.lowercase(Locale.forLanguageTag("tr")).replace("%"," yüzde ")
            .replace("’","").replace("'","").replace(Regex("[0-9]+")) {
                if(it.value.length>6 || it.value.startsWith('0')) it.value.map { c -> digits[c-'0'] }.joinToString(" ")
                else number(it.value.toInt())
            }
        return Regex("[a-zçğıöşüâîû]+|[.,;!?:…]").findAll(clean).joinToString(" ") { word(it.value) }
            .replace(Regex(" ([.,;!?:…])"),"$1")
    }
    private fun word(w:String):String {
        val positions=w.indices.filter { w[it] in vowels }
        if(positions.isEmpty()) return w
        val stressed=when {
            w in listOf("mi","mı","mu","mü","musunuz","misiniz","da","de","ve") -> -1
            w in listOf("merhaba","türkiye","ankara","bugün","nasıl","şimdi","sonra") -> 0
            w.endsWith("yor") && positions.size>1 -> positions[positions.lastIndex-1]
            else -> positions.last()
        }
        val mark=if(stressed>0 && w[stressed-1] !in vowels && w[stressed-1]!='ğ') stressed-1 else stressed
        return buildString {
            var prev='a'
            for((i,c) in w.withIndex()) {
                if(i==mark) append('ˈ')
                if(c in vowels) prev=c
                val next=w.getOrNull(i+1) ?: ' '
                val soft=(if(next in vowels) next else prev) in "eiöüâîû"
                append(when(c) {
                    'c'->"dʒ"; 'ç'->"tʃ"; 'ı'->"ɯ"; 'j'->"ʒ"; 'ö'->"ø"; 'r'->"ɾ"
                    'ş'->"ʃ"; 'ü'->"y"; 'y'->"j"; 'â'->"aː"; 'î'->"iː"; 'û'->"uː"
                    'ğ'->if(next in vowels) "" else "ː"
                    'k'->if(soft) "c" else "k"
                    'g'->if(soft) "ɟ" else "ɡ"
                    'l'->if(soft) "l" else "ɫ"
                    else -> c.toString()
                })
            }
        }
    }
}

/** Two-stage Seslen inference. Confined to the speech worker. */
internal object Seslen {
    private val env by lazy { OrtEnvironment.getEnvironment() }
    private var encoder:OrtSession?=null
    private var decoder:OrtSession?=null
    private var symbols=emptyMap<Char,Long>()
    fun close() {
        encoder?.close(); encoder=null
        decoder?.close(); decoder=null
    }
    private fun load(c:Context,name:String)=OrtSession.SessionOptions().use {
        it.setIntraOpNumThreads(3)
        it.setInterOpNumThreads(1)
        it.setCPUArenaAllocator(false)
        it.setMemoryPatternOptimization(false)
        it.addConfigEntry("session.intra_op.allow_spinning","0")
        env.createSession(File(c.filesDir,name).absolutePath,it)
    }
    private fun floats(data:FloatArray,vararg dims:Long)=OnnxTensor.createTensor(env,FloatBuffer.wrap(data),dims)

    fun speak(c:Context,text:String,speed:Float,speaker:Speaker):ShortArray {
        if(symbols.isEmpty()) symbols=c.assets.open("seslen/symbols.tsv").bufferedReader().useLines { lines ->
            lines.associate { it.first() to it.substringAfter('\t').toLong() }
        }
        val ipa=Reading.ipa(text).filter { it in symbols }
        require(ipa.length in 1..480)
        val tokens=LongArray(ipa.length+2)
        ipa.forEachIndexed { i,ch -> tokens[i+1]=symbols.getValue(ch) }
        val style=DataInputStream(c.assets.open("seslen/"+speaker.file+".dat")).use { input ->
            FloatArray(256) { input.readFloat() }
        }
        val n=tokens.size.toLong()
        val first=encoder ?: load(c,"metin.onnx").also { encoder=it }
        OnnxTensor.createTensor(env,LongBuffer.wrap(tokens),longArrayOf(1,n)).use { ids ->
            floats(style,1,256).use { ref ->
                first.run(mapOf("tokens" to ids,"stil" to ref)).use { result ->
                    val duration=(result[2] as OnnxTensor).floatBuffer
                    val times=IntArray(tokens.size) { (duration[it]/speed).roundToInt().coerceIn(1,40) }
                    times[0]=min(4,times[0])
                    val frames=times.sum()
                    require(frames in 2..800)
                    val matrix=FloatArray(tokens.size*frames)
                    var start=0
                    for(i in times.indices) repeat(times[i]) { matrix[i*frames+start++]=1f }
                    val last=ipa.indexOfLast { it.isLetter() }+1
                    val end=(times.take(last+1).sum()+2)*600
                    val second=decoder ?: load(c,"ses.onnx").also { decoder=it }
                    floats(matrix,1,n,frames.toLong()).use { alignment ->
                        floats(style.copyOfRange(128,256),1,128).use { s ->
                            floats(style.copyOf(128),1,128).use { r ->
                                floats(floatArrayOf(1f),1).use { unit ->
                                    floats(FloatArray(tokens.size),1,n).use { curve ->
                                        val args=mapOf("d" to result[0] as OnnxTensor,"t_en" to result[1] as OnnxTensor,
                                            "hiza" to alignment,"s" to s,"ref" to r,"perde" to unit,"tonlama" to unit,"egri" to curve)
                                        second.run(args).use { audio ->
                                            return convert((audio[0] as OnnxTensor).floatBuffer,end)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 24 kHz float to the shared 22.05 kHz mono output, with a short fade at each edge.
    private fun convert(wave:FloatBuffer,end:Int):ShortArray {
        val count=min(wave.remaining()-50,end)
        require(count>240)
        var peak=0f
        for(i in 0 until count) peak=max(peak,abs(wave[i]))
        require(peak.isFinite() && peak>0.001f)
        val gain=29000f/max(0.1f,peak)
        val length=(count-1)*147/160
        return ShortArray(length) { i ->
            val j=i*160/147
            val frac=(i*160%147)/147f
            val fade=minOf(i,length-i-1,110)/110f
            ((wave[j]*(1-frac)+wave[j+1]*frac)*fade*gain).roundToInt().toShort()
        }
    }
}
