package com.andreas.repbook

import java.io.File

/** Reads test fixtures and the real bundled program files. */
object TestFiles {
    fun resource(path: String): String =
        checkNotNull(javaClass.classLoader?.getResource(path)) { "Missing test resource $path" }.readText()

    /** A file from app/src/main/assets. Unit tests run with the app module as working directory. */
    fun asset(path: String): String = File("src/main/assets/$path").readText()
}
