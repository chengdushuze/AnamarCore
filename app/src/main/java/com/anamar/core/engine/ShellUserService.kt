package com.anamar.core.engine

import com.anamar.core.IShellService
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

class ShellUserService : IShellService.Stub() {
    override fun exec(command: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val errReader = BufferedReader(InputStreamReader(process.errorStream))
            val out = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                out.append(line).append('\n')
            }
            while (errReader.readLine().also { line = it } != null) {
                out.append(line).append('\n')
            }
            process.waitFor()
            out.toString().trim()
        } catch (e: Exception) {
            "ERR: ${e.message}"
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
