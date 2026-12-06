package id.andreasmbngaol.agallery.domain.model.settings

/** Root navigation presentation chosen by the user. */
enum class NavigationLayout {
    /** Navigation rail on wide windows, floating bottom bar otherwise. */
    AUTO,

    /** Always use the floating bottom bar. */
    BOTTOM_BAR,

    /** Always use the left navigation rail (desktop-style). */
    NAV_RAIL,
}
