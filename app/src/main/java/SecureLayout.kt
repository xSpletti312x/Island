package app.dynamicisland.overlay

import android.content.Context
import android.view.MotionEvent
import android.widget.LinearLayout

/** Reject gestures covered by another window before they reach a sensitive control. */
class SecureLayout(context:Context):LinearLayout(context){
 override fun onFilterTouchEventForSecurity(event:MotionEvent):Boolean{
  val obscured=MotionEvent.FLAG_WINDOW_IS_OBSCURED or MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED
  return event.flags and obscured==0 && super.onFilterTouchEventForSecurity(event)
 }
}
