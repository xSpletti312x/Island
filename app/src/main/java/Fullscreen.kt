package app.dynamicisland.overlay

/** Hide immediately, then wait for the bars to settle before restoring the overlay. */
class Fullscreen {
 private var restoreAt=0L
 fun hidden(now:Long,locked:Boolean,statusVisible:Boolean):Boolean {
  if(locked){restoreAt=0;return false}
  if(!statusVisible){restoreAt=now+800;return true}
  return now<restoreAt
 }
}
