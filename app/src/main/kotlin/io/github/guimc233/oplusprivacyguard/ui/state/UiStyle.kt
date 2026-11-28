package io.github.guimc233.oplusprivacyguard.ui.state

enum class UiStyle(val id: Int, val label: String) {
    MIUIX(0, "Miuix"),
    MD3_EXPRESSIVE(1, "MD3 Expressive"),
    KAWAII_MINIMAL(2, "可爱极简 (Kawaii)"),
    ;

    companion object {
        fun fromId(id: Int): UiStyle = entries.find { it.id == id } ?: MIUIX
    }
}
