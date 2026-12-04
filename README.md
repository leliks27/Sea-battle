# Sea Battle (Морской бой)

Консольная пошаговая игра «Морской бой» на Java с разделением игровой логики и пользовательского интерфейса, логированием событий и модульными тестами.

## Архитектура
- `ru.battle.model` — доменная модель (`Board`, `Ship`, `Battleship`, `PatrolBoat`, `Coordinate`, `ShotResult`).
- `ru.battle.player` — интерфейс `Player` и реализации `HumanPlayer`, `BotPlayer`.
- `ru.battle.cli` — консольный интерфейс `ConsoleUI` (единый `Scanner`, справка, обработка EOF).
- `ru.battle` — игровой цикл `Game` и точка входа `Main`.

## Команды в игре
- `X Y` (целые числа от `0` до `9` через пробел) — выстрел по клетке.
- `\help` — вывод правил и формата ввода.
- `\exit` — досрочное завершение партии.

## Логирование
Технические события партии (расстановка кораблей, ходы, ошибки ввода) записываются через SLF4J + Logback в файл `game.log` (настройка в `src/main/resources/logback.xml`).

## Сборка, запуск и тесты
```bash
mvn test
mvn compile exec:java -Dexec.mainClass="ru.battle.Main"