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
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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

    @Test fun bundledPackagesClassifyExplicitlyIntoSixteenSongsAndNineTeachingPackages() {
        val snapshot = SongTestLibrary.repository().reload()
        assertTrue(snapshot.diagnostics.joinToString(), snapshot.diagnostics.isEmpty())
        val cards = packageCards(snapshot)
        assertEquals(25, cards.size)
        val expectedTeaching = setOf(
            "local.mozart",
            "personal.jpop-chords-20261103",
            "local.am-pentatonic-three-forward-one-back",
            "local.am-pentatonic-daily-six-drills",
            "study.fretboard-navigation",
            "study.chord-families-transitions",
            "study.legato-hammer-pull-slide",
            "study.rhythm-strumming-muting",
            "study.fingerstyle-foundations",
        )
        assertEquals(expectedTeaching, cards.filter { it.isTeaching }.map { it.id }.toSet())
        assertEquals(16, cards.count { !it.isTeaching })
        assertTrue(cards.none { it.id == "user.canon-c.32m.direct-climax-v4" })
        assertTrue(cards.any { it.id == "user.canon-drop-d.fingerstyle-60" && !it.isTeaching })
        assertTrue(cards.any { it.id == "local.imprisoned-xii-lead-gp" && !it.isTeaching })
        assertTrue(cards.any { it.id == "local.tada-kimi-ni-hare-lead-gp" && !it.isTeaching })
        assertTrue(cards.any { it.id == "local.yorushika-taiyou-snape" && !it.isTeaching })
    }

    private fun packageWithExtensions(packageId: String, extensions: Map<String, Any?>?): ByteArray {
        val sampleBytes = SongTestLibrary.assets.listFiles()!!.first { it.extension == "gpractice" }.readBytes()
        val baseFiles = SongReader(SongTestLibrary.schema()).read(sampleBytes).files
        val manifest = StrictJson.parse(baseFiles.getValue("manifest.json")).objectValue().toMutableMap()
        manifest["packageId"] = packageId
        if (extensions == null) manifest.remove("extensions") else manifest["extensions"] = extensions
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            mapOf(
                "manifest.json" to StrictJson.encode(manifest),
                "score.json" to baseFiles.getValue("score.json"),
                "practices.json" to baseFiles.getValue("practices.json"),
            ).forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test fun songReaderParsesPracticeTierAndIgnoresInvalidOrNonStringValues() {
        val reader = SongReader(SongTestLibrary.schema())
        assertEquals("daily", reader.read(packageWithExtensions("test.tier-daily", mapOf("practice.tier" to "daily"))).practiceTier)
        assertEquals("extra", reader.read(packageWithExtensions("test.tier-extra", mapOf("practice.tier" to "extra"))).practiceTier)
        assertNull(reader.read(packageWithExtensions("test.tier-missing", null)).practiceTier)
        assertNull(reader.read(packageWithExtensions("test.tier-invalid", mapOf("practice.tier" to "weekly"))).practiceTier)

        val permissiveSchema = SongSchema { name ->
            val path = if (name == "manifest-v2.schema.json") File("../contracts/song-package/v2/manifest.schema.json")
            else File("../contracts/song-package/v1", name)
            val bytes = path.readBytes()
            if (name != "manifest-v2.schema.json") return@SongSchema bytes
            val root = StrictJson.parse(bytes).objectValue().toMutableMap()
            val props = root["properties"].objectValue().toMutableMap()
            props["extensions"] = mapOf("type" to "object")
            root["properties"] = props
            StrictJson.encode(root)
        }
        val permissiveReader = SongReader(permissiveSchema)
        assertNull(permissiveReader.read(packageWithExtensions("test.tier-int", mapOf("practice.tier" to 123))).practiceTier)
        assertNull(permissiveReader.read(packageWithExtensions("test.tier-bool", mapOf("practice.tier" to true))).practiceTier)
    }

    @Test fun songRepositoryFallsBackToPackagePracticeTierForLegacyCatalogueWithoutQuarantine() {
        val root = Files.createTempDirectory("legacy-tier-repo").toFile()
        val pkgBytes = packageWithExtensions(
            "test.legacy-tier",
            mapOf("library.category" to "teaching", "practice.tier" to "daily"),
        )
        val repo = SongRepository(root, SongReader(SongTestLibrary.schema()))
        val initial = repo.commit(repo.prepare(pkgBytes.inputStream()))
        assertTrue(initial.diagnostics.joinToString(), initial.diagnostics.isEmpty())
        val revision = initial.packages.single()
        assertEquals("daily", revision.practiceTier)

        val dir = File(root, "${revision.identity.packageId}/${revision.identity.revision}-${revision.identity.digest}")
        val catalogueFile = File(dir, "catalogue.json")
        val legacyCatalogue = StrictJson.parse(catalogueFile.readBytes()).objectValue().toMutableMap()
        legacyCatalogue.remove("practiceTier")
        val legacyBytes = StrictJson.encode(legacyCatalogue)
        catalogueFile.writeBytes(legacyBytes)
        val legacyHash = sha256(legacyBytes)

        val indexFile = File(root, "active-index.json")
        val index = StrictJson.parse(indexFile.readBytes()).objectValue().toMutableMap()
        fun rewriteEntries(key: String) {
            index[key] = index.objects(key).map { entry ->
                entry.toMutableMap().apply { put("metadataHash", legacyHash) }
            }
        }
        rewriteEntries("active")
        rewriteEntries("history")
        indexFile.writeBytes(StrictJson.encode(index))

        val reloadedRepo = SongRepository(root, SongReader(SongTestLibrary.schema()))
        val reloaded = reloadedRepo.reload()
        assertTrue(reloaded.diagnostics.joinToString(), reloaded.diagnostics.isEmpty())
        assertEquals(1, reloaded.packages.size)
        assertEquals("daily", reloaded.packages.single().practiceTier)
        assertEquals(legacyHash, sha256(catalogueFile.readBytes()))

        val secondReload = reloadedRepo.reload()
        assertTrue(secondReload.diagnostics.joinToString(), secondReload.diagnostics.isEmpty())
        assertEquals("daily", secondReload.packages.single().practiceTier)
    }

    @Test fun effectiveDailyPracticeIdsAndTabBucketsRouteTeachingAndSongPackages() {
        val dailyTeaching = PackageCardUiModel("pkg.daily-teach", "每日教学", emptyList(), isTeaching = true, practiceTier = "daily")
        val extraTeaching = PackageCardUiModel("pkg.extra-teach", "进阶教学", emptyList(), isTeaching = true, practiceTier = "extra")
        val untieredTeaching = PackageCardUiModel("pkg.plain-teach", "未分层教学", emptyList(), isTeaching = true, practiceTier = null)
        val songA = PackageCardUiModel("pkg.song-a", "曲目A", emptyList(), isTeaching = false, practiceTier = null)
        val songB = PackageCardUiModel("pkg.song-b", "曲目B", emptyList(), isTeaching = false, practiceTier = null)
        val all = listOf(dailyTeaching, extraTeaching, untieredTeaching, songA, songB)

        // When savedDailyIds is null, defaults come from practiceTier == "daily".
        assertEquals(setOf("pkg.daily-teach"), effectiveDailyPracticeIds(all, null))

        // Explicit local overrides (including emptySet) replace package defaults.
        assertEquals(setOf("pkg.extra-teach", "pkg.song-a"), effectiveDailyPracticeIds(all, setOf("pkg.extra-teach", "pkg.song-a")))
        assertEquals(emptySet<String>(), effectiveDailyPracticeIds(all, emptySet()))

        // Practice tab: daily includes teaching + manually pinned songs; extra includes remaining teaching only.
        val buckets = practiceTabBuckets(all, setOf("pkg.daily-teach", "pkg.song-a"))
        assertEquals(listOf("pkg.daily-teach", "pkg.song-a"), buckets.daily.map { it.id })
        assertEquals(listOf("pkg.extra-teach", "pkg.plain-teach"), buckets.extra.map { it.id })

        // Empty dailyIds moves all teaching packages to extra and excludes non-teaching songs from practice tab.
        val emptyDailyBuckets = practiceTabBuckets(all, emptySet())
        assertEquals(emptyList<String>(), emptyDailyBuckets.daily.map { it.id })
        assertEquals(listOf("pkg.daily-teach", "pkg.extra-teach", "pkg.plain-teach"), emptyDailyBuckets.extra.map { it.id })

        // Song tab always contains only non-teaching packages regardless of daily pinning.
        assertEquals(listOf("pkg.song-a", "pkg.song-b"), songTabPackages(all).map { it.id })
    }

    @Test fun readManifestHeaderExtractsIdentityCategoryAndTierWithoutFullRead() {
        val reader = SongReader(SongTestLibrary.schema())
        val pkgBytes = packageWithExtensions(
            "test.fast-header",
            mapOf("library.category" to "teaching", "practice.tier" to "daily"),
        )
        val full = reader.read(pkgBytes)
        val header = reader.readManifestHeader(pkgBytes)
        assertEquals(full.identity.packageId, header.packageId)
        assertEquals(full.identity.revision, header.revision)
        assertEquals(full.title, header.title)
        assertEquals(full.author, header.author)
        assertEquals("teaching", header.libraryCategory)
        assertEquals("daily", header.practiceTier)
    }
}
