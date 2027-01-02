import app.dynamicisland.overlay.SecurityPolicy
import app.dynamicisland.overlay.Navigation

fun main()=checkSecurityPolicy()
fun checkSecurityPolicy(){
 for(i in 0..127){
  fun bit(n:Int)=i and n!=0
  val result=SecurityPolicy.enabled(bit(1),bit(2),bit(4),bit(8),bit(16),bit(32),bit(64))
  check(result==((i and 31)==31 && (!bit(32)||bit(64))))
 }
 for(i in 0..15){
  fun bit(n:Int)=i and n!=0
  check(SecurityPolicy.mayAct(bit(1),bit(2),bit(4),bit(8))==(i==15))
 }
 check(SecurityPolicy.trustedNavigation(Navigation.MAPS,true))
 check(!SecurityPolicy.trustedNavigation(Navigation.MAPS,false))
 check(!SecurityPolicy.trustedNavigation("untrusted.app",true))
 check(SecurityPolicy.trustedCall("dialer","dialer",true))
 check(!SecurityPolicy.trustedCall("other","dialer",true))
 check(!SecurityPolicy.trustedCall("dialer","dialer",false))
 check(!SecurityPolicy.trustedCall("dialer",null,true))
 check(SecurityPolicy.trustedTimer("com.google.android.deskclock",true))
 check(!SecurityPolicy.trustedTimer("com.google.android.deskclock",false))
 check(!SecurityPolicy.trustedTimer("untrusted.app",true))
 check(SecurityPolicy.safeText("A\u202eB\u2066C")=="ABC")
 check(SecurityPolicy.safeText("a".repeat(2000)).length==250)
 check(SecurityPolicy.safeText(null)=="")
 println("157 security policy checks passed")
}
