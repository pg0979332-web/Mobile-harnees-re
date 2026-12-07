package com.jarves.mh.terminal

/** Session tabs per terminal "base key" (e.g. a project id). Max [MAX] tabs like Android Code Studio. */
object TaizenTerminalTabs {
    const val MAX = 5

    data class Tab(val id: Int, val key: String)

    private val tabs = HashMap<String, MutableList<Tab>>()
    private val counters = HashMap<String, Int>()

    @Synchronized
    fun list(base: String): List<Tab> = tabs[base]?.toList() ?: emptyList()

    @Synchronized
    fun add(base: String): Tab? {
        val list = tabs.getOrPut(base) { mutableListOf() }
        if (list.size >= MAX) return null
        val id = (counters[base] ?: 0) + 1
        counters[base] = id
        return Tab(id, "$base#$id").also { list.add(it) }
    }

    @Synchronized
    fun remove(base: String, id: Int) {
        tabs[base]?.removeAll { it.id == id }
    }

    /** Key of the first tab: handy for sending a command to "the" terminal of [base]. */
    @Synchronized
    fun primaryKey(base: String): String? = tabs[base]?.firstOrNull()?.key
}
