package app.dynamicisland.overlay

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.media.*
import android.os.*
import android.service.notification.StatusBarNotification
import android.telecom.TelecomManager
import android.telephony.TelephonyManager

data class Notice(val kind:String,val title:String,val detail:String,val badge:String,
 val open:PendingIntent?=null,val buttons:List<Pair<String,PendingIntent>> = emptyList(),
 val sourceKey:String?=null)

object RouteStatus {
 var message="No active route detected yet."
}

class Modes(private val ctx:Context,private val refresh:()->Unit,private val authorized:()->Boolean){
 private val audio=ctx.getSystemService(AudioManager::class.java)
 private val telecom=ctx.getSystemService(TelecomManager::class.java)
 private var phones:Boolean?=null
 private var audioRegistered=false
 private var headphoneUntil=0L
 private var since=0L
 private var enabled=-1
 private var scanLocked=false
 private var scanDialer:String?=null
 private data class Call(val key:String,val ringing:Boolean,val start:Long,
  val open:PendingIntent?,val buttons:List<Pair<String,PendingIntent>>)
 private data class Route(val key:String,val route:Navigation.Route,val postTime:Long,val open:PendingIntent?)
 private data class Timer(val key:String,val source:String,val end:Long,val open:PendingIntent?)
 private var call:Call?=null
 private var nav:Route?=null
 private var timer:Timer?=null
 private var dirty=true
 private var scanAt=0L

 fun clear(){
  call=null;nav=null;timer=null;dirty=true;since=0;headphoneUntil=0
  RouteStatus.message="No active island."
 }
 fun changed(){dirty=true}
 private fun StatusBarNotification.action(target:PendingIntent?,locked:Boolean,dialer:String?=null):PendingIntent?{
  return target?.takeIf{
   it.creatorUid==uid &&
    allowedAction(locked,it.creatorUserHandle==android.os.Process.myUserHandle(),packageName,
     it.creatorPackage,notification.category==Notification.CATEGORY_CALL,dialer)
  }
 }
 private fun extract(s:StatusBarNotification):Navigation.Route?{
  val n=s.notification
  val category=n.category==Notification.CATEGORY_NAVIGATION
  val extras=n.extras
  val fields=mutableListOf<String>()
  if(Build.VERSION.SDK_INT>=36)n.shortCriticalText?.let{fields.add(SecurityPolicy.safeText(it))}
  for(k in listOf(Notification.EXTRA_TITLE,Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT,
    Notification.EXTRA_TITLE_BIG,Notification.EXTRA_SUB_TEXT,Notification.EXTRA_SUMMARY_TEXT,
    Notification.EXTRA_INFO_TEXT))extras?.getCharSequence(k)?.let{fields.add(SecurityPolicy.safeText(it))}
  extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.take(6)?.forEach{fields.add(SecurityPolicy.safeText(it))}
  return Navigation.parse(true,category,s.isOngoing || n.flags and Notification.FLAG_FOREGROUND_SERVICE!=0,
   SecurityPolicy.safeText(n.channelId,120),fields,n.actions.orEmpty().take(12).map{SecurityPolicy.safeText(it.title,80)})
 }
 private val callback=object:AudioDeviceCallback(){
  override fun onAudioDevicesAdded(addedDevices:Array<AudioDeviceInfo>){runCatching{inspect()}}
  override fun onAudioDevicesRemoved(removedDevices:Array<AudioDeviceInfo>){runCatching{inspect()}}
 }
 fun start(){
  if(audioRegistered)return
  runCatching{inspect();audio?.registerAudioDeviceCallback(callback,Handler(Looper.getMainLooper()));audioRegistered=audio!=null}
 }
 fun stop(){if(audioRegistered)runCatching{audio?.unregisterAudioDeviceCallback(callback)};audioRegistered=false;phones=null;clear()}
 private fun inspect(){
  if(!authorized() || !ctx.prefs.getBoolean("phones",true)){phones=null;headphoneUntil=0;return}
  val plugged=audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.any{
   when(it.type){
    AudioDeviceInfo.TYPE_WIRED_HEADSET,AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,AudioDeviceInfo.TYPE_BLE_HEADSET,
    AudioDeviceInfo.TYPE_USB_HEADSET,AudioDeviceInfo.TYPE_HEARING_AID->true
    else->false
   }
  } ?: false
  if(phones!=plugged){
   val initial=phones==null
   phones=plugged
   if((!initial||plugged)&&ctx.prefs.getBoolean("on",true)&&ctx.prefs.getBoolean("phones",true)){
    headphoneUntil=SystemClock.elapsedRealtime()+5500
    refresh()
   }
  }
 }

