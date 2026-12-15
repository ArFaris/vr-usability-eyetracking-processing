# КТ4. Анализ VR-телеметрии

Из корня архива или репозитория, Windows Git Bash. Целевая версия — JDK 8
(javac 1.8, java 1.8), PostgreSQL 14–17, pgJDBC 42.7.8 для Java 8+.
Сборка — javac без Maven. На Linux заменить ; на : в classpath.
Скрипт тестирования использует Bash 4.4+. Кодировка файлов UTF-8.
Для проверки и демонстрации используйте **отдельную пустую базу**. Не запускайте
seed.sql повторно на заполненной базе. В DBeaver можно выполнить скрипты
целиком последовательно на новой БД вместо использования psql.

## Подготовка

```bash
java -version
javac -version
mkdir -p lib out
# Если совместимый драйвер уже есть, пропустите загрузку.
curl -fL https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.8/postgresql-42.7.8.jar -o lib/postgresql-42.7.8.jar
createdb -h localhost -U postgres -E UTF8 vr_kt4
export PGCLIENTENCODING=UTF8
psql -h localhost -U postgres -d vr_kt4 -v ON_ERROR_STOP=1 -f db/schema.sql
psql -h localhost -U postgres -d vr_kt4 -v ON_ERROR_STOP=1 -f db/seed.sql
```

Создайте локальный .env в корне, подставьте пароль своей учетной записи.
Не публикуйте файл. Добавьте .env и out/ в .gitignore. Чтение простых строк
KEY=value реализует DatabaseConfig, dotenv-java не нужен. Для другого пути
укажите -Ddb.env=src/java/.env перед -cp, у скрипта — вторым аргументом.

```dotenv
DB_URL=jdbc:postgresql://localhost:5432/vr_kt4
DB_USER=postgres
DB_PASSWORD=замените_локально
```

## Сборка и сквозной пример

```bash
mkdir -p out
javac -source 8 -target 8 -encoding UTF-8 -d out $(find src/java -name '*.java')
CP='out;lib/*;src/java/lib/*'
ID=00000000-0000-4000-8000-000000001042
java -cp "$CP" datasource.ConnectionCheck
java -cp "$CP" Main --list
java -Dfile.encoding=UTF-8 -cp "$CP" Main "$ID" --preview
psql -h localhost -U postgres -d vr_kt4 -f db/queries.sql
java -Dfile.encoding=UTF-8 -cp "$CP" Main "$ID"
psql -h localhost -U postgres -d vr_kt4 -f db/queries.sql
java -Dfile.encoding=UTF-8 -cp "$CP" Main "$ID" --preview
java -cp "$CP" tests.AnalysisBenchmark
```

В БД три случайные сессии по 6000 точек и контрольная с пятью точками.
До записи запрос № 2: 5/1/0/5. После: 4/0/3/1. Три точки с назначенной
зоной относятся к двум различным зонам. Первый запуск без --preview физически
удаляет одно моргание и записывает AOI. После перезапуска ожидаются 4 точки,
0 новых морганий и те же AOI. Запросы 6–7 не должны вернуть строк после записи.
Восстановление: создать новую пустую БД, повторить schema.sql и seed.sql,
изменить DB_URL. Случайные данные будут другими, контрольная сессия — той же.
При каждом экспорте final_report.txt, final_report.pdf, pupil_dynamics.png и
emotion_categories.png перезаписываются. Сохраните копии перед повторным запуском.
Экспорт выполняется после COMMIT. При ошибке экспорта запись уже зафиксирована.

## Тестирование

```bash
bash src/java/run_tests.sh unit
bash src/java/run_tests.sh integration
# или оба набора
bash src/java/run_tests.sh all
```

Исходники проверок в src/java/tests, протокол в tests/test_cases.md.
Скрипт создает out/kt4-tests/{unit_results.txt,integration_results.txt} и
подкаталог artifacts. Ошибка возвращает ненулевой код.
Для integration достаточно схемы и прав на таблицы и последовательности.
Тесты создают свои строки, очищают их в конце, но счетчики identity продвигаются.
При аварийном завершении используйте новую тестовую БД. Для проверки сохранения
именно после перезапуска JVM повторите сквозной пример, а не только DB18.

## Устройство

Main связывает datasource (JDBC, параметры, мапперы, репозитории), domain
(модели и SessionAnalyzer) и web/export (графики и экспорт, без HTTP-сервера).
Источник — PostgreSQL вместо JSON. filterBlinks и assignAoi выполняются в Java.
Уже присвоенная геометрически корректная зона сохраняется; для новой точки
выбирается первая подходящая зона в порядке координат, названия и UUID.
Время фиксации — число отсчетов / 10 Гц, не длительность уникальных секунд.
Эмоции: разность целых секунд, минимум 1 с, последняя длится 1 с.
Месяцы и годы в interval не используются. Справочники читаются из БД.

Фактическая проверка: OpenJDK 21, -source 8 -target 8, 49 локальных проверок.
Проверка на самой JDK 8 и 20 сценариев PostgreSQL требуют запуска в целевой
среде. Файлы драйвера, пароль, скомпилированные классы не включены.
