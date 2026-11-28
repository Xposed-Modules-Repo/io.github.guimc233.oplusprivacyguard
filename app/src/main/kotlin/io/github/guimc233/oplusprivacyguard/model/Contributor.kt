package io.github.guimc233.oplusprivacyguard.model

import androidx.annotation.DrawableRes
import io.github.guimc233.oplusprivacyguard.R

data class Contributor(
    val name: String,
    val handle: String,
    val role: String,
    @DrawableRes val avatarRes: Int,
    val url: String? = null,
)

object ContributorCatalog {
    val ALL: List<Contributor> = listOf(
        Contributor(
            name = "Guimc",
            handle = "@guimc233",
            role = "项目作者 · 维护者",
            avatarRes = R.drawable.avatar_guimc233,
            url = "https://github.com/guimc233",
        ),
        Contributor(
            name = "Antigravity",
            handle = "@google-deepmind",
            role = "逆向审计 · 模块与界面开发",
            avatarRes = R.drawable.avatar_antigravity,
            url = "https://antigravity.google",
        ),
    )
}
