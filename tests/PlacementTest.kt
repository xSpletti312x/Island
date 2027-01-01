import app.dynamicisland.overlay.IslandPlacement
fun main(){
 fun place(w:Int,desired:Int,expanded:Boolean=false)=IslandPlacement.place(w,desired,expanded,12,10,90,116,116)
 check(place(412,168)==IslandPlacement.Placement(168,-10))
 check(place(412,132)==IslandPlacement.Placement(132,-10))
 check(place(360,168)==IslandPlacement.Placement(148,-10))
 check(place(412,400,true)==IslandPlacement.Placement(388,0))
 for(w in 120..600){
  for(d in listOf(132,168,304,340,400))for(expanded in listOf(false,true)){
   val p=place(w,d,expanded)
   check(p.width>0 && p.width<=w-24)
   check(p.x<=0 && p.x>=-10)
   check(p.width/2+kotlin.math.abs(p.x)<=w/2-12)
   if(expanded)check(p.x==0)
  }
 }
 println("Placement checks passed")
}
