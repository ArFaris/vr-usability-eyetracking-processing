# Анализ VR-телеметрии на Java

После распаковки архива откройте Git Bash в папке `src/java`. Все команды ниже выполняйте из этой папки в одном окне терминала.

Для запуска нужны JDK 8, PostgreSQL и драйвер pgJDBC. Интеграционные тесты пройдены на PostgreSQL 18.

## Подготовка базы данных

В DBeaver создайте пустую базу `eyetracking`. Подключитесь к ней и выполните сначала `../../db/schema.sql`, затем `../../db/seed.sql`. Если база уже подготовлена, пропустите этот шаг.

Создайте файл `.env` в корне проекта, рядом с папками `db` и `src`. Из папки `src/java` путь к нему — `../../.env`. Укажите свои данные подключения. Не добавляйте файл в Git.

```dotenv
DB_URL=jdbc:postgresql://localhost:5432/eyetracking
DB_USER=postgres
DB_PASSWORD=ваш_пароль
```

Если драйвера PostgreSQL нет в `lib` или `../../lib`, скачайте его:

```bash
mkdir -p lib
curl -fL https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.8/postgresql-42.7.8.jar -o lib/postgresql-42.7.8.jar
```

## Сборка и запуск

Скомпилируйте программу, проверьте подключение и выведите список сессий:

```bash
mkdir -p out
javac -encoding UTF-8 -d out Main.java $(find datasource domain web tests -name '*.java')
CP='out;lib/*;../../lib/*'
java -Ddb.env=../../.env -cp "$CP" datasource.ConnectionCheck
java -Ddb.env=../../.env -cp "$CP" Main --list
```

Обработайте контрольную сессию без записи в базу:

```bash
java -Ddb.env=../../.env -Dfile.encoding=UTF-8 -cp "$CP" Main 00000000-0000-4000-8000-000000001042 --preview
```

Пример вывода для исходных данных:

```text
[*] Фильтрация: удалено морганий 1, осталось точек 4
[*] AOI: посещено зон 2
```

Чтобы удалить из базы точку моргания и сохранить зоны интереса, повторите команду без `--preview`. Оба режима создают в папке запуска файлы `final_report.pdf`, `final_report.txt`, `pupil_dynamics.png` и `emotion_categories.png`. При повторном запуске файлы перезаписываются.

## Проверка

После сохранения выполните `../../db/queries.sql` в DBeaver. Второй запрос должен показать 4 точки, 0 морганий, 3 точки с зоной и 1 без зоны. При повторной обработке значения не меняются.

Для запуска всех тестов выполните:

```bash
bash run_tests.sh all
```

Тесты из папки `tests` создают отдельную сессию и удаляют её после проверки. Результаты приведены в [протоколе тестирования](../../tests/test_cases.md).
