package hu.borota.voiceclient

/** Rajz szerkesztő módok (Android mobil). */
enum class PlanEditorMode {
    VIEW,
    DRAW_FALI_SZERELES,
    DRAW_SEGEDVONAL,
    PLACE_ICON,
    MOVE_ELEMENT,
    /** Falnézet: pozíció alapú lerakás (magasság + BAL/JOBB). */
    PLACE_FAL_POSITION
}

data class SelectedPlanTool(
    val name: String,
    val category: String,
    val toolType: String,
    val iconKey: String = ""
)
