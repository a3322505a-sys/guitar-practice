package com.a3322505a.guitarlearning.ui

import com.a3322505a.guitarlearning.SongTestLibrary
import com.a3322505a.guitarlearning.assets.song.*
import com.a3322505a.guitarlearning.music.LessonMetadata
import com.a3322505a.guitarlearning.music.TeachingModule
import com.a3322505a.guitarlearning.music.score.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PackageLibraryTest {
    @Test fun libraryIncludesVisiblePracticesInSourceOrderIncludingVariantsAndTransitions() {
        val snapshot = SongTestLibrary.repository().reload()
        assertTrue(snapshot.diagnostics.joinToString(), snapshot.diagnostics.isEmpty())
        val reader = SongReader(SongTestLibrary.schema())
        val songs = SongTestLibrary.assets.listFiles()!!.filter { it.extension == "gpractice" }
            .map { reader.read(it.readBytes()) }.associateBy { it.identity.packageId }
        val cards = packageCards(snapshot)
        assertEquals(songs.keys, cards.map { it.id }.toSet())
        cards.forEach { card ->
            val source = songs.getValue(card.id).practices.sortedBy { it.order }.filter { it.visibility != "hidden" }
            assertEquals(source.map { it.id }, card.practices.map { it.key.practiceId })
            assertEquals(source.map { it.goal }, card.practices.map { it.goal })
            assertEquals(card.practices.size, card.practices.map { it.key }.distinct().size)
        }
        assertEquals(snapshot.packagePractices.values.flatten().count { it.visibility != "hidden" }, cards.sumOf { it.practices.size })
        assertTrue(cards.sumOf { it.practices.size } > snapshot.catalogue.size)
    }

    @Test fun metadataClassifiesMixedPackagesWithoutSplittingOrInventingLessonsFromTitles() {
        fun practice(id: String, teaching: PracticeTeaching? = null, lesson: LessonMetadata? = null) =
            LibraryPractice(PracticeKey("test.mixed", id), id, "目标", 60, lesson, teaching)
        val revision = SongRevision(PackageIdentity("test.mixed", 1, "digest"), "基础教学这个标题不是分类依据")
        fun cards(practices: List<LibraryPractice>) = packageCards(LibrarySnapshot(emptyList(), emptyList(),
            listOf(revision), packagePractices = mapOf("test.mixed" to practices)))
        assertFalse(cards(listOf(practice("song"))).single().isTeaching)
        assertFalse(cards(listOf(practice("source", PracticeTeaching(source = "来源", passage = "主歌")))).single().isTeaching)
        val mixed = listOf(practice("song"), practice("lesson", lesson = LessonMetadata(TeachingModule.FOUNDATIONS)))
        assertTrue(cards(mixed).single().isTeaching)
        assertEquals(mixed, cards(mixed).single().practices)
        assertTrue(cards(listOf(practice("teaching", PracticeTeaching(technique = "交替拨弦")))).single().isTeaching)

        // Explicit library.category overrides practice-level lesson/teaching heuristics.
        val explicitSong = SongRevision(PackageIdentity("test.song", 1, "d1"), "附带技巧说明的歌曲", "作者", "song")
        val explicitTeaching = SongRevision(PackageIdentity("test.drill", 1, "d2"), "无teaching字段的音阶训练", "自编", "teaching")
        val explicitCards = packageCards(LibrarySnapshot(
            emptyList(), emptyList(), listOf(explicitSong, explicitTeaching),
            packagePractices = mapOf(
                "test.song" to listOf(practice("p1", PracticeTeaching(technique = "推弦"), LessonMetadata(TeachingModule.FOUNDATIONS))),
                "test.drill" to listOf(practice("p2")),
            ),
        )).associateBy { it.id }
        assertFalse(explicitCards.getValue("test.song").isTeaching)
        assertTrue(explicitCards.getValue("test.drill").isTeaching)
    }

    @Test fun bundledPackagesClassifyExplicitlyIntoSixteenSongsAndFourTeachingPackages() {
        val snapshot = SongTestLibrary.repository().reload()
        assertTrue(snapshot.diagnostics.joinToString(), snapshot.diagnostics.isEmpty())
        val cards = packageCards(snapshot)
        assertEquals(20, cards.size)
        val expectedTeaching = setOf(
            "local.mozart",
            "personal.jpop-chords-20261103",
            "local.am-pentatonic-three-forward-one-back",
            "local.am-pentatonic-daily-six-drills",
        )
        assertEquals(expectedTeaching, cards.filter { it.isTeaching }.map { it.id }.toSet())
        assertEquals(16, cards.count { !it.isTeaching })
        assertTrue(cards.none { it.id == "user.canon-c.32m.direct-climax-v4" })
        assertTrue(cards.any { it.id == "user.canon-drop-d.fingerstyle-60" && !it.isTeaching })
        assertTrue(cards.any { it.id == "local.imprisoned-xii-lead-gp" && !it.isTeaching })
        assertTrue(cards.any { it.id == "local.tada-kimi-ni-hare-lead-gp" && !it.isTeaching })
        assertTrue(cards.any { it.id == "local.yorushika-taiyou-snape" && !it.isTeaching })
    }
}
