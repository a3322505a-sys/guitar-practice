package com.a3322505a.guitarlearning

import android.content.Context
import com.a3322505a.guitarlearning.assets.song.*
import com.a3322505a.guitarlearning.music.score.PracticeKey
import com.a3322505a.guitarlearning.practice.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BundledSongsTest {
    @Test fun bundledV2PackagesCompileAndPracticeSettingsSurviveReloadDisableAndRollback() {
        val root = java.nio.file.Files.createTempDirectory("bundle-restart").toFile()
        val repo = SongTestLibrary.repository(root)
        val library = repo.reload()
        assertTrue(library.diagnostics.toString(), library.diagnostics.isEmpty())
        assertEquals(25, library.packages.size)
        assertTrue(library.packages.map { it.identity.packageId }.toSet().containsAll(setOf(
            "local.mozart", "local.shayou", "personal.jpop-chords-20261103", "local.tsukiusagi.condensed-ensemble",
            "user.canon-drop-d.fingerstyle-60", "local.imprisoned-xii-lead-gp", "local.tada-kimi-ni-hare-lead-gp",
            "local.am-pentatonic-daily-six-drills", "local.aimer-kataomoi-gp7",
            "study.fretboard-navigation", "study.chord-families-transitions", "study.legato-hammer-pull-slide",
            "study.rhythm-strumming-muting", "study.fingerstyle-foundations"
        )))
        assertEquals(4, repo.resolve(PracticeKey("local.aimer-kataomoi-gp7", "kataomoi-full-performed").encoded).sequence.capoFret)
        val canonPlan = repo.resolve(PracticeKey("user.canon-drop-d.fingerstyle-60", "full").encoded).sequence.performance
        assertEquals(listOf(64, 59, 55, 50, 45, 40), canonPlan.score.tracks.first().openStringMidi)
        val tsukiusagi = SongReader(SongTestLibrary.schema()).read(
            SongTestLibrary.assets.resolve("mawaru-sora-usagi.gpractice").readBytes(),
        )
        assertTrue(tsukiusagi.practices.none { it.muteMainTrack })
        val jpop = SongReader(SongTestLibrary.schema()).read(
            SongTestLibrary.assets.resolve("jpop-chords.gpractice").readBytes(),
        )
        assertEquals(4, jpop.identity.revision)
        assertEquals(7, jpop.practices.size)
        assertTrue(jpop.practices.map { it.id }.containsAll(setOf("ameagari_intro", "ooparts_verse")))
        val rhythm04 = SongReader(SongTestLibrary.schema()).read(
            SongTestLibrary.assets.resolve("04-rhythm-strumming-muting.gpractice").readBytes(),
        )
        assertEquals(2, rhythm04.identity.revision)
        assertEquals(7, rhythm04.practices.size)
        assertTrue(rhythm04.practices.any { it.id == "p07_ooparts_chorus" })
        assertFalse(library.aliases.keys.any { it.startsWith("SB-") || it.startsWith("K265-") })
        val selected = repo.resolve(PracticeKey("local.shayou", "SHA-INTRO").encoded)
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("bundle-settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = PhraseSettingsStore(prefs, repo::named)
        store.select(selected); store.save(selected, 73, 8, BarRange(1, 2))
        val reloaded = SongTestLibrary.repository(root).also { it.reload() }
        val restored = PhraseSettingsStore(prefs, reloaded::named)
        assertEquals(selected.id, restored.selected().id)
        assertEquals(PhraseSettings(73, 8, BarRange(1, 2)), restored.load(reloaded.resolve(selected.id)))
        val revision = repo.revisions("local.shayou").single()
        repo.disable("local.shayou")
        assertEquals(selected.id, store.selected().id)
        assertTrue(store.selected().unprepared)
        assertTrue(runCatching { repo.resolve(selected.id) }.isFailure)
        repo.rollback(revision)
        assertEquals(selected.id, store.selected().id)
        assertEquals(73, store.load(repo.resolve(selected.id)).bpm)
    }

    @Test fun independentPackageReadsKeepAllPracticeIdsScoresAndExplicitFingerings() {
        val reader = SongReader(SongTestLibrary.schema())
        val repo = SongTestLibrary.repository().also { it.reload() }
        var count = 0
        SongTestLibrary.assets.listFiles()!!.filter { it.extension == "gpractice" }.forEach { file ->
            val source = reader.read(file.readBytes())
            source.practices.forEach { practice ->
                val phrase = repo.resolve(PracticeKey(source.identity.packageId, practice.id).encoded)
                val plan = phrase.sequence.performance
                assertEquals(practice.id, plan.practice.id)
                assertEquals(source.score, plan.score)
                assertTrue(phrase.id, plan.notes.isNotEmpty())
                plan.notes.forEach { note ->
                    val expected = note.note.harmonic?.soundMidi ?: note.track.midi(note.note.string, note.note.fret)
                    assertEquals(note.note.id, expected, note.note.midi)
                }
                count++
            }
        }
        assertEquals(repo.snapshot.phrases.size, count)
        repo.snapshot.chords.forEach { chord ->
            assertNull(chord.id, chord.unavailableReason)
            chord.positions.filter { it.fret > 0 }.forEach { assertTrue(chord.fingers[6 - it.string] in 1..5) }
        }
    }
}
