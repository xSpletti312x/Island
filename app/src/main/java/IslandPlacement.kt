package app.dynamicisland.overlay

/** Coordinates relative to the center of the display. Pixel values use the same density. */
object IslandPlacement {
    data class Placement(val width:Int,val x:Int)
    fun place(displayWidth:Int,desiredWidth:Int,expanded:Boolean,edgeMargin:Int,leftShift:Int,leftReserve:Int,rightReserve:Int,minCompact:Int):Placement {
        val maximum=(displayWidth-2*edgeMargin).coerceAtLeast(1)
        if(expanded)return Placement(desiredWidth.coerceIn(1,maximum),0)
        val center=displayWidth/2
        val availableLeft=center-leftReserve
        val availableRight=displayWidth-center-rightReserve
        // The small left shift creates more room for cellular, Wi-Fi and battery icons.
        // On small displays narrow the island where possible without crushing its contents.
        val room=2*minOf(availableLeft-leftShift,availableRight+leftShift)
        val width=minOf(maximum,desiredWidth,maxOf(minCompact,room))
        val maxShift=((displayWidth-width)/2-edgeMargin).coerceAtLeast(0)
        return Placement(width,-minOf(leftShift,maxShift))
    }
}
