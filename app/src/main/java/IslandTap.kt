package app.dynamicisland.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class IslandTap:AccessibilityService(){
 companion object {
  var active:IslandTap?=null
   private set
 }
 override fun onServiceConnected(){
  super.onServiceConnected()
  active=this
 }
 private fun clear(){if(active===this)active=null}
 override fun onUnbind(intent:Intent):Boolean {clear();return super.onUnbind(intent)}
 override fun onDestroy(){clear();super.onDestroy()}
 override fun onAccessibilityEvent(event:AccessibilityEvent?) {}
 override fun onInterrupt() {}
}
