package app.dynamicisland.overlay

import android.app.*
import android.content.*
import android.app.usage.*
import android.graphics.*
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.*
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import android.view.*
import android.widget.*

class IslandService:NotificationListenerService(){
 private val modes by lazy { Modes(this,{wake()},{authorized()}) }
 private var notice:Notice?=null
 private var noticeTitle:TextView?=null
 private var noticeDetail:TextView?=null
 private val snoozer=MediaSnoozer(this)
 override fun onNotificationPosted(sbn:StatusBarNotification){
  if(connected && relevant(sbn)){modes.changed();wake()}
  if(connected && current?.packageName==sbn.packageName && !isLocked())runCatching{snoozer.posted(sbn)}
 }
 override fun onNotificationRemoved(sbn:StatusBarNotification){
  if(connected && relevant(sbn)){modes.changed();wake()}
  if(connected)snoozer.removed(sbn)
 }
 private fun relevant(sbn:StatusBarNotification)=runCatching{
  if(sbn.user!=android.os.Process.myUserHandle())false else
   sbn.packageName==Navigation.MAPS ||
   (sbn.notification.category==Notification.CATEGORY_CALL &&
    SecurityPolicy.trustedCall(sbn.packageName,getSystemService(android.telecom.TelecomManager::class.java)?.defaultDialerPackage,true)) ||
   SecurityPolicy.trustedTimer(sbn.packageName,true)
 }.getOrDefault(false)
 private val handler=Handler(Looper.getMainLooper())
 private val manager by lazy {getSystemService(MediaSessionManager::class.java)!!}
 private val wm by lazy {getSystemService(WindowManager::class.java)!!}
 private var current:MediaController?=null
 private var remembered:MediaSession.Token?=null
 private var owner:WindowManager?=null
 private var panel:LinearLayout?=null
 private var song:TextView?=null
 private var lyric:TextView?=null
 private var coverKey:List<Any?>?=null
 private var coverSlot:FrameLayout?=null
 private var live=false
 private var dragging=false
 private var updateControls:((PlaybackState?,Long,Long,String)->Unit)?=null
 private var wave:View?=null
 private var toggle:ImageButton?=null
 private var expanded=false
 private var collapseAt=0L
 private var foreground:String?=null
 private var since=0L
 private var nextUsageAt=0L
 private var key:List<Any?>?=null
 private var connected=false
 private val tick=object:Runnable{
  override fun run(){
   if(!connected)return
   val delay=try {refresh()} catch(e:RuntimeException){suspendContent(false);1500L}
   handler.removeCallbacks(this)
   if(connected)handler.postDelayed(this,delay)
  }
 }
 private fun wake(){
  handler.removeCallbacks(tick)
  if(connected)handler.post(tick)
 }
 private val changes=MediaSessionManager.OnActiveSessionsChangedListener {wake()}
 private fun isLocked()=runCatching{
  getSystemService(KeyguardManager::class.java)?.isKeyguardLocked!=false
 }.getOrDefault(true)
 private fun interactive()=runCatching{getSystemService(PowerManager::class.java)?.isInteractive==true}.getOrDefault(false)
 private fun notificationAccess()=runCatching{
  getSystemService(NotificationManager::class.java)?.isNotificationListenerAccessGranted(listener)==true
 }.getOrDefault(false)
 private fun authorized(locked:Boolean=isLocked())=SecurityPolicy.enabled(connected,notificationAccess(),
  runCatching{Settings.canDrawOverlays(this)}.getOrDefault(false),prefs.getBoolean("on",true),interactive(),
  locked,prefs.getBoolean("locked",false))
 private fun canAct(root:View)=SecurityPolicy.mayAct(authorized(),!isLocked(),
  panel===root && root.isAttachedToWindow && root.visibility==View.VISIBLE,true)
 private fun checkedPlayer(root:View,token:MediaSession.Token?,action:Long):MediaController?{
  if(token==null || !canAct(root))return null
  return runCatching{
   val player=selectSession(manager.getActiveSessions(listener),{it.sessionToken==token},{runCatching{it.playbackState?.state}.getOrNull()})
    ?:return@runCatching null
   if(player.sessionToken!=token || current?.sessionToken!=token || !canAct(root) || (player.playbackState?.actions ?: 0L) and action==0L)null else player
  }.getOrNull()
 }
 private val prefChanges=SharedPreferences.OnSharedPreferenceChangeListener{_,name->
  if(name in setOf("on","locked","calls","nav","timer","phones","filter","filterAll")){
   if(name=="filter" || name=="filterAll")snoozer.reset()
   if(!authorized())suspendContent(name=="on")
   modes.changed();wake()
  }
 }
 private val displayEvents=object:BroadcastReceiver(){
  override fun onReceive(context:Context,intent:Intent){
   since=0;nextUsageAt=0;foreground=null
   if(intent.action==Intent.ACTION_SCREEN_OFF){suspendContent(false)}
   wake()
  }
 }
 override fun onCreate(){
  super.onCreate()
  prefs.registerOnSharedPreferenceChangeListener(prefChanges)
  val filter=IntentFilter().apply {
   addAction(Intent.ACTION_SCREEN_OFF)
   addAction(Intent.ACTION_SCREEN_ON)
   addAction(Intent.ACTION_USER_PRESENT)
  }
  if(Build.VERSION.SDK_INT>=33)registerReceiver(displayEvents,filter,Context.RECEIVER_NOT_EXPORTED)
  else registerReceiver(displayEvents,filter)
 }
 override fun onListenerConnected(){
  connected=true;modes.start();modes.changed()
  runCatching {manager.addOnActiveSessionsChangedListener(changes,listener,handler)}
  wake()
 }
 private fun close(){
  connected=false; stopObserving(); modes.stop(); handler.removeCallbacks(tick);snoozer.reset()
  runCatching {manager.removeOnActiveSessionsChangedListener(changes)}
  hide();current=null;remembered=null;since=0L;nextUsageAt=0L;foreground=null
 }
 override fun onListenerDisconnected(){close();restoreIsland()}
 override fun onDestroy(){prefs.unregisterOnSharedPreferenceChangeListener(prefChanges);runCatching{unregisterReceiver(displayEvents)};close();super.onDestroy()}
 private fun remove(){
  panel?.let {view->
   // Never leave readable/clickable content behind if a vendor WindowManager rejects removal.
   view.animate().cancel();view.visibility=View.GONE;view.isEnabled=false;view.contentDescription=null
   view.removeAllViews()
   runCatching {owner?.removeViewImmediate(view)}
  }
  wave=null;toggle=null;updateControls=null;dragging=false
  panel=null; song=null; lyric=null; coverSlot=null; coverKey=null; owner=null; key=null
 }
 private fun hide(){remove();expanded=false;notice=null;noticeTitle=null;noticeDetail=null}
 private fun suspendContent(forgetSession:Boolean){
  stopObserving();modes.clear();snoozer.reset();hide();current=null;live=false
  since=0L;nextUsageAt=0L;foreground=null
  if(forgetSession)remembered=null
 }
 private fun updateForeground(){
  val monotonic=SystemClock.elapsedRealtime()
  if(monotonic<nextUsageAt)return
  nextUsageAt=monotonic+750L
  val now=System.currentTimeMillis()
  val start=if(since==0L || since>now || now-since>60000) now-60000 else since-1000
  val events=getSystemService(UsageStatsManager::class.java)!!.queryEvents(start,now) ?: return
  val e=UsageEvents.Event()
  while(events.hasNextEvent()){
   if(!events.getNextEvent(e))break
   when(e.eventType){
    UsageEvents.Event.ACTIVITY_RESUMED -> foreground=e.packageName
    UsageEvents.Event.ACTIVITY_PAUSED -> if(foreground==e.packageName)foreground=null
   }
  }
  since=now
 }
 private val fullscreen=Fullscreen()
 private var observer:View?=null
 private fun stopObserving(){
  val view=observer ?: return
  observer=null
  view.visibility=View.GONE
  view.setOnApplyWindowInsetsListener(null)
  runCatching{wm.removeViewImmediate(view)}
 }
 // Keep receiving insets while the visible and interactive panel is detached.
 private fun observeBars(){
  if(observer!=null)return
  val v=View(this)
  v.importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO
  v.setOnApplyWindowInsetsListener { _, insets ->
   if(observer===v)wake()
   insets
  }
  val lp=WindowManager.LayoutParams(1,1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
   WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
   WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply{
    gravity=Gravity.TOP or Gravity.START
    alpha=0f
    setFitInsetsTypes(0)
  }
  runCatching{wm.addView(v,lp);observer=v}
 }
 private fun refresh():Long{
  val locked=isLocked()
  if(!authorized(locked)){
   val forget=!prefs.getBoolean("on",true) || !notificationAccess() || !Settings.canDrawOverlays(this)
   suspendContent(forget)
   return if(interactive())1000L else 30000L
  }
  if(locked){expanded=false;dragging=false;foreground=null;snoozer.reset()}
  val now=SystemClock.elapsedRealtime()
  val stats=usage()
  val sessions=runCatching{manager.getActiveSessions(listener)}.getOrNull().orEmpty()
  val previous=remembered
  val player=selectSession(sessions,{it.sessionToken==previous},{runCatching{it.playbackState?.state}.getOrNull()})
  remembered=player?.sessionToken
  current=player
  if(!locked && stats && player!=null)runCatching{updateForeground()}.onFailure{foreground=null} else{foreground=null;since=0;nextUsageAt=0}
  val metrics=wm.currentWindowMetrics
  val bounds=metrics.bounds
  val insets=metrics.windowInsets
  val bar=insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
  val camera=insets.displayCutout?.boundingRects?.firstOrNull {
   it.centerY()<=maxOf(bar,dp(45)) && kotlin.math.abs(it.centerX()-bounds.width()/2)<dp(24)
  }
  val center=camera?.centerY()?.takeIf {it>=dp(16)} ?: (bar/2).coerceAtLeast(dp(21))
  val large=prefs.getBoolean("large",true)
  val y=maxOf(dp(2),center-dp(if(large)22 else 18))
  val safeTop=maxOf(bar,camera?.bottom ?: 0)
  val cameraX=camera?.centerX() ?: bounds.width()/2
  val extra=runCatching{modes.choose(now,locked,if(locked)null else foreground){activeNotifications?:emptyArray()}}.onFailure{modes.clear()}.getOrNull()
  if(!locked && (player!=null || extra!=null || panel!=null))observeBars() else stopObserving()
  val bars=WindowInsets.Type.statusBars()
  val visible=insets.isVisible(bars) && observer?.rootWindowInsets?.isVisible(bars)!=false
  if(fullscreen.hidden(now,locked,visible)){
   hide()
   return if(visible)100 else 350
  }
  if(extra!=null){
   if(notice?.kind!=extra.kind)hide()
   if(now>=collapseAt)expanded=false
   notice=extra
   val stamp=listOf(extra.kind,extra.sourceKey,extra.buttons,extra.open,locked,IslandTap.active,large,expanded,bounds.width(),y,safeTop,cameraX,accentId,darkMode)
   if(key!=stamp){
    renderNotice(extra,large,locked,bounds.width(),y,safeTop,cameraX)
    key=stamp
   }
   val line=if(expanded)extra.title else extra.badge
   noticeTitle?.let{if(it.text.toString()!=line)it.text=line}
   noticeDetail?.let{if(it.text.toString()!=extra.detail)it.text=extra.detail}
   return 400
  }
  if(notice!=null)hide()
  if(player==null){hide();current=null;return 1200}
  if(previous!=player.sessionToken)hide()
  if(!locked && foreground==player.packageName){hide();return 450}
  if(now>=collapseAt && !dragging)expanded=false
  val state=runCatching{player.playbackState}.getOrNull()
  val metadata=if(locked)null else runCatching{player.metadata}.getOrNull()
  val info=metadata?.description
  val duration=metadata?.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION) ?: 0L
  val wasLive=live
  live=when(state?.state){
   PlaybackState.STATE_PLAYING -> true
   PlaybackState.STATE_PAUSED,PlaybackState.STATE_STOPPED -> false
   else -> wasLive
  }
  val title=if(locked)"Media playback" else SecurityPolicy.safeText(info?.title).takeIf{it.isNotBlank()}
   ?: SecurityPolicy.safeText(player.packageName.substringAfterLast('.'),80)
  val artist=if(locked)"" else SecurityPolicy.safeText(info?.subtitle,500)
  val compact=expanded && prefs.getBoolean("compact",true)
  val signature=listOf(accentId,darkMode,compact,locked,IslandTap.active,player.sessionToken,large,expanded,bounds.width(),y,safeTop,cameraX)
  if(signature!=key){
   render(title,artist,large,compact,locked,bounds.width(),y,safeTop,cameraX)
   key=signature
  }
  if(wasLive!=live){
   wave?.invalidate()
   toggle?.apply {
    setImageResource(if(live)android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
    contentDescription=if(live)"Pause" else "Play"
   }
  }
  updateControls?.invoke(state,duration,now,info?.mediaId?.take(512) ?: title)
  // A lyric is a text update, not a change to the window or its input region.
  song?.let {if(it.text.toString()!=title)it.text=title}
  lyric?.let {if(it.text.toString()!=artist)it.text=artist}
  panel?.let {if(it.contentDescription!=title)it.contentDescription=title}
  val art=info?.iconBitmap
   ?: metadata?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART)
   ?: metadata?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ART)
  val imageKey=listOf(info?.mediaId?.take(512),title,info?.iconUri?.toString()?.take(512),art!=null)
  if(imageKey!=coverKey){
   coverSlot?.let {updateCover(it,art)}
   coverKey=imageKey
  }
  if(!locked && !isLocked() && authorized() && panel?.isAttachedToWindow==true)runCatching{snoozer.update(player)}
  return if(expanded)200L else 450L
 }
 private fun updateCover(slot:FrameLayout,art:Bitmap?){
  val side=slot.layoutParams.width
  val cover=if(art!=null && !art.isRecycled && art.width>0 && art.height>0 && art.width.toLong()*art.height<=4_000_000L) object:View(this){
   private val fill=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
    val scale=side.toFloat()/minOf(art.width,art.height)
    shader=BitmapShader(art,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP).apply {
     setLocalMatrix(Matrix().apply {
      setScale(scale,scale)
      postTranslate((side-art.width*scale)/2f,(side-art.height*scale)/2f)
     })
    }
   }
   override fun onDraw(canvas:Canvas){
    val radius=this.width*0.26f
    canvas.drawRoundRect(0f,0f,this.width.toFloat(),this.height.toFloat(),radius,radius,fill)
   }
  } else label("♫",19,peach).apply {gravity=Gravity.CENTER;background=rounded(0xff222536.toInt(),9)}
  slot.removeAllViews()
  slot.addView(cover,side,side)
 }
 private fun render(title:String,artist:String,large:Boolean,compact:Boolean,locked:Boolean,displayWidth:Int,yPos:Int,safeTop:Int,cameraX:Int){
  val light=expanded && !darkMode
  val front=if(light)0xff121525.toInt() else Color.WHITE
  val secondary=if(light)0xff505669.toInt() else 0xffc7c9d8.toInt()
  val glow=if(light)accent else peach
  val renderedToken=current?.sessionToken
  val root=SecureLayout(this).apply {
   if(Build.VERSION.SDK_INT>=34)setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
   orientation=LinearLayout.VERTICAL
   background=rounded(if(accentId==MONO && light)Color.WHITE else if(accentId==MONO)Color.BLACK else if(light)0xfffafaff.toInt() else if(expanded)0xff0f111c.toInt() else Color.BLACK,if(expanded && !compact) 30 else 24).apply{setStroke(dp(1),tintAlpha(glow,if(expanded)105 else 50))}
   if(compact)setPadding(dp(14),dp(12),dp(14),dp(5))
   else if(expanded && large)setPadding(dp(18),dp(19),dp(18),dp(12))
   else if(expanded)setPadding(dp(16),dp(14),dp(16),dp(8))
   else if(large)setPadding(dp(9),dp(5),dp(9),dp(5))
   else setPadding(dp(7),dp(5),dp(7),dp(5))
   contentDescription="$title $artist"
   if(!locked)setOnClickListener {
    if(!canAct(this))return@setOnClickListener
    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);expanded=!expanded;collapseAt=SystemClock.elapsedRealtime()+7000;wake()
   }
  }
  val top=LinearLayout(this).apply {gravity=Gravity.CENTER_VERTICAL}
  root.addView(top)
  val side=dp(if(compact)40 else if(expanded) (if(large)64 else 48) else (if(large)34 else 26))
  val slot=FrameLayout(this)
  top.addView(slot,side,side)
  val copy=LinearLayout(this).apply {
   orientation=LinearLayout.VERTICAL;setPadding(dp(10),0,dp(6),0)
  }
  fun line(s:String,size:Int,c:Int)=label(s,size,c).apply {
   setSingleLine();ellipsize=TextUtils.TruncateAt.END
  }
  val heading=line(title,if(compact)16 else if(large)19 else 17,front).apply {setTypeface(null,1)}
  val subtitle=line(artist,if(compact)13 else if(large)16 else 14,secondary)
  copy.addView(heading)
  copy.addView(subtitle)
  top.addView(if(expanded) copy else Space(this),LinearLayout.LayoutParams(0,if(expanded) -2 else 1,1f))
  top.addView(object:View(this){
   private val brush=Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color=glow;strokeCap=Paint.Cap.ROUND;strokeWidth=dp(2).toFloat()
   }
   private val peaks=floatArrayOf(.23f,.47f,.81f,.54f,.72f,.42f,.22f)
   override fun onDraw(canvas:Canvas){
    val cy=this.height/2f
    val phase=(SystemClock.uptimeMillis()%4000L)*Math.PI/2000
    val animate=live && android.animation.ValueAnimator.areAnimatorsEnabled()
    for(i in peaks.indices){
     val x=this.width*(i+0.5f)/peaks.size
     val pulse=if(animate) .76f+.24f*kotlin.math.sin(phase*(5+i%3)+i*1.6).toFloat() else 1f
     val h=if(live)cy*peaks[i]*pulse else cy*.08f
     canvas.drawLine(x,cy-h,x,cy+h,brush)
    }
    if(animate)postInvalidateDelayed(42L)
   }
  },dp(if(large && !compact)34 else 26),dp(if(large && !compact)30 else 24))
  val bars=top.getChildAt(2)
  var middle:ImageButton?=null
  var bind:((PlaybackState?,Long,Long,String)->Unit)?=null
  if(expanded){
   val timeline=LinearLayout(this).apply {gravity=Gravity.CENTER_VERTICAL}
   fun timeLabel()=label("–:––",12,secondary).apply {
    setSingleLine(); gravity=Gravity.CENTER
    typeface=Typeface.MONOSPACE
    setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP)
   }
   val elapsed=timeLabel()
   val total=timeLabel()
   val seek=SeekBar(this).apply {
    max=10000
    contentDescription="Playback position"
    progressTintList=android.content.res.ColorStateList.valueOf(glow)
    progressBackgroundTintList=android.content.res.ColorStateList.valueOf(tintAlpha(secondary,86))
    thumbTintList=android.content.res.ColorStateList.valueOf(glow)
    setPadding(dp(12),0,dp(12),0)
    isEnabled=false
   }
   val timeWidth=dp(if(large && !compact)55 else 47)
   timeline.addView(elapsed,timeWidth,dp(if(compact)36 else 42))
   timeline.addView(seek,LinearLayout.LayoutParams(0,dp(if(compact)36 else 44),1f))
   timeline.addView(total,timeWidth,dp(if(compact)36 else 42))
   root.addView(timeline)
   var length=0L
   var track=""
   var startTrack=""
   var pendingUntil=0L
   var pendingPosition=0L
   fun commit(value:Int){
    if(!seek.isEnabled || length<=0 || panel!==root)return
    val target=targetAt(length,value)
    val now=SystemClock.elapsedRealtime()
    collapseAt=now+7000
    checkedPlayer(root,renderedToken,PlaybackState.ACTION_SEEK_TO)?.let {player ->
     val meta=runCatching{player.metadata?.description}.getOrNull()
     val actualTrack=meta?.mediaId?.take(512) ?: SecurityPolicy.safeText(meta?.title).takeIf{it.isNotBlank()}
       ?: SecurityPolicy.safeText(player.packageName.substringAfterLast('.'),80)
     if(actualTrack!=track || !canAct(root))return@let
     runCatching {player.transportControls.seekTo(target)}.onSuccess {
      pendingUntil=now+1200
      pendingPosition=target
     }
    }
    wake()
   }
   seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
    override fun onStartTrackingTouch(bar:SeekBar){
     dragging=true; startTrack=track
    }
    override fun onProgressChanged(bar:SeekBar,value:Int,user:Boolean){
     if(!user)return
     elapsed.text=clockText(targetAt(length,value))
     if(!dragging)commit(value)
    }
    override fun onStopTrackingTouch(bar:SeekBar){
     dragging=false
     if(startTrack==track)commit(bar.progress)
    }
   })
   bind={state,duration,now,id ->
    if(id!=track){track=id;pendingUntil=0L}
    if(!dragging){
     length=duration
     val canSeek=length>0 && ((state?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO)!=0L
     if(seek.isEnabled!=canSeek)seek.isEnabled=canSeek
     val pos=positionAt(state?.position ?: -1L,state?.lastPositionUpdateTime ?: 0L,now,
      if(state?.state==PlaybackState.STATE_PLAYING)state.playbackSpeed else 0f,length)
     if(kotlin.math.abs(pos-pendingPosition)<900)pendingUntil=0L
     val shown=if(now<pendingUntil)pendingPosition else pos
     val left=clockText(shown)
     val right=clockText(if(length>0)length else -1)
     if(elapsed.text.toString()!=left)elapsed.text=left
     if(total.text.toString()!=right)total.text=right
     seek.progress=if(length>0 && shown>=0)(10000.0*shown/length).toInt() else 0
    }
   }
   val controls=LinearLayout(this).apply {gravity=Gravity.CENTER}
   fun button(icon:Int,name:String,required:()->Long,action:(MediaController.TransportControls)->Unit){
    controls.addView(ImageButton(this).apply {
     setImageResource(icon);setColorFilter(front);setBackgroundColor(Color.TRANSPARENT)
     contentDescription=name
     filterTouchesWhenObscured=true
     setOnClickListener {
      collapseAt=SystemClock.elapsedRealtime()+7000
      pendingUntil=0L
      checkedPlayer(root,renderedToken,required())?.let {runCatching {action(it.transportControls)}};wake()
     }
    },dp(if(compact)62 else if(large)78 else 66),dp(if(compact)48 else if(large)64 else 50))
   }
   button(android.R.drawable.ic_media_previous,"Previous",{PlaybackState.ACTION_SKIP_TO_PREVIOUS}){it.skipToPrevious()}
   button(if(live)android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
    if(live)"Pause" else "Play",{if(live)PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE else PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PLAY_PAUSE}){if(live)it.pause() else it.play()}
   middle=controls.getChildAt(1) as ImageButton
   button(android.R.drawable.ic_media_next,"Next",{PlaybackState.ACTION_SKIP_TO_NEXT}){it.skipToNext()}
   root.addView(controls)
   val timelineBind=bind
   bind={state,duration,now,id->
    timelineBind?.invoke(state,duration,now,id)
    val mask=state?.actions ?: 0L
    val needs=listOf(PlaybackState.ACTION_SKIP_TO_PREVIOUS,
      (if(live)PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY) or PlaybackState.ACTION_PLAY_PAUSE,
      PlaybackState.ACTION_SKIP_TO_NEXT)
    for((i,required) in needs.withIndex()){
     val control=controls.getChildAt(i)
     val enabled=mask and required!=0L
     if(control.isEnabled!=enabled){control.isEnabled=enabled;control.alpha=if(enabled)1f else .45f}
    }
   }
  }
  attachPanel(root,large,compact,locked,displayWidth,yPos,safeTop,cameraX)
  wave=bars;toggle=middle;updateControls=bind
  song=heading; lyric=subtitle; coverSlot=slot
 }
 private fun attachPanel(root:LinearLayout,large:Boolean,compact:Boolean,locked:Boolean,displayWidth:Int,yPos:Int,safeTop:Int,cameraX:Int){
  if(locked!=isLocked() || !authorized())throw SecurityException("Island access changed")
  val tap=if(expanded && !locked)null else IslandTap.active?.getSystemService(WINDOW_SERVICE) as? WindowManager
  val layer=if(tap==null) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
  val desired=dp(if(compact)304 else if(expanded) (if(large)400 else 340) else (if(large)148 else 126))
  val placement=IslandPlacement.place(displayWidth,desired,expanded,dp(12),cameraX,dp(96),dp(132),dp(116))
  val params=WindowManager.LayoutParams(placement.width,-2,
   layer,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_SECURE or
    (if(locked)WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0),
   PixelFormat.TRANSLUCENT).apply {
    gravity=Gravity.TOP or Gravity.CENTER_HORIZONTAL
    x=placement.x
    setFitInsetsTypes(0)
    layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    y=if(expanded)maxOf(safeTop+dp(4),yPos) else yPos
   }
  val first=panel==null
  remove()
  val host=tap ?: wm
  try {
   host.addView(root,params)
   owner=host
  } catch(e:RuntimeException){
   if(tap==null)throw e
   params.type=WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
   params.token=null
   wm.addView(root,params)
   owner=wm
  }
  panel=root
  if(first){
   root.alpha=0f;root.translationY=-dp(12).toFloat()
   root.animate().alpha(1f).translationY(0f).setDuration(210).start()
  }
 }

 private fun renderNotice(data:Notice,large:Boolean,locked:Boolean,displayWidth:Int,yPos:Int,safeTop:Int,cameraX:Int){
  val light=expanded && !darkMode
  val front=if(light)0xff131622.toInt() else Color.WHITE
  val hue=if(light)accent else peach
  val root=SecureLayout(this).apply{
   if(Build.VERSION.SDK_INT>=34)setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
   orientation=LinearLayout.VERTICAL
   background=rounded(if(light && accentId==MONO)Color.WHITE else if(light)0xfffafaff.toInt() else Color.BLACK,24).apply{setStroke(dp(1),tintAlpha(hue,86))}
   if(expanded)setPadding(dp(15),dp(13),dp(15),dp(13))
   else setPadding(dp(10),0,dp(9),0)
   if(!locked)setOnClickListener{if(canAct(this)){expanded=!expanded;collapseAt=SystemClock.elapsedRealtime()+7000;wake()}}
  }
  val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
  val icon=ImageView(this).apply{
   setImageResource(resources.getIdentifier("mode_"+data.kind,"drawable",packageName))
   setColorFilter(hue)
   contentDescription=when(data.kind){"phones"->"Headphones";"call"->"Call";"timer"->"Timer";else->"Navigation"}
  }
  val side=dp(if(expanded)32 else if(large)24 else 21)
  row.addView(icon,side,side)
  val text=label(if(expanded)data.title else data.badge,if(expanded)16 else 13,if(expanded)front else hue).apply{
   typeface=Typeface.DEFAULT_BOLD
   if(!expanded){
    gravity=Gravity.END or Gravity.CENTER_VERTICAL
    setSingleLine()
    setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP)
   }else{maxLines=2;ellipsize=TextUtils.TruncateAt.END}
  }
  var detail:TextView?=null
  if(expanded){
   val words=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),0,0,0)}
   words.addView(text)
   detail=label(data.detail,14,if(light)0xff535870.toInt() else 0xffc1c6d9.toInt()).apply{maxLines=2;ellipsize=TextUtils.TruncateAt.END}
   words.addView(detail)
   row.addView(words,LinearLayout.LayoutParams(0,-2,1f))
  }else{
   row.addView(Space(this),LinearLayout.LayoutParams(0,1,1f))
   row.addView(text,dp(if(large)56 else 43),-1)
  }
  root.addView(row,-1,if(expanded)-2 else dp(if(large)44 else 36))
  if(expanded && !locked){
   val actions=LinearLayout(this).apply{gravity=Gravity.CENTER;setPadding(0,dp(8),0,0)}
   val names=data.buttons.map{it.first}.ifEmpty{if(data.open!=null)listOf("Open") else emptyList()}
   for(name in names){
    val color=when(name){"Answer"->0xff54f4aa.toInt();"Decline","End call"->0xffff4046.toInt();else->if(accentId==MONO)hue else peach}
    val action=label(name,15,if(color==Color.BLACK)Color.WHITE else Color.BLACK).apply{
     gravity=Gravity.CENTER;typeface=Typeface.DEFAULT_BOLD;background=rounded(color,22)
     filterTouchesWhenObscured=true
     setOnClickListener{
      if(!canAct(root))return@setOnClickListener
      modes.changed()
      val latest=runCatching{modes.choose(SystemClock.elapsedRealtime(),false,this@IslandService.foreground){
       activeNotifications?:emptyArray()
      }}.getOrNull()
      if(latest==null || data.sourceKey!=latest.sourceKey || data.open!=latest.open ||
       data.buttons!=latest.buttons || data.kind!=latest.kind || !canAct(root)){wake();return@setOnClickListener}
      val target=if(name=="Open")latest.open else latest.buttons.firstOrNull{it.first==name}?.second
      runCatching{target?.send()}.onFailure{Toast.makeText(this@IslandService,"Open this in the original app.",0).show()}
      modes.changed();expanded=false;wake()
     }
    }
    actions.addView(action,LinearLayout.LayoutParams(0,dp(44),1f).apply{setMargins(dp(3),0,dp(3),0)})
   }
   if(names.isNotEmpty())root.addView(actions)
  }
  attachPanel(root,large,expanded,locked,displayWidth,yPos,safeTop,cameraX)
  noticeTitle=text;noticeDetail=detail
 }
}
