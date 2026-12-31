package app.dynamicisland.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*

const val MONO = 7
val neonNames=listOf("Cyan","Mint","Lime","Orange","Pink","Violet","Red","Black & white")
val neonBright=listOf("#42E9FF","#46F7BD","#C1F765","#FFAE64","#FF78C5","#B199FF","#FF4046","#FFFFFF")
val neonDeep=listOf("#006777","#00634C","#416700","#994000","#9F1763","#613ACC","#C9081D","#000000")
fun neon(index:Int,dark:Boolean)=Color.parseColor((if(dark)neonBright else neonDeep)[index.coerceIn(neonNames.indices)])
fun tintAlpha(c:Int,a:Int)=(c and 0xffffff) or (a shl 24)
fun Switch.neonStyle(accent:Int,dark:Boolean){
 val states=arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf())
 thumbTintList=ColorStateList(states,intArrayOf(accent,if(dark)0xffa4a4b1.toInt() else 0xff727680.toInt()))
 trackTintList=ColorStateList(states,intArrayOf(tintAlpha(accent,102),if(dark)0xff414550.toInt() else 0xffdadde6.toInt()))
}
fun Context.paletteRow(index:Int,dark:Boolean,choose:(Int)->Unit):LinearLayout{
 val density=resources.displayMetrics.density
 val row=LinearLayout(this).apply{gravity=Gravity.CENTER}
 for(i in neonNames.indices){
  val chosen=i==index
  val cell=FrameLayout(this).apply{
   contentDescription=neonNames[i];isSelected=chosen
   setOnClickListener{if(!chosen)choose(i)}
  }
  val circle=TextView(this).apply{
   text=if(chosen)"✓" else "";textSize=18f;gravity=Gravity.CENTER
   typeface=Typeface.DEFAULT_BOLD
   setTextColor(Color.BLACK)
   if(i==MONO && chosen)setShadowLayer(2*density,0f,0f,Color.WHITE)
   background=GradientDrawable().apply{
    shape=GradientDrawable.OVAL
    if(i==MONO){
     orientation=GradientDrawable.Orientation.BL_TR
     colors=intArrayOf(Color.BLACK,Color.BLACK,Color.WHITE,Color.WHITE)
     setStroke((density+0.5f).toInt(),Color.GRAY)
    }else setColor(neon(i,true))
    if(chosen)setStroke((2*density).toInt(),if(dark)Color.WHITE else Color.BLACK)
   }
  }
  val d=((if(chosen)32 else 26)*density).toInt()
  cell.addView(circle,FrameLayout.LayoutParams(d,d,Gravity.CENTER))
  row.addView(cell,LinearLayout.LayoutParams(0,(54*density).toInt(),1f))
 }
 return row
}

// Draw the decorative light trails once per size, behind the native controls.
class NeonPanel(context:Context,private val dark:Boolean,private val accent:Int,private val island:Boolean):LinearLayout(context){
 private val brush=Paint(Paint.ANTI_ALIAS_FLAG)
 private val curves=mutableListOf<Path>()
 private lateinit var glow:Shader
 private lateinit var lines:Shader
 init{setWillNotDraw(false)}
 override fun onSizeChanged(w:Int,h:Int,ow:Int,oh:Int){
  super.onSizeChanged(w,h,ow,oh)
  if(w<=0||h<=0)return
  val x=w.toFloat(); val y=h.toFloat()
  glow=RadialGradient(x*(if(island).5f else .85f),y*.86f,x*.64f,tintAlpha(accent,if(dark)85 else 45),tintAlpha(accent,0),Shader.TileMode.CLAMP)
  lines=LinearGradient(0f,0f,x,y,intArrayOf(tintAlpha(accent,10),tintAlpha(accent,200),accent,tintAlpha(accent,50)),null,Shader.TileMode.CLAMP)
  curves.clear()
  for(i in 0..21){
   val t=i/21f
   curves+=Path().apply{
    moveTo(-x*.05f,y*(.7f+t*.42f))
    if(island)cubicTo(x*.34f,y*(1.55f-t),x*.7f,y*(.08f+t*1.35f),x*1.06f,y*(.72f-t*.32f))
    else cubicTo(x*.6f,y*(1.08f-t*.46f),x*.65f,y*(1.15f-t*.85f),x*1.08f,y*(.04f+t*.58f))
   }
  }
 }
 override fun onDraw(canvas:Canvas){
  super.onDraw(canvas)
  if(curves.isEmpty())return
  brush.style=Paint.Style.FILL;brush.shader=glow
  canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),brush)
  brush.shader=lines;brush.style=Paint.Style.STROKE
  for((i,p) in curves.withIndex()){
   brush.alpha=if(i==5 || i==16)245 else 105
   brush.strokeWidth=resources.displayMetrics.density*(if(i==5 || i==16)1.3f else .65f)
   canvas.drawPath(p,brush)
  }
  brush.alpha=255
 }
}
