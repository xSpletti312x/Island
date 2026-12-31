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
 val open:PendingIntent?=null,val buttons:List<Pair<String,PendingIntent>> = emptyList())

object RouteStatus {
 var message="No active route detected yet."
}

class Modes(private val ctx:Context,private val refresh:()->Unit){
 private val audio=ctx.getSystemService(AudioManager::class.java)!!
 private val telecom=ctx.getSystemService(TelecomManager::class.java)
 private var phones:Boolean?=null
 private var headphoneUntil=0L
 private var since=0L
 private var enabled=-1
 fun clear(){
  call=null;nav=null;timer=null;dirty=true;since=0;RouteStatus.message="No active island."
 }
 private fun StatusBarNotification.action(target:PendingIntent?,locked:Boolean,dialer:String?=null):PendingIntent?{
  return target?.takeIf{
   allowedAction(locked,it.creatorUserHandle==android.os.Process.myUserHandle(),packageName,
    it.creatorPackage,notification.category==Notification.CATEGORY_CALL,dialer)
  }
 }
 private var call:StatusBarNotification?=null
 private var nav:Pair<StatusBarNotification,Navigation.Route>?=null
 private fun extract(s:StatusBarNotification):Navigation.Route?{
  val n=s.notification
  val maps=s.packageName==Navigation.MAPS
  val category=n.category==Notification.CATEGORY_NAVIGATION
  if(!maps && !category)return null
  val fields=mutableListOf<String>()
  if(Build.VERSION.SDK_INT>=36)n.shortCriticalText?.let{fields.add(it.toString())}
  for(k in listOf(Notification.EXTRA_TITLE,Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT,
    Notification.EXTRA_TITLE_BIG,Notification.EXTRA_SUB_TEXT,Notification.EXTRA_SUMMARY_TEXT,
    Notification.EXTRA_INFO_TEXT))n.extras.getCharSequence(k)?.let{fields.add(it.toString())}
  n.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.take(6)?.forEach{fields.add(it.toString())}
  return Navigation.parse(maps,category,s.isOngoing || n.flags and Notification.FLAG_FOREGROUND_SERVICE!=0,
   n.channelId.orEmpty(),fields,n.actions.orEmpty().map{it.title.toString()})
 }
 private var timer:StatusBarNotification?=null
 private var dirty=true
 private var scanAt=0L
 fun changed(){dirty=true}
 private val callback=object:AudioDeviceCallback(){
  override fun onAudioDevicesAdded(addedDevices:Array<AudioDeviceInfo>){inspect()}
  override fun onAudioDevicesRemoved(removedDevices:Array<AudioDeviceInfo>){inspect()}
 }
 fun start(){
  runCatching{inspect();audio.registerAudioDeviceCallback(callback,Handler(Looper.getMainLooper()))}
 }
 fun stop(){runCatching{audio.unregisterAudioDeviceCallback(callback)}}
 private fun inspect(){
  val plugged=audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any{
   when(it.type){
    AudioDeviceInfo.TYPE_WIRED_HEADSET,AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,AudioDeviceInfo.TYPE_BLE_HEADSET,
    AudioDeviceInfo.TYPE_USB_HEADSET,AudioDeviceInfo.TYPE_HEARING_AID->true
    else->false
   }
  }
  if(phones!=plugged){
   val initial=phones==null
   phones=plugged
   if((!initial||plugged)&&ctx.prefs.getBoolean("on",true)&&ctx.prefs.getBoolean("phones",true)){
    headphoneUntil=SystemClock.elapsedRealtime()+5500
    refresh()
   }
  }
 }
 private fun scan(all:Array<StatusBarNotification>){
  call=null;nav=null;timer=null
  var mapsVisible=false
  for(s in all){
   if(s.user!=android.os.Process.myUserHandle())continue
   val n=s.notification
   if(n.flags and Notification.FLAG_GROUP_SUMMARY!=0)continue
   if(enabled and 2!=0){
    if(s.packageName==Navigation.MAPS)mapsVisible=true
    val info=runCatching{extract(s)}.getOrNull()
    val old=nav
    if(info!=null && (old==null || info.rank>old.second.rank ||
      (info.rank==old.second.rank && s.postTime>old.first.postTime)))nav=s to info
   }
   when(n.category){
    Notification.CATEGORY_CALL->if(enabled and 1!=0 && (s.isOngoing || n.fullScreenIntent!=null ||
      n.extras.getString(Notification.EXTRA_TEMPLATE)=="android.app.Notification\$CallStyle"))call=s

   }
   if(enabled and 4!=0 && s.isOngoing && n.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN) &&
     n.`when`>System.currentTimeMillis() && n.category!=Notification.CATEGORY_TRANSPORT)timer=s
  }
  RouteStatus.message=when{
   enabled and 2==0->"Navigation is off."
   nav?.first?.packageName==Navigation.MAPS->"Google Maps · Route detected"
   nav!=null->"Route detected"
   mapsVisible->"Google Maps detected. No active directions yet."
   else->"No directions yet. Start navigation and allow Google Maps notifications."
  }
 }
 @Suppress("DEPRECATION")
 fun choose(now:Long,locked:Boolean,foreground:String?,getNotes:()->Array<StatusBarNotification>):Notice?{
  val p=ctx.prefs
  val mask=(if(p.getBoolean("calls",true))1 else 0) +
   (if(p.getBoolean("nav",true))2 else 0) + (if(p.getBoolean("timer",true))4 else 0)
  if(enabled!=mask){ enabled=mask;dirty=true }
  if(mask==0)clear()
  else if(dirty||now>=scanAt){
   scan(getNotes());scanAt=now+12000;dirty=false
  }
  if(p.getBoolean("calls",true)){
   val note=call
   val n=note?.notification
   val active=runCatching{telecom?.isInCall==true}.getOrDefault(false)
   if(active||n!=null){
    val dialer=runCatching{telecom?.defaultDialerPackage}.getOrNull()
    val fromDialer=dialer!=null && note?.packageName==dialer
    val acts=if(fromDialer && !locked)n?.actions.orEmpty().mapNotNull{a->
     val target=note?.action(a.actionIntent,locked,dialer)?:return@mapNotNull null
     val label=when(a.title?.toString()?.trim()?.lowercase()){
      "annehmen","answer","accept"->"Answer"
      "ablehnen","decline","reject"->"Decline"
      "auflegen","beenden","hang up","end call","anruf beenden"->"End call"
      else->return@mapNotNull null
     }
     label to target
    }.distinctBy{it.first}.take(2) else emptyList()
    val ringing=runCatching{ctx.getSystemService(TelephonyManager::class.java)?.callState==TelephonyManager.CALL_STATE_RINGING}.getOrDefault(false) ||
     acts.any{it.first=="Answer"} || n?.extras?.getInt("android.callType")==1
    if(ringing){
     since=0
    }else{
     if(since==0L)since=now
    }
    val start=n?.takeIf{it.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)}?.`when`?:0
    val time=if(start in 1..System.currentTimeMillis())System.currentTimeMillis()-start else now-since
    val badge=if(ringing)"Call" else clockText(time)
    return Notice("call",if(ringing)"Incoming call" else "Call",if(ringing)"Ringing…" else badge,badge,
     note?.action(n?.contentIntent,locked,dialer),acts)
   }
  }
  since=0
  if(p.getBoolean("phones",true)&&now<headphoneUntil){
   val on=phones==true
   return Notice("phones","Headphones",if(on)"Connected" else "Disconnected",if(on)"On" else "Off")
  }
  val currentRoute=nav
  if(p.getBoolean("nav",true)&&currentRoute!=null){
   val (route,info)=currentRoute
   if(locked)return Notice("nav","Navigation","Route active","Route")
   return Notice("nav",info.title,info.detail,info.badge,route.action(route.notification.contentIntent,false))
  }
  val clock=timer
  if(p.getBoolean("timer",true)&&clock!=null && clock.packageName!=foreground){
   val left=clock.notification.`when`-System.currentTimeMillis()
   if(left>0)return Notice("timer","Timer","Time left · "+clockText(left+999),clockText(left+999),clock.action(clock.notification.contentIntent,locked))
  }
  return null
 }
}
