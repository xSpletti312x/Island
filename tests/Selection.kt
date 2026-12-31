import app.dynamicisland.overlay.selectSession
import android.media.session.PlaybackState.*
fun main() = checkSelection()
fun checkSelection(){
 fun choose(vararg entries:Pair<String,Int?>)=selectSession(entries.toList(),{it.first=="A"},{it.second})?.first
 check(choose("B" to STATE_PAUSED)==null)
 check(choose("A" to STATE_PLAYING)=="A")
 repeat(200000){check(choose("A" to STATE_PAUSED)=="A")}
 check(choose("B" to STATE_PAUSED,"A" to STATE_PAUSED)=="A")
 check(choose("A" to STATE_PAUSED,"B" to STATE_PLAYING)=="B")
 check(choose("A" to STATE_BUFFERING)=="A")
 check(choose("A" to STATE_SKIPPING_TO_NEXT)=="A")
 check(choose("A" to STATE_STOPPED)==null)
 check(choose("A" to STATE_NONE)==null)
 check(choose("A" to STATE_ERROR)==null)
 check(choose("A" to null)==null)
 check(choose()==null)
 println("Selection checks passed")
}
