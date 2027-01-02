package app.dynamicisland.overlay

import android.app.Notification
import android.media.session.MediaController
import android.media.session.MediaSession
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

// Retain only transient notification keys and timing, never message text.
class MediaSnoozer(private val service:NotificationListenerService) {
 private val attempts=mutableMapOf<String,Long>()
 private var observed:MediaSession.Token?=null
 private var checkAfter=0L
 private var lastRequest=-MediaFilter.INTERVAL
 private var pending:String?=null
 private fun report(text:String){
  if(service.prefs.getString("filterStatusEn","")!=text)
   service.prefs.edit().putString("filterStatusEn",text).apply()
 }
 fun reset(){observed=null;checkAfter=0;pending=null;attempts.clear();lastRequest=-MediaFilter.INTERVAL}
 fun posted(n:StatusBarNotification){
  if(service.prefs.getBoolean("filter",false) && n.notification.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION)==true)
   checkAfter=0
 }
 fun removed(n:StatusBarNotification){
  if(n.key==pending){pending=null;report("The media card was removed from the notification list.")}
 }
 @Suppress("DEPRECATION")
 private fun token(n:Notification):MediaSession.Token? {
  val extras=n.extras?:return null
  return if(Build.VERSION.SDK_INT>=33)extras.getParcelable(Notification.EXTRA_MEDIA_SESSION,MediaSession.Token::class.java)
   else extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
 }
 fun update(player:MediaController) {
  val prefs=service.prefs
  if(!prefs.getBoolean("filter",false)){reset();return}
  val all=prefs.getBoolean("filterAll",true)
  val now=SystemClock.elapsedRealtime()
  if(now-lastRequest<15000L || (now<checkAfter && observed==player.sessionToken))return
  observed=player.sessionToken
  checkAfter=now+8000
  if(!all && player.packageName!=MediaFilter.SQUARE){report("Only Square is selected.");return}
  attempts.entries.removeAll{now-it.value>MediaFilter.INTERVAL*2}
  runCatching {
   val target=service.activeNotifications?.firstOrNull { sbn ->
    if(sbn.packageName!=player.packageName)return@firstOrNull false
    val n=sbn.notification
    if(n.visibility==Notification.VISIBILITY_SECRET)return@firstOrNull false
    MediaFilter.matches(true,all,player.packageName,sbn.packageName,
     sbn.user==android.os.Process.myUserHandle(),token(n)==player.sessionToken,
     n.flags and Notification.FLAG_GROUP_SUMMARY!=0,n.category,
     n.extras?.getString(Notification.EXTRA_TEMPLATE) in setOf("android.app.Notification\$MediaStyle","android.app.Notification\$DecoratedMediaCustomViewStyle"))
   }
   if(target==null){
    if(now-lastRequest>MediaFilter.INTERVAL)report("No matching media card found.")
    return
   }
   val last=attempts[target.key]
   if(last!=null && now-last<15000){
    checkAfter=last+15000
    if(now-last>1800)report("The media card is still visible or has reappeared.")
    return
   }
   attempts[target.key]=now
   pending=target.key
   lastRequest=now
   service.snoozeNotification(target.key,MediaFilter.INTERVAL)
   report("Snooze requested. Check your notifications.")
   checkAfter=now+2200
  }.onFailure {pending=null;report("Android blocked notification snoozing.")}
 }
}
