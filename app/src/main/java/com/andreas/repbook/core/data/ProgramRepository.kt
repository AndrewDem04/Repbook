package com.andreas.repbook.core.data

import android.util.Log
import com.andreas.repbook.core.database.ProgramDao
import com.andreas.repbook.core.database.ProgramEntity
import com.andreas.repbook.core.model.Program
import com.andreas.repbook.core.programs.ProgramParseResult
import com.andreas.repbook.core.programs.ProgramParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.util.UUID

/**
 * Programs: the bundled ones from assets/programs and the ones the user imported.
 *
 * @param readAsset reads a file from app/src/main/assets, e.g. "programs/index.json".
 */
class ProgramRepository(
    private val dao: ProgramDao,
    private val readAsset: (path: String) -> String,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observePrograms(): Flow<List<Program>> =
        dao.observeAll().map { rows -> rows.map { it.toProgram() } }

    fun observeProgram(id: String): Flow<Program?> = dao.observe(id).map { it?.toProgram() }

    suspend fun getProgram(id: String): Program? = dao.get(id)?.toProgram()

    suspend fun getImportedPrograms(): List<Program> = dao.getImported().map { it.toProgram() }

    /** Saves a program the user imported and returns its new id. */
    suspend fun addImported(program: Program, id: String = UUID.randomUUID().toString()): String {
        dao.upsert(
            ProgramEntity(
                id = id,
                source = ProgramEntity.IMPORTED,
                name = program.name,
                definitionJson = ProgramParser.toJson(program),
                bundledHash = null,
                createdAt = now(),
            ),
        )
        return id
    }

    /** Deletes an imported program. Logged workouts are kept. */
    suspend fun delete(id: String) {
        val program = dao.get(id) ?: return
        if (program.source == ProgramEntity.IMPORTED) dao.delete(id)
    }

    /** The example program shown by "Load an example". */
    fun exampleJson(): String = readAsset("examples/template.json")

    /**
     * Copies the bundled programs into the database. Runs at every app start.
     * New files are added, changed files (different hash) replace the stored definition,
     * and a file that fails validation is logged and skipped.
     */
    suspend fun syncBundled() {
        val index = indexJson.decodeFromString(BundledIndex.serializer(), readAsset("programs/index.json"))
        for (entry in index.programs) {
            val text = readAsset("programs/${entry.file}")
            val hash = sha256(text)
            val existing = dao.get(entry.id)
            if (existing?.bundledHash == hash) continue

            when (val result = ProgramParser.parse(text)) {
                is ProgramParseResult.Success -> dao.upsert(
                    ProgramEntity(
                        id = entry.id,
                        source = ProgramEntity.BUNDLED,
                        name = result.program.name,
                        definitionJson = ProgramParser.toJson(result.program),
                        bundledHash = hash,
                        createdAt = existing?.createdAt ?: now(),
                    ),
                )
                else -> Log.e("ProgramRepository", "Bundled program ${entry.file} is invalid: $result")
            }
        }
    }

    private fun ProgramEntity.toProgram(): Program =
        ProgramParser.fromStoredJson(definitionJson).copy(id = id, isBundled = source == ProgramEntity.BUNDLED)

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    @Serializable
    private data class BundledIndex(val programs: List<BundledEntry>)

    @Serializable
    private data class BundledEntry(val id: String, val file: String)

    companion object {
        /** The id of the program that ships with the app. */
        const val BUNDLED_PROGRAM_ID = "aesthetic-3-day"

        private val indexJson = Json { ignoreUnknownKeys = true }
    }
}
