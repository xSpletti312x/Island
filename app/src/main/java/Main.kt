package app.dynamicisland.overlay

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*

fun Context.dp(v:Int)=(resources.displayMetrics.density*v+0.5f).toInt()
fun Context.rounded(color:Int,r:Int)=GradientDrawable().apply {
 setColor(color); cornerRadius=dp(r).toFloat()
}
fun Context.label(s:String,size:Int,color:Int)=TextView(this).apply {
 text=s; textSize=size.toFloat(); setTextColor(color); gravity=Gravity.CENTER_VERTICAL
}
val Context.prefs get()=getSharedPreferences("island",0)
val Context.listener get()=ComponentName(this,IslandService::class.java)
fun Context.usage()=runCatching{
 getSystemService(AppOpsManager::class.java)?.unsafeCheckOpNoThrow(
 AppOpsManager.OPSTR_GET_USAGE_STATS,applicationInfo.uid,packageName)==AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)
val Context.darkMode get()=when(prefs.getInt("mode",2)){
 1->false
 2->true
 else->resources.configuration.uiMode and 48 == 32
}
val Context.accentId get()=prefs.getInt("accent",5).coerceIn(neonNames.indices)
val Context.accent get()=neon(accentId,darkMode)
val Context.peach get()=neon(accentId,true)
class Main:Activity(){
 private var page:ScrollView?=null
 private val dark get()=darkMode
 private val ink get()=Color.parseColor(if(dark)(if(accentId==MONO)"#FFFFFF" else "#F5F6FF") else (if(accentId==MONO)"#101010" else "#121626"))
 private val sub get()=Color.parseColor(if(dark)(if(accentId==MONO)"#BDBDBD" else "#AEB4C8") else (if(accentId==MONO)"#555555" else "#535A70"))
 private val surface get()=Color.parseColor(if(dark)(if(accentId==MONO)"#171717" else "#161A27") else "#FFFFFF")
 private var filterInfo:TextView?=null
 private val updates=SharedPreferences.OnSharedPreferenceChangeListener{_,k->
  if(k=="filterStatusEn")filterInfo?.text=prefs.getString(k,"")
 }
 override fun onStart(){super.onStart();prefs.registerOnSharedPreferenceChangeListener(updates)}
 override fun onStop(){prefs.unregisterOnSharedPreferenceChangeListener(updates);super.onStop()}
 override fun onResume(){super.onResume();drawSettings()}
 override fun onCreate(state:Bundle?){
  super.onCreate(state)
  prefs.edit().remove("offset").apply()
  window.setDecorFitsSystemWindows(false)
 }
 private fun drawSettings(){
  val old=page?.scrollY?:0
  val screen=ScrollView(this)
  page=screen
  screen.setBackgroundColor(Color.parseColor(if(dark)(if(accentId==MONO)"#000000" else "#080A12") else (if(accentId==MONO)"#F3F3F3" else "#F1F3FA")))
  val stack=SecureLayout(this).apply{orientation=LinearLayout.VERTICAL}
  screen.addView(stack)
  screen.setOnApplyWindowInsetsListener{_,i->
   val b=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
   val pad=maxOf(dp(18),(resources.displayMetrics.widthPixels-dp(520))/2)
   stack.setPadding(pad+b.left,b.top+dp(16),pad+b.right,b.bottom+dp(26));i
  }
  window.insetsController?.setSystemBarsAppearance(if(dark)0 else 24,24)
  fun add(v:View,gap:Int=10){stack.addView(v,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(gap)})}
  fun title(s:String,size:Int,c:Int=ink)=label(s,size,c).apply{
   typeface=Typeface.create(Typeface.DEFAULT,650,false);letterSpacing=-.02f
  }
  fun section(s:String){
   add(title(s,19).apply{setPadding(dp(4),0,0,0)},24)
  }
  fun box()=LinearLayout(this).apply{
   orientation=LinearLayout.VERTICAL
   background=rounded(surface,22).apply{setStroke(1,tintAlpha(sub,38))}
   clipToOutline=true
   add(this)
  }
  fun LinearLayout.split(){
   if(childCount>0)addView(View(this@Main).apply{setBackgroundColor(tintAlpha(sub,42))},
    LinearLayout.LayoutParams(-1,1).apply{leftMargin=dp(17);rightMargin=dp(17)})
  }
  fun LinearLayout.option(name:String,key:String,initial:Boolean,hint:String="",redraw:Boolean=false){
   split()
   val line=LinearLayout(this@Main).apply{
    gravity=Gravity.CENTER_VERTICAL;setPadding(dp(17),dp(13),dp(15),dp(13));minimumHeight=dp(58)
   }
   val words=LinearLayout(this@Main).apply{
    orientation=LinearLayout.VERTICAL
    addView(title(name,16))
    if(hint.isNotBlank())addView(label(hint,13,sub).apply{setPadding(0,dp(3),dp(8),0)})
   }
   line.addView(words,LinearLayout.LayoutParams(0,-2,1f))
   val toggle=Switch(this@Main).apply{
    contentDescription=name;isChecked=prefs.getBoolean(key,initial);neonStyle(accent,dark)
    setOnCheckedChangeListener{_,yes->
     prefs.edit().putBoolean(key,yes).apply()
     if(key=="on" && yes)restoreIsland()
     if(redraw)drawSettings()
    }
   }
   line.addView(toggle);line.setOnClickListener{toggle.toggle()};addView(line)
  }
  val media=runCatching{getSystemService(NotificationManager::class.java)?.isNotificationListenerAccessGranted(listener)==true}.getOrDefault(false)
  val overlay=runCatching{Settings.canDrawOverlays(this)}.getOrDefault(false)
  val stats=usage()
  val ready=media && overlay
  val phone=checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE)==0
  add(title("Island",36),0)
  val hero=NeonPanel(this,dark,accent,true).apply{
   background=rounded(surface,26);clipToOutline=true
   orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_HORIZONTAL
   setPadding(dp(12),dp(23),dp(12),dp(23))
  }
  val wide=prefs.getBoolean("large",true)
  val capsule=LinearLayout(this).apply{
   gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),0,dp(12),0)
   background=rounded(Color.BLACK,26).apply{setStroke(dp(1),tintAlpha(peach,140))}
   addView(title("♫",21,peach))
   addView(Space(this@Main),LinearLayout.LayoutParams(0,1,1f))
   addView(title("▂▅▇▃",13,peach))
  }
  hero.addView(capsule,dp(if(wide)148 else 126),dp(if(wide)44 else 36))
  hero.addView(title(when{
   !prefs.getBoolean("on",true)->"Island is off"
   !ready->"Finish setup"
   else->"Ready for playback"
  },14).apply{setPadding(0,dp(11),0,0)})
  add(hero,14)
  box().option("Enable Island","on",true,redraw=true)
  fun permissions(){
   section("Permissions")
   val group=box()
   fun link(name:String,desc:String,ok:Boolean,action:String,fallback:String){
    group.split()
    val line=LinearLayout(this).apply{
     gravity=Gravity.CENTER_VERTICAL;setPadding(dp(17),dp(14),dp(16),dp(14))
    }
    val words=LinearLayout(this).apply{
     orientation=LinearLayout.VERTICAL;addView(title(name,15))
     addView(label(desc,13,sub).apply{setPadding(0,dp(3),dp(6),0)})
    }
    line.addView(words,LinearLayout.LayoutParams(0,-2,1f))
    line.addView(title(if(ok)"✓" else "›",22,accent))
    line.setOnClickListener{
     val intent=Intent(action)
     if(action==Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
      intent.putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,listener.flattenToString())
     else if(action!=Settings.ACTION_ACCESSIBILITY_SETTINGS)intent.data=Uri.parse("package:$packageName")
     runCatching{startActivity(intent)}.recoverCatching{startActivity(Intent(fallback))}
      .onFailure{Toast.makeText(this,"Open Android settings to continue.",1).show()}
    }
    group.addView(line)
   }
   link("Notification access","Android grants broad notification access. Island processes only supported activity data locally.",media,Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
   link("Display over other apps","Shows the island around the camera cutout.",overlay,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
   link("Usage access","Optional. Hides Island while your music app is in the foreground.",stats,Settings.ACTION_USAGE_ACCESS_SETTINGS,Settings.ACTION_USAGE_ACCESS_SETTINGS)
   link("Island – Tap controls","Tap the island in the status bar. Does not read the screen or perform gestures.",IslandTap.active!=null,Settings.ACTION_ACCESSIBILITY_SETTINGS,Settings.ACTION_ACCESSIBILITY_SETTINGS)
  }
  if(!ready)permissions()
  section("Appearance")
  val design=box().apply{setPadding(dp(12),dp(12),dp(12),dp(8))}
  val modes=LinearLayout(this).apply{background=rounded(tintAlpha(sub,24),16);setPadding(dp(3),dp(3),dp(3),dp(3))}
  for((n,name) in listOf(2 to "Dark",1 to "Light",0 to "System")){
   val active=prefs.getInt("mode",2)==n
   modes.addView(title(name,14,if(active && accentId==MONO && !dark)Color.WHITE else if(active)Color.BLACK else ink).apply{
    gravity=Gravity.CENTER;isSelected=active
    if(active)background=rounded(if(accentId==MONO)accent else peach,13)
    setOnClickListener{prefs.edit().putInt("mode",n).apply();drawSettings()}
   },LinearLayout.LayoutParams(0,dp(44),1f))
  }
  design.addView(modes)
  design.addView(title("Accent color  ·  "+neonNames[accentId],14,sub).apply{setPadding(dp(5),dp(16),0,0)})
  design.addView(paletteRow(accentId,dark){prefs.edit().putInt("accent",it).apply();drawSettings()})
  section("Activities")
  box().apply{
   option("Headphones","phones",true,"Show a brief alert when headphones connect or disconnect.")
   option("Calls","calls",true,"Prioritize incoming and ongoing calls.",true)
   if(prefs.getBoolean("calls",true) && !phone){
    addView(title("Allow phone status access  ›",14,accent).apply{
     setPadding(dp(17),0,dp(15),dp(12));minimumHeight=dp(44)
     setOnClickListener{runCatching{requestPermissions(arrayOf(android.Manifest.permission.READ_PHONE_STATE),31)}.onFailure{Toast.makeText(this@Main,"Open Android settings to continue.",0).show()}}
    })
   }
   option("Navigation","nav",true,"Show active Google Maps directions, even when Maps is open.",true)
   if(prefs.getBoolean("nav",true)){
    val status=label("",13,sub).apply{setPadding(dp(17),0,dp(17),dp(10))}
    addView(status)
    status.post(object:Runnable{
     override fun run(){
      if(!status.isAttachedToWindow)return
      val line=when{
       !prefs.getBoolean("on",true)->"Island is off."
       !media->"Allow notification access."
       !overlay->"Allow Island to display over other apps."
       else->RouteStatus.message
      }
      if(status.text!=line)status.text=line
      status.postDelayed(this,1000)
     }
    })
    addView(title("Google Maps notifications  ›",14,accent).apply{
     setPadding(dp(17),0,dp(15),dp(12));minimumHeight=dp(44)
     setOnClickListener{
      runCatching{startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,Navigation.MAPS))}
       .onFailure{Toast.makeText(this@Main,"Open Google Maps in Android settings.",0).show()}
     }
    })
   }
   option("Timer","timer",true,"Show active countdowns from supported clock apps.")
  }
  section("Playback")
  box().apply{
   option("Large island","large",true,"Use a wider island around the camera.",true)
   option("Compact player","compact",true,"Use a smaller player when you expand the island.")
   option("Show on lock screen","locked",false,"Opt in to generic activity indicators. Details and Island controls stay hidden until unlocked.")
   option("Hide media card","filter",false,"Snooze verified media notifications for one minute at a time. Never while locked.",true)
   if(prefs.getBoolean("filter",false))option("All players","filterAll",true,"Turn off to apply only to Square.")
  }
  filterInfo=null
  if(prefs.getBoolean("filter",false)){
   filterInfo=label(prefs.getString("filterStatusEn","Waiting for playback…").orEmpty(),13,sub)
   add(filterInfo!!)
  }
  if(ready)permissions()
  add(label("Island 2.0.10  ·  Processed on this device",13,sub).apply{gravity=Gravity.CENTER},24)
  setContentView(screen)
  screen.post{screen.scrollTo(0,old)}
 }
}
