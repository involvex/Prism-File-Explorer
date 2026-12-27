package com.raival.compose.file.explorer.screen.viewer

import com.raival.compose.file.explorer.screen.main.tab.files.misc.FileSortingPrefs
import com.raival.compose.file.explorer.screen.main.tab.files.misc.SortingMethod.SORT_BY_DATE
import com.raival.compose.file.explorer.screen.main.tab.files.misc.SortingMethod.SORT_BY_NAME
import com.raival.compose.file.explorer.screen.main.tab.files.misc.SortingMethod.SORT_BY_SIZE
import com.raival.compose.file.explorer.screen.main.tab.files.misc.SortingMethod.SORT_BY_TYPE
import java.io.File
import java.util.Locale

/**
 * Lists sibling files in a local folder for viewer paging.
 * Pure JVM so unit tests can cover filtering and sort without Android.
 */
object ViewerLocalFiles {
    fun extensionOf(name: String): String {
        val dot = name.lastIndexOf('.')
        if (dot < 0 || dot == name.lastIndex) return ""
        return name.substring(dot + 1).lowercase(Locale.ROOT)
    }

    fun listSiblingFiles(
        parentDir: File,
        extensions: Collection<String>,
        showHiddenFiles: Boolean,
        sortingPrefs: FileSortingPrefs
    ): List<File> {
        if (!parentDir.isDirectory || !parentDir.canRead()) return emptyList()
        val allowed = extensions.map { it.lowercase(Locale.ROOT) }.toSet()
        val files = parentDir.listFiles()
            ?.filter { file ->
                file.isFile &&
                    allowed.contains(extensionOf(file.name)) &&
                    (showHiddenFiles || !file.name.startsWith("."))
            }
            .orEmpty()
            .toMutableList()

        val comparator = comparatorFor(sortingPrefs)
        files.sortWith(comparator)
        return files
    }

    fun indexOfName(files: List<File>, name: String?): Int {
        if (name.isNullOrBlank()) return -1
        return files.indexOfFirst { it.name == name }
    }

    private fun comparatorFor(sortingPrefs: FileSortingPrefs): Comparator<File> {
        val base = when (sortingPrefs.sortMethod) {
            SORT_BY_DATE -> compareBy<File> { it.lastModified() }
            SORT_BY_SIZE -> compareBy { it.length() }
            SORT_BY_TYPE -> compareBy<File> { extensionOf(it.name) }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SORT_BY_NAME -> naturalNameComparator()
            else -> naturalNameComparator()
        }
        return if (sortingPrefs.reverseSorting) base.reversed() else base
    }

    private fun naturalNameComparator(): Comparator<File> {
        return Comparator { left, right -> naturalCompare(left.name, right.name) }
    }

    internal fun naturalCompare(str1: String, str2: String): Int {
        val s1 = str1.lowercase(Locale.getDefault())
        val s2 = str2.lowercase(Locale.getDefault())
        var i1 = 0
        var i2 = 0
        while (i1 < s1.length && i2 < s2.length) {
            val c1 = s1[i1]
            val c2 = s2[i2]
            if (c1.isDigit() && c2.isDigit()) {
                var num1 = 0L
                var num2 = 0L
                while (i1 < s1.length && s1[i1].isDigit()) {
                    num1 = num1 * 10 + (s1[i1] - '0')
                    i1++
                }
                while (i2 < s2.length && s2[i2].isDigit()) {
                    num2 = num2 * 10 + (s2[i2] - '0')
                    i2++
                }
                if (num1 != num2) return num1.compareTo(num2)
            } else {
                if (c1 != c2) {
                    return when {
                        c1.isDigit() && !c2.isDigit() -> -1
                        !c1.isDigit() && c2.isDigit() -> 1
                        else -> c1.compareTo(c2)
                    }
                }
                i1++
                i2++
            }
        }
        return s1.length.compareTo(s2.length)
    }
}
