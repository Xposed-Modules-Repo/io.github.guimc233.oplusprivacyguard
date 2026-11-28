package io.github.guimc233.oplusprivacyguard.model

data class Contributor(
    val name: String,
    val handle: String,
    val role: String,
    val url: String? = null,
)

object ContributorCatalog {
    val ALL: List<Contributor> = listOf(
        Contributor(
            name = "Guimc",
            handle = "@guimc233",
            role = "项目作者 · 维护者",
            url = "https://github.com/guimc233",
        ),
        Contributor(
            name = "Antigravity",
            handle = "@google-deepmind",
            role = "逆向审计 · 模块与界面开发",
            url = "https://antigravity.google",
        ),
    )
}
