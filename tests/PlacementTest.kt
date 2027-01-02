import app.dynamicisland.overlay.IslandPlacement
fun main()=checkPlacement()
fun checkPlacement(){
 fun place(w:Int,desired:Int,expanded:Boolean=false,camera:Int=w/2)=IslandPlacement.place(w,desired,expanded,12,camera,96,132,116)
 check(place(412,148)==IslandPlacement.Placement(148,0))
 check(place(412,126)==IslandPlacement.Placement(126,0))
 check(place(360,148)==IslandPlacement.Placement(116,0))
 check(place(412,400,true)==IslandPlacement.Placement(388,0))
 check(place(412,148,camera=215)==IslandPlacement.Placement(130,9))
 for(w in 120..600){
  for(d in listOf(126,148,304,340,400))for(expanded in listOf(false,true)){
   for(camera in listOf(w/2-8,w/2,w/2+8)){
    val p=place(w,d,expanded,camera)
    check(p.width>0 && p.width<=w-24)
    val middle=w/2+p.x
    check(middle-p.width/2>=12 && middle+(p.width+1)/2<=w-12)
    if(expanded)check(p.x==0) else check(p.x==camera-w/2)
   }
  }
 }
 for(w in -2..30)check(place(w,148).width>=1)
 check(place(400,-1).width==1)
 println("Symmetric camera placement and narrow display checks passed")
}
