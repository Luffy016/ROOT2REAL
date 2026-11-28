package io.github.luffy016.roottoreal.widget

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Launchers refuse to inflate any view class outside the RemoteViews allow-list ("Error inflating class android.view.View"). */
class WidgetLayoutTest {
    private val allowed = setOf("FrameLayout", "LinearLayout", "RelativeLayout", "GridLayout", "AnalogClock", "Button", "Chronometer",
        "ImageButton", "ImageView", "ProgressBar", "TextView", "ViewFlipper", "ListView", "GridView", "StackView", "AdapterViewFlipper",
        "ViewStub", "TextClock")

    @Test fun widgetLayoutsUseOnlyRemoteViewsClasses() {
        val files = File("src/main/res/layout").listFiles { f -> f.name.startsWith("swigo_") }!!
        assertTrue(files.isNotEmpty())
        files.forEach { f ->
            val tags = Regex("""<([A-Za-z][\w.]*)[\s>/]""").findAll(f.readText()).map { it.groupValues[1] }.filter { it != "xml" }.toSet()
            assertTrue(allowed.containsAll(tags), "${f.name} uses ${tags - allowed}")
        }
    }
}
