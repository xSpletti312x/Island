import app.dynamicisland.overlay.allowedAction

fun main() = checkActions()
fun checkActions(){
 for(i in 0..31){
  fun bit(n:Int)=i and n!=0
  val accepted=allowedAction(bit(1),bit(2),"a",if(bit(4))"a" else "b",
    bit(8),if(bit(16))"a" else null)
  check(accepted == (i in listOf(6,22,30)))
 }
 check(!allowedAction(false,true,"a",null,false,null))
 println("33 action checks passed")
}
