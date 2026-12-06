# AI-05 — карта оставшегося семантического аудита

Снимок кода: `02f2abf9218ac5f1aebce4bbee2f1be94c5b3c9b`. Историческое именованное дерево: `e973c728c6c68c127592a8e7f00216921b02bc0f` (предыдущий ремейк, не исходный авторский JAR). Авторский JAR 1.0.0 и src-intermediary сверяются отдельно. Статус 🟪. Это рабочая карта, а не утверждение о завершении аудита.

## Инвентаризация исходников по Git blob SHA

| Пакет | Совпадают | Изменены | Новые | Удалены |
|---|---:|---:|---:|---:|
| McFriend.java | 0 | 1 | 0 | 0 |
| box | 2 | 1 | 0 | 0 |
| build | 4 | 1 | 0 | 0 |
| client | 50 | 2 | 0 | 0 |
| debug | 45 | 11 | 2 | 0 |
| diary | 4 | 0 | 0 | 0 |
| drop | 0 | 2 | 0 | 0 |
| entity | 10 | 7 | 0 | 0 |
| face | 8 | 3 | 0 | 0 |
| food | 1 | 0 | 0 | 0 |
| home | 12 | 2 | 0 | 0 |
| item | 3 | 9 | 0 | 0 |
| meter | 0 | 3 | 0 | 0 |
| mind | 0 | 1 | 0 | 1 |
| mixin | 17 | 1 | 0 | 0 |
| move | 15 | 3 | 4 | 0 |
| net | 0 | 1 | 2 | 0 |
| nodes | 13 | 0 | 0 | 0 |
| note | 1 | 0 | 0 | 0 |
| okno | 8 | 3 | 0 | 0 |
| perception | 4 | 0 | 0 | 0 |
| place | 2 | 1 | 0 | 0 |
| skills | 9 | 1 | 1 | 0 |
| talk | 10 | 4 | 0 | 1 |
| task | 74 | 66 | 11 | 0 |
| wheel | 1 | 3 | 1 | 0 |
| wood | 4 | 0 | 0 | 0 |
| Всего | 297 | 126 | 21 | 2 |

Совпадение blob означает только отсутствие изменений относительно именованного pre-fork, не отсутствие ошибок и не соответствие авторскому JAR. Список включает все Java-пакеты для контроля зависимостей; клиентские, сетевые и debug-пути проверять в AI-05 только в той мере, в какой они влияют на поведение, остальное — профильные разделы плана.

## Конечные рабочие блоки

Каждый блок: сверить существенные изменения с авторским JAR/src-intermediary и pre-fork, проследить вызовы и зависимости, проверить унаследованные риски, исправить найденное, записать доказательства и открытые ветви. Не повторять уже подтверждённые операции без причины.

1. 🟪 Ядро сущности и событий: BoryaEntity, WalkerEntity, OwnLoading, Появление, mixin, move, Tasks, передача состояния и жизненный цикл. Сверить поля, события, очистку, статические кэши, NBT и взаимодействие с маршрутом.
2. 🟪 Бой, опасность и укрытия: Fight/Foe/Boom/Burrow/Bunker/Pillar/Fear/Hide/Faint/Fallen/Enemies. Проверены отдельные пути боя, выстрела, атрибуции, укрытия; остаются переходы, редкие ветви, зависимости и изменённые методы. Не повторять проверки PendingReturns/Уход без новых оснований.
3. 🟪 Потребности и социальные реакции: Sleep/Поесть/NothingToDo/HomeIdle/Follow и вспомогательные meter/perception/talk/face. Проверены некоторые условия сна, голод, выдача/возврат, идентичность игрока, навигация. Остаются остальные переходы, состояния, реакции на окружение и отложенные действия.
4. 🟪 Добыча, хозяйство, навыки: Wood/СамВШахту/Добывает/ПодЗемлёй/Кирка/ДелаетВещи/Разобрать/Ягоды и их helper. Проверены отдельные операции рубки, добычи, печки, верстака, посадки и сундуков. Общая авторизация, атомарность, защита территорий — WORLD-01; поведенческие предусловия/эффекты проверять здесь.
5. 🟪 Остаток сравнительного аудита: сопоставить все ещё не объяснённые CHANGED/REMOVED/ADDED и поля/конструкторы/bootstrap, перенесённые функции, синтетические методы, удалённые интеграции и связанные ресурсы. Инвентарь javap: tools/check_behavior_semantics.py; его MATCH не является доказательством. Расширить область сравнения на move/drop/box/item/build/nodes/mixin по мере проверки зависимостей.
6. 🟪 Заключительный проход: сверить реестр 59 авторских задач, закрыть или вынести с обоснованием каждый выявленный дефект в профильную задачу, подтвердить сборку/регрессии, обновить план, CONTEXT и этот файл. AI-04/TEST-02 — отдельно, полноценная игровая регрессия не заменяется сравнением кода.

