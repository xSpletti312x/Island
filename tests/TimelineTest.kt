import app.dynamicisland.overlay.*
fun main() = checkTimelineTest()
fun checkTimelineTest(){
 check(clockText(65000)=="1:05")
 check(clockText(3661000)=="1:01:01")
 check(clockText(-1)=="–:––")
 check(positionAt(10000,1000,5000,0f,60000)==10000L)
 check(positionAt(10000,1000,5000,1.5f,60000)==16000L)
 check(positionAt(10000,1000,5000,1f,12000)==12000L)
 check(positionAt(10000,0,5000,1f,0)==10000L)
 check(positionAt(-1,1000,5000,1f,60000)==-1L)
 check(targetAt(240000,5000)==120000L)
 check(targetAt(240000,11000)==240000L)
 check(targetAt(240000,-1)==0L)
 check(positionAt(10000,1000,5000,Float.NaN,60000)==10000L)
 check(positionAt(10000,1000,5000,Float.POSITIVE_INFINITY,60000)==10000L)
 println("13 timeline checks passed")
}
