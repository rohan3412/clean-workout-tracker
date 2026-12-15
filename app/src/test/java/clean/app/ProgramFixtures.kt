package clean.app

import clean.app.data.CleanDao
import clean.app.data.Kv
import clean.app.data.ProgramEntity

/**
 * What the version 10 migration leaves for a profile whose folder [programName] held the templates [names]: a program of their copies, in order (the plain
 * originals stay), made current when [current]. The fixtures of the tests are written at the current version, so they build this by hand.
 */
suspend fun CleanDao.migratedSplit(profile: Long, names: List<String>, current: Boolean = true, programName: String = CURRENT_SPLIT): Long {
    val program = insert(ProgramEntity(profileId = profile, name = programName))
    val plain = templatesNow(profile).filter { it.programId == 0L }
    names.forEachIndexed { i, n -> plain.first { it.name == n }.let { insert(it.copy(id = 0, folder = "", programId = program, copyOf = it.id, position = i)) } }
    if (current) put(Kv("programs.current:$profile", program.toString()))
    return program
}
