import app.dynamicisland.overlay.Fullscreen
fun main()=checkFullscreen()
fun checkFullscreen(){
 val state=Fullscreen()
 check(!state.hidden(0,false,true))
 check(state.hidden(1,false,false))
 check(state.hidden(60000,false,false))
 check(state.hidden(60799,false,true))
 check(!state.hidden(60800,false,true))
 check(state.hidden(60801,false,false))
 check(!state.hidden(60802,true,false))
 check(!state.hidden(60803,false,true))
 println("8 fullscreen checks passed")
}
