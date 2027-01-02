import org.junit.Test

class IslandTest {
 @Test fun fullscreen() = checkFullscreen()
 @Test fun placement() = checkPlacement()
 @Test fun routes() = checkRoutes()
 @Test fun mediaFilters() = checkFilter()
 @Test fun sessionPriority() = checkSelection()
 @Test fun timeline() = checkTimelineTest()
 @Test fun noticeActions() = checkActions()
 @Test fun securityPolicy() = checkSecurityPolicy()
}
