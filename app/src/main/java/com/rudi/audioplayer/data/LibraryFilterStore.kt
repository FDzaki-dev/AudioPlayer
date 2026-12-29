package com.rudi.audioplayer.data

import android.content.Context

/**
 * Lets the user scope their library to specific folders (e.g. excluding
 * WhatsApp's audio folder) and hide individual songs from view. Nothing here
 * ever touches the actual files on disk — it only filters what MusicRepository
 * returns to the UI.
 */
class LibraryFilterStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getExcludedFolders(): Set<String> =
        prefs.getStringSet(KEY_EXCLUDED_FOLDERS, emptySet()) ?: emptySet()

    fun setFolderExcluded(folderPath: String, excluded: Boolean) {
        val current = getExcludedFolders().toMutableSet()
        if (excluded) current.add(folderPath) else current.remove(folderPath)
        prefs.edit().putStringSet(KEY_EXCLUDED_FOLDERS, current).apply()
    }

    fun getHiddenSongIds(): Set<Long> =
        (prefs.getStringSet(KEY_HIDDEN_SONGS, emptySet()) ?: emptySet())
            .mapNotNull { it.toLongOrNull() }
            .toSet()

    fun setSongHidden(songId: Long, hidden: Boolean) {
        val current = getHiddenSongIds().map { it.toString() }.toMutableSet()
        if (hidden) current.add(songId.toString()) else current.remove(songId.toString())
        prefs.edit().putStringSet(KEY_HIDDEN_SONGS, current).apply()
    }

    /** Batch 597 — urutan tab Lagu / Album yang dipilih user (tersimpan; default = perilaku lama). */
    fun getSongSort(): SongSort = SongSort.fromName(prefs.getString(KEY_SONG_SORT, null))

    fun setSongSort(sort: SongSort) {
        prefs.edit().putString(KEY_SONG_SORT, sort.name).apply()
    }

    fun getAlbumSort(): AlbumSort = AlbumSort.fromName(prefs.getString(KEY_ALBUM_SORT, null))

    fun setAlbumSort(sort: AlbumSort) {
        prefs.edit().putString(KEY_ALBUM_SORT, sort.name).apply()
    }

    fun getCompactRows(): Boolean = prefs.getBoolean(KEY_COMPACT_ROWS, false)

    fun setCompactRows(compact: Boolean) {
        prefs.edit().putBoolean(KEY_COMPACT_ROWS, compact).apply()
    }

    /** Applies the current exclusion rules to a freshly scanned song list. */
    fun apply(songs: List<Song>): List<Song> {
        val excludedFolders = getExcludedFolders()
        val hiddenIds = getHiddenSongIds()
        if (excludedFolders.isEmpty() && hiddenIds.isEmpty()) return songs
        return songs.filter { shouldKeep(it.folderPath, it.id, excludedFolders, hiddenIds) }
    }

    companion object {
        private const val PREFS_NAME = "library_filter"
        private const val KEY_EXCLUDED_FOLDERS = "excluded_folders"
        private const val KEY_HIDDEN_SONGS = "hidden_songs"
        private const val KEY_SONG_SORT = "song_sort"
        private const val KEY_ALBUM_SORT = "album_sort"
        private const val KEY_COMPACT_ROWS = "compact_rows"

        /**
         * Pure predicate behind [apply], operating on plain folderPath/id instead of a full
         * [Song] so it's unit-testable without constructing a Song (which needs a real
         * android.net.Uri — not safely constructible in a plain-JVM test).
         */
        internal fun shouldKeep(
            folderPath: String,
            id: Long,
            excludedFolders: Set<String>,
            hiddenIds: Set<Long>
        ): Boolean = folderPath !in excludedFolders && id !in hiddenIds
    }
}
