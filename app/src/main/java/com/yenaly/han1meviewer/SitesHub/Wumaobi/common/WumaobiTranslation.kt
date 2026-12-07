package com.yenaly.han1meviewer.SitesHub.Wumaobi.common

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.util.translation.AppTranslation

object WumaobiTranslation {

    fun title(text: String): String = AppTranslation.instance().title(text, SiteType.WUMAOBI)

    fun tag(text: String): String = AppTranslation.instance().tag(text, SiteType.WUMAOBI)
}
