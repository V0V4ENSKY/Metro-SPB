# Метро Петербурга — поиск кратчайшего пути

Курсовая работа: программа на Java находит маршрут с минимальным суммарным временем проезда
и пересадок в графе метрополитена Санкт-Петербурга (схема 2025 года). Граф хранится в матрице
смежности `double[][]`, кратчайший путь ищется алгоритмом Дейкстры, интерфейс — на JavaFX.

## Возможности

* Ввод станций с подсказками (без учёта регистра, «ё», дефисов), выбор линии для одноимённых станций.
* Выбор станций щелчком по схеме: левая кнопка — «Откуда», правая — «Куда».
* Схема в стиле официальной: пересадочные узлы, масштаб колесом мыши, сдвиг перетаскиванием.
* Обработка ошибок: неизвестная станция, закрытая станция, совпадение начала и конца, отсутствие пути.
* Консольный режим (`--console`).

## Технологии

| Средство | Назначение |
|---|---|
| Java 21 | язык, Stream API |
| JavaFX 21 | графический интерфейс |
| Log4j 2 | журнал в консоль и в файл `logs/metro.log` |
| JUnit 5 | модульные тесты (`src/test/java`) |
| Gradle 8 (wrapper) | сборка, тесты, JavaDoc, исполняемый jar |

## Сборка и запуск

Gradle и JDK 21 скачаются автоматически (wrapper и toolchain). Для `java -jar` нужна установленная Java 21.
В Windows PowerShell команды запускаются с `.\\`: `.\\gradlew build`.

```
gradlew build              # компиляция, тесты, jar  (Linux/macOS: ./gradlew build)
gradlew run                # запуск графического интерфейса из Gradle
gradlew javadoc            # HTML-документация в build/docs/javadoc
java -jar build/libs/metro-spb-1.0-all.jar            # графический интерфейс
java -jar build/libs/metro-spb-1.0-all.jar --console  # консольный режим
```

Исполняемый jar содержит JavaFX для той ОС, на которой он собран.

## Структура

```
src/main/java/ru/sut/metro/
  Launcher.java          точка входа
  model/                 Station, MetroData, MetroGraph (матрица смежности)
  algo/                  Dijkstra
  service/               RouteService, Route, исключения, форматирование
  console/               ConsoleApp
  ui/                    MetroApp (JavaFX), MapView, MapRenderer, MapLayout, StationInput, ...
src/main/resources/      log4j2.xml, metro.css
src/test/java/           тесты JUnit 5
docs/javadoc/            сгенерированная документация
```
