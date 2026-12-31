package app.dynamicisland.overlay

import android.app.NotificationManager
import android.content.*
import android.service.notification.NotificationListenerService

fun Context.restoreIsland(){
 if(prefs.getBoolean("on",true) &&
   getSystemService(NotificationManager::class.java)?.isNotificationListenerAccessGranted(listener)==true){
  runCatching {NotificationListenerService.requestRebind(listener)}
 }
}
class Restore:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  if(intent.action==Intent.ACTION_BOOT_COMPLETED || intent.action==Intent.ACTION_MY_PACKAGE_REPLACED)
   context.restoreIsland()
 }
}
