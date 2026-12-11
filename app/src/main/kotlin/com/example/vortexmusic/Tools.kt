package io.github.vortexmusic.player

import android.app.Activity
import android.content.Intent

class ToolEntry(
    val title: String,
    val subtitle: String,
    val iconKind: Int,
    val action: () -> Unit
)

class ToolHost(
    val activity: Activity,
    val ui: Ui,
    val songs: () -> List<Song>,
    val reloadData: () -> Unit,
    val restartService: () -> Unit
) {
    val resultHandlers = ArrayList<(Int, Int, Intent?) -> Boolean>()
}

// Yeni araçlar buraya eklenir: install() ve entries() içine birer satır yeter.
object Tools {

    fun install(host: ToolHost) {
        ThemeTool.install(host)
        BackupTool.install(host)
        DuplicatesTool.install(host)
        LyricsTool.install(host)
        AudioTestTool.install(host)
        PrivateLibrary.install(host)
    }

    fun entries(host: ToolHost): List<ToolEntry> {
        val list = ArrayList<ToolEntry>()
        list.addAll(ThemeTool.entries(host))
        list.addAll(LyricsTool.entries(host))
        list.addAll(DuplicatesTool.entries(host))
        list.addAll(PrivateLibrary.entries(host))
        list.addAll(FolderFilter.entries(host))
        list.addAll(HomeSections.entries(host))
        list.addAll(WhatsNewTool.entries(host))
        list.addAll(BackupTool.entries(host))
        list.addAll(AudioCheckTool.entries(host))
        list.addAll(AudioTestTool.entries(host))
        return list
    }
}
