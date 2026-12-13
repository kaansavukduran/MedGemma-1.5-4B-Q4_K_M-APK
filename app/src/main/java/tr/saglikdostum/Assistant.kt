package tr.saglikdostum

import android.content.Context

internal class Assistant(
    private val app:Context, private val choice:ChatModel, private val size:ReplySize,
    private val window:Int, private val creativity:Float, private val threads:()->Int,
    private val checkTurn:()->Unit, private val progress:(String)->Unit
) {
    private fun generate(prompt:String,images:List<Llm.Image>,think:Boolean=false,
                         partial:((String,Int)->Unit)?=null):String {
        checkTurn()
        val raw=try {
            Answers.withThinkingRetry(think) { thinking ->
                checkTurn()
                Llm.runModel(prompt,if(partial==null) 256 else size.tokens,threads(),thinking,images,window,
                    if(partial==null) 0f else creativity,partial)
            }
        } finally { images.forEach { it.rgb.fill(0) } }
        checkTurn()
        return Answers.clean(raw).ifEmpty { throw InputError("Yanıt alınamadı. Soruyu kısaltıp tekrar deneyin.") }
    }

    fun answer(question:String,file:Attachment?,history:List<Pair<String,String>>,note:String,
               think:Boolean,partial:(String,Int)->Unit):String {
        val count=Llm::count
        val fullPdf=file?.pdf!=null && (file.allPages || file.count==1)
        val pictures=if(fullPdf) emptyList() else file?.pictures.orEmpty()
        val room=window-size.tokens-384-pictures.size*450
        val base=Answers.prompt(question,emptyList(),size,note,null,pictures.size,room,count)
        val space=room-count(base)-96
        var document=file?.text
        if(document!=null || fullPdf) {
            if(space<640) throw InputError("Dosya için yer kalmadı. Soruyu kısaltın veya 16K seçin.")
            val instructions=Answers.base+" "+Answers.source+
                "\nİstek: $question\nBu bölümden isteği yanıtlamak için gereken bilgileri kısa notlar halinde çıkar. Sayıları ve adları koru."
            fun summarize(data:String,images:List<Llm.Image> = emptyList()) =
                generate("$instructions\nBölüm:\n$data",images)
            // Keep bounded batches of notes, even for PDFs with hundreds of pages.
            val notes=mutableListOf<String>()
            fun add(part:String) {
                checkTurn()
                notes.add(part)
                if(notes.size>=16) {
                    val batch=notes.joinToString("\n")
                    notes.clear()
                    notes.addAll(Answers.chunks(batch,space,count).map { summarize(it) })
                }
            }
            if(fullPdf && file!=null) {
                progress("PDF metnini okuyorum…")
                document=Attachments.read(app,checkNotNull(file.pdf)) { i,bitmap ->
                    checkTurn()
                    progress("PDF · ${i+1} / ${file.count}")
                    val summary=generate("Read this page. Transcribe all visible names, places, numbers and relevant text exactly. Do not invent or translate words.\nQuestion: $question",listOf(file.image(app,choice.projector,bitmap)))
                    add("Sayfa ${i+1}: $summary")
                }.text
            }
            if(document!=null && count(document)>space) {
                val sections=Answers.chunks(document,space,count)
                sections.forEachIndexed { i,text ->
                    progress("Bölüm ${i+1} / ${sections.size}")
                    add(summarize(text))
                }
            }
            if(notes.isNotEmpty()) {
                progress("Notları birleştiriyorum…")
                var text=notes.joinToString("\n")
                while(count(text)>space) {
                    checkTurn()
                    val reduced=Answers.chunks(text,space,count).joinToString("\n") { summarize(it) }
                    if(count(reduced)>=count(text)) throw InputError("Notlar sığmadı. 16K seçin veya soruyu kısaltın.")
                    text=reduced
                }
                document=text
            }
        }
        checkTurn()
        val prompt=Answers.prompt(question,history,size,note,document,pictures.size,room,count)
        progress("")
        return generate(prompt,pictures.map { file!!.image(app,choice.projector,it) },think,partial)
    }
}
