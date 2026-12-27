package com.raival.compose.file.explorer.screen.viewer

import com.raival.compose.file.explorer.screen.main.tab.files.misc.FileSortingPrefs
import com.raival.compose.file.explorer.screen.main.tab.files.misc.SortingMethod.SORT_BY_NAME
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ViewerLocalFilesTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun listsOnlyMatchingVisibleExtensionsInNaturalNameOrder() {
        val dir = folder.root
        File(dir, "img10.jpg").writeText("a")
        File(dir, "img2.jpg").writeText("b")
        File(dir, "notes.txt").writeText("c")
        File(dir, ".hidden.jpg").writeText("d")
        File(dir, "nested").mkdir()

        val listed = ViewerLocalFiles.listSiblingFiles(
            parentDir = dir,
            extensions = listOf("jpg", "jpeg"),
            showHiddenFiles = false,
            sortingPrefs = FileSortingPrefs(sortMethod = SORT_BY_NAME)
        )

        assertEquals(listOf("img2.jpg", "img10.jpg"), listed.map { it.name })
    }

    @Test
    fun includesHiddenFilesWhenPreferenceAllows() {
        val dir = folder.root
        File(dir, "a.png").writeText("a")
        File(dir, ".secret.png").writeText("b")

        val listed = ViewerLocalFiles.listSiblingFiles(
            parentDir = dir,
            extensions = listOf("png"),
            showHiddenFiles = true,
            sortingPrefs = FileSortingPrefs()
        )

        assertEquals(listOf(".secret.png", "a.png"), listed.map { it.name })
    }

    @Test
    fun reverseNameSortAndIndexLookup() {
        val dir = folder.root
        File(dir, "a.mp3").writeText("a")
        File(dir, "b.mp3").writeText("b")

        val listed = ViewerLocalFiles.listSiblingFiles(
            parentDir = dir,
            extensions = listOf("mp3"),
            showHiddenFiles = false,
            sortingPrefs = FileSortingPrefs(reverseSorting = true)
        )

        assertEquals(listOf("b.mp3", "a.mp3"), listed.map { it.name })
        assertEquals(1, ViewerLocalFiles.indexOfName(listed, "a.mp3"))
        assertEquals(-1, ViewerLocalFiles.indexOfName(listed, "missing.mp3"))
    }
}
