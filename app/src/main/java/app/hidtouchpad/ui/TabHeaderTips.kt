package app.hidtouchpad.ui

enum class TabHeaderId(val key: String) {
    PRESENTATION("presentation"),
    MEDIA("media"),
    YOUTUBE("youtube"),
    KEYPAD("keypad"),
    SHORTCUTS("shortcuts"),
    ;

    companion object {
        val keys: Set<String> = entries.map { it.key }.toSet()

        fun fromKey(key: String): TabHeaderId? = entries.firstOrNull { it.key == key }
    }
}

data class TabHeaderTips(
    val collapsed: Set<String> = emptySet(),
) {
    fun isExpanded(tab: TabHeaderId): Boolean = tab.key !in collapsed

    fun collapse(tab: TabHeaderId): TabHeaderTips = copy(collapsed = knownCollapsed() + tab.key)

    fun expand(tab: TabHeaderId): TabHeaderTips = copy(collapsed = knownCollapsed() - tab.key)

    fun setExpanded(tab: TabHeaderId, expanded: Boolean): TabHeaderTips {
        return if (expanded) expand(tab) else collapse(tab)
    }

    fun stored(): Set<String> = knownCollapsed()

    private fun knownCollapsed(): Set<String> = collapsed.filter { it in TabHeaderId.keys }.toSet()

    companion object {
        fun fromStored(values: Set<String>?): TabHeaderTips {
            val known = values.orEmpty().filter { it in TabHeaderId.keys }.toSet()
            return TabHeaderTips(known)
        }
    }
}