## Изменённые, добавленные и удалённые исходники

### McFriend.java

- Δ `McFriend.java`

### box

- Δ `box/Box.java`

### build

- Δ `build/СтройкаКоманда.java`

### client

- Δ `client/wheel/WheelScreen.java`
- Δ `client/ЗаказДобычиScreen.java`

### debug

- Δ `debug/BoryaCommand.java`
- Δ `debug/BugReport.java`
- Δ `debug/Panel.java`
- Δ `debug/PlayerTrace.java`
- Δ `debug/SkillsPanel.java`
- Δ `debug/SpeedTest.java`
- Δ `debug/WeatherPanel.java`
- Δ `debug/ПроверкаДвенадцатое.java`
- Δ `debug/ПроверкаДерево.java`
- Δ `debug/ПроверкаРоща.java`
- Δ `debug/ПроверкаСам.java`
- + `debug/DebugHttp.java`
- + `debug/DebugHttpPolicy.java`

### drop

- Δ `drop/Drops.java`
- Δ `drop/Toss.java`

### entity

- Δ `entity/BoryaBag.java`
- Δ `entity/BoryaEntity.java`
- Δ `entity/OwnLoading.java`
- Δ `entity/WalkerEntity.java`
- Δ `entity/ЗаказДобычиМеню.java`
- Δ `entity/ЗлыеВокругБори.java`
- Δ `entity/Появление.java`

### face

- Δ `face/EyeWand.java`
- Δ `face/FacePanel.java`
- Δ `face/Peepers.java`

### home

- Δ `home/BoryaBedSync.java`
- Δ `home/Placed.java`

### item

- Δ `item/Call.java`
- Δ `item/Chisel.java`
- Δ `item/Exit.java`
- Δ `item/Frame.java`
- Δ `item/Gauge.java`
- Δ `item/Marker.java`
- Δ `item/ModItems.java`
- Δ `item/Recorder.java`
- Δ `item/Stamp.java`

### meter

- Δ `meter/Meter.java`
- Δ `meter/Meters.java`
- Δ `meter/Tiredness.java`

### mind

- Δ `mind/Settings.java`
- − `mind/Llm.java`

### mixin

- Δ `mixin/BlockItemPlacing.java`

### move

- Δ `move/Heat.java`
- Δ `move/Snapshot.java`
- Δ `move/Thinker.java`
- + `move/MovementOwnership.java`
- + `move/NavigationCorridor.java`
- + `move/NavigationProfile.java`
- + `move/RouteProgress.java`

### net

- Δ `net/ЗаказДобычиПакет.java`
- + `net/BoryaAccess.java`
- + `net/RequestGuard.java`

### okno

- Δ `okno/ОкноБори.java`
- Δ `okno/ОкноБориСервер.java`
- Δ `okno/ЧастицыОкну.java`

### place

- Δ `place/Watch.java`

### skills

- Δ `skills/WorldSkills.java`
- + `skills/ProfileContext.java`

### talk

- Δ `talk/Talk.java`
- Δ `talk/TalkAction.java`
- Δ `talk/TalkCommand.java`
- Δ `talk/TalkPanel.java`
- − `talk/ChatWithBorya.java`

### task

