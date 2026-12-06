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

## AI-05 — проход блоков 1 и 2: жизненный цикл и прерывание укрытий (06.12.2026)

Код: [6e3dcec](https://github.com/MrGlany/myfriend-Borya-reborn/commit/6e3dcec7ce7105ad20336c57351db468c7d929fa). CI [47693954639](https://github.com/MrGlany/myfriend-Borya-reborn/actions/runs/47693954639) завершён успешно: BUILD SUCCESSFUL, 29/29 обязательных GameTest, историческое сравнение, source/security checks и cleanup-dev-runs успешны.

- Блок 1: OwnLoading — тайм-аут билета больше не удаляет постоянную запись только по наличию загруженного чанка (это не доказательство завершения загрузки сущности). requestWake повторно ставит записанного компаньона в ограниченную очередь при входе владельца; не запускает неограниченные одновременные загрузки. Неверный тип координат NBT игнорируется. Появление — существующая запись загрузки защищена от истечения 5-минутного ожидания; чужой компаньон не присваивается по устаревшей карте; своего ищем раньше ничейного. Результат spawnEntity и выдачи яйца проверяется. ЗАГРУЖЕНЫ очищается после остановки сервера. BoryaEntity.remove при уничтожении снимает запись владельца; удаление записи ожидания привязано к удаляемому UUID, не к произвольной старой ссылке. Выгрузка и смена измерения не приравнены к уничтожению. 
- Блок 2: Faint/Foe при отказе или прерывании незавершённой норы/коробки очищают подтверждённые блоки; Burrow.cleanup использует все фактически записанные позиции ShelterMemory (включая ремонт вне старого плана), проверяет близость, мир, точное состояние и Placed. Не ломает неподтверждённые клетки. Fear перестаёт удерживать страх перед сущностью из другого измерения; Threat фильтрует мёртвые/удалённые/наблюдающие и межмировые цели, включая память ATTACK_TARGET. Не удалены оригинальные реакции страха, бой, сон, нора, коробка и столб.
- GameTest savedTicketSurvivesLookupAndIsRemovedOnDiscard и cleanupIncludesConfirmedBlocksOutsideOldExitPlan: проверка записи после spawn/discard и очистки подтверждённых блоков вне плана при сохранении чужого блока. Не проверяют реальный тайм-аут загрузки entity storage, переподключение владельца, все фазы укрытия или взаимодействие нескольких игроков.
- Сверены целевые методы оригинального src-intermediary (e973c72): OwnLoading (исторический билет по позиции, будильник, снятие), Появление (вход/спавн/готовность), WalkerEntity.stop, Faint/Foe (отказ от норы), Burrow (план выхода), Fear (память страха), Threat (цель/память). Просмотрены текущие BoryaEntity.tick/remove/onDeath/teleport/NBT, WalkerEntity.stop/remove, McFriend event registration, Tasks, Fight callbacks, Foe transitions, Boom, Enemies, Hide, Fallen, Bunker/Pillar. Это выборочная сверка путей, а не исчерпывающий анализ всех методов.
- Остаток блока 1: все ещё проверить остальной BoryaEntity/WalkerEntity, обработчики mixin, поля NBT/владения/смены мира, отказ загрузки и устаревшие orphan-записи. Сохранённая orphan-запись теперь не истекает сама: нужна явная диагностическая/административная очистка; legacy без записи загрузчика сохраняет прежний grace period. Полная игровая проверка — AI-04/TEST-02.
- Остаток блока 2: сверить все переходы Fight/Foe/Boom/Enemies, Pillar (происхождение блоков при спуске, прямое разрушение), повторный ремонт/выход из укрытий, оставшиеся прямые изменения мира в WORLD-01, редкие ветви и события. Cleanup сознательно не удаляет изменённые, недоступные, далёкие или неатрибутированные блоки; это не гарантия восстановления всех материалов.

Блоки 1 и 2 продвинуты, но оба остаются 🟪 до исчерпывающего смыслового прохода и подтверждения проверок. AI-05 🟪, AI-04 🟦, раздел 5 — 4/6; master, версия 1.5.18, без релиза. На момент этого прохода следующий шаг — оставшиеся проверки блоков 1/2; актуальный остаток указан ниже. Не повторять исправленные пути без новых оснований.

## AI-05 — продолжение блоков 1/2, подтверждённый итог (06.12.2026)

- [41037c7](https://github.com/MrGlany/myfriend-Borya-reborn/commit/41037c7c9e5f1d34c7257739717fcae1ef5ee618): Pillar учитывает фактически установленное состояние блока и не разрушает чужую замену; не разбивает клетку заранее перед постановкой. Boom завершает реакцию, если TNT исчез, и не зависает в ожидании взрыва. Burrow привязывает прогресс копания к состоянию блока, миру и UUID, очищает эффекты при прерывании; Foe отменяет незавершённое копание. MobHearsBorya ограничивает время актуальности памяти взгляда. CI 47694418781: BUILD SUCCESSFUL, 31/31 обязательных GameTest, историческое сравнение и cleanup успешны.
- [2e2c098](https://github.com/MrGlany/myfriend-Borya-reborn/commit/2e2c098b6ab75bfa9975b4769cb868ab05e9ab72): BoryaEntity проверяет неподходящий мир до vanilla tick, прекращает фоновые действия после удаления, исключает повторную очистку; WalkerEntity не продолжает тик удалённой сущности. NBT: нечисловые/неограниченные старые показатели не распространяются на опыт, уровни и отношения; используется профиль реального владельца. Появление использует прямой UUID lookup и блокирует появление в Нижнем мире. Burrow не удерживает мир сильной ссылкой, отменяет копание при удалении; Boom останавливает собственный маршрут при исчезновении TNT; Foe очищает укрытие при проломе и спасении; Pillar отменяет копание при оставлении столба. Добавлена регрессия повреждённых legacy-данных. [CI 47694709934](https://github.com/MrGlany/myfriend-Borya-reborn/actions/runs/47694709934): BUILD SUCCESSFUL, 32/32 обязательных GameTest, offline/security, navigation, behavior registry, behavior/skill profile, оригинальный архив, сканирование и cleanup-dev-runs успешны. Предыдущие временные CI очищены; текущий подтверждённый CI сохранён.
- Покрытие сверки: целевые методы авторского src-intermediary и сравнение именованного pre-fork e973c72 с текущими BoryaEntity, WalkerEntity, Fight, Foe, Enemies, Boom, Faint; просмотрены регистрация событий McFriend, Tasks/TaskOrder/TaskBackoff, mixin BlockItemPlacing/ChunkBlockChange/TargetGoalSwitch/MobTargetsBorya/MobHearsBorya/MobVoice/SkipNightWithBorya/DespawnNearBorya/SpawnNearBorya/BiomeForced/ServerLevelToWindow, Thinker/Surface/Snapshot и ЗлыеВокругБори. Сопоставление методов эвристическое; совпадение не доказывает корректность. JVM-инвентарь последнего CI: ADDED 718, CHANGED 1696, MATCH 4369, REMOVED 180 (отдельная категория bootstrap не включена в эти числа); не считать их процентом готовности.

### Точный остаток

- Блок 1 🟪: безопасная диагностика/очистка orphan-записей OwnLoading, legacy-появление без сохранённого билета; оставшиеся поля и вызовы BoryaEntity/WalkerEntity, обработчики жизненного цикла и зависимости маршрутов/фоновых задач. Проверить Surface.farLater и доступ к миру из worker, статические кэши и исключения событий. Полная перезагрузка сервера/переходы миров и взаимодействие нескольких игроков — AI-04/TEST-02, отдельно от анализа кода.
- Блок 2 🟪: оставшиеся редкие переходы Fight/Foe/Boom/Enemies, Hide/Fallen/Faint и helper, ремонт/выход из укрытий при конфликте, цель/переключение при нескольких угрозах, эффекты прерывания. Проверка прав территории/транзакций и прямых изменений мира — WORLD-01. Очистка не должна уничтожать изменённые или чужие блоки; точный возврат всех материалов не гарантирован.
- Блоки 3–6 не начинались как отдельные завершённые проходы. Следующий шаг — конкретный остаток блоков 1/2 выше, затем блок 3. Не повторять подтверждённые операции без основания. AI-05 🟪, AI-04 🟦, раздел 5 — 4/6; master, версия 1.5.18, без релиза.
