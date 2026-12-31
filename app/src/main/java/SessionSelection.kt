package app.dynamicisland.overlay

import android.media.session.PlaybackState

// A pause belongs to the current session, irrespective of how long it has lasted.
fun <T:Any> selectSession(sessions:List<T>,currentSession:(T)->Boolean,state:(T)->Int?):T? {
 var retained:T?=null
 for(session in sessions){
  when(state(session)){
   PlaybackState.STATE_PLAYING -> return session
   PlaybackState.STATE_PAUSED,PlaybackState.STATE_BUFFERING,PlaybackState.STATE_CONNECTING,
   PlaybackState.STATE_SKIPPING_TO_NEXT,PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
   PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM,PlaybackState.STATE_FAST_FORWARDING,
   PlaybackState.STATE_REWINDING -> if(currentSession(session))retained=session
  }
 }
 return retained
}
