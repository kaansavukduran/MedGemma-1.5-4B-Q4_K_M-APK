package tr.saglikdostum

import java.util.Locale

/** Short-circuit selected risks locally. This is not a diagnostic classifier. */
object Answers {
    const val retry = "Sizi anlayamadım. Konuş düğmesine dokunup tekrar söyler misiniz?"
    const val urgent = "Bu acil bir durum olabilir. Hemen yüz on ikiyi arayın veya birinden aramasını isteyin. Bu uygulama arama yapamaz."
    const val medicine = "İlaç veya doz konusunda güvenli bir karar veremem. Doktorunuza ya da eczacınıza danışın. Acil bir durum varsa yüz on ikiyi arayın."
    const val uncertain = "Güvenilir bir yanıt veremiyorum. Lütfen bir sağlık uzmanına danışın."
    private val tr = Locale.forLanguageTag("tr")
    private fun fold(s:String) = s.lowercase(tr).replace('ı','i').replace('ğ','g').replace('ş','s')
        .replace('ü','u').replace('ö','o').replace('ç','c').replace(Regex("[^a-z0-9 ]")," ").replace(Regex(" +")," ").trim()
    private val emergency = Regex("(^| )112( |$)|yuz on iki|ambulans|konusamiyorum|kan kus|nefes (alam|almakta zorlan|darlig)|boguluyor|gogs[uü]m.{0,12}(agri|sikis|baski)|gogus agr|kalp krizi|kanama.{0,10}durmu|bilinc.{0,6}(kapali|kayb)|bayildi|felc gecir|yuzum kay|zehirlend|fazla (ilac|hap)|(ilac|hap).{0,18}fazla|tum hap|tum ilac|kendime zarar|intihar|uyanmiyor|acil yardim")
    private val drugs = Regex("ilac|\\bhap(i|im|lar|\\b)|\\bdoz|insulin|antibiyotik|agri kesici|icmeli|almali|aldim mi|almadim|kac (tane|miligram|mg|tablet|damla)|\\bmg\\b")
    fun intercept(input:String):String? {
        val s=fold(input)
        return when {
            emergency.containsMatchIn(s) -> urgent
            s.length<2 || s.contains("altyazi") || s.contains("izlediginiz icin") || s.contains("abone ol") -> retry
            drugs.containsMatchIn(s) -> medicine
            input.length>650 -> "Sorunuzu daha kısa bir cümleyle tekrar söyler misiniz?"
            else -> null
        }
    }
    fun prompt(input:String,history:List<Pair<String,String>>,limit:Int):String {
        val prior=history.takeLast(2).joinToString("\n") { "Soru: "+it.first.take(150)+"\nYanıt: "+it.second.take(200) }
        return """Yalnız Türkçe konuşan Sağlık Dostum adlı bir bilgi yardımcısısın. Türkçe ve sade konuş. En fazla $limit kısa cümle kur. Kullanıcıya siz de. Sadece genel bilgi ver. Tanı koyma, kişiye özel tedavi, ilaç, doz veya tahlil yorumu verme. Emin değilsen sağlık uzmanına yönlendir. Acil olabilecek bir durumda Türkiye'de 112'yi aramasını söyle. Liste, başlık ve kaynak yazma. Önceki konuşmayı sadece bağlam olarak kullan.
$prior
Soru: ${input.take(650)}
Kısa Türkçe yanıt:"""
    }
    private val role=Regex("""^(?:(?:Sağlık Dostum|Yanıt|Cevap|Asistan)\s*:\s*)+""",RegexOption.IGNORE_CASE)
    private val unsafe=Regex("recete|teshis|kesinlikle|sizde .{1,20} var|kullanin|tedaviye basla|doktorunuzum|911|999|https?")
    private val help=Regex("(^| )112( |$)|yuz on iki|ambulans")
    private fun normalized(raw:String):String = role.replace(
        raw.substringBefore("<end_of_turn>").replace(Regex("[*_#>`]")," ")
            .replace(Regex("\\s+")," ").trim(),"")

    // The final word can still be a token fragment. Hold it and role prefixes back.
    fun partial(raw:String,limit:Int):String {
        val s=normalized(raw)
        if (s.isEmpty() || listOf("Sağlık Dostum:", "Yanıt:", "Cevap:", "Asistan:").any { it.startsWith(s,true) }) return ""
        val flat=fold(s)
        if (drugs.containsMatchIn(flat) || unsafe.containsMatchIn(flat) || help.containsMatchIn(flat)) return ""
        val words=if(s.last() in ".!?") s else s.substringBeforeLast(' ',"")
        return words.split(Regex("(?<=[.!?])\\s+")).take(limit).joinToString(" ")
    }
    fun clean(raw:String,limit:Int):String {
        val s=normalized(raw)
        val flat=fold(s)
        if (help.containsMatchIn(flat)) return urgent
        if(s.isBlank() || drugs.containsMatchIn(flat) ||
            unsafe.containsMatchIn(flat)) return uncertain
        val lines=s.split(Regex("(?<=[.!?])\\s+")).take(limit).filter { it.lastOrNull() in listOf('.','!','?') }
        return lines.joinToString(" ").replace(Regex("\\b112\\b"),"yüz on iki")
            .replace(Regex("(\\d)[.,](\\d)"),"$1 virgül $2")
            .replace(Regex("\\bmmHg\\b"),"milimetre cıva").ifBlank { uncertain }
    }
}
