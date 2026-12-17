[![Java CI with Gradle](https://github.com/whyesoezzy/git-course-project/actions/workflows/ci.yml/badge.svg)](https://github.com/whyesoezzy/git-course-project/actions/workflows/ci.yml)

# Project Chronicle

Консольный журнал записей на Java 11.

## Учебная заготовка

Исходная ветка `main` содержит намеренные дефекты команд `add` и `list`.
Поэтому полный `build` и CI изначально завершаются ошибкой на тестах
`addPreservesPreviousEntriesAndUtf8` и `listIncludesFirstLineAndKeepsOrder`.
После исправлений все тесты должны проходить. Не отключайте проверки ради зелёного CI.
Патчи для интеграции находятся в ветках `hotfix/log-rotation` и `feature/search-by-date`.

## Сборка

Требуются JDK 11 или совместимый JDK, Git и доступ к сети для первой загрузки Gradle и зависимостей.

Linux/macOS:

```sh
bash ./gradlew build
```

Windows:

```powershell
.\gradlew.bat build
```

Тесты запускаются задачей `test`, сборка JAR — задачей `build`.

## Запуск тестов

Linux/macOS:

```sh
bash ./gradlew test
```

Windows:

```powershell
.\gradlew.bat test
```

CI выполняет полный `build` на Ubuntu с JDK 11 при отправке коммитов и открытии PR.

## Команды

```sh
java -jar build/libs/chronicle-1.0.0.jar add "Начато расследование"
java -jar build/libs/chronicle-1.0.0.jar list
```

Файл по умолчанию: `journal.txt` в текущем рабочем каталоге.
Для отдельного журнала используйте системное свойство перед `-jar`:

```sh
java -Dchronicle.file=incident.txt -jar build/libs/chronicle-1.0.0.jar list
```

Формат строки: `[2026-01-02T03:04:05Z] Текст записи`.
Кодировка — UTF-8, время — UTC, порядок записей сохраняется.
Записи должны быть непустыми и однострочными.
Отсутствующий журнал считается пустым; добавление создаёт его.
Родительский каталог должен существовать.
Приложение рассчитано на один процесс записи, не на одновременные запуски.
При ошибке команда завершается с кодом 1 и сообщением в stderr.

## Разработка

Правила коммитов описаны в [CONTRIBUTING.md](CONTRIBUTING.md).
Условия выполнения и сдачи определяются заданием преподавателя.

## Ротация

Перед добавлением записи журнал, превышающий вместе с новой записью 1 МиБ,
перемещается в `journal.txt.1`. Хранится один предыдущий архив:
при следующей ротации он заменяется. Одна большая запись не дробится.
Команда `list` читает только активный журнал.

## Поиск по дате

```sh
java -jar build/libs/chronicle-1.0.0.jar search 2026-01-02
```

Дата задаётся в формате `YYYY-MM-DD`. Поиск читает активный журнал,
сопоставляет дату UTC и сохраняет порядок записей. Архивы не включаются.
Неверная дата или повреждённая запись приводят к сообщению об ошибке.
