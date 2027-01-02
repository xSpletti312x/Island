package app.dynamicisland.overlay

fun clockText(ms:Long):String {
 if(ms<0)return "–:––"
 val seconds=ms/1000
 val minutes=seconds/60
 fun two(value:Long)=value.toString().padStart(2,'0')
 val prefix=if(minutes>=60)"${minutes/60}:${two(minutes%60)}" else minutes.toString()
 return "$prefix:${two(seconds%60)}"
}
fun positionAt(position:Long,stamp:Long,now:Long,speed:Float,duration:Long):Long {
 if(position<0)return -1
 val delta=if(stamp>0 && now>stamp && speed.isFinite())(now-stamp)*speed.toDouble() else 0.0
 return (position+delta).toLong().coerceIn(0L,if(duration>0)duration else Long.MAX_VALUE)
}
fun targetAt(duration:Long,progress:Int)=
 (duration.coerceAtLeast(0L)*(progress.coerceIn(0,10000)/10000.0)).toLong()
