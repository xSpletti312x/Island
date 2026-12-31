package app.dynamicisland.overlay

object MediaFilter {
 const val SQUARE="dev.lelonio.square"
 const val INTERVAL=60000L
 fun matches(enabled:Boolean,all:Boolean,player:String,source:String,sameUser:Boolean,
             sameSession:Boolean,summary:Boolean,category:String?):Boolean =
  enabled && (all || source==SQUARE) && player==source && sameUser && sameSession &&
   !summary && (category==null || category=="transport" || category=="service")
}
