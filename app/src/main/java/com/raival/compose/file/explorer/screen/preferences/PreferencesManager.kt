package com.raival.compose.file.explorer.screen.preferences

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.raival.compose.file.explorer.App.Companion.globalClass
import com.raival.compose.file.explorer.common.emptyString
import com.raival.compose.file.explorer.common.fromJson
import com.raival.compose.file.explorer.common.toJson
import com.raival.compose.file.explorer.screen.main.startup.StartupTabs
import com.raival.compose.file.explorer.screen.main.tab.files.holder.ContentHolder
import com.raival.compose.file.explorer.screen.main.tab.files.misc.DefaultOpeningMethods
import com.raival.compose.file.explorer.screen.main.tab.files.misc.FileSortingPrefs
import com.raival.compose.file.explorer.screen.main.tab.files.misc.SortingMethod.SORT_BY_NAME
import com.raival.compose.file.explorer.screen.main.tab.files.misc.ViewConfigs
import com.raival.compose.file.explorer.screen.main.tab.home.data.getDefaultHomeLayout
import com.raival.compose.file.explorer.screen.preferences.constant.FileItemSize
import com.raival.compose.file.explorer.screen.preferences.constant.ThemePreference
import com.raival.compose.file.explorer.screen.preferences.misc.PrefSnapshot
import com.raival.compose.file.explorer.screen.preferences.misc.prefMutableState

class PreferencesManager {
    val singleChoiceDialog = SingleChoiceDialog()

    //---------- Appearance -------------//
    var theme by prefMutableState(
        keyName = "theme",
        defaultValue = ThemePreference.SYSTEM.ordinal,
        getPreferencesKey = { intPreferencesKey(it) }
    )

