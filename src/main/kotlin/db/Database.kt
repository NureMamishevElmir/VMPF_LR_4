package db

import java.sql.Connection
import java.sql.DriverManager

/**
 * Обгортка над JDBC-з'єднанням із базою даних SQLite.
 *
 * Відповідає за:
 *  - відкриття з'єднання та увімкнення підтримки зовнішніх ключів;
 *  - виконання SQL-скриптів (DDL і наповнення даними) з ресурсів;
 *  - виконання запитів з акуратним виводом результату у вигляді таблиці.
 */
class Database(private val url: String) : AutoCloseable {

    val connection: Connection = DriverManager.getConnection(url).apply {
        // у SQLite перевірку зовнішніх ключів треба вмикати явно
        createStatement().use { it.execute("PRAGMA foreign_keys = ON;") }
    }

    /** Виконує SQL-скрипт, завантажений з ресурсів (resources/<name>). */
    fun runScript(resourceName: String) {
        val script = readResource(resourceName)
        connection.createStatement().use { st ->
            for (statement in splitStatements(script)) {
                st.execute(statement)
            }
        }
    }

    /** Виконує SELECT-запит і друкує результат у консоль як таблицю. */
    fun printQuery(title: String, sql: String) {
        println("=== $title ===")
        connection.createStatement().use { st ->
            st.executeQuery(sql).use { rs ->
                val meta = rs.metaData
                val cols = meta.columnCount
                val headers = (1..cols).map { meta.getColumnLabel(it) }
                val rows = mutableListOf<List<String>>()
                while (rs.next()) {
                    rows.add((1..cols).map { rs.getString(it) ?: "NULL" })
                }
                printTable(headers, rows)
            }
        }
    }

    override fun close() = connection.close()

    // ------------------------------------------------------------------
    //  Допоміжні функції
    // ------------------------------------------------------------------

    private fun readResource(name: String): String =
        javaClass.classLoader.getResourceAsStream(name)
            ?.bufferedReader()?.use { it.readText() }
            ?: error("Ресурс не знайдено: $name")

    /**
     * Розбиває SQL-скрипт на окремі інструкції:
     * прибирає рядкові коментарі (--) і ділить текст за символом ';'.
     */
    private fun splitStatements(script: String): List<String> {
        val withoutComments = script.lineSequence()
            .map { line -> line.substringBefore("--").trimEnd() }
            .joinToString("\n")
        return withoutComments.split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun printTable(headers: List<String>, rows: List<List<String>>) {
        val widths = headers.indices.map { i ->
            (rows.map { it[i].length } + headers[i].length).max()
        }
        fun format(cells: List<String>) =
            cells.mapIndexed { i, c -> c.padEnd(widths[i]) }.joinToString(" | ")

        println(format(headers))
        println(widths.joinToString("-+-") { "-".repeat(it) })
        rows.forEach { println(format(it)) }
        println("(${rows.size} рядків)\n")
    }
}