- Δ `task/Ashore.java`
- Δ `task/Boom.java`
- Δ `task/Bunker.java`
- Δ `task/Burrow.java`
- Δ `task/Enemies.java`
- Δ `task/Faint.java`
- Δ `task/Fear.java`
- Δ `task/Fight.java`
- Δ `task/Foe.java`
- Δ `task/Follow.java`
- Δ `task/Grumble.java`
- Δ `task/NothingToDo.java`
- Δ `task/Pickup.java`
- Δ `task/Pillar.java`
- Δ `task/Sleep.java`
- Δ `task/Task.java`
- Δ `task/TaskRegistry.java`
- Δ `task/Tasks.java`
- Δ `task/Teleport.java`
- Δ `task/Wood.java`
- Δ `task/Блоки.java`
- Δ `task/Вернуть.java`
- Δ `task/ДелаетВещи.java`
- Δ `task/ДеревянныеВещи.java`
- Δ `task/ДержитРыбу.java`
- Δ `task/ДержитЦенное.java`
- Δ `task/ДоСундука.java`
- Δ `task/Добывает.java`
- Δ `task/ДобычаПоЗаказу.java`
- Δ `task/ДолгийБег.java`
- Δ `task/ДомойПешком.java`
- Δ `task/ДругойМир.java`
- Δ `task/Животноводство.java`
- Δ `task/Замурован.java`
- Δ `task/Земледелие.java`
- Δ `task/ИграетСКристаллами.java`
- Δ `task/Инструмент.java`
- Δ `task/Инструменты.java`
- Δ `task/КБлоку.java`
- Δ `task/КСундуку.java`
- Δ `task/Кирка.java`
- Δ `task/Лишнее.java`
- Δ `task/Маршрут.java`
- Δ `task/Мастерская.java`
- Δ `task/ОтдаётРуду.java`
- Δ `task/Оффлайн.java`
- Δ `task/Печка.java`
- Δ `task/ПодЗемлёй.java`
- Δ `task/ПодбираетРуду.java`
- Δ `task/Поесть.java`
- Δ `task/ПоказываетРуду.java`
- Δ `task/Получил.java`
- Δ `task/ПослеСна.java`
- Δ `task/Посылка.java`
- Δ `task/Прислушивается.java`
- Δ `task/ПроситКусочек.java`
- Δ `task/Разглядывает.java`
- Δ `task/Разобрать.java`
- Δ `task/Роща.java`
- Δ `task/СамВШахту.java`
- Δ `task/Снаряжение.java`
- Δ `task/Строит.java`
- Δ `task/Уход.java`
- Δ `task/УчитсяКопать.java`
- Δ `task/Цветок.java`
- Δ `task/Ягоды.java`
- + `task/AnimalPairFeeding.java`
- + `task/BehaviorMining.java`
- + `task/BehaviorTicks.java`
- + `task/CombatMemory.java`
- + `task/FollowMovement.java`
- + `task/LongFollowNavigation.java`
- + `task/PendingReturns.java`
- + `task/ShelterMemory.java`
- + `task/TaskBackoff.java`
- + `task/TaskOrder.java`
- + `task/TeleportMemory.java`

### wheel

- Δ `wheel/Wheel.java`
- Δ `wheel/WheelPick.java`
- Δ `wheel/WheelShow.java`
- + `wheel/WheelSession.java`


## Подтверждённое покрытие текущего прохода

- 704ed35: PendingReturns, Снаряжение, Вернуть, Поесть, Инструменты, Toss, BoryaEntity, Замурован. Проверены резервирование, сохранение, отказ и повторное завершение, изоляция намерения ухода.
- 02f2abf: Fight (фактическое попадание вместо условных 3 единиц урона), Follow/Sleep (актуальность владельца), NothingToDo/Pickup/ПодбираетРуду (владение маршрутом и отказ), Инструменты (резерв при принятии решения), Замурован (изоляция обиды). Это целевой просмотр этих путей, а не полное покрытие каждого класса.
- Сборка и 27/27 обязательных GameTest успешны. Подробные границы — AI-05-AUDIT.md.
