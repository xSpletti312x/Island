package app.dynamicisland.overlay

// Only follow an action from its own notification, in the current Android profile.
fun allowedAction(locked:Boolean, sameProfile:Boolean, source:String, creator:String?,
                  phone:Boolean, dialer:String?):Boolean =
 !locked && sameProfile && source==creator && (!phone || source==dialer)
