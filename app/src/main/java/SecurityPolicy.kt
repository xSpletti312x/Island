package app.dynamicisland.overlay

/** Pure checks shared by the service and its regression tests. */
object SecurityPolicy {
    private val clockPackages = setOf(
        "com.google.android.deskclock", "com.android.deskclock",
        "com.sec.android.app.clockpackage", "com.oneplus.deskclock"
    )

    fun enabled(connected:Boolean, notificationAccess:Boolean, overlayAccess:Boolean,
                appEnabled:Boolean, interactive:Boolean, locked:Boolean, allowLocked:Boolean):Boolean =
        connected && notificationAccess && overlayAccess && appEnabled && interactive &&
            (!locked || allowLocked)

    fun trustedNavigation(source:String, sameProfile:Boolean):Boolean =
        sameProfile && source==Navigation.MAPS

    fun trustedCall(source:String, dialer:String?, sameProfile:Boolean):Boolean =
        sameProfile && dialer!=null && source==dialer

    fun trustedTimer(source:String, sameProfile:Boolean):Boolean =
        sameProfile && source in clockPackages

    fun mayAct(enabled:Boolean, unlocked:Boolean, attached:Boolean, sameTarget:Boolean):Boolean =
        enabled && unlocked && attached && sameTarget

    fun safeText(text:CharSequence?, limit:Int=250):String =
        text?.take(limit)?.toString()?.filterNot{
            it.isISOControl() || it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069' || it=='\u200e' || it=='\u200f'
        }.orEmpty()
}
