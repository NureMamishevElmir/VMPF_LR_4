"""
Лабораторна робота №4. Рівень 1, варіант 3 (№11 у журналі).
Створення складної бази даних для системи бронювання готелів.

Скрипт:
    1. створює базу даних hotel.db за схемою schema.sql;
    2. наповнює її тестовими даними seed.sql;
    3. виконує демонстраційні запити queries.sql і друкує результат.

Запуск:  python build_db.py
"""

import os
import sqlite3

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DB_PATH = os.path.join(BASE_DIR, "hotel.db")


def read_sql(filename):
    with open(os.path.join(BASE_DIR, filename), "r", encoding="utf-8") as f:
        return f.read()


def print_table(cursor):
    """Акуратно друкує результат SELECT-запиту у вигляді таблиці."""
    rows = cursor.fetchall()
    headers = [d[0] for d in cursor.description]
    widths = [len(h) for h in headers]
    for row in rows:
        for i, value in enumerate(row):
            widths[i] = max(widths[i], len(str(value)))

    line = " | ".join(h.ljust(widths[i]) for i, h in enumerate(headers))
    print(line)
    print("-+-".join("-" * w for w in widths))
    for row in rows:
        print(" | ".join(str(v).ljust(widths[i]) for i, v in enumerate(row)))
    print(f"({len(rows)} рядків)\n")


def main():
    # перестворюємо базу з нуля
    if os.path.exists(DB_PATH):
        os.remove(DB_PATH)

    conn = sqlite3.connect(DB_PATH)
    conn.execute("PRAGMA foreign_keys = ON;")

    # 1. Схема
    conn.executescript(read_sql("schema.sql"))
    print(">> Схему створено (5 таблиць + зв'язуюча таблиця).")

    # 2. Дані
    conn.executescript(read_sql("seed.sql"))
    conn.commit()
    print(">> Тестові дані додано.\n")

    # 3. Демонстрація запитів
    queries = read_sql("queries.sql").split(";")
    cur = conn.cursor()
    n = 0
    for raw in queries:
        sql = raw.strip()
        if not sql or sql.startswith("--") and "SELECT" not in sql.upper():
            # пропускаємо порожні фрагменти та чисті коментарі
            if "SELECT" not in sql.upper():
                continue
        if "SELECT" not in sql.upper():
            continue
        n += 1
        # заголовок запиту — найближчий змістовний коментар перед SELECT
        lines = sql.splitlines()
        select_idx = next(i for i, ln in enumerate(lines)
                          if "SELECT" in ln.upper())
        title = next((lines[i].strip("- ").strip()
                      for i in range(select_idx - 1, -1, -1)
                      if lines[i].strip().startswith("--")
                      and any(ch.isalnum() for ch in lines[i])),
                     f"Запит {n}")
        print(f"=== Запит {n}: {title} ===")
        cur.execute(sql)
        print_table(cur)

    conn.close()
    print(f">> Готово. Базу збережено у файлі: {DB_PATH}")


if __name__ == "__main__":
    main()
