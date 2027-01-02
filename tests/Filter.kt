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
  val expected=(i==31 || (i==29 && pkg==square)) && category=="transport"
  check(result==expected)
  count++
 }
 check(MediaFilter.matches(true,true,square,square,true,true,false,"service",true))
 check(MediaFilter.matches(true,true,square,square,true,true,false,null,true))
 check(!MediaFilter.matches(true,true,square,square,true,true,false,"msg",true))
 check(!MediaFilter.matches(true,true,square,square,true,false,false,"service",true))
 println("$count filter cases plus 4 verified media style checks passed")
}