 private fun scan(all:Array<StatusBarNotification>,locked:Boolean,dialer:String?){
  call=null;nav=null;timer=null
  var mapsVisible=false
  for(s in all){
   // A bad or incompatible notification must not prevent processing the others.
   runCatching {
    val sameProfile=s.user==android.os.Process.myUserHandle()
    if(!sameProfile)return@runCatching
    val n=s.notification
    if(n.flags and Notification.FLAG_GROUP_SUMMARY!=0)return@runCatching
    if(locked && n.visibility==Notification.VISIBILITY_SECRET)return@runCatching
    if(enabled and 2!=0 && SecurityPolicy.trustedNavigation(s.packageName,sameProfile)){
     mapsVisible=true
     // Never read or retain actual route text while the device is locked.
     val info=if(locked){
      if(n.category==Notification.CATEGORY_NAVIGATION && s.isOngoing)
       Navigation.Route("Navigation","Route active","Route",1) else null
     }else extract(s)
     val old=nav
     if(info!=null && (old==null || info.rank>old.route.rank ||
       (info.rank==old.route.rank && s.postTime>old.postTime)))
      nav=Route(s.key,info,s.postTime,s.action(n.contentIntent,locked))
    }
    if(enabled and 1!=0 && SecurityPolicy.trustedCall(s.packageName,dialer,sameProfile) &&
       n.category==Notification.CATEGORY_CALL &&
       (s.isOngoing || n.fullScreenIntent!=null ||
        n.extras?.getString(Notification.EXTRA_TEMPLATE)=="android.app.Notification\$CallStyle")){
     val acts=if(!locked)n.actions.orEmpty().take(12).mapNotNull{a->
      val target=s.action(a.actionIntent,false,dialer)?:return@mapNotNull null
      val label=when(SecurityPolicy.safeText(a.title,80).trim().lowercase()){
       "annehmen","answer","accept"->"Answer"
       "ablehnen","decline","reject"->"Decline"
       "auflegen","beenden","hang up","end call","anruf beenden"->"End call"
       else->return@mapNotNull null
      }
      label to target
     }.distinctBy{it.first}.take(2) else emptyList()
     val ringing=acts.any{it.first=="Answer"} || n.extras?.getInt("android.callType")==1
     val start=if(n.extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)==true)n.`when` else 0
     call=Call(s.key,ringing,start,s.action(n.contentIntent,locked,dialer),acts)
    }
    if(enabled and 4!=0 && SecurityPolicy.trustedTimer(s.packageName,sameProfile) &&
       s.isOngoing && n.extras?.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN)==true &&
       n.`when`>System.currentTimeMillis() && n.category!=Notification.CATEGORY_TRANSPORT)
     timer=Timer(s.key,s.packageName,n.`when`,s.action(n.contentIntent,locked))
   }
  }
  RouteStatus.message=when{
   enabled and 2==0->"Navigation is off."
   nav!=null->"Google Maps · Route detected"
   mapsVisible->"Google Maps detected. No active directions yet."
   else->"No directions yet. Start navigation and allow Google Maps notifications."
  }
 }

 @Suppress("DEPRECATION")
 fun choose(now:Long,locked:Boolean,foreground:String?,getNotes:()->Array<StatusBarNotification>):Notice?{
  val p=ctx.prefs
  val mask=(if(p.getBoolean("calls",true))1 else 0) +
   (if(p.getBoolean("nav",true))2 else 0) + (if(p.getBoolean("timer",true))4 else 0)
  val dialer=runCatching{telecom?.defaultDialerPackage}.getOrNull()
  if(enabled!=mask || scanLocked!=locked || scanDialer!=dialer){enabled=mask;scanLocked=locked;scanDialer=dialer;dirty=true}
  if(mask==0){call=null;nav=null;timer=null;RouteStatus.message="Navigation is off."}
  else if(dirty||now>=scanAt){
   scan(getNotes(),locked,dialer);scanAt=now+12000;dirty=false
  }
  if(p.getBoolean("calls",true)){
   val note=call
   val active=runCatching{telecom?.isInCall==true}.getOrDefault(false)
   if(active||note!=null){
    if(locked)return Notice("call","Call","Unlock for details","Call")
    val ringing=runCatching{ctx.getSystemService(TelephonyManager::class.java)?.callState==TelephonyManager.CALL_STATE_RINGING}.getOrDefault(false) ||
     note?.ringing==true
    if(ringing)since=0 else if(since==0L)since=now
    val start=note?.start?:0
    val time=if(start in 1..System.currentTimeMillis())System.currentTimeMillis()-start else now-since
    val badge=if(ringing)"Call" else clockText(time)
    return Notice("call",if(ringing)"Incoming call" else "Call",if(ringing)"Ringing…" else badge,badge,
     note?.open,note?.buttons.orEmpty(),note?.key)
   }
  }
  since=0
  if(p.getBoolean("phones",true)&&now<headphoneUntil){
   val on=phones==true
   return Notice("phones","Headphones",if(on)"Connected" else "Disconnected",if(on)"On" else "Off")
  }
  val currentRoute=nav
  if(p.getBoolean("nav",true)&&currentRoute!=null){
   if(locked)return Notice("nav","Navigation","Unlock for details","Route")
   val info=currentRoute.route
   return Notice("nav",info.title,"Google Maps · "+info.detail,info.badge,currentRoute.open,sourceKey=currentRoute.key)
  }
  val clock=timer
  if(p.getBoolean("timer",true)&&clock!=null && clock.source!=foreground){
   val left=clock.end-System.currentTimeMillis()
   if(left>0)return if(locked)Notice("timer","Timer","Unlock for details","Timer")
    else Notice("timer","Timer","Time left · "+clockText(left),clockText(left),clock.open,sourceKey=clock.key)
  }
  return null
 }
}
