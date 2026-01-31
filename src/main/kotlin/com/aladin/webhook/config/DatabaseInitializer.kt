package com.aladin.webhook.config

import org.slf4j.LoggerFactory
import org.springframework.boot.CommandLineRunner
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import java.sql.Connection
import java.sql.DriverManager

@Component
class DatabaseInitializer : CommandLineRunner {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun run(vararg args: String?) {
        logger.info("Initializing SQLite database...")

        val connection: Connection = DriverManager.getConnection("jdbc:sqlite:webhook.db")

        try {
            val schema = ClassPathResource("schema.sql").inputStream.bufferedReader().use { it.readText() }

            connection.createStatement().use { statement ->
                schema.split(";").forEach { sql ->
                    if (sql.trim().isNotEmpty()) {
                        statement.executeUpdate(sql)
                    }
                }
            }

            logger.info("Database initialized successfully")
        } catch (e: Exception) {
            logger.error("Failed to initialize database", e)
            throw e
        } finally {
            connection.close()
        }
    }
}
