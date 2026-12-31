package app.dynamicisland.overlay

object Navigation {
 const val MAPS="com.google.android.apps.maps"
 private val distance=Regex("""(?i)\b\d+(?:[.,]\d+)?\s*(?:km|m|mi|ft|meter|meters|feet|miles)\b""")
 private val direction=Regex("""(?i)\b(links|rechts|geradeaus|abbiegen|ausfahrt|kreisverkehr|wenden|turn|exit|roundabout|straight|keep left|keep right)\b""")
 private val stop=Regex("""(?i)(navigation (beenden|stoppen)|route beenden|exit navigation|stop navigation|end navigation)""")
 private val channel=Regex("""(?i)(navigation|turn.by.turn|^nav$)""")
 private val spaces=Regex("""[\s\u00a0\u202f]+""")
 data class Route(val title:String,val detail:String,val badge:String,val rank:Int)
 fun parse(maps:Boolean,category:Boolean,ongoing:Boolean,channelId:String,fields:List<String>,actions:List<String>):Route?{
  if(!category && !maps)return null
  val lines=fields.map{spaces.replace(it.take(250)," ").trim()}.filter{it.isNotBlank()}.distinct()
  val turn=lines.firstOrNull{direction.containsMatchIn(it)}
  val dist=distance.find(lines.joinToString(" "))?.value
  val exit=actions.any{stop.containsMatchIn(it)}
  val navChannel=channel.containsMatchIn(channelId)
  if(!category && !exit && !(ongoing && (navChannel || dist!=null || turn!=null)) &&
     !(navChannel && (dist!=null || turn!=null)))return null
  val title=turn ?: lines.firstOrNull{!distance.matches(it)} ?: "Navigation"
  val detail=lines.filter{it!=title}.take(2).joinToString(" · ").ifBlank{if(maps)"Google Maps" else "Route active"}
  return Route(title,detail,dist?:"Route",(if(ongoing)8 else 0)+(if(exit)4 else 0)+(if(dist!=null)2 else 0)+(if(turn!=null)1 else 0))
 }
}
