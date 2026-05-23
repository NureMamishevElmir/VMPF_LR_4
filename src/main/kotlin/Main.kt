import db.Database
import java.io.File

/**
 * Лабораторна робота №4. Рівень 1, варіант 3 (№11 у журналі).
 * Створення складної бази даних для системи бронювання готелів (мова Kotlin).
 *
 * Програма:
 *   1. створює базу даних hotel.db за схемою schema.sql;
 *   2. наповнює її тестовими даними seed.sql;
 *   3. виконує демонстраційні запити, що показують роботу зв'язків між таблицями.
 */

/** Демонстраційний запит із заголовком. */
private data class DemoQuery(val title: String, val sql: String)

private val demoQueries = listOf(
    DemoQuery(
        "Зв'язок 1:∞ Hotels → Rooms: кількість кімнат і середня ціна по готелях",
        """
        SELECT h.name AS hotel, h.city,
               COUNT(r.room_id) AS rooms_count,
               ROUND(AVG(r.price_per_night), 2) AS avg_price
        FROM Hotels h
        LEFT JOIN Rooms r ON r.hotel_id = h.hotel_id
        GROUP BY h.hotel_id
        ORDER BY rooms_count DESC;
        """.trimIndent()
    ),
    DemoQuery(
        "Зв'язок 1:∞ Clients → Bookings та Rooms → Bookings: усі бронювання",
        """
        SELECT b.booking_id,
               c.first_name || ' ' || c.last_name AS client,
               h.name AS hotel, r.room_number, r.room_type,
               b.check_in_date, b.check_out_date, b.status, b.total_price
        FROM Bookings b
        JOIN Clients c ON c.client_id = b.client_id
        JOIN Rooms   r ON r.room_id   = b.room_id
        JOIN Hotels  h ON h.hotel_id  = r.hotel_id
        ORDER BY b.check_in_date;
        """.trimIndent()
    ),
    DemoQuery(
        "Зв'язок ∞:∞ Bookings ↔ Services: послуги в кожному бронюванні",
        """
        SELECT b.booking_id, c.last_name AS client, s.name AS service,
               bs.quantity, s.price,
               ROUND(bs.quantity * s.price, 2) AS line_total
        FROM BookingServices bs
        JOIN Bookings b ON b.booking_id = bs.booking_id
        JOIN Clients  c ON c.client_id  = b.client_id
        JOIN Services s ON s.service_id = bs.service_id
        ORDER BY b.booking_id, s.name;
        """.trimIndent()
    ),
    DemoQuery(
        "Підсумкова вартість бронювання = проживання + послуги",
        """
        SELECT b.booking_id, c.last_name AS client,
               b.total_price AS room_cost,
               IFNULL(SUM(bs.quantity * s.price), 0) AS services_cost,
               b.total_price + IFNULL(SUM(bs.quantity * s.price), 0) AS grand_total
        FROM Bookings b
        JOIN Clients c ON c.client_id = b.client_id
        LEFT JOIN BookingServices bs ON bs.booking_id = b.booking_id
        LEFT JOIN Services s ON s.service_id = bs.service_id
        GROUP BY b.booking_id
        ORDER BY grand_total DESC;
        """.trimIndent()
    ),
    DemoQuery(
        "Вільні кімнати без активних бронювань",
        """
        SELECT h.name AS hotel, r.room_number, r.room_type, r.price_per_night
        FROM Rooms r
        JOIN Hotels h ON h.hotel_id = r.hotel_id
        WHERE r.is_available = 1
          AND r.room_id NOT IN (
              SELECT room_id FROM Bookings
              WHERE status IN ('Pending','Confirmed','CheckedIn')
          )
        ORDER BY h.name, r.room_number;
        """.trimIndent()
    )
)

fun main() {
    val dbFile = File("hotel.db")
    if (dbFile.exists()) dbFile.delete()   // перестворюємо базу з нуля

    Database("jdbc:sqlite:${dbFile.path}").use { db ->
        db.runScript("schema.sql")
        println(">> Схему створено (5 таблиць + зв'язуюча таблиця).")

        db.runScript("seed.sql")
        println(">> Тестові дані додано.\n")

        demoQueries.forEach { db.printQuery(it.title, it.sql) }

        println(">> Готово. Базу збережено у файлі: ${dbFile.absolutePath}")
    }
}
