package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NameReviewTest {
    private fun one(name: String, stored: List<String> = emptyList()) = similarNames(mapOf(name to 5), stored).singleOrNull()

    @Test fun theSameWordsInAnotherWritingPairWithTheLibraryName() {
        val pair = one("Chest Fly Machine")
        assertEquals("Chest Fly (Machine)", pair?.suggested)
        assertEquals(NameLikeness.SAME_WORDS, pair?.why)
    }

    @Test fun theUsersOwnNameComesBeforeTheLibrarys() {
        val pair = one("Zotman Curl Dumbbell", listOf("Zottman Curl (Dumbbell)"))
        assertEquals("Zottman Curl (Dumbbell)", pair?.suggested)
        assertEquals(NameLikeness.TYPO, pair?.why)
    }

    @Test fun onlyEquipmentWordsMakeAShorterNameTheSameMovement() {
        val pair = one("Mystery Raise", listOf("Mystery Raise (Cable)"))
        assertEquals(NameLikeness.EXTRA_WORD, pair?.why)
        assertEquals("Mystery Raise (Cable)", pair?.suggested)
        // "Incline" is not equipment: a different exercise is never suggested for it.
        assertEquals(null, one("Mystery Incline Raise", listOf("Mystery Raise (Cable)")))
    }

    @Test fun aNameTheProfileOrTheLibraryHasIsNotReviewed() {
        assertEquals(null, one("Bench Press (Barbell)"))
        assertEquals(null, one("Mystery Raise (Cable)", listOf("Mystery Raise (Cable)")))
    }

    @Test fun anotherNameTheLibraryKnowsLeadsToItsExercise() {
        val pair = one("Pec Fly")
        assertEquals(NameLikeness.OTHER_NAME, pair?.why)
        assertEquals("Chest Fly", pair?.suggested)
    }

    @Test fun aNameLikeNothingIsLeftAlone() {
        assertEquals(null, one("Totally Unknown Contraption"))
        assertEquals(null, one(""))
    }

    @Test fun thePairsWithTheMostSetsComeFirst() {
        val pairs = similarNames(mapOf("Chest Fly Machine" to 3, "Zotman Curl Dumbbell" to 30), listOf("Zottman Curl (Dumbbell)"))
        assertEquals(listOf("Zotman Curl Dumbbell", "Chest Fly Machine"), pairs.map { it.incoming })
    }

    @Test fun theWordsOfANameIgnoreCasePunctuationShorthandAndPlurals() {
        assertEquals(nameWords("DB Curls"), nameWords("dumbbell curl"))
        assertTrue(nameWords("Chest Fly (Machine)") == nameWords("chest-fly machine"))
    }

    // SP-23: the library's names were made into candidates again for every preview. Fails on the old code (each call made LIBRARY.size of them).
    @Test fun theLibrarysNamesAreMadeIntoCandidatesOnceNotForEachPreview() {
        val incoming = mapOf("Zotman Curl Dumbbell" to 5, "Chest Fly Machine" to 3, "Mystery Incline Raise" to 2)
        val first = similarNames(incoming, listOf("Zottman Curl (Dumbbell)"))
        val before = nameCandidatesMade
        val second = similarNames(incoming, listOf("Zottman Curl (Dumbbell)"))
        val made = nameCandidatesMade - before
        assertEquals(first, second)
        assertTrue(made < LIBRARY.size / 10, "$made candidates made on the second preview, the library has ${LIBRARY.size} names")
    }
}
