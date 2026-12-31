import app.dynamicisland.overlay.MediaFilter
fun main() = checkFilter()
fun checkFilter(){
 val square=MediaFilter.SQUARE
 var count=0
 for(pkg in listOf(square,"other.app"))
 for(i in 0..63)
 for(category in listOf(null,"transport","service","msg","call","email","alarm")){
  fun bit(n:Int)=i and n!=0
  val result=MediaFilter.matches(bit(1),bit(2),pkg,if(bit(4))pkg else "foreign.app",bit(8),bit(16),bit(32),category)
  val expected=(i==31 || (i==29 && pkg==square)) && category !in setOf("msg","call","email","alarm")
  check(result==expected)
  count++
 }
 println("$count filter cases passed")
}
