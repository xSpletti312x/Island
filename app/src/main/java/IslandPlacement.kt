package app.dynamicisland.overlay

/** Coordinates relative to the center of the display. Pixel values use the same density. */
object IslandPlacement {
    data class Placement(val width:Int,val x:Int)
    fun place(displayWidth:Int,desiredWidth:Int,expanded:Boolean,edgeMargin:Int,cameraCenter:Int,leftReserve:Int,rightReserve:Int,minCompact:Int):Placement {
        val maximum=(displayWidth-2*edgeMargin).coerceAtLeast(1)
        if(expanded)return Placement(desiredWidth.coerceIn(1,maximum),0)
        val center=cameraCenter.coerceIn(edgeMargin,displayWidth-edgeMargin)
        val physicalMaximum=(2*minOf(center-edgeMargin,displayWidth-edgeMargin-center)).coerceAtLeast(1)
        // Keep equal space on both sides of the actual camera, leaving room for system icons.
        val room=2*minOf(center-leftReserve,displayWidth-rightReserve-center)
        val width=minOf(maximum,physicalMaximum,desiredWidth,maxOf(minCompact,room))
        return Placement(width,center-displayWidth/2)
    }
}
