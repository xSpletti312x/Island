import app.dynamicisland.overlay.Navigation
fun main()=checkRoutes()
fun checkRoutes(){
 fun maps(text:String,channel:String="",ongoing:Boolean=true)=Navigation.parse(true,false,ongoing,channel,listOf(text),emptyList())
 check(maps("In 300 m rechts abbiegen")?.badge=="300 m")
 check(maps("In 1,2 km links")?.badge=="1,2 km")
 check(maps("100m","navigation",false)?.badge=="100m")
 check(maps("Auf der B9 bleiben","navigation")!=null)
 check(maps("Parkplatz gespeichert")==null)
 check(maps("Restaurant in 500 m","reviews",false)==null)
 check(Navigation.parse(false,false,true,"navigation",listOf("100 m"),emptyList())==null)
 check(Navigation.parse(false,true,false,"",listOf("In 700 ft turn right"),emptyList())?.badge=="700 ft")
 check(Navigation.parse(true,false,false,"",listOf("B9"),listOf("Navigation beenden"))!=null)
 check(Navigation.parse(true,true,true,"",listOf("300 m","Links abbiegen","4 km"),emptyList())?.title=="Links abbiegen")
 check(Navigation.parse(true,true,true,"",emptyList(),emptyList())?.badge=="Route")
 println("11 navigation checks passed")
}