    var showBottomBarLabels by prefMutableState(
        keyName = "showBottomBarLabels",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var homeTabLayout by prefMutableState(
        keyName = "homeTabLayout",
        defaultValue = getDefaultHomeLayout().toJson(),
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    var dateTimeFormat by prefMutableState(
        keyName = "dateTimeFormat",
        defaultValue = "MMM dd, yyyy HH:mm:ss",
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    var hideToolbar by prefMutableState(
        keyName = "hideToolbar",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var dynamicColor by prefMutableState(
        keyName = "dynamicColor",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )


    //---------- File List -------------//
    var itemSize by prefMutableState(
        keyName = "fileListSize",
        defaultValue = FileItemSize.MEDIUM.ordinal,
        getPreferencesKey = { intPreferencesKey(it) }
    )

    var showFolderContentCount by prefMutableState(
        keyName = "showFolderContentCount",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var showHiddenFiles by prefMutableState(
        keyName = "showHiddenFiles",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    //---------- Behavior -------------//
    var showFileOptionMenuOnLongClick by prefMutableState(
        keyName = "showFileOptionMenuOnLongClick",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var disablePullDownToRefresh by prefMutableState(
        keyName = "disablePullDownToRefresh",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var skipHomeWhenTabClosed by prefMutableState(
        keyName = "skipHomeWhenTabClosed",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var closeTabOnBackPress by prefMutableState(
        keyName = "closeTabOnBackPress",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var confirmBeforeAppClose by prefMutableState(
        keyName = "confirmBeforeAppClose",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var rememberLastSession by prefMutableState(
        keyName = "rememberLastSession",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var lastSessionTabs by prefMutableState(
        keyName = "lastSessionTabs",
        defaultValue = StartupTabs.default().toJson(),
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    var useBuiltInViewer by prefMutableState(
        keyName = "useBuiltInViewer",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var backUsesLocationHistory by prefMutableState(
        keyName = "backUsesLocationHistory",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var hideRootStorage by prefMutableState(
        keyName = "hideRootStorage",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var startupTabs by prefMutableState(
        keyName = "startupTabs",
        defaultValue = StartupTabs.default().toJson(),
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    /**
     * Ordered bookmarks. Migrates once from the legacy unordered string-set key.
     */
    private var bookmarksJson by prefMutableState(
        keyName = "bookmarksList",
        defaultValue = emptyString,
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    var bookmarks: List<String>
        get() {
            if (bookmarksJson.isEmpty()) {
                val legacy = PrefSnapshot.read()[stringSetPreferencesKey("bookmarks")]
                if (!legacy.isNullOrEmpty()) {
                    val migrated = legacy.toList()
                    bookmarksJson = migrated.toJson()
                    PrefSnapshot.write { it.remove(stringSetPreferencesKey("bookmarks")) }
                    return migrated
                }
                return emptyList()
            }
            return fromJson(bookmarksJson) ?: emptyList()
        }
        set(value) {
            bookmarksJson = value.toJson()
        }

    /**
     * Ordered pinned files. Migrates once from the legacy unordered string-set key.
     */
    private var pinnedFilesJson by prefMutableState(
        keyName = "pinnedFilesList",
        defaultValue = emptyString,
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    var pinnedFiles: List<String>
        get() {
            if (pinnedFilesJson.isEmpty()) {
                val legacy = PrefSnapshot.read()[stringSetPreferencesKey("pinnedFiles")]
                if (!legacy.isNullOrEmpty()) {
                    val migrated = legacy.toList()
                    pinnedFilesJson = migrated.toJson()
                    PrefSnapshot.write { it.remove(stringSetPreferencesKey("pinnedFiles")) }
                    return migrated
                }
                return emptyList()
            }
            return fromJson(pinnedFilesJson) ?: emptyList()
        }
        set(value) {
            pinnedFilesJson = value.toJson()
        }

    var sftpServers by prefMutableState(
        keyName = "sftpServers",
        defaultValue = "[]",
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    var sftpKnownHosts by prefMutableState(
        keyName = "sftpKnownHosts",
        defaultValue = "{}",
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    var smbServers by prefMutableState(
        keyName = "smbServers",
        defaultValue = "[]",
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    var excludedPathsFromRecentFiles by prefMutableState(
        keyName = "excludedPathFromRecentFiles",
        defaultValue = emptySet(),
        getPreferencesKey = { stringSetPreferencesKey(it) }
    )

    var removeHiddenPathsFromRecentFiles by prefMutableState(
        keyName = "removeHiddenPathsFromRecentFiles",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    //---------- File Operation -------------//
    var signMergedApkBundleFiles by prefMutableState(
        keyName = "signMergedApkBundleFiles",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var moveToRecycleBin by prefMutableState(
        keyName = "moveToRecycleBin",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var disableRecycleBin by prefMutableState(
        keyName = "disableRecycleBin",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var shizukuEnabled by prefMutableState(
        keyName = "shizuku_enabled",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var defaultOpeningMethods by prefMutableState(
        keyName = "defaultOpeningMethods",
        defaultValue = DefaultOpeningMethods().toJson(),
        getPreferencesKey = { stringPreferencesKey(it) }
    )

    //---------- Text Editor -------------//
    var pinLineNumber by prefMutableState(
        keyName = "pinLineNumber",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var symbolPairAutoCompletion by prefMutableState(
        keyName = "symbolPairAutoCompletion",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var autoIndent by prefMutableState(
        keyName = "autoIndent",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var enableMagnifier by prefMutableState(
        keyName = "enableMagnifier",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var useICULibToSelectWords by prefMutableState(
        keyName = "useICULibToSelectWords",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var deleteEmptyLineFast by prefMutableState(
        keyName = "deleteEmptyLineFast",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var deleteMultiSpaces by prefMutableState(
        keyName = "deleteMultiSpaces",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var recentFilesLimit by prefMutableState(
        keyName = "textEditorRecentFilesLimit",
        defaultValue = -1,
        getPreferencesKey = { intPreferencesKey(it) }
    )

    var readOnly by prefMutableState(
        keyName = "readOnly",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var wordWrap by prefMutableState(
        keyName = "wordWrap",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )


    // //---------- File Sorting -------------//
    var defaultSortMethod by prefMutableState(
        keyName = "filesSortingMethod",
        defaultValue = SORT_BY_NAME,
        getPreferencesKey = { intPreferencesKey(it) }
    )

    var showFoldersFirst by prefMutableState(
        keyName = "showFoldersFirst",
        defaultValue = true,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    var reverse by prefMutableState(
        keyName = "reverseFilesSortingMethod",
        defaultValue = false,
        getPreferencesKey = { booleanPreferencesKey(it) }
    )

    fun getSortingPrefsFor(content: ContentHolder): FileSortingPrefs {
        return fromJson(
            PrefSnapshot.read()[stringPreferencesKey("fileSortingPrefs_${content.uniquePath}")]
        ) ?: getDefaultSortingPrefs()
    }

    fun getDefaultSortingPrefs() = FileSortingPrefs(
        sortMethod = defaultSortMethod,
        showFoldersFirst = showFoldersFirst,
        reverseSorting = reverse
    )

    fun getDefaultViewConfigPrefs(): ViewConfigs {
        return fromJson(
            PrefSnapshot.read()[stringPreferencesKey("viewConfigPrefs")]
        ) ?: ViewConfigs()
    }

    fun setDefaultViewConfigPrefs(prefs: ViewConfigs) {
        PrefSnapshot.write {
            it[stringPreferencesKey("viewConfigPrefs")] = prefs.toJson()
        }
    }

    fun getViewConfigPrefsFor(content: ContentHolder): ViewConfigs {
        return fromJson(
            PrefSnapshot.read()[stringPreferencesKey("viewConfigPrefs_${content.uniquePath}")]
        ) ?: getDefaultViewConfigPrefs()
    }

    fun setViewConfigPrefsFor(content: ContentHolder, prefs: ViewConfigs) {
        if (prefs == getDefaultViewConfigPrefs()) {
            PrefSnapshot.write {
                it.remove(stringPreferencesKey("viewConfigPrefs_${content.uniquePath}"))
            }
        } else {
            PrefSnapshot.write {
                it[stringPreferencesKey("viewConfigPrefs_${content.uniquePath}")] =
                    prefs.toJson()
            }
        }
    }

    fun setSortingPrefsFor(content: ContentHolder, prefs: FileSortingPrefs) {
        PrefSnapshot.write {
            it[stringPreferencesKey("fileSortingPrefs_${content.uniquePath}")] =
                prefs.toJson()
        }
    }

    fun deleteSortingPrefsFor(content: ContentHolder) {
        PrefSnapshot.write {
            it.remove(stringPreferencesKey("fileSortingPrefs_${content.uniquePath}"))
        }
    }

    class SingleChoiceDialog {
        var show by mutableStateOf(false)

        var title = emptyString
            private set
        var description = emptyString
            private set
        var choices = mutableListOf<String>()
            private set
        var onSelect: (choice: Int) -> Unit = {}
            private set
        var selectedChoice = -1

        fun dismiss() {
            show = false
            title = emptyString
            description = emptyString
            choices.clear()
            selectedChoice = -1
            onSelect = {}
        }

        fun show(
            title: String,
            description: String,
            choices: List<String>,
            selectedChoice: Int,
            onSelect: (choice: Int) -> Unit
        ) {
            this.title = title
            this.description = description
            this.choices.clear()
            this.choices.addAll(choices)
            this.onSelect = onSelect
            this.selectedChoice = selectedChoice
            show = true
        }
    }
}
