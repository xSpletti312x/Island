package app.dynamicisland.overlay

/** Coordinates relative to the center of the display. Pixel values use the same density. */
object IslandPlacement {
    data class Placement(val width:Int,val x:Int)
    fun place(displayWidth:Int,desiredWidth:Int,expanded:Boolean,edgeMargin:Int,cameraCenter:Int,leftReserve:Int,rightReserve:Int,minCompact:Int):Placement {
        val screen=displayWidth.coerceAtLeast(1)
        val edge=edgeMargin.coerceIn(0,(screen-1)/2)
        val maximum=screen-2*edge
        if(expanded)return Placement(desiredWidth.coerceIn(1,maximum),0)
        val center=cameraCenter.coerceIn(edge,screen-edge)
        val physicalMaximum=(2*minOf(center-edge,screen-edge-center)).coerceAtLeast(1)
        // Keep equal space on both sides of the actual camera, leaving room for system icons.
        val room=2*minOf(center-leftReserve.coerceAtLeast(0),screen-rightReserve.coerceAtLeast(0)-center)
        val width=minOf(maximum,physicalMaximum,desiredWidth.coerceAtLeast(1),maxOf(minCompact,room,1))
        return Placement(width,center-screen/2)
    }
}
