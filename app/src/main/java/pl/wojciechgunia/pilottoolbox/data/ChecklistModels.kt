package pl.wojciechgunia.pilottoolbox.data

data class ChecklistData(val phases: List<ChecklistPhase>)
data class ChecklistPhase(val name: String, val items: List<ChecklistItem>)
data class ChecklistItem(
    val task: String = "",
    val action: String = "",
    val state: Boolean = false,
    val comment: String? = null,
    val align: String? = null,
    val space: String? = null
)