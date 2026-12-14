package za.co.pcremote.controller.keyboard

import java.util.Locale

/** Small offline vocabulary. Only completed words explicitly typed here are learned. */
internal class WordSuggestions(saved: String = "") {
    private val learned = linkedMapOf<String, Int>()
    // Only built-in vocabulary can stay muted. Never retain a deleted personal spelling.
    private val muted = mutableSetOf<String>()
    init {
        saved.lineSequence().take(600 + common.size).forEach { line ->
            if (line.startsWith("!") && line.drop(1) in index) {
                muted.add(line.drop(1))
                return@forEach
            }
            val parts=line.split('\t'); val word=parts.firstOrNull().orEmpty()
            val count=parts.getOrNull(1)?.toIntOrNull()?:0
            if(valid(word)&&count>0) learned[word]=count.coerceAtMost(10000)
        }
    }
    fun learn(word: String) {
        val key=word.lowercase(Locale.ROOT)
        if(!valid(key))return
        muted.remove(key)
        learned[key]=((learned[key]?:0)+1).coerceAtMost(10000)
        if(learned.size>500)learned.minByOrNull { it.value }?.key?.let { learned.remove(it) }
    }
    fun forget(word: String) {
        val key = word.lowercase(Locale.ROOT)
        learned.remove(key)
        if (key in index) muted.add(key)
    }
    fun replace(word: String, replacement: String, fromRecents: Boolean) {
        val key = word.lowercase(Locale.ROOT)
        val next = replacement.lowercase(Locale.ROOT)
        if (!valid(next) || !valid(key) || key == next) return
        val count = learned[key]
        forget(key)
        muted.remove(next)
        // A correction to a session-only entry must stay session-only.
        if (count != null) learned[next] = maxOf(count, learned[next] ?: 0)
        else if (!fromRecents) learn(next)
    }
    fun saved()=(learned.entries.map { "${it.key}\t${it.value}" } + muted.map { "!$it" }).joinToString("\n")
    fun suggest(prefix: String, personal: Boolean = true): List<String> {
        if(prefix.isNotEmpty()&&!valid(prefix,1))return emptyList()
        val key=prefix.lowercase(Locale.ROOT)
        val ranked = ArrayList<String>(3)
        if (personal) {
            learned.keys.asSequence().filter { it != key && it.startsWith(key) }
                .sortedWith(compareByDescending<String> { learned[it] ?: 0 }
                    .thenBy { index[it] ?: Int.MAX_VALUE }.thenBy { it })
                .take(3).forEach { ranked.add(it) }
        }
        for (candidate in common) {
            if (ranked.size == 3) break
            if (candidate != key && candidate.startsWith(key) && candidate !in ranked &&
                (!personal || candidate !in muted)) ranked.add(candidate)
        }
        return ranked.map { word ->
            when {
                prefix.length>1&&prefix.all { !it.isLetter()||it.isUpperCase() } -> word.uppercase(Locale.ROOT)
                prefix.firstOrNull()?.isUpperCase()==true -> word.replaceFirstChar { it.titlecase(Locale.ROOT) }
                else -> word
            }
        }
    }
    companion object {
        fun prefix(text: String)=text.takeLastWhile { it.isLetter()||it=='\''||it=='’' }.takeIf { it.length<=40 }.orEmpty()
        private fun valid(word: String, minimum:Int=2)=word.length in minimum..40&&word.first().isLetter()&&word.last().isLetter()&&word.all { it.isLetter()||it=='\''||it=='’' }
        private val common=("way wait walk want watch water was we what when where why who with will well would work world wow hello hi how have here home help happy hey hope he her his him good going great go get got gone morning my me mine message more meet much make may minutes maybe mom okay on out one our over of or off open other you your yes yeah yesterday yet to today the this there they then tomorrow tonight time two thanks thank together that typing test see soon so sure serame six send sorry sounds sweet smooth speed still can come could call cool chat check clear am at are and about a after all again an as awesome best back be busy but by better beautiful bye do don’t done day dear did dinner drive down every everything everyone evening for from fine first friend fast food feel fun I in it it’s is if into just join keep keyboard know later love look like let let’s lunch last left long need no now new nice next please phone people plan pretty quick really right read run ready very up us under " +
            "the to and you that have for with this can will your what are please thanks hello yes okay good " +
            "morning night today tomorrow yesterday later now soon time want need like know think come going home work " +
            "call message send see help thank sorry welcome great how where when why who which about after again also " +
            "always another answer anything because before better both bring busy check clear close computer connect " +
            "could day did different does done down each easy email enough even every everything example family fast " +
            "file find fine first folder friend from get give happy here hope house important inside just keep keyboard " +
            "last leave left let link list little live look love make many meet more most much music name never next " +
            "nice not nothing number off once one only open other our out over people phone photo picture place play " +
            "problem ready really remember right same save screen select share should show simple something start still " +
            "stop sure take talk tell text then there these thing those through together too transfer try two typing " +
            "under understand until update use very video wait way week well were while wish without word would write " +
            "wrong year yourself myself myself I'm I'll it's don't can't isn't let's we've you're that's").split(' ').map { it.lowercase(Locale.ROOT) }.distinct()
        private val index = common.withIndex().associate { it.value to it.index }
    }
}
