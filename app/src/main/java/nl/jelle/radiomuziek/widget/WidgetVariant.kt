package nl.jelle.radiomuziek.widget

import androidx.annotation.LayoutRes
import nl.jelle.radiomuziek.R

/**
 * De vier ondersteunde widgetvarianten (analoog aan Audials Play).
 */
enum class WidgetVariant(
    @LayoutRes val layoutResId: Int,
    val hasSkipButtons: Boolean,
    val providerClass: Class<*>
) {
    STANDARD(R.layout.widget_standard, true, StandardWidgetProvider::class.java),
    TRANSPARENT(R.layout.widget_transparent, true, TransparentWidgetProvider::class.java),
    CARD(R.layout.widget_card, true, CardWidgetProvider::class.java),
    SMALL(R.layout.widget_small, false, SmallWidgetProvider::class.java)
}
