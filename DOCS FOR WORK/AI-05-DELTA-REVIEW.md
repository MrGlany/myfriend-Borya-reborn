# AI-05 — классификация изменений оригинального JAR (исторический проход)

Дата 07.12.2026. Снимок `63041651ea831577bb6be7c78b8ec1c9ce63c5b6`, [CI 47802949590](https://github.com/MrGlany/myfriend-Borya-reborn/actions/runs/47802949590). Сборка, сравнение архивов, 64/64 обязательных GameTest, регрессия анализатора и cleanup-dev-runs успешны. Версия 1.5.18, master.

**Итоговый статус AI-05 ✅ (6/6):** см. [AI-05-FINAL-ACCEPTANCE.md](AI-05-FINAL-ACCEPTANCE.md), актуальный инвентарь — [AI-05-GROUP-INDEX.md](AI-05-GROUP-INDEX.md). Ниже — данные исторического снимка.

## Подтверждённая инвентаризация

534 → 610 классов; 7922 → 8825 методов (1193 ADD, 2018 CHANGE, 5614 MATCH, 290 REMOVE); 6624 → 7117 полей (584 ADD, 7 CHANGE, 6526 MATCH, 91 REMOVE). Среди удалённых методов 104 несинтетических и 186 синтетических; среди полей 90 несинтетических и 1 синтетическое. Несинтетический не означает написанный вручную (включает record и clinit). 59/59 авторских задач, 71 активная, 465/465 путей авторских реплик, 460 byte-identical, 968 текущих ресурсов.

## 7 изменённых полей и изменённая форма класса

| Элемент | Сопоставление исходников/назначение |
|---|---|
| OwnLoading.БИЛЕТ, БУДИЛЬНИК | ChunkPos → UUID в generic signature; отдельные билеты компаньонов и снятие по владельцу, requestWake/wakeTick. |
| BoryaBedSync.ПОСЛАНО | Map UUID → long[] заменена записью Sent с миром и позициями; очистка при выгрузке, disconnect, stop. |
| Settings.current | Добавлен volatile; актуальные настройки без удалённого LLM. |
| Thinker.chunks | final заменён volatile; поэтапное создание отсоединённого снимка, worker не читает живые чанки. |
| Замурован.держуС | static заменён состоянием экземпляра; привязка удержания к миру и времени. |
| Печка.СЛОМАЛ | Map позиций заменена картой по мирам и позициям, ограничение времени жизни записей. |
| WalkerEntity$2 | Изменён superclass анонимного класса; в оригинале анонимный ItemUsageContext обёрнут в ItemPlacementContext, теперь непосредственно ItemPlacementContext, null player; вызов place и проверка результата сохранены. Отдельно сопоставлены обработчик закрытия мешка с replan и предикат выхода из воды. Не утверждается побайтовая эквивалентность. Проверки постановки/прав в WORLD-01/BUILD. |

Удалены 7 классов mind (Llm, его настройки/исключение, Mind, Prompt, Transcript и Entry): намеренное исключение внешнего LLM; восьмой класс Teleport$Был заменён TeleportMemory.Sample. Регистрация поведения не удалена.

## Классификация удалённых несинтетических сигнатур и полей по функциональным семействам

Сверка на уровне функций и владельцев, а не утверждение о полном покрытии всех ветвей. Точные дескрипторы ниже. Для синтетических методов проверяются назначение владельца и bootstrap, а не сохранение номера lambda.

| Семейство | Замена/причина |
|---|---|
| mind.*, FriendEntity.mind | Намеренно удалён внешний LLM, запросы, prompt и transcript; Settings.forRequest больше не нужен; встроенные Lines и Talk сохранены. |
| OwnLoading.разбудить, ДругойМир.держать/держатьСразу/держу | requestWake/wakeTick, единый владелец билетов OwnLoading вместо двойных билетов. |
| BoryaBed.поставить | boolean вместо void, подтверждение BedTransfer, отказ не расходует кровать. |
| Exit.go | boolean вместо void, проверка результата WalkTo. |
| ModItems.Wand.Plan, Recorder | ItemStack с компонентами вместо Item, состояние записи по UUID вместо общего writing. |
| Placed.ставит, BlockItemPlacing HEAD/RETURN | Ограниченный scope и WrapMethod/finally с очисткой при исключении. |
| Flood, Heat, Snapshot, Surface, Thinker | LoadedView/BlockView вместо прямого ServerWorld, отсоединённые палитры секций вместо живых чанков, MapInput и отмена, ограниченная поэтапная очередь поиска вместо прежней модели POOL/search и фиксированных лимитов. |
| Watch.Pending | Строковый снимок имени вместо удержания PlayerEntity. |
| Bubble.Ждёт, Talk.Line | Добавлено время ожидания и ownerAtStart; ограниченные сроки и проверка адресата. |
| WorldSkills.сейчас | ProfileContext с восстановлением контекста в finally. |
| Bunker.готов, Burrow.открыть | Добавлен мир; ExitResult различает результат выхода вместо одного boolean. |
| NothingToDo.walkTo | boolean и обработка отказа. |
| Tasks.step/fault/clinit, broken/ВЫКЛЮЧЕНЫ/BROKEN_TICKS | TaskRegistry, completion/select/finish, per-task backoff; отдельная регистрация всех 59 авторских задач, без дублирования legacy графа. |
| Fight maps, Teleport maps/Был, ЗлойВШахте maps/ходыЕсть/clinit, Замурован.держу | CombatMemory, TeleportMemory.Sample, MineThreatMemory и локальное состояние владельца задачи; ходыЕсть получает who. |
| Кирка.убратьПоказ/показано/послеЗагрузки, Мастерская.показать, Вернуть/ДержитЦенное/Инструмент/ПослеСна/Цветок | Временное отображение отдельно от реального инвентаря, владельцы отображения/очистка задач; старые флаги и восстановление перезаписанного стека больше не требуются. |
| ПодЗемлёй.изВыкопанного/тыВыкопал/Выкопал | Запись мира и UUID игрока, адресат вместо boolean; точная причинная атрибуция дропа остаётся WORLD-01. |
| Поесть.взятьЕду/отложить/кому/отложено*, ДелаетВещи.открыт, РудаВСундук.открыт/закрыть | ContainerVisit проверяет конкретный контейнер, мир и досягаемость; PendingReturns хранит реальные стеки вместо долгов; закрытие привязано к захваченному визиту. |
| Следит.твойБлок | Явный аргумент PlayerEntity. |
| Снаряжение.вернуть/Обратно, Инструменты.некуда | PendingReturns.Entry, реальное резервирование и возврат, идентификатор получателя. |
| Ягоды.clinit/НЕ_ДОСТАТЬ/РЯДОМ | Ограниченная память экземпляра вместо глобальных карт. |
| Wheel.ответы, WheelPick/Show | Добавлен аргумент цели и UUID сессии, проверка игрока и выбранного действия. |

Дополнительная сверка McFriend.onInitialize: исходные регистрации восприятия, боевых событий, появления/ухода, кровати, построек, добычи, навыков, колеса, диалога и слежения сохранены; добавлены ограничения запросов/владения, контекст навыков, cleanup при disconnect/stop, safeTick для вспомогательных систем, условный запуск отладочных панелей. Tasks.tick/select/finish проверены на завершение, вытеснение, отказы, исключения и finally очистки показа/маршрута. Это подтверждает архитектурные переходы, не все вызовы из каждого lambda.

## Исправления этого прохода

- BedTransfer: проверка двух половин, занятости, загруженности, опоры и границ; условный откат собственных записей, отказ без расхода кровати. Sleep/BedCarry/ПослеСна проверяют результат, чужая занятая вторая рука не перезаписывается; отложенный повтор при отказе выброса.
- РудуТебе/Toss: фактически переданное количество, явный адресат, удержание стека при отказе, основная рука; проверка состояния игрока и мира.
- РудаВСундук: ContainerVisit и фиксация мира при планировании, повторная проверка контейнера/дистанции после задержки.
- WorkBlockMemory для верстака и печки: запись после постановки, проверка перед снятием, удаление записи после успешного снятия, сохранение WorkshopBlocksV1 в NBT. Старые неподтверждённые рабочие блоки не снимаются автоматически; идентичная замена третьей стороной неотличима по одному BlockState, отдельный WORLD-01.
- Tell/Afar: проверка живого адресата, того же мира и соответствующих ограничений; очистка ссылки.
- CI 47801019603 выявил protected getDropChance, исправлено 7492f8e (63/63). CI 47802476613 выявил misplaced forget в Печка, исправлено 6304165 (64/64). Временные прогоны очищены по правилам.

## Граница приёмки

✅ Закончена классификация 7 полей, 1 shape, 8 удалённых классов, 104 удалённых несинтетических методов и 90 удалённых несинтетических полей по функциональным семействам.  
✅ Повторная проверка сборки, реестра, ресурсов и 64 GameTest.  
🟪 Остаётся сопоставить существенные CHANGED/ADDED группы с уже выполненными целевыми проходами и отдельно разобрать ещё не подтверждённые переходы/побочные эффекты. Не считать все 446 групп непроверенными: это полный индекс, часть покрыта предыдущими проходами. Не повторять поля, removed и уже подтверждённые тесты без нового основания. Блок 6 — финальное утверждение после закрытия этого остатка, а не отдельный повтор полного аудита. AI-04/TEST-02, WORLD-01/BUILD и P2 сохраняют собственные критерии.

## Точные ключи из CI (без тел методов и констант)

```text
AUDIT SHAPE REMOVED net.donila.friend.mind.Llm class 
AUDIT SHAPE REMOVED net.donila.friend.mind.Llm$LlmUnavailable class 
AUDIT SHAPE REMOVED net.donila.friend.mind.Llm$Settings class 
AUDIT SHAPE REMOVED net.donila.friend.mind.Mind class 
AUDIT SHAPE REMOVED net.donila.friend.mind.Prompt class 
AUDIT SHAPE REMOVED net.donila.friend.mind.Transcript class 
AUDIT SHAPE REMOVED net.donila.friend.mind.Transcript$Entry class 
AUDIT SHAPE REMOVED net.donila.friend.task.Teleport$Был class 
AUDIT DETAIL FIELD net.donila.friend.entity.OwnLoading БИЛЕТ Lnet/minecraft/class_3230; (25, 25, True, False)
AUDIT DETAIL FIELD net.donila.friend.entity.OwnLoading БУДИЛЬНИК Lnet/minecraft/class_3230; (25, 25, True, False)
AUDIT DETAIL FIELD net.donila.friend.home.BoryaBedSync ПОСЛАНО Ljava/util/Map; (26, 26, True, False)
AUDIT DETAIL FIELD net.donila.friend.mind.Settings current Lnet/donila/friend/mind/Settings; (10, 74, False, False)
AUDIT DETAIL FIELD net.donila.friend.move.Thinker chunks I (18, 66, False, False)
AUDIT DETAIL FIELD net.donila.friend.task.Замурован держуС J (10, 2, False, False)
AUDIT DETAIL FIELD net.donila.friend.task.Печка СЛОМАЛ Ljava/util/Map; (26, 26, True, False)
AUDIT DETAIL SHAPE net.donila.friend.entity.WalkerEntity$2 class  (32, 32, True, False, False)
AUDIT METHOD REMOVED declared net.donila.friend.entity.OwnLoading разбудить (Lnet/minecraft/server/MinecraftServer;)V
AUDIT METHOD REMOVED declared net.donila.friend.home.BoryaBed поставить (Lnet/minecraft/class_3218;Lnet/donila/friend/entity/BoryaEntity;Lnet/minecraft/class_2248;Lnet/minecraft/class_2338;Lnet/minecraft/class_2350;)V
AUDIT METHOD REMOVED declared net.donila.friend.item.Exit go (Lnet/donila/friend/entity/WalkerEntity;Lnet/minecraft/class_1657;Lnet/minecraft/class_2338;Lnet/donila/friend/move/Surface$Exit;)V
AUDIT METHOD REMOVED declared net.donila.friend.item.ModItems$Wand$Plan <init> (Lnet/minecraft/class_2338;Lnet/minecraft/class_2338;Lnet/minecraft/class_1792;D)V
AUDIT METHOD REMOVED declared net.donila.friend.item.ModItems$Wand$Plan tool ()Lnet/minecraft/class_1792;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm <clinit> ()V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm <init> ()V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm ask (Lnet/donila/friend/mind/Llm$Settings;Ljava/lang/String;Ljava/lang/String;)Ljava/util/concurrent/CompletableFuture;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm buildBody (Lnet/donila/friend/mind/Llm$Settings;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm call (Lnet/donila/friend/mind/Llm$Settings;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm extractText (Ljava/lang/String;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm message (Ljava/lang/String;Ljava/lang/String;)Lcom/google/gson/JsonObject;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm read (Ljava/io/InputStream;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm shorten (Ljava/lang/String;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm tidy (Ljava/lang/String;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$LlmUnavailable <init> (Ljava/lang/String;)V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$LlmUnavailable <init> (Ljava/lang/String;Ljava/lang/Throwable;)V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings <init> (Ljava/lang/String;Ljava/lang/String;DII)V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings equals (Ljava/lang/Object;)Z
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings hashCode ()I
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings maxTokens ()I
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings model ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings temperature ()D
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings timeoutSeconds ()I
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings toString ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Llm$Settings url ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Mind <init> ()V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Mind ask (Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z
AUDIT METHOD REMOVED declared net.donila.friend.mind.Mind isThinking ()Z
AUDIT METHOD REMOVED declared net.donila.friend.mind.Mind rootMessage (Ljava/lang/Throwable;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Mind take ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Prompt <init> ()V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Prompt distance (D)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Prompt noticed (Lnet/donila/friend/perception/Eyes$Sighting;Z)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Prompt system (Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Settings forRequest ()Lnet/donila/friend/mind/Llm$Settings;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript <clinit> ()V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript <init> ()V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript add (Ljava/lang/String;Ljava/lang/String;JZ)V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript escape (Ljava/lang/String;)Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript file ()Ljava/nio/file/Path;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript init ()V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript rememberSystem (Ljava/lang/String;)V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript write ()V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry <init> (Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;JZ)V
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry equals (Ljava/lang/Object;)Z
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry failed ()Z
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry got ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry hashCode ()I
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry millis ()J
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry sent ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry time ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mind.Transcript$Entry toString ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.mixin.BlockItemPlacing mcfriend$кончил (Lnet/minecraft/class_1750;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V
AUDIT METHOD REMOVED declared net.donila.friend.mixin.BlockItemPlacing mcfriend$начал (Lnet/minecraft/class_1750;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V
AUDIT METHOD REMOVED declared net.donila.friend.move.Flood holds (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;)Z
AUDIT METHOD REMOVED declared net.donila.friend.move.Flood moves (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;Lnet/minecraft/class_3610;)Z
AUDIT METHOD REMOVED declared net.donila.friend.move.Flood spread (Lnet/minecraft/class_3218;Ljava/util/List;Ljava/util/Map;Ljava/util/List;)V
AUDIT METHOD REMOVED declared net.donila.friend.move.Heat section (Lnet/minecraft/class_1937;III)Lnet/minecraft/class_2826;
AUDIT METHOD REMOVED declared net.donila.friend.move.Heat$Sections at (III)Lnet/minecraft/class_2826;
AUDIT METHOD REMOVED declared net.donila.friend.move.Snapshot chunkAt (II)Lnet/minecraft/class_2818;
AUDIT METHOD REMOVED declared net.donila.friend.move.Snapshot key (II)J
AUDIT METHOD REMOVED declared net.donila.friend.move.Snapshot section (III)Lnet/minecraft/class_2826;
AUDIT METHOD REMOVED declared net.donila.friend.move.Surface fromMap (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;)Lnet/donila/friend/move/Surface$Exit;
AUDIT METHOD REMOVED declared net.donila.friend.move.Thinker <init> (Lnet/donila/friend/move/Router$Search;Lnet/donila/friend/move/Snapshot;Lnet/minecraft/class_2338;IDZ)V
AUDIT METHOD REMOVED declared net.donila.friend.move.Thinker grind ()V
AUDIT METHOD REMOVED declared net.donila.friend.move.Thinker grindByWork ()V
AUDIT METHOD REMOVED declared net.donila.friend.move.Thinker pick ()Lnet/donila/friend/move/Route;
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending <init> (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;Lnet/minecraft/class_1657;)V
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending who ()Lnet/minecraft/class_1657;
AUDIT METHOD REMOVED declared net.donila.friend.talk.Bubble$Ждёт <init> (Lnet/donila/friend/talk/Lines$Фраза;Ljava/lang/Object;ZLjava/lang/String;Ljava/lang/String;)V
AUDIT METHOD REMOVED declared net.donila.friend.talk.Talk$Line <init> (JLjava/util/UUID;Ljava/util/UUID;Ljava/util/List;ZJ)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Bunker готов ()Z
AUDIT METHOD REMOVED declared net.donila.friend.task.Burrow открыть (Lnet/donila/friend/entity/BoryaEntity;Lnet/minecraft/class_3218;Ljava/lang/Object;)Z
AUDIT METHOD REMOVED declared net.donila.friend.task.NothingToDo walkTo (Lnet/donila/friend/entity/BoryaEntity;Lnet/minecraft/class_2338;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Tasks <clinit> ()V
AUDIT METHOD REMOVED declared net.donila.friend.task.Tasks fault (Lnet/donila/friend/entity/BoryaEntity;Ljava/lang/RuntimeException;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Tasks step (Lnet/donila/friend/entity/BoryaEntity;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Teleport$Был <init> (JLjava/util/UUID;Lnet/minecraft/class_243;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Teleport$Был equals (Ljava/lang/Object;)Z
AUDIT METHOD REMOVED declared net.donila.friend.task.Teleport$Был hashCode ()I
AUDIT METHOD REMOVED declared net.donila.friend.task.Teleport$Был toString ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.task.Teleport$Был где ()Lnet/minecraft/class_243;
AUDIT METHOD REMOVED declared net.donila.friend.task.Teleport$Был когда ()J
AUDIT METHOD REMOVED declared net.donila.friend.task.Teleport$Был кто ()Ljava/util/UUID;
AUDIT METHOD REMOVED declared net.donila.friend.task.ДругойМир держать (Lnet/minecraft/class_3218;Lnet/donila/friend/entity/BoryaEntity;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.ДругойМир держатьСразу (Lnet/donila/friend/entity/BoryaEntity;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.ЗлойВШахте <clinit> ()V
AUDIT METHOD REMOVED declared net.donila.friend.task.ЗлойВШахте ходыЕсть ()Z
AUDIT METHOD REMOVED declared net.donila.friend.task.Кирка убратьПоказ (Lnet/donila/friend/entity/BoryaEntity;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Мастерская показать (Lnet/donila/friend/entity/BoryaEntity;Lnet/minecraft/class_1799;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.ПодЗемлёй изВыкопанного (Lnet/minecraft/class_1542;)Z
AUDIT METHOD REMOVED declared net.donila.friend.task.ПодЗемлёй тыВыкопал (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;Lnet/minecraft/class_2680;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.ПодЗемлёй$Выкопал <init> (Lnet/minecraft/class_2338;J)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Поесть взятьЕду (Lnet/donila/friend/entity/BoryaEntity;Lnet/minecraft/class_3218;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Поесть отложить (ILnet/minecraft/class_3222;J)V
AUDIT METHOD REMOVED declared net.donila.friend.task.РудаВСундук закрыть (Lnet/minecraft/class_3218;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Следит твойБлок (Lnet/donila/friend/entity/BoryaEntity;Lnet/donila/friend/perception/Ears$Звук;)Z
AUDIT METHOD REMOVED declared net.donila.friend.task.Снаряжение вернуть (Lnet/donila/friend/entity/BoryaEntity;Lnet/minecraft/class_1799;Lnet/minecraft/class_1657;)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Снаряжение$Обратно <init> (Lnet/minecraft/class_1799;Lnet/minecraft/class_1657;Ljava/util/Set;J)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Ягоды <clinit> ()V
AUDIT METHOD REMOVED declared net.donila.friend.wheel.Wheel ответы (Lnet/minecraft/class_3222;Lnet/donila/friend/entity/BoryaEntity;Lnet/minecraft/class_2338;)Ljava/util/List;
AUDIT METHOD REMOVED declared net.donila.friend.wheel.WheelPick <init> (Ljava/lang/String;J)V
AUDIT METHOD REMOVED declared net.donila.friend.wheel.WheelShow <init> (Ljava/lang/String;Ljava/util/List;J)V
AUDIT FIELD REMOVED declared net.donila.friend.entity.FriendEntity mind Lnet/donila/friend/mind/Mind;
AUDIT FIELD REMOVED declared net.donila.friend.home.Placed ставит I
AUDIT FIELD REMOVED declared net.donila.friend.item.ModItems$Wand$Plan tool Lnet/minecraft/class_1792;
AUDIT FIELD REMOVED declared net.donila.friend.item.Recorder writing Z
AUDIT FIELD REMOVED declared net.donila.friend.mind.Llm POOL Ljava/util/concurrent/ExecutorService;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Llm$Settings maxTokens I
AUDIT FIELD REMOVED declared net.donila.friend.mind.Llm$Settings model Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Llm$Settings temperature D
AUDIT FIELD REMOVED declared net.donila.friend.mind.Llm$Settings timeoutSeconds I
AUDIT FIELD REMOVED declared net.donila.friend.mind.Llm$Settings url Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Mind ready Ljava/util/Queue;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Mind thinking Ljava/util/concurrent/atomic/AtomicBoolean;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Prompt EMPTY_MEMORY Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Prompt SYSTEM Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Settings enabled Z
AUDIT FIELD REMOVED declared net.donila.friend.mind.Settings maxTokens I
AUDIT FIELD REMOVED declared net.donila.friend.mind.Settings model Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Settings temperature D
AUDIT FIELD REMOVED declared net.donila.friend.mind.Settings timeoutSeconds I
AUDIT FIELD REMOVED declared net.donila.friend.mind.Settings url Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript CLOCK Ljava/time/format/DateTimeFormatter;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript ENTRIES Ljava/util/Deque;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript KEEP I
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript systemPrompt Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript$Entry failed Z
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript$Entry got Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript$Entry millis J
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript$Entry sent Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.mind.Transcript$Entry time Ljava/lang/String;
AUDIT FIELD REMOVED declared net.donila.friend.move.Snapshot chunks Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.move.Snapshot recent Lnet/minecraft/class_2818;
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker AIM_NODES I
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker EDGE_ASKS I
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker HARD_MS D
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker POOL Ljava/util/concurrent/ExecutorService;
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker SLICE_MS D
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker SNAPSHOT_RADIUS I
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker STICKY D
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker search Lnet/donila/friend/move/Router$Search;
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker world Lnet/donila/friend/move/Snapshot;
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker РАБОТА_ДАЛЬШЕ I
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker РАБОТА_ДО_УПОРА I
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker РАБОТА_КУСОК I
AUDIT FIELD REMOVED declared net.donila.friend.move.Thinker РАБОТА_СРАЗУ I
AUDIT FIELD REMOVED declared net.donila.friend.place.Watch$Pending who Lnet/minecraft/class_1657;
AUDIT FIELD REMOVED declared net.donila.friend.skills.WorldSkills сейчас Lnet/donila/friend/skills/WorldSkills;
AUDIT FIELD REMOVED declared net.donila.friend.task.Fight БОРЯ_БИЛ Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.Fight КРИПЕР_ДРАКИ Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.Fight ТВОЙ_УРОН Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.Tasks BROKEN_TICKS I
AUDIT FIELD REMOVED declared net.donila.friend.task.Tasks broken I
AUDIT FIELD REMOVED declared net.donila.friend.task.Tasks ВЫКЛЮЧЕНЫ Ljava/util/Set;
AUDIT FIELD REMOVED declared net.donila.friend.task.Teleport НА_БЕГУ_В Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.Teleport ОТКАЗ Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.Teleport ОТКАЗ_В Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.Teleport ТЫ_БЫЛ Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.Teleport$Был где Lnet/minecraft/class_243;
AUDIT FIELD REMOVED declared net.donila.friend.task.Teleport$Был когда J
AUDIT FIELD REMOVED declared net.donila.friend.task.Teleport$Был кто Ljava/util/UUID;
AUDIT FIELD REMOVED declared net.donila.friend.task.Вернуть былоВЛевой Lnet/minecraft/class_1799;
AUDIT FIELD REMOVED declared net.donila.friend.task.ДелаетВещи открыт Lnet/minecraft/class_2338;
AUDIT FIELD REMOVED declared net.donila.friend.task.ДержитЦенное ВЫПАДЕТ F
AUDIT FIELD REMOVED declared net.donila.friend.task.ДержитЦенное былоВЛевой Lnet/minecraft/class_1799;
AUDIT FIELD REMOVED declared net.donila.friend.task.ДержитЦенное держит Z
AUDIT FIELD REMOVED declared net.donila.friend.task.ДругойМир держу Ljava/util/Set;
AUDIT FIELD REMOVED declared net.donila.friend.task.Замурован держу Ljava/util/UUID;
AUDIT FIELD REMOVED declared net.donila.friend.task.ЗлойВШахте ДОСТАНЕТ Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.ЗлойВШахте ЗА_СТЕНОЙ_ДО Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.ЗлойВШахте ОТСТУПАЛ Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.ЗлойВШахте ПЕШКОМ Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.ЗлойВШахте ХОДЫ Ljava/util/List;
AUDIT FIELD REMOVED declared net.donila.friend.task.Инструмент ВЫПАДЕТ F
AUDIT FIELD REMOVED declared net.donila.friend.task.Инструмент былоВЛевой Lnet/minecraft/class_1799;
AUDIT FIELD REMOVED declared net.donila.friend.task.Инструмент держит Z
AUDIT FIELD REMOVED declared net.donila.friend.task.Инструменты некуда Ljava/util/List;
AUDIT FIELD REMOVED declared net.donila.friend.task.Кирка показано Lnet/minecraft/class_1792;
AUDIT FIELD REMOVED declared net.donila.friend.task.Кирка послеЗагрузки Z
AUDIT FIELD REMOVED declared net.donila.friend.task.Мастерская былоВЛевой Lnet/minecraft/class_1799;
AUDIT FIELD REMOVED declared net.donila.friend.task.Мастерская показывает Z
AUDIT FIELD REMOVED declared net.donila.friend.task.Поесть кому Lnet/minecraft/class_3222;
AUDIT FIELD REMOVED declared net.donila.friend.task.Поесть открыт Lnet/minecraft/class_2338;
AUDIT FIELD REMOVED declared net.donila.friend.task.Поесть отложено I
AUDIT FIELD REMOVED declared net.donila.friend.task.Поесть отложеноКому Lnet/minecraft/class_3222;
AUDIT FIELD REMOVED declared net.donila.friend.task.Поесть отложеноС J
AUDIT FIELD REMOVED declared net.donila.friend.task.ПослеСна вРуке Z
AUDIT FIELD REMOVED declared net.donila.friend.task.РудаВСундук открыт Lnet/minecraft/class_2338;
AUDIT FIELD REMOVED declared net.donila.friend.task.Снаряжение$Обратно что Lnet/minecraft/class_1799;
AUDIT FIELD REMOVED declared net.donila.friend.task.Цветок ВЫПАДЕТ F
AUDIT FIELD REMOVED declared net.donila.friend.task.Ягоды НЕ_ДОСТАТЬ Ljava/util/Map;
AUDIT FIELD REMOVED declared net.donila.friend.task.Ягоды РЯДОМ Ljava/util/Map;
```

## Индекс CHANGED/ADDED по владельцу JVM

Список имён методов без дескрипторов (перегрузки в полном отчёте), число синтетических. Это навигационный индекс, не список доказанных дефектов или завершённых проверок.

```text
AUDIT GROUP ADDED net.donila.friend.McFriend synthetic=27 declared=safeTick
AUDIT GROUP CHANGED net.donila.friend.McFriend synthetic=0 declared=<clinit>,onInitialize
AUDIT GROUP ADDED net.donila.friend.box.Box synthetic=0 declared=available,insert,partner
AUDIT GROUP CHANGED net.donila.friend.box.Box synthetic=0 declared=at,count,fit,has,lid,move,moveOne,trapped
AUDIT GROUP ADDED net.donila.friend.box.Сортировка synthetic=0 declared=<init>,есть,категория,категорияСундука
AUDIT GROUP ADDED net.donila.friend.box.Сундуки synthetic=0 declared=<init>,вРядом
AUDIT GROUP ADDED net.donila.friend.build.BuildSkills synthetic=0 declared=<clinit>,<init>,есть,сам,склад,скорость
AUDIT GROUP ADDED net.donila.friend.build.Проект synthetic=0 declared=<init>,bindDimension,coordinates,inDimension,readNbt,writeNbt,вид,готов,место,сундук,хозяин,шаг
AUDIT GROUP ADDED net.donila.friend.build.СтройкаКоманда synthetic=10 declared=<init>,register,заказать,материалы,площадка,природное,свободно,свой,сундук
AUDIT GROUP ADDED net.donila.friend.build.Стройки synthetic=0 declared=<init>,bindDimension,clear,load,save,все,заказать,первый,убрать
AUDIT GROUP ADDED net.donila.friend.build.Чертёж synthetic=3 declared=<init>,of,вид,вода,добавить,дом,торг,фарма,цена,элементы
AUDIT GROUP ADDED net.donila.friend.build.Чертёж$Вид synthetic=1 declared=<clinit>,<init>,valueOf,values,из
AUDIT GROUP ADDED net.donila.friend.build.Чертёж$Элемент synthetic=0 declared=<init>,equals,hashCode,toString,x,y,z,ресурс,смещение,состояние
AUDIT GROUP CHANGED net.donila.friend.diary.Diary synthetic=0 declared=amount,last,load,save,times
AUDIT GROUP CHANGED net.donila.friend.diary.Trifles synthetic=0 declared=сжать
AUDIT GROUP CHANGED net.donila.friend.diary.Where synthetic=0 declared=вода,залить,крыша,открытаяВода,разобрать,рельеф,сверху,яма
AUDIT GROUP ADDED net.donila.friend.drop.Drops synthetic=0 declared=availableTo
AUDIT GROUP CHANGED net.donila.friend.drop.Drops synthetic=0 declared=gather
AUDIT GROUP ADDED net.donila.friend.drop.Drops$Taken synthetic=0 declared=<init>,entityId
AUDIT GROUP CHANGED net.donila.friend.drop.Drops$Taken synthetic=0 declared=<init>,equals,hashCode,toString
AUDIT GROUP ADDED net.donila.friend.drop.Toss synthetic=2 declared=returnMatching,returnMatchingTo,returnTo,transferMatching,бросить
AUDIT GROUP CHANGED net.donila.friend.drop.Toss synthetic=0 declared=take,бросить,вверх,дугаВверх,чисто
AUDIT GROUP ADDED net.donila.friend.entity.BoryaBag synthetic=3 declared=method_7593,миромКлиент
AUDIT GROUP CHANGED net.donila.friend.entity.BoryaBag synthetic=1 declared=<clinit>,<init>,method_7597,method_7601,register,можно,открыть
AUDIT GROUP ADDED net.donila.friend.entity.BoryaEntity synthetic=31 declared=boundedFloat,boundedLevel,clearOffhand,finishMovement,hasGuaranteedOffhandDrop,mayChangeEndingRoute,method_6079,method_6099,mineThreatMemory,shelterMemory,showOffhand,shownOffhand,teleportMemory,tickSelf,workshopBlocks,выбратьсяИзОгня,дальнийОпыт,дальнийУровень,доверие,доверить,доляВыносливости,доляЕды,доляХп,дружит,задумался,задуматься,заказДобычи,закончитьИдти,закончитьЛутать,засчитатьДальнийВыстрел,здоровался,идтиК,лутатьДанж,мой,обида,обидеть,отметитьЕду,отношение,перецелиться,плохоОтносится,повышение,попроситьИдти,попроситьЛутать,применитьБонусХп,применитьНавыки,прогрессТик,рыбачить,рыбачитьПросили,сбойВТике,свойРядом,скука,скукаТик,скукуСбросить,смотрелПитч,смотрюС,стройки,уважение,уважить,уровеньВыносливости,уровеньЕды,уровеньХп,хозяин
AUDIT GROUP CHANGED net.donila.friend.entity.BoryaEntity synthetic=0 declared=<clinit>,<init>,body,fled,gather,method_42147,method_5643,method_5650,method_5652,method_5693,method_5697,method_5749,method_5773,method_5958,method_6078,sendTo,stop,tryHarder,брошеноМне,вШахтеКопает,держатьПослеПереноса,дроваОтказПроверить,естьКирка,ждётОтвета,заМнойДалекоПроверить,застрял,злыеРядом,короткийПервый,лечьКуда,наверхБезКирки,неВСвоёмМире,нораОткрыть,отвечаетГлядя,очкоБори,очнуться,плывётПоДелу,погибнуть,подЗемлёйКопатьЕсть,положил,послеДракиГлядит,послеСмертиПроверить,притянуть,рядомПроверить,сдачи,сдачиУдар,твоёРядом,тебеГлядит,тебеЗазвучала,тебяНеВидит,тыБылЗаписать,уДомаПроверить,хочетПоднять
AUDIT GROUP CHANGED net.donila.friend.entity.BoryaEntity$1 synthetic=0 declared=method_6224
AUDIT GROUP CHANGED net.donila.friend.entity.FriendEntity synthetic=0 declared=<init>,explain,method_5958,pickMiningTarget,reportPaths,watchForFreeze
AUDIT GROUP CHANGED net.donila.friend.entity.MineGoal synthetic=0 declared=method_6268,spitChips
AUDIT GROUP ADDED net.donila.friend.entity.ModEntities synthetic=3 declared=
AUDIT GROUP CHANGED net.donila.friend.entity.ModEntities synthetic=0 declared=register
AUDIT GROUP ADDED net.donila.friend.entity.OwnLoading synthetic=5 declared=clearCorridor,finishWake,forgetMissing,mayForgetMissing,recoveryStatus,requestWake,updateCorridor,wakeTick
AUDIT GROUP CHANGED net.donila.friend.entity.OwnLoading synthetic=0 declared=<clinit>,<init>,load,method_75,register,держать,отпустить
AUDIT GROUP ADDED net.donila.friend.entity.OwnLoading$Wake synthetic=0 declared=<init>,deadline,equals,hashCode,pos,radius,toString
AUDIT GROUP ADDED net.donila.friend.entity.PickUpGoal synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.entity.PickUpGoal synthetic=0 declared=nearest
AUDIT GROUP CHANGED net.donila.friend.entity.SearchGoal synthetic=0 declared=holdGaze
AUDIT GROUP CHANGED net.donila.friend.entity.Steering synthetic=0 declared=method_6240
AUDIT GROUP ADDED net.donila.friend.entity.WalkerEntity synthetic=3 declared=WalkTo,exactNavigationRequest,invalidateSurfaceSearch,method_5650,mobTickSafe,navigationRevision,validDestination,кудаПлыть,пересчитатьПуть,плывуПоневоле,сбойВДвижении,свойРядом
AUDIT GROUP CHANGED net.donila.friend.entity.WalkerEntity synthetic=0 declared=<init>,aheadHot,applySpeed,arrived,banned,begin,beside,blame,brick,calm,carryOn,ceiling,chips,closeUp,crash,deepWater,drive,flee,flipMode,howMany,instinct,jammed,kinds,lay,leap,lookAhead,method_5692,method_5773,method_5958,method_5992,method_6099,mine,mustBrake,nextStop,open,place,ponder,pressUp,reached,refreshFlood,rejoin,replan,report,rungDrive,sendTo,sendToExact,standIn,stickyCells,stop,swimLook,take,takeBestFor,tell,towards,unfinished,walk,walledOff,water,безПодСебя,безСтройки,быстроЛомается,вБлоках,вКолодце,вдольХода,вернуться,водаУНог,вторая,выбраться,выбратьсяНаверх,вязкие,гдеСтоит,дверьСтанет,доДна,доПоверхности,запасИлиПоиск,ищетДорогу,клеткаОпоры,кудаВыйти,маршрутГлубже,мимоХода,наКостре,неПоСилам,неУлеглось,объезд,отбег,отдышаться,отходит,перецелиться,плывётПоДелу,подЗемлёй,полосыВыхода,сКлеткиПодНогами,сначалаНаружу,спускСадится,створкаЗадевает,створкуСДороги,толчокТечения,угроза,ходовДоПередышки,ходом
AUDIT GROUP CHANGED net.donila.friend.entity.WalkerEntity$2 synthetic=0 declared=<init>
AUDIT GROUP ADDED net.donila.friend.entity.Атрибуты synthetic=1 declared=<clinit>,<init>,зарегистрировать
AUDIT GROUP ADDED net.donila.friend.entity.Атрибуты$Приёмник synthetic=0 declared=принять
AUDIT GROUP ADDED net.donila.friend.entity.ЗаказДобычиМеню synthetic=0 declared=<clinit>,<init>,consumeOrderRequest,method_7593,method_7595,method_7597,method_7601,register,target,блок,естьОбразец,заказать
AUDIT GROUP ADDED net.donila.friend.entity.ЗаказДобычиМеню$1 synthetic=0 declared=<init>,method_7680
AUDIT GROUP ADDED net.donila.friend.entity.ЗлыеВокругБори synthetic=6 declared=register
AUDIT GROUP CHANGED net.donila.friend.entity.ЗлыеВокругБори synthetic=0 declared=ближе,злых,игрокБлизко,куски,тик
AUDIT GROUP CHANGED net.donila.friend.entity.МешокБори synthetic=0 declared=method_27070,блоковВМешке,блоковВЯчейке,в,вес,главная,добратьБлоки,запасная,лучшееВ,места,прибрать,ранг,ступень
AUDIT GROUP ADDED net.donila.friend.entity.Появление synthetic=14 declared=forgetMissing,reconcileLoaded,recoveryStatus,reservedForOther,unlinkForeign,забыть,закрепить,назвать,найти,найтиПоХозяину,обновитьИмена,память,показыватьХозяина,послеСмерти,ужеЕсть
AUDIT GROUP CHANGED net.donila.friend.entity.Появление synthetic=0 declared=<init>,load,method_75,register,вошёл,загрузился,поздороваться,появиться
AUDIT GROUP CHANGED net.donila.friend.face.Clip synthetic=0 declared=band,cut,inside,onSegment,window
AUDIT GROUP CHANGED net.donila.friend.face.EyeWand synthetic=0 declared=method_7836,method_7847,method_7884
AUDIT GROUP CHANGED net.donila.friend.face.Eyes synthetic=0 declared=tick,бой,вестиВеки,вестиВыходки,вестиВыходку,вестиГолову,вестиПлавание,выходкаИдёт,выходкаНовая,глазаЗакрыты,дуется,злиться,наТого,наХодуНеДовернуть,наХодуНеДовернутьКакБыло,неРезчеРазгона,пределВверх,пределВниз,сонныеВеки,считатьСкорость,углыОтГлаз,ударили,устал,часы,числа
AUDIT GROUP CHANGED net.donila.friend.face.FacePanel synthetic=0 declared=lanAddresses,num,page,query,skinFile,skinPage,start,startsWith
AUDIT GROUP ADDED net.donila.friend.face.Peepers synthetic=2 declared=
AUDIT GROUP CHANGED net.donila.friend.face.Peepers synthetic=0 declared=register
AUDIT GROUP CHANGED net.donila.friend.face.Trick synthetic=0 declared=выбрать,дельта,лицо,прочитатьСвои,свой
AUDIT GROUP CHANGED net.donila.friend.food.Food synthetic=0 declared=best,eat,modest,smallest
AUDIT GROUP ADDED net.donila.friend.home.BedTransfer synthetic=0 declared=<init>,available,changePair,place,remove,replaceable
AUDIT GROUP ADDED net.donila.friend.home.BoryaBed synthetic=1 declared=поставить
AUDIT GROUP CHANGED net.donila.friend.home.BoryaBed synthetic=0 declared=load,вДоме,взял,влезет,выбрать,глядеть,изМешка,изРук,кроватиИгроков,кроватиТвои,ктоВней,местоРядом,нетНаМесте,положитьРядом,поставил,проверить
AUDIT GROUP ADDED net.donila.friend.home.BoryaBedSync synthetic=9 declared=register,visibleBeds
AUDIT GROUP CHANGED net.donila.friend.home.BoryaBedSync synthetic=0 declared=кровати,тик
AUDIT GROUP ADDED net.donila.friend.home.BoryaBedSync$Sent synthetic=0 declared=<init>,equals,hashCode,positions,toString,world
AUDIT GROUP CHANGED net.donila.friend.home.HomeEvents synthetic=0 declared=load,вОчередь,держалось,зона,место,новыеВещи,проверить,пунктВторой,пунктПервый,пунктТретий,своё,событие
AUDIT GROUP CHANGED net.donila.friend.home.HomeGuess synthetic=0 declared=вероятность,внутри,выйти,клетки,крыша,материалом,места,окружена,оценить,признаки,пройти,свод,словами,ступень
AUDIT GROUP CHANGED net.donila.friend.home.HomeMemory synthetic=0 declared=load,tick,ночи,предложить
AUDIT GROUP CHANGED net.donila.friend.home.HomeZones synthetic=0 declared=read,из
AUDIT GROUP CHANGED net.donila.friend.home.NightSkip synthetic=0 declared=можно
AUDIT GROUP ADDED net.donila.friend.home.Placed synthetic=0 declared=duringPlacement,placedBy,ставитНачал
AUDIT GROUP CHANGED net.donila.friend.home.Placed synthetic=0 declared=<clinit>,<init>,естьРядом,запомнить,рядом,сброс,свежие,сменился,ставитКончил,ставитНачал
AUDIT GROUP ADDED net.donila.friend.home.Placed$Placement synthetic=0 declared=<init>,equals,hashCode,player,tick,toString
AUDIT GROUP ADDED net.donila.friend.home.Placed$PlacementScope synthetic=0 declared=<init>,equals,hashCode,player,toString,world
AUDIT GROUP ADDED net.donila.friend.home.Presence synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.home.Presence synthetic=0 declared=load,побыть,последний,тик
AUDIT GROUP CHANGED net.donila.friend.home.Structures synthetic=0 declared=деревня,естьЧасть,метки,рассадник,уДеревни
AUDIT GROUP CHANGED net.donila.friend.home.Structures$Постройка synthetic=0 declared=метки
AUDIT GROUP CHANGED net.donila.friend.home.Zones synthetic=0 declared=зона,зоны,оболочка,постройки,разделены,слить
AUDIT GROUP ADDED net.donila.friend.item.BoryaEggItem synthetic=0 declared=<init>,method_7836
AUDIT GROUP ADDED net.donila.friend.item.Call synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.item.Call synthetic=0 declared=go,method_7836
AUDIT GROUP CHANGED net.donila.friend.item.Chisel synthetic=0 declared=method_7836,method_7884
AUDIT GROUP ADDED net.donila.friend.item.Exit synthetic=2 declared=go
AUDIT GROUP CHANGED net.donila.friend.item.Exit synthetic=0 declared=method_7836
AUDIT GROUP ADDED net.donila.friend.item.Frame synthetic=1 declared=clearAll,forget
AUDIT GROUP CHANGED net.donila.friend.item.Frame synthetic=0 declared=method_7836,method_7884,save,show
AUDIT GROUP ADDED net.donila.friend.item.Gauge synthetic=0 declared=clearAll,forget
AUDIT GROUP CHANGED net.donila.friend.item.Gauge synthetic=0 declared=method_7836,method_7884
AUDIT GROUP ADDED net.donila.friend.item.Marker synthetic=0 declared=clearAll,forget
AUDIT GROUP CHANGED net.donila.friend.item.Marker synthetic=0 declared=draw,method_7884,report
AUDIT GROUP CHANGED net.donila.friend.item.ModItems synthetic=1 declared=<clinit>,register
AUDIT GROUP ADDED net.donila.friend.item.ModItems$Wand synthetic=2 declared=clearAll,forget
AUDIT GROUP CHANGED net.donila.friend.item.ModItems$Wand synthetic=0 declared=clear,describe,draw,lastPair,method_7836,method_7884,plan,remember,replan,send,watchTools
AUDIT GROUP ADDED net.donila.friend.item.ModItems$Wand$Plan synthetic=0 declared=<init>,tool
AUDIT GROUP CHANGED net.donila.friend.item.ModItems$Wand$Plan synthetic=0 declared=equals,hashCode,toString
AUDIT GROUP ADDED net.donila.friend.item.Recorder synthetic=0 declared=<clinit>,clearAll,forget
AUDIT GROUP CHANGED net.donila.friend.item.Recorder synthetic=0 declared=method_7836,method_7884,toggle
AUDIT GROUP ADDED net.donila.friend.item.Stamp synthetic=0 declared=clearAll,forget
AUDIT GROUP CHANGED net.donila.friend.item.Stamp synthetic=0 declared=mark,method_7836,method_7884,put,worlds
AUDIT GROUP ADDED net.donila.friend.item.ToolSessions synthetic=4 declared=<init>,forget,register,reset
AUDIT GROUP CHANGED net.donila.friend.item.Чары synthetic=0 declared=уровень
AUDIT GROUP CHANGED net.donila.friend.meter.Meter synthetic=0 declared=add,level,perMinute,set,speed
AUDIT GROUP CHANGED net.donila.friend.meter.Meters synthetic=0 declared=load,tick
AUDIT GROUP CHANGED net.donila.friend.meter.Tiredness synthetic=0 declared=load,tick
AUDIT GROUP ADDED net.donila.friend.mind.Settings synthetic=0 declared=removeLegacyFields
AUDIT GROUP CHANGED net.donila.friend.mind.Settings synthetic=0 declared=<init>,get,load,save
AUDIT GROUP ADDED net.donila.friend.mixin.BlockItemPlacing synthetic=1 declared=mcfriend$placementScope
AUDIT GROUP CHANGED net.donila.friend.mixin.ChunkBlockChange synthetic=0 declared=mcfriend$сменился
AUDIT GROUP ADDED net.donila.friend.mixin.ItemAgeAccess synthetic=0 declared=mcfriend$pickupRecipient
AUDIT GROUP CHANGED net.donila.friend.mixin.MobHearsBorya synthetic=0 declared=mcfriend$замечатьБорю,mcfriend$кого,mcfriend$слушать
AUDIT GROUP CHANGED net.donila.friend.mixin.MobTargetsBorya synthetic=0 declared=mcfriend$иБорю
AUDIT GROUP CHANGED net.donila.friend.mixin.TargetGoalSwitch synthetic=0 declared=mcfriend$кБлижнему
AUDIT GROUP CHANGED net.donila.friend.move.Breaking synthetic=0 declared=perHardness
AUDIT GROUP CHANGED net.donila.friend.move.Danger synthetic=0 declared=<init>,ближе
AUDIT GROUP CHANGED net.donila.friend.move.Escape synthetic=0 declared=find,route
AUDIT GROUP ADDED net.donila.friend.move.Flood synthetic=0 declared=holds,moves,spread
AUDIT GROUP CHANGED net.donila.friend.move.Flood synthetic=0 declared=around
AUDIT GROUP ADDED net.donila.friend.move.Heat synthetic=1 declared=section
AUDIT GROUP CHANGED net.donila.friend.move.Heat synthetic=0 declared=at,buried,field,of,sources,spread
AUDIT GROUP ADDED net.donila.friend.move.Heat$Sections synthetic=0 declared=at
AUDIT GROUP ADDED net.donila.friend.move.LoadedView synthetic=0 declared=<clinit>,<init>,chunk,known,method_31605,method_31607,method_8316,method_8320,method_8321,wrap
AUDIT GROUP ADDED net.donila.friend.move.MovementOwnership synthetic=0 declared=<init>,mayChange,mayRequest,mayRetarget,sameRevision
AUDIT GROUP CHANGED net.donila.friend.move.Moves synthetic=0 declared=canLayWith,carved,clearedExits,clearing,climb,column,depth,descend,diagonals,door,dry,dryShaft,dug,fallTicks,fallen,flight,intruders,ladder,land,landing,lavaBelow,laying,leanOn,letGo,onward,openAllAround,parkour,risky,rungBlocked,rungClearing,shaftWalls,stair,stepOut,straight,sweep,swept,swim,swimCost,twins,высоко,подСтруёйБезРаботы,простор
AUDIT GROUP ADDED net.donila.friend.move.NavigationCorridor synthetic=0 declared=<init>,plan
AUDIT GROUP ADDED net.donila.friend.move.NavigationCorridor$Cell synthetic=0 declared=<init>,equals,hashCode,toString,x,z
AUDIT GROUP ADDED net.donila.friend.move.NavigationProfile synthetic=1 declared=<clinit>,<init>,captureBudgetNanos,captureColumns,parse,valueOf,values,workers
AUDIT GROUP CHANGED net.donila.friend.move.Route synthetic=0 declared=<init>,positions,splice
AUDIT GROUP ADDED net.donila.friend.move.RouteProgress synthetic=0 declared=<init>,distanceSq,observe,reset,routeAdvanced,shouldRecover,shouldRetry,updateTarget
AUDIT GROUP CHANGED net.donila.friend.move.Router synthetic=0 declared=build
AUDIT GROUP CHANGED net.donila.friend.move.Router$Search synthetic=0 declared=<init>,aimAt,aiming,deepGap,open,relax,route,run,thinkUpTo,поверху
AUDIT GROUP ADDED net.donila.friend.move.Snapshot synthetic=0 declared=available,column,index,matches,section
AUDIT GROUP CHANGED net.donila.friend.move.Snapshot synthetic=0 declared=<init>,around,method_8320,size,top
AUDIT GROUP ADDED net.donila.friend.move.Snapshot$Builder synthetic=1 declared=<init>,captureOne,done,finish
AUDIT GROUP ADDED net.donila.friend.move.Snapshot$Column synthetic=0 declared=<init>,equals,hashCode,sections,toString,tops
AUDIT GROUP ADDED net.donila.friend.move.Surface synthetic=5 declared=capture,fromMap,loaded,register
AUDIT GROUP CHANGED net.donila.friend.move.Surface synthetic=0 declared=farLater,find,near,open,небоРядом
AUDIT GROUP ADDED net.donila.friend.move.Surface$1 synthetic=0 declared=<init>,method_31605,method_31607
AUDIT GROUP ADDED net.donila.friend.move.Surface$MapInput synthetic=0 declared=<init>,east,equals,generator,hashCode,height,inside,noise,north,sea,south,toString,west
AUDIT GROUP ADDED net.donila.friend.move.Surface$MapSearch synthetic=0 declared=<init>,run
AUDIT GROUP CHANGED net.donila.friend.move.Terrain synthetic=0 declared=clearBand,edgeHeight,enters,footing,hanging,mechNear,mechPos,narrow,pocket,tntBelow,touches,uneven
AUDIT GROUP CHANGED net.donila.friend.move.Terrain$1 synthetic=0 declared=<clinit>
AUDIT GROUP ADDED net.donila.friend.move.Thinker synthetic=1 declared=<init>,captureTick,defer,deferred,fresh,register,startServer,stopServer,waitingMillis
AUDIT GROUP CHANGED net.donila.friend.move.Thinker synthetic=0 declared=<clinit>,answer,chew,drop,start
AUDIT GROUP CHANGED net.donila.friend.move.Tools synthetic=0 declared=add,best,of
AUDIT GROUP CHANGED net.donila.friend.move.Стройка synthetic=0 declared=<init>
AUDIT GROUP ADDED net.donila.friend.net.BoryaAccess synthetic=0 declared=<init>,authorized,canModify,near,owns
AUDIT GROUP ADDED net.donila.friend.net.RequestGuard synthetic=1 declared=<clinit>,<init>,allow,connected,elapsed,forget
AUDIT GROUP ADDED net.donila.friend.net.RequestGuard$Action synthetic=1 declared=<clinit>,<init>,valueOf,values
AUDIT GROUP ADDED net.donila.friend.net.ЗаказДобычиПакет synthetic=0 declared=<clinit>,<init>,equals,hashCode,method_56479,read,syncId,toString,write,блок,надо,отмена,принять
AUDIT GROUP CHANGED net.donila.friend.nodes.ChestWords synthetic=0 declared=where
AUDIT GROUP CHANGED net.donila.friend.nodes.ChestWords$Put synthetic=0 declared=tick
AUDIT GROUP CHANGED net.donila.friend.nodes.ChestWords$Walk synthetic=0 declared=go
AUDIT GROUP CHANGED net.donila.friend.nodes.Rules synthetic=0 declared=poisons
AUDIT GROUP CHANGED net.donila.friend.nodes.Run synthetic=0 declared=bind
AUDIT GROUP CHANGED net.donila.friend.nodes.Tree$Builder synthetic=0 declared=build
AUDIT GROUP ADDED net.donila.friend.nodes.TreeTask synthetic=0 declared=pushCall
AUDIT GROUP CHANGED net.donila.friend.nodes.TreeTask synthetic=0 declared=doing,end,entry,walk
AUDIT GROUP CHANGED net.donila.friend.nodes.Words synthetic=2 declared=alike,giveTo,pickOut,sameCount,strip
AUDIT GROUP CHANGED net.donila.friend.nodes.Words$PlayerWalk synthetic=0 declared=aim
AUDIT GROUP CHANGED net.donila.friend.nodes.built.Belts synthetic=0 declared=of
AUDIT GROUP CHANGED net.donila.friend.note.Notes synthetic=0 declared=load,save,tidy
AUDIT GROUP ADDED net.donila.friend.okno.ДелоСтрокой synthetic=5 declared=
AUDIT GROUP CHANGED net.donila.friend.okno.ДелоСтрокой synthetic=0 declared=<clinit>,вЛевой,вещь,делает,из
AUDIT GROUP CHANGED net.donila.friend.okno.КуклаБори synthetic=0 declared=принять
AUDIT GROUP ADDED net.donila.friend.okno.МирВокругБори synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.okno.МирВокругБори synthetic=0 declared=долить,залить,свет,что
AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБори synthetic=0 declared=<clinit>,method_7597
AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБори$Броня synthetic=0 declared=method_5437,method_5442,method_5447
AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБориМир synthetic=0 declared=прочитать
AUDIT GROUP ADDED net.donila.friend.okno.ОкноБориСервер synthetic=5 declared=
AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБориСервер synthetic=0 declared=register,вРуках,открыть,послатьМир,тик,чей
AUDIT GROUP ADDED net.donila.friend.okno.ОкноБориСущества synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБориСущества synthetic=0 declared=из,прочитать,снять,снятьЖивое
AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБориФигура synthetic=0 declared=из,прочитать
AUDIT GROUP CHANGED net.donila.friend.okno.ЧастицыОкну synthetic=0 declared=смотрит,событие,частицы
AUDIT GROUP CHANGED net.donila.friend.perception.Ears synthetic=0 declared=взрывы,взять,есть,найти,небо,рванёт,слушаем
AUDIT GROUP CHANGED net.donila.friend.perception.Eyes synthetic=0 declared=exposedFace,inspect,look
AUDIT GROUP CHANGED net.donila.friend.perception.Weather synthetic=0 declared=ближний,крыша
AUDIT GROUP CHANGED net.donila.friend.place.Book synthetic=0 declared=load,nearest,nearestOwn,tidy
AUDIT GROUP ADDED net.donila.friend.place.Watch synthetic=3 declared=
AUDIT GROUP CHANGED net.donila.friend.place.Watch synthetic=1 declared=box,look,register,watch
AUDIT GROUP ADDED net.donila.friend.place.Watch$Pending synthetic=0 declared=<init>,who
AUDIT GROUP CHANGED net.donila.friend.place.Watch$Pending synthetic=0 declared=equals,hashCode,toString
AUDIT GROUP CHANGED net.donila.friend.place.ЦелитсяВБорю synthetic=1 declared=
AUDIT GROUP ADDED net.donila.friend.skills.BoryaProgress synthetic=0 declared=взять,доступен
AUDIT GROUP CHANGED net.donila.friend.skills.BoryaProgress synthetic=0 declared=<clinit>,взять,естьЧтоВзять,тик
AUDIT GROUP ADDED net.donila.friend.skills.BoryaSkills synthetic=0 declared=<init>,есть
AUDIT GROUP ADDED net.donila.friend.skills.BranchPerks synthetic=0 declared=<init>,есть
AUDIT GROUP ADDED net.donila.friend.skills.BranchPoints synthetic=1 declared=<clinit>,<init>,взять,доступен,заработано,заработать,название,оповестить,очки,своя
AUDIT GROUP CHANGED net.donila.friend.skills.MineProgress synthetic=0 declared=перваяСказана,плюсРуда,скоро,удача
AUDIT GROUP CHANGED net.donila.friend.skills.OpenSkills synthetic=0 declared=закрытьВетку,инструменты,открыть,переключить
AUDIT GROUP ADDED net.donila.friend.skills.ProfileContext synthetic=0 declared=<init>,clear,current,pop,push,select,state
AUDIT GROUP ADDED net.donila.friend.skills.ProfileContext$State synthetic=0 declared=<init>
AUDIT GROUP ADDED net.donila.friend.skills.SkillTiers synthetic=0 declared=сохранить,сохранённая
AUDIT GROUP CHANGED net.donila.friend.skills.SkillTiers synthetic=0 declared=<clinit>,есть,повысить,показано,показать,поставить,ступень
AUDIT GROUP ADDED net.donila.friend.skills.WorldSkills synthetic=7 declared=все,держать,назад,под,профиль,прочитать,скопироватьВ,стартовые,статьПустым,тело,чей
AUDIT GROUP CHANGED net.donila.friend.skills.WorldSkills synthetic=1 declared=<clinit>,<init>,get,load,method_75,изменено,новая,открыт,строки,числа
AUDIT GROUP ADDED net.donila.friend.talk.Bubble synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.talk.Bubble synthetic=0 declared=tick,лицоКуска,моя,начать,оборвать,сказать,стихнуть,числа
AUDIT GROUP ADDED net.donila.friend.talk.Bubble$Ждёт synthetic=0 declared=<init>,когда
AUDIT GROUP CHANGED net.donila.friend.talk.Bubble$Ждёт synthetic=0 declared=equals,hashCode,toString
AUDIT GROUP ADDED net.donila.friend.talk.Lines synthetic=0 declared=прочитатьИз
AUDIT GROUP CHANGED net.donila.friend.talk.Lines synthetic=0 declared=<clinit>,load,все,выполнено,группа,летает,обстановка,подарки,про,прочитать,разобрать,реплика,ручной,сМетками,сМеткой,сидит,собрать,тексты,цветы
AUDIT GROUP CHANGED net.donila.friend.talk.Lines$Фраза synthetic=0 declared=безИспуга,подставить,текст,тон
AUDIT GROUP CHANGED net.donila.friend.talk.Met synthetic=0 declared=load
AUDIT GROUP CHANGED net.donila.friend.talk.Said synthetic=0 declared=load
AUDIT GROUP CHANGED net.donila.friend.talk.Sounds synthetic=0 declared=<clinit>,register,завести
AUDIT GROUP ADDED net.donila.friend.talk.Talk synthetic=0 declared=answerNewest,available,clear
AUDIT GROUP CHANGED net.donila.friend.talk.Talk synthetic=1 declared=answer,begin,buttons,finish,gift,hold,settle,tick
AUDIT GROUP ADDED net.donila.friend.talk.Talk$Line synthetic=0 declared=<init>
AUDIT GROUP CHANGED net.donila.friend.talk.TalkAction synthetic=0 declared=aim,fetch,mine,start,thrown
AUDIT GROUP ADDED net.donila.friend.talk.TalkCommand synthetic=5 declared=новейший
AUDIT GROUP CHANGED net.donila.friend.talk.TalkCommand synthetic=0 declared=register,test
AUDIT GROUP CHANGED net.donila.friend.talk.TalkPanel synthetic=0 declared=alive,lan,query,say,start,stop,take,молчание,страница
AUDIT GROUP ADDED net.donila.friend.talk.Язык synthetic=0 declared=<clinit>,<init>,английский,код,словарь,т,установить
AUDIT GROUP ADDED net.donila.friend.talk.Язык$1 synthetic=0 declared=<init>
AUDIT GROUP CHANGED net.donila.friend.task.Afar synthetic=0 declared=begin,tick,кого
AUDIT GROUP ADDED net.donila.friend.task.AnimalPairFeeding synthetic=0 declared=<init>,compatible,eligible,feed,find
AUDIT GROUP ADDED net.donila.friend.task.AnimalPairFeeding$Pair synthetic=0 declared=<init>,equals,first,firstSlot,hashCode,second,secondSlot,toString
AUDIT GROUP CHANGED net.donila.friend.task.Ashore synthetic=0 declared=begin,tick
AUDIT GROUP CHANGED net.donila.friend.task.BedCarry synthetic=0 declared=begin,tick,дошёл,идти,поставить
AUDIT GROUP CHANGED net.donila.friend.task.BedShelter synthetic=0 declared=tick,вСтолбе,годится,кольца,место,наКольце,уДвери,уНеудачи
AUDIT GROUP ADDED net.donila.friend.task.BehaviorMining synthetic=0 declared=<init>,breakExpected,breakOre,canChange,placeFromBag
AUDIT GROUP ADDED net.donila.friend.task.BehaviorMining$OreResult synthetic=1 declared=<clinit>,<init>,valueOf,values
AUDIT GROUP ADDED net.donila.friend.task.BehaviorTicks synthetic=0 declared=<init>,advance,run
AUDIT GROUP ADDED net.donila.friend.task.BehaviorTicks$Stage synthetic=1 declared=<clinit>,<init>,valueOf,values
AUDIT GROUP ADDED net.donila.friend.task.Boom synthetic=4 declared=
AUDIT GROUP CHANGED net.donila.friend.task.Boom synthetic=0 declared=begin,tick,бах,вздрогнуть,видит,горит,грохнуло,ещёГрохнуло,игрок,кКровати,кровать,лицоПоКуску,найтиУкрытие,нашФитиль,обстановка,опасноРядом,отпрыгнуть,прочь,прятаться,смотритНаВзрыв,уРеки,увидел,фитиль
AUDIT GROUP CHANGED net.donila.friend.task.Breach synthetic=0 declared=изнутри,итог,найти,улица
AUDIT GROUP ADDED net.donila.friend.task.Bunker synthetic=1 declared=requiredCells,готов
AUDIT GROUP CHANGED net.donila.friend.task.Bunker synthetic=0 declared=<init>,оттолкнуть,расчёт,строить,учесть,чтоЛомать
AUDIT GROUP ADDED net.donila.friend.task.Burrow synthetic=0 declared=cancelDigging,cancelMovement,cleanup,clearDig,открыть
AUDIT GROUP CHANGED net.donila.friend.task.Burrow synthetic=0 declared=tick,блоков,вДом,вСтену,вниз,выкопать,выпадет,дошёл,закрывает,заходит,идёт,копает,копаетДом,лицомКВыходу,лучшийДля,местаДома,никого,поставить,серединаДома,сухо,твёрдое
AUDIT GROUP ADDED net.donila.friend.task.Burrow$ExitResult synthetic=1 declared=<clinit>,<init>,valueOf,values
AUDIT GROUP ADDED net.donila.friend.task.Burrow$Ход synthetic=0 declared=inWorld
AUDIT GROUP ADDED net.donila.friend.task.CombatMemory synthetic=3 declared=<init>,companionHit,creeper,damage,death,entry,expectedExplosion,expire,forget,playerHit
AUDIT GROUP ADDED net.donila.friend.task.CombatMemory$Credit synthetic=0 declared=<init>,companion,equals,hashCode,owner,toString
AUDIT GROUP ADDED net.donila.friend.task.CombatMemory$Entry synthetic=0 declared=<init>
AUDIT GROUP ADDED net.donila.friend.task.ContainerVisit synthetic=0 declared=<init>,close,intact,inventory,open,same
AUDIT GROUP ADDED net.donila.friend.task.Enemies synthetic=8 declared=
AUDIT GROUP CHANGED net.donila.friend.task.Enemies synthetic=3 declared=tick,ближеДругой,ближний,вДоме,выбратьКогоСтеречь,забыть,замеритьХод,заметил,злой,злойРядом,злыеУ,знаетКого,наТебя,нацелился,неспокойный,новый,подходит,почемуНеСтережёт,присмотр,про,рядом,слышноНевидных,слышуНевидного,стеречьГлазами,стрелок,уНоры,услышан,шипит
AUDIT GROUP ADDED net.donila.friend.task.Faint synthetic=1 declared=stopFleeTrip
AUDIT GROUP CHANGED net.donila.friend.task.Faint synthetic=0 declared=<init>,begin,end,tick,лежит,прочь,прятаться,убегать,угроза,упасть
AUDIT GROUP CHANGED net.donila.friend.task.Fear synthetic=0 declared=claims,tick,испугаться,куда,назадВПрыжке,страшный,телом,шагНазад
AUDIT GROUP ADDED net.donila.friend.task.Fight synthetic=12 declared=combatPlayer,confirmRangedHit,fighting,memory,ownerDamage,record,порывВетра
AUDIT GROUP CHANGED net.donila.friend.task.Fight synthetic=0 declared=<clinit>,<init>,begin,claims,register,tick,боком,бросил,бьёт,вТолпе,вЯме,вражда,выстрел,держатьСпереди,ждалВзрыва,забыть,злыхНет,кого,летит,луком,мимо,наЛинии,наНегоВПути,опыт,отТолпы,отскочить,победил,подойти,помочь,прыгнуть,размах,ударить,уклоняется
AUDIT GROUP ADDED net.donila.friend.task.Foe synthetic=4 declared=abandonBlockedExit
AUDIT GROUP CHANGED net.donila.friend.task.Foe synthetic=0 declared=<init>,begin,end,tick,бежать,бежатьЕсли,бежитКТебе,вКомнате,вНоре,вУкрытии,выбрать,вызыватель,выкапывается,вылезКТебе,выходит,грохнуло,домСтоит,досмотрел,дыра,заСпиной,загнан,закрытьЕсли,замеритьТебя,заметилМетки,зарылся,зарыться,злойСзади,злойУСтолба,игрок,кДвери,кТебе,комнатаГде,комнатыРядом,кудаДома,лежит,можноВДраку,наСтолб,наСтолбе,неМимо,небо,обход,опасноДома,освежитьДом,отКрипера,отдатьМобов,откопали,отходитОтВызывателя,послать,послеУдараДома,пробита,провожаешь,прочь,прочьОт,проёмК,проёмы,прячется,прячетсяЗа,пятится,пятиться,рядомСТобой,сброс,своюДверь,сидитДома,сказатьКакДоехал,слезает,смотритНаЗлого,стрелаНаБегу,строитКоробку,тыУ,уКомнаты,уТебя,убегает,ударНеСбивает,укрытие,щитОтКрипера
AUDIT GROUP CHANGED net.donila.friend.task.Foe$Поиск synthetic=0 declared=<init>
AUDIT GROUP ADDED net.donila.friend.task.Follow synthetic=0 declared=validPlayer
AUDIT GROUP CHANGED net.donila.friend.task.Follow synthetic=0 declared=aimAt,claims,done,look,mine,tick,водаНадТобой,вперёдВТоннеле,глазаВТоннеле,наХоду,рядом,самСтоит,сверитьДорогу,стоитСТобой,столбКТебе
AUDIT GROUP ADDED net.donila.friend.task.FollowMovement synthetic=0 declared=<init>,followTask,mayRecover,target
AUDIT GROUP CHANGED net.donila.friend.task.Gaze synthetic=0 declared=at,вбокДо,отпустить
AUDIT GROUP CHANGED net.donila.friend.task.Grumble synthetic=0 declared=tick
AUDIT GROUP CHANGED net.donila.friend.task.Hide synthetic=0 declared=begin,tick,сТобойПрячется,сухо,сухоУТебя
AUDIT GROUP CHANGED net.donila.friend.task.HomeIdle synthetic=0 declared=begin,tick,знаетЗлых
AUDIT GROUP CHANGED net.donila.friend.task.Idle synthetic=0 declared=shuffle,tick
AUDIT GROUP ADDED net.donila.friend.task.LongFollowNavigation synthetic=0 declared=<init>,ownsWalk,release,tick
AUDIT GROUP ADDED net.donila.friend.task.MineThreatMemory synthetic=0 declared=<init>,bind,cached,clear,invalidateReachability,passages,remember
AUDIT GROUP ADDED net.donila.friend.task.MineThreatMemory$Reach synthetic=0 declared=<init>,age,equals,from,hashCode,reachable,target,toString
AUDIT GROUP ADDED net.donila.friend.task.MineThreatMemory$Retreat synthetic=0 declared=<init>
AUDIT GROUP ADDED net.donila.friend.task.NothingToDo synthetic=0 declared=walkTo
AUDIT GROUP CHANGED net.donila.friend.task.NothingToDo synthetic=0 declared=afterRest,arrive,notice,player,quit,reached,tick,visit,wanderSpot,ближайшийЗверь,гдеВстать,догнать,думать,зверьПоглазеть,зверьРядом,кПриметному,кудаСмотришь,лицоПоКуску,поПросьбе,поворачивается,поглядывать,пойти,слушает,стоятьУ,тудаЖе
AUDIT GROUP ADDED net.donila.friend.task.PendingReturns synthetic=2 declared=<init>,accept,contains,deliver,dropOnDeath,hasRoom,load,release,reserve,save,send,snapshot,storeProduced,tick
AUDIT GROUP ADDED net.donila.friend.task.PendingReturns$Entry synthetic=0 declared=<init>,recipient,stack
AUDIT GROUP CHANGED net.donila.friend.task.Pickup synthetic=0 declared=<init>,begin,claims,done,end,tick
AUDIT GROUP ADDED net.donila.friend.task.Pillar synthetic=0 declared=abandon,abandoned,recordPlaced
AUDIT GROUP CHANGED net.donila.friend.task.Pillar synthetic=1 declared=<init>,вверх,под,прыжок,разобрать,строить,ступенька
AUDIT GROUP CHANGED net.donila.friend.task.RainTalk synthetic=0 declared=tick,бросить,добежал,есть,занятКроватью,лицоПоКуску,негде,снег,сценка,улица
AUDIT GROUP CHANGED net.donila.friend.task.Shelter synthetic=0 declared=tick,вДоме,вСтолбе,вглубь,выход,кольца,наКольце,печка,печкаДома,подЛиствой,следующий,сухихВокруг,сухоТут,уНеудачи,шагнуть
AUDIT GROUP ADDED net.donila.friend.task.ShelterMemory synthetic=0 declared=<init>,blockedExit,clear,dimension,exitBlocked,forget,load,matches,mayOpen,positions,record,resetExitAttempt,retryExit,save
AUDIT GROUP CHANGED net.donila.friend.task.Sights synthetic=0 declared=around,scan,видитЧасть,видитЧастьСпереди,видноВКлетке,видноЧасть,приметное,точки
AUDIT GROUP ADDED net.donila.friend.task.Sleep synthetic=7 declared=rank
AUDIT GROUP CHANGED net.donila.friend.task.Sleep synthetic=0 declared=begin,claims,doing,end,tick,близко,вместо,ворчать,ворчитСтоя,гнать,естьГдеЛечь,ждётРядом,занявший,кому,кудаЛечь,лечь,ломать,любаяРядом,мирГроза,монстрУКровати,неДошёл,парная,пожелать,пораСпать,разбудить,свободна,сказатьЖителю,спитДолго,тыЛёг,тыЛёгРядом,тыУшёл,уступилИдти,уступить
AUDIT GROUP CHANGED net.donila.friend.task.Spots synthetic=0 declared=aside,ground,near,wander
AUDIT GROUP CHANGED net.donila.friend.task.Survey synthetic=0 declared=вдаль,наПриметное,наугад,новаяСторона,отСтены,подНоги,приметное,сзади
AUDIT GROUP ADDED net.donila.friend.task.Task synthetic=0 declared=rank
AUDIT GROUP ADDED net.donila.friend.task.TaskBackoff synthetic=0 declared=<init>,advance,available,failed
AUDIT GROUP ADDED net.donila.friend.task.TaskOrder synthetic=0 declared=<init>,completed,refresh
AUDIT GROUP ADDED net.donila.friend.task.TaskRegistry synthetic=0 declared=<init>,all
AUDIT GROUP ADDED net.donila.friend.task.Tasks synthetic=5 declared=checkCompletion,ending,execute,failed,find,finish,movementRequester,observeNeeds,recordFailure,select
AUDIT GROUP CHANGED net.donila.friend.task.Tasks synthetic=0 declared=<init>,drop,forBorya,now,tick,ведётВТоннеле,прервать,стоитЗаТобой
AUDIT GROUP ADDED net.donila.friend.task.Teleport synthetic=5 declared=memory
AUDIT GROUP CHANGED net.donila.friend.task.Teleport synthetic=0 declared=<clinit>,tick,безопасно,ближний,вМир,выбраться,домой,заСпину,кТебе,кТебеНетДороги,куда,наБегуМожно,наверх,окноОткрыто,отказ,перенести,поближе,тыБежишь,цена,ценаВнизу
AUDIT GROUP ADDED net.donila.friend.task.TeleportMemory synthetic=0 declared=<init>,forContext
AUDIT GROUP ADDED net.donila.friend.task.TeleportMemory$Sample synthetic=0 declared=<init>,equals,hashCode,player,position,tick,toString
AUDIT GROUP ADDED net.donila.friend.task.Tell synthetic=0 declared=validPlayer
AUDIT GROUP CHANGED net.donila.friend.task.Tell synthetic=0 declared=aimAt,begin,done,end,look,tick,блоки,видна,видный,гдеВстать,дошёл,какиеВещи,комнату,осмотреться,постройку,середина,уПостройки
AUDIT GROUP ADDED net.donila.friend.task.Threat synthetic=1 declared=companionPlayer,present,validTarget
AUDIT GROUP CHANGED net.donila.friend.task.Threat synthetic=0 declared=наНас,угроза,цель
AUDIT GROUP CHANGED net.donila.friend.task.TiredTalk synthetic=0 declared=tick
AUDIT GROUP CHANGED net.donila.friend.task.Watched synthetic=0 declared=tick,смотритНа
AUDIT GROUP CHANGED net.donila.friend.task.Water synthetic=0 declared=tick,вода,вылез,капать,капля,лицоПоКуску,мокнуть,наБерегу,плюхнулся
AUDIT GROUP ADDED net.donila.friend.task.Wood synthetic=11 declared=
AUDIT GROUP CHANGED net.donila.friend.task.Wood synthetic=0 declared=begin,claims,end,tick,бросьКубик,бросьТебе,брёвенВСундуке,вСундук,вернутьНеУмею,вернутьСвои,взятьТопор,влезетЧтоНесёт,выбрать,вышеЕсть,гдеСтоять,гдеСухо,деревоКончилось,достать,естьКрыша,естьМесто,игрок,идти,изПамяти,изСундука,искать,крафт,лесПоКарте,местоДляСтолба,можноСтоять,мостик,наПути,назадПоМосту,начатьПрыжок,неДерево,нетДеревьев,отдастСейчас,отдать,подобранное,подойти,подойтиРаз,помочьПоКнопке,послать,поставить,прыжок,пусто,разобратьСЗемли,рядомСНизом,своиВМешке,себе,сказатьПроДерево,сколькоНеБрёвен,следующееБревно,слез,спуск,срубил,сундукВДоме,твоёСтоит,удар,чемСтавить
AUDIT GROUP ADDED net.donila.friend.task.WorkBlockMemory synthetic=1 declared=<init>,clear,forget,load,matches,record,save
AUDIT GROUP CHANGED net.donila.friend.task.Блоки synthetic=0 declared=begin,claims,done,tick,вЯщик,видно,копаетРядомСТобой,копаетТут,копать,место,местоЕсть,подойти,положить,сундукДома,тыУшёл,уСундука,чтоДома
AUDIT GROUP ADDED net.donila.friend.task.Броски synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.task.Броски synthetic=0 declared=ближнийПодарок,глядеть,мусорРядом,просьба,тик,угол,этоТебе
AUDIT GROUP CHANGED net.donila.friend.task.Вернуть synthetic=0 declared=<init>,begin,done,end,tick,кинуть,сказать,убратьИзРуки
AUDIT GROUP CHANGED net.donila.friend.task.Вылазка synthetic=0 declared=дальше,рядомСШахтой
AUDIT GROUP ADDED net.donila.friend.task.Голод synthetic=4 declared=snackMatches
AUDIT GROUP CHANGED net.donila.friend.task.Голод synthetic=0 declared=tick,дали,кусочекЖдёт
AUDIT GROUP ADDED net.donila.friend.task.Готовит synthetic=0 declared=<clinit>,<init>,begin,claims,doing,done,end,name,rank,tick,естьСырое,забрать,подошёл,положить,собрать,сырое,сырьяБольше
AUDIT GROUP ADDED net.donila.friend.task.Готовит$Шаг synthetic=1 declared=<clinit>,<init>,valueOf,values
AUDIT GROUP CHANGED net.donila.friend.task.ГрустьОКирке synthetic=0 declared=begin,claims,tick
AUDIT GROUP CHANGED net.donila.friend.task.ДелаетВещи synthetic=0 declared=begin,claims,end,tick,верни,верстак,взятьДерево,взятьЖелезо,взятьКамень,взятьУголь,делаетРядомСТобой,железо,железоПотом,железоСрочно,наУлице,очередь,подойти,показ,положитьДерево,решить,тыУшёл,уСебя,уСундука,щелчок
AUDIT GROUP CHANGED net.donila.friend.task.ДеревянныеВещи synthetic=0 declared=вДоски,вПалки,вСундуках,верстакРядом,влезет,вынуть,вынутьКамень,гдеВстать,готоваяВ,досокНа,досокНаНабор,ждутКамня,забратьВерстак,камняВСундуках,можноПоставить,мои,наДерево,нужныВсегда,поставитьВерстак,сделаетИз,сделать,сделатьВерстак,сундукКуда,сундукС,сундукиДома,тыРядом
AUDIT GROUP CHANGED net.donila.friend.task.ДеревянныеВещи$Вещь synthetic=0 declared=из
AUDIT GROUP CHANGED net.donila.friend.task.ДержитРыбу synthetic=0 declared=end,tick,смотреть,тыПошёл
AUDIT GROUP CHANGED net.donila.friend.task.ДержитЦенное synthetic=0 declared=<init>,begin,end
AUDIT GROUP CHANGED net.donila.friend.task.ДоСундука synthetic=0 declared=закрыть,начать,тик
AUDIT GROUP ADDED net.donila.friend.task.Добывает synthetic=9 declared=находка
AUDIT GROUP CHANGED net.donila.friend.task.Добывает synthetic=0 declared=<clinit>,begin,claims,doing,done,end,name,tick,бить,вес,зажечь,кЦели,показать,показывает,стоя,убратьПоказ
AUDIT GROUP CHANGED net.donila.friend.task.Добывает$1 synthetic=0 declared=<clinit>
AUDIT GROUP ADDED net.donila.friend.task.ДобычаПоЗаказу synthetic=2 declared=<init>,begin,claims,done,end,name,rank,tick,блок,владелец,искать,начатьПоиск,отдатьДобытое,сброситьУдар,убратьЦель
AUDIT GROUP ADDED net.donila.friend.task.Дозор synthetic=1 declared=<init>,begin,claims,done,end,name,rank,tick
AUDIT GROUP CHANGED net.donila.friend.task.ДолгийБег synthetic=0 declared=tick,вместе
AUDIT GROUP CHANGED net.donila.friend.task.ДомЖителя synthetic=0 declared=найти
AUDIT GROUP CHANGED net.donila.friend.task.ДомойПешком synthetic=0 declared=пойти
AUDIT GROUP CHANGED net.donila.friend.task.Дорога synthetic=0 declared=обойти
AUDIT GROUP ADDED net.donila.friend.task.ДругойМир synthetic=3 declared=applyPending,mayTransition,перейти
AUDIT GROUP CHANGED net.donila.friend.task.ДругойМир synthetic=1 declared=<init>,load,save,tick,держим,дорогаДомой,отпустить,подключить,радоватьсяПобеде,тыПерешёл
AUDIT GROUP CHANGED net.donila.friend.task.ЖелезныеВещи synthetic=0 declared=вСундуках,нужен,оставитьСебе,посчитать,сделать,цель
AUDIT GROUP ADDED net.donila.friend.task.Животноводство synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,дальность,рядом,уровень
AUDIT GROUP ADDED net.donila.friend.task.ЗаСаженцами synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.task.ЗаСаженцами synthetic=0 declared=begin,claims,done,end,tick
AUDIT GROUP ADDED net.donila.friend.task.ЗаказДобычи synthetic=0 declared=<init>,load,save,активен,блок,добыл,добыто,надо,начать,сбросить,хозяин
AUDIT GROUP ADDED net.donila.friend.task.Замурован synthetic=0 declared=loadDeparture,saveDeparture,validDeparture
AUDIT GROUP CHANGED net.donila.friend.task.Замурован synthetic=0 declared=<init>,begin,claims,done,end,tick,вПроходе,ворчать,выходит,держать,держу,закладЗаметил,закрывший,закрылСверху,злойРядом,конецИстории,крыша,кто,лаваУ,ломает,можноВыкопать,наверху,началоИстории,обойти,поближе,простил,следующий,снова,стены,уйти,укрытие,уходит,уходить
AUDIT GROUP CHANGED net.donila.friend.task.ЗапасБлоков synthetic=0 declared=всего,заДверью,место,найтиМесто,обход,отКраяДома,подарок,прочитать,снаружиВстать,считатьРядом,считатьТут,тик,ямаУВхода
AUDIT GROUP CHANGED net.donila.friend.task.ЗапасБлоков$Яма synthetic=0 declared=годных,можноКопать,следующая,снять,уНог
AUDIT GROUP CHANGED net.donila.friend.task.ЗапасДерева synthetic=0 declared=просит,считатьДелатьРядом,считатьКамняРядом,тик
AUDIT GROUP CHANGED net.donila.friend.task.ЗапасЖелеза synthetic=0 declared=каменьНаПечку,наказать,подобрал,подобратьСЗемли,следить,снять,тик
AUDIT GROUP ADDED net.donila.friend.task.Земледелие synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,дальность,культура,найти,посадить,семена,уровень
AUDIT GROUP ADDED net.donila.friend.task.ЗлойВШахте synthetic=2 declared=ходыЕсть
AUDIT GROUP CHANGED net.donila.friend.task.ЗлойВШахте synthetic=0 declared=блоков,вСчёт,дойдёт,заСтеной,заложить,злойУ,злыхРядом,искать,кудаБежать,лаз,многоЗлых,наБегу,неДобежал,открыта,отстали,пешком,свои,сечение,стена,ходЗлых
AUDIT GROUP CHANGED net.donila.friend.task.ИграетСКристаллами synthetic=0 declared=begin,tick,дальше,подойти,следующий
AUDIT GROUP ADDED net.donila.friend.task.Инвентарь synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.task.Инвентарь synthetic=0 declared=неВлезло,подбор,ты
AUDIT GROUP CHANGED net.donila.friend.task.Инструмент synthetic=0 declared=<init>,begin,вРуку,сказать,убратьИзРуки
AUDIT GROUP ADDED net.donila.friend.task.Инструменты synthetic=6 declared=
AUDIT GROUP CHANGED net.donila.friend.task.Инструменты synthetic=0 declared=<init>,всеНаПерерыве,выбрать,вынуть,есть,кинуть,метки,некудаИскать,пачка,принять,прочитать,сохранить,тик
AUDIT GROUP ADDED net.donila.friend.task.КБлоку synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick
AUDIT GROUP CHANGED net.donila.friend.task.КСундуку synthetic=0 declared=закрыть,начать,подойти,тик
AUDIT GROUP ADDED net.donila.friend.task.Кирка synthetic=4 declared=learnFromOre,подИгроком
AUDIT GROUP CHANGED net.donila.friend.task.Кирка synthetic=0 declared=<init>,load,tick,вместе,водаУ,гдеВстать,гдеВстатьБезЛуча,гдеСтоит,гдеСтроить,годнаПомеха,докопал,дотянется,естьХозяйкина,естьЧем,жилаНадЛавой,заслон,искать,лаваУ,местоУЛавы,можноПодСобой,мояЖила,опасныеКлетки,осталось,осталосьОткрыто,открыт,подключить,показная,помеха,пораУчиться,почемуОсталсяБлок,решитьЖилу,рудаЛи,рудноеУНего,своя,сколькоУНего,следующий,сломалась,снятьЗапретыПоМесту,ты,тыВскрылНедавно,тыДобыл,тыПоставилКровать
AUDIT GROUP CHANGED net.donila.friend.task.КопаетКамень synthetic=0 declared=begin,claims,done,tick,годна,естьЧтоКопать,копаетРядомСТобой,лесенкаДома,лесенкаРядом,подойти,попробовать,спланировать,стороны,тыУшёл
AUDIT GROUP CHANGED net.donila.friend.task.Лаз synthetic=0 declared=жарко,наЗемле,пол,собрать,считать,шаг
AUDIT GROUP CHANGED net.donila.friend.task.Лишнее synthetic=0 declared=вЯщик,выкинуть,забит,лишнее,мест,местоЕсть,положить,своё,сундук,цел
AUDIT GROUP ADDED net.donila.friend.task.ЛутаетДанж synthetic=1 declared=<init>,begin,claims,done,end,name,rank,tick,вДанже,найтиСундук,содержимое
AUDIT GROUP ADDED net.donila.friend.task.Маршрут synthetic=0 declared=<init>,begin,canTravel,claims,done,end,name,owner,rank,tick
AUDIT GROUP ADDED net.donila.friend.task.Мастерская synthetic=0 declared=показать
AUDIT GROUP CHANGED net.donila.friend.task.Мастерская synthetic=0 declared=<init>,вЛапуЛучшую,подойти,тик,убратьПоказ
AUDIT GROUP CHANGED net.donila.friend.task.НоваяКирка synthetic=0 declared=begin,end,tick,какую
AUDIT GROUP CHANGED net.donila.friend.task.ОтдаётРуду synthetic=0 declared=done,tick
AUDIT GROUP ADDED net.donila.friend.task.Оффлайн synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,игрокРядом
AUDIT GROUP ADDED net.donila.friend.task.Печка synthetic=4 declared=дляЕды,свободнаЕда,свободнаяРядомЕда,тутЕда
AUDIT GROUP CHANGED net.donila.friend.task.Печка synthetic=0 declared=<clinit>,горит,естьЧемТопить,забрать,ктоСломал,ктоУПечки,отнять,положитьРуду,поставить,свободна,свободнаяРядом,сделать,сломал,топить,тут,чегоБольше
AUDIT GROUP CHANGED net.donila.friend.task.Плавильня synthetic=0 declared=подойти,тик
AUDIT GROUP CHANGED net.donila.friend.task.ПоТоннелю synthetic=0 declared=клетка,путьМимо,сбоку,соседи
AUDIT GROUP ADDED net.donila.friend.task.ПодЗемлёй synthetic=17 declared=candidateRecipient,изВыкопанного,тыВыкопал
AUDIT GROUP CHANGED net.donila.friend.task.ПодЗемлёй synthetic=2 declared=load,save,tick,ближнийВЖиле,ближняя,взятьСейчас,виденЗверь,видит,видноЕго,видноЕщё,живое,жила,искатьОброненное,капли,ктоЭто,лаваЗаСтеной,лаваМетки,лаваНаЛуче,лаваТебеВидна,можноНазвать,осмотреть,отдать,подобрал,показГоден,предупредить,приметы,рудное,сказатьПроЗлого,следитьНаверху,темно,темнотаБлиже,ты,тыДляРуды,услышал
AUDIT GROUP ADDED net.donila.friend.task.ПодЗемлёй$Выкопал synthetic=0 declared=<init>,player,world
AUDIT GROUP CHANGED net.donila.friend.task.ПодЗемлёй$Выкопал synthetic=0 declared=equals,hashCode,toString
AUDIT GROUP ADDED net.donila.friend.task.ПодбираетРуду synthetic=0 declared=matchesPickup,recipient
AUDIT GROUP CHANGED net.donila.friend.task.ПодбираетРуду synthetic=0 declared=begin,claims,done,end,tick
AUDIT GROUP ADDED net.donila.friend.task.Поесть synthetic=3 declared=observe,reserveFood,взятьЕду,можноДать,можноОтдать,сырое
AUDIT GROUP CHANGED net.donila.friend.task.Поесть synthetic=0 declared=<init>,begin,claims,done,end,tick,брошено,вМешке,взятьОружие,выбрать,дали,догнать,едаВместе,еды,есть,ждать,загон,заказ,запас,идтиДалеко,кБрошенному,кСундуку,кого,ктоЗабрал,ктоНибудь,найтиЗверя,начатьЕсть,неДостать,обходить,ответ,отдать,отдатьНазад,отложенное,плохая,подбирать,подойти,поел,показать,попутно,просилБыКусочек,просить,рядом,смотреть,снять,сундукСЕдой,ударить
AUDIT GROUP CHANGED net.donila.friend.task.ПоказываетРуду synthetic=0 declared=begin,tick,клеткаУРуды
AUDIT GROUP CHANGED net.donila.friend.task.Получил synthetic=0 declared=begin,end,сказать
AUDIT GROUP CHANGED net.donila.friend.task.ПослеСна synthetic=0 declared=begin,claims,tick,естьКровать,кинуть,показать,снять,убрать
AUDIT GROUP ADDED net.donila.friend.task.Постройка synthetic=0 declared=matches,положил
AUDIT GROUP CHANGED net.donila.friend.task.Постройка synthetic=0 declared=<init>,load,save,забыть,положил
AUDIT GROUP CHANGED net.donila.friend.task.Постройки synthetic=3 declared=tick,вЖеоде,видные,вместе,дно,заметил,играть,испытанияИХранилища,кристаллы,кусок,лаваВнизу,лезут,линияРельсов,найтиПортал,начато,обрыв,огромная,осмотреть,отметитьВход,портал,проСпавнер,рельсы,сказатьЧтоВидит,спавнерСломан,темницаЧиста,тыУЖеоды,уСпавнера,цели,чейСпавнер
AUDIT GROUP CHANGED net.donila.friend.task.Посылка synthetic=0 declared=к,кТебе
AUDIT GROUP CHANGED net.donila.friend.task.Прислушивается synthetic=0 declared=tick,место
AUDIT GROUP CHANGED net.donila.friend.task.ПроситКусочек synthetic=0 declared=claims,tick
AUDIT GROUP CHANGED net.donila.friend.task.ПроситсяВШахту synthetic=0 declared=tick,идти
AUDIT GROUP CHANGED net.donila.friend.task.ПроситсяДнём synthetic=0 declared=tick,идти
AUDIT GROUP CHANGED net.donila.friend.task.ПроситсяНочью synthetic=0 declared=tick,идти
AUDIT GROUP CHANGED net.donila.friend.task.Разглядывает synthetic=0 declared=begin,tick,подойти,целиВПещере
AUDIT GROUP CHANGED net.donila.friend.task.Разгрузиться synthetic=0 declared=claims,end,tick
AUDIT GROUP CHANGED net.donila.friend.task.Разгрузка synthetic=0 declared=claims,end,tick
AUDIT GROUP ADDED net.donila.friend.task.Разобрать synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.task.Разобрать synthetic=0 declared=claims,end,tick,видно,дойдёт,место,наверху,новая,оставить,отОпоры,отложить,падать,следующий,что
AUDIT GROUP ADDED net.donila.friend.task.Роща synthetic=3 declared=неДойти,плохое
AUDIT GROUP CHANGED net.donila.friend.task.Роща synthetic=0 declared=<init>,взять,годно,дляОтметки,заход,клетка,листваВисит,лунка,место,местоЕсть,надо,найти,план,посадить,прочитать,снять,собрал,сохранить,сундукСМестом,сундукССаженцами,сундуки,тик,тёмныйРядом
AUDIT GROUP ADDED net.donila.friend.task.Роща$Плохое synthetic=0 declared=<init>,equals,hashCode,toString,когда,место
AUDIT GROUP ADDED net.donila.friend.task.РудаВСундук synthetic=0 declared=закрыть
AUDIT GROUP CHANGED net.donila.friend.task.РудаВСундук synthetic=0 declared=begin,claims,done,end,tick,дальше,местоЕсть,нести,положить,род,сундук
AUDIT GROUP ADDED net.donila.friend.task.РудуТебе synthetic=0 declared=validRecipient
AUDIT GROUP CHANGED net.donila.friend.task.РудуТебе synthetic=0 declared=done,tick,кинуть,нажал
AUDIT GROUP CHANGED net.donila.friend.task.Рыба synthetic=0 declared=подобрал
AUDIT GROUP ADDED net.donila.friend.task.Рыбалка synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,взятьГотовое,естьУдочка,найтиВоду,свой
AUDIT GROUP ADDED net.donila.friend.task.СажаетРощу synthetic=0 declared=сказатьНеДойти
AUDIT GROUP CHANGED net.donila.friend.task.СажаетРощу synthetic=0 declared=<init>,claims,done,end,tick,пошёл
AUDIT GROUP ADDED net.donila.friend.task.Сажалка synthetic=0 declared=запланировано
AUDIT GROUP CHANGED net.donila.friend.task.Сажалка synthetic=0 declared=начать,сброс,тик
AUDIT GROUP CHANGED net.donila.friend.task.СаженцыВСундук synthetic=0 declared=claims,end,tick
AUDIT GROUP CHANGED net.donila.friend.task.СамВШахту synthetic=0 declared=claims,end,tick,бить,ближняяЦелая,вниз,вокруг,вход,вылазка,гость,готовить,добывать,естьЕда,идти,кончитьДобычу,копатьСтупень,копнуть,край,лазом,наверх,назадСчитан,найтиМесто,отЗлых,послеОпасности,почемуНет,рядом,сторож,уДыры,удар,чинитьПол,этаж
AUDIT GROUP CHANGED net.donila.friend.task.СамПросится synthetic=0 declared=tick,безДела,вчераВШахте,дралисьЭтойНочью,жребий,жребийНочи,оповестить,попросилсяНочью,пораВШахту,пораДраться,прошлойНочьюДрались,тренировочнаяНочь
AUDIT GROUP CHANGED net.donila.friend.task.СвояШахта synthetic=0 declared=save,tick,ближняя,былТут,гдеЯ,засыпатьИЗабыть,обрезать,опасноБлиже,послеДождяПроверить,ценаОпасности,этажГде
AUDIT GROUP CHANGED net.donila.friend.task.СвояШахта$Поход synthetic=0 declared=выкопал,набрал,перенестиВниз
AUDIT GROUP CHANGED net.donila.friend.task.СвояШахта$Этаж synthetic=0 declared=load,клетки,коридорГде,прошёл,следующий
AUDIT GROUP ADDED net.donila.friend.task.Скука synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,идтиПоКругу
AUDIT GROUP ADDED net.donila.friend.task.Следит synthetic=1 declared=resetPlayer,твойБлок
AUDIT GROUP CHANGED net.donila.friend.task.Следит synthetic=0 declared=tick
AUDIT GROUP ADDED net.donila.friend.task.Снаряжение synthetic=0 declared=canUseRanged,dropPendingReturns,loadReturns,returns,saveReturns,вернутьСейчас,естьДальнееОружие,навыкАрбалета,умеетБроню,умеетОружие
AUDIT GROUP CHANGED net.donila.friend.task.Снаряжение synthetic=0 declared=<init>,бонус,вРуку,вернутьСейчас,видБрони,видМеча,достатьЛук,достатьЩит,есть,естьБроня,естьМеч,лучшийЛук,лучшийМеч,минусСтрела,навыкЛука,надеть,найти,незеритВесь,обратно,отдатьОбратно,очкиБрони,подарок,подарокЛук,подержатьИВернуть,показать,ступеньБрони,ступеньМеча,тик,убратьЛук,умеетБронюДо,умеетЛук,умеетМечДо,умеетМечом,умеетПрыжок,умеетРазмах,уронБезЧар
AUDIT GROUP ADDED net.donila.friend.task.Снаряжение$Обратно synthetic=0 declared=<init>,entry
AUDIT GROUP CHANGED net.donila.friend.task.Снаряжение$Обратно synthetic=0 declared=equals,hashCode,toString,что
AUDIT GROUP ADDED net.donila.friend.task.Строит synthetic=2 declared=<init>,begin,claims,done,eligible,end,matches,materialSlot,name,pause,placeElement,rank,stopOwned,tick,блокДля,гдеЕсть,готово,добыть,естьРесурс,первыйСломанный,потратить,сундук,счёт,ящикДля
AUDIT GROUP CHANGED net.donila.friend.task.Теснота synthetic=0 declared=подЗемлёй,узко
AUDIT GROUP CHANGED net.donila.friend.task.Трасса synthetic=0 declared=жарПосле,наложилась,собрать,сторона,считать,шаг
AUDIT GROUP CHANGED net.donila.friend.task.Тушится synthetic=0 declared=begin,claims,куда,следующая
AUDIT GROUP CHANGED net.donila.friend.task.УВхода synthetic=0 declared=tick,смерить
AUDIT GROUP CHANGED net.donila.friend.task.Уверенность synthetic=0 declared=вес,метки,стрелкиВСчёте
AUDIT GROUP CHANGED net.donila.friend.task.Уступает synthetic=0 declared=claims,tick,пойти,стройка
AUDIT GROUP ADDED net.donila.friend.task.Уход synthetic=2 declared=blocksOwner,departed,readIds,recordDeparture,writeIds,ушёл
AUDIT GROUP CHANGED net.donila.friend.task.Уход synthetic=0 declared=<init>,load,method_75,register,забытьДляПроверки,предупредить,уйти,ушёл
AUDIT GROUP CHANGED net.donila.friend.task.УчитсяКопать synthetic=0 declared=begin,claims,end,найтиКирку,научиться,послатьОкно
AUDIT GROUP CHANGED net.donila.friend.task.ХодЗлого synthetic=0 declared=доХода,от,открыта,стенки
AUDIT GROUP CHANGED net.donila.friend.task.Цветок synthetic=0 declared=end,tick,вРуку,тыПошёл,убратьИзРуки
AUDIT GROUP ADDED net.donila.friend.task.Цветы synthetic=0 declared=очкоПауза,пауза,повтор
AUDIT GROUP CHANGED net.donila.friend.task.Цветы synthetic=0 declared=<init>,load,save,выбрать,кончились,подобрал
AUDIT GROUP CHANGED net.donila.friend.task.Ценности synthetic=0 declared=подобрал
AUDIT GROUP CHANGED net.donila.friend.task.Шахта synthetic=0 declared=tick,вышел,глубоко,можноТуда,спустился
AUDIT GROUP ADDED net.donila.friend.task.Ягоды synthetic=0 declared=checkContext
AUDIT GROUP CHANGED net.donila.friend.task.Ягоды synthetic=1 declared=<init>,begin,claims,tick,гдеВстать,голодКЯгодам,дальше,жевать,лоза,начатьЖевать,недостать,подЛозой,подбирать,рвать,сбить,снятьКостюм,упавшая
AUDIT GROUP ADDED net.donila.friend.wheel.Wheel synthetic=2 declared=prepare,selectForScenario,validTarget,естьВодаРядом,естьУдочка,ответы,рыбалка
AUDIT GROUP CHANGED net.donila.friend.wheel.Wheel synthetic=1 declared=ближний,вШахту,вШахтуПойти,выбрал,дрова,дроваНачать,кровать,открыть,рано
AUDIT GROUP ADDED net.donila.friend.wheel.WheelPick synthetic=0 declared=<init>,session
AUDIT GROUP CHANGED net.donila.friend.wheel.WheelPick synthetic=0 declared=equals,hashCode,read,toString,write
AUDIT GROUP ADDED net.donila.friend.wheel.WheelSession synthetic=0 declared=<clinit>,<init>,consume,forget,matches,open
AUDIT GROUP ADDED net.donila.friend.wheel.WheelSession$Session synthetic=0 declared=<init>,allowed,borya,equals,hashCode,opened,position,toString,token,world
AUDIT GROUP ADDED net.donila.friend.wheel.WheelShow synthetic=0 declared=<init>,session
AUDIT GROUP CHANGED net.donila.friend.wheel.WheelShow synthetic=0 declared=<clinit>,equals,hashCode,read,toString,write,вПапке
AUDIT GROUP CHANGED net.donila.friend.wood.Axes synthetic=0 declared=золотой,лучший,ступень,ступеньУ
AUDIT GROUP CHANGED net.donila.friend.wood.Chops synthetic=1 declared=листваРядом,породы
AUDIT GROUP ADDED net.donila.friend.wood.Chops$Помнит synthetic=1 declared=
AUDIT GROUP CHANGED net.donila.friend.wood.Chops$Помнит synthetic=0 declared=load,method_75,забыть,породы,срубил
AUDIT GROUP CHANGED net.donila.friend.wood.Request synthetic=0 declared=<init>,load,save
AUDIT GROUP CHANGED net.donila.friend.wood.Trees synthetic=0 declared=вПостройке,держится,касаетсяПостройки,разглядеть,твоёНаКроне,улейРядом
AUDIT GROUP CHANGED net.donila.friend.wood.Trees$Дерево synthetic=0 declared=осталось
AUDIT GROUP CHANGED net.donila.friend.wood.Trees$Поиск synthetic=0 declared=кусок,ствол
```

### AI-05 — 07.12.2026: память, печи, рыбалка, лут и сверка групп

- Код [f236d30](https://github.com/MrGlany/myfriend-Borya-reborn/commit/f236d30245488719f94bac72cfcf33a00b7ef5f0), CI 47805566278: 67/67; затем [6c3d71b](https://github.com/MrGlany/myfriend-Borya-reborn/commit/6c3d71bfef6ad933717db8aee37ed38794752f3f), [CI 47806650823](https://github.com/MrGlany/myfriend-Borya-reborn/actions/runs/47806650823): **70/70 GameTest**, обе сборки и проверка оригинального JAR успешны. Fabric job 146586180198, cleanup 146587357341 SUCCESS, лог подтверждает удаление предыдущего dev-run 47805566278. 59/59 авторских задач, 71 активная, 0 дубликатов, 465/465 путей авторских реплик, 460 byte-identical, 968 текущих ресурсов.
- Watch/Placed/Book: фиксация фактически поставленного inventory block вместо очереди кликов, удаление прежней записи при изменении блока, dirty при удалении отметки, сохранение NBT; OWN — прежняя общая классификация игроком поставленного сундука, не персональное право доступа. HomeMemory выбирает своего игрока с учётом ownerOnly, очищает временные ссылки, проверяет геометрию; HomeEvents, Presence, BoryaBed, Diary/Trifles, Met, Said — проверка повреждённых NBT, сброс временного состояния, времени и счётчиков. Тесты containerMemoryFollowsActualPlacementAndRemoval, homeMemoryRejectsBrokenGeometryAndPresenceRecords, diaryReloadResetsTransientStateAndRejectsFutureEvents.
- FurnaceVisit проверяет мир, идентичность block entity, расстояние и допускает изменение LIT. Готовит: исправлено переполнение таймера первой проверки, ограничены попытки маршрута, учёт своей партии и выдача только ожидаемого продукта. Плавильня: проверка той же печи и близости перед операцией. Рыбалка: действительная вода/удочка, ограниченный поиск, правильный получатель, сохранение улова и подтверждённая выдача. ЛутаетДанж: точные стеки и компоненты зарезервированы в PendingReturns, не извлекаются из смешанного мешка; проверены адресат, загруженный сундук, отметки игрока и предел 16 предметов, выход освобождает очередь.
- ЗапасЖелеза/Печка: намеренно удалена конфискация вещей из инвентаря игрока по эвристическому долгу и создание слитков из ничего; просьба вернуть, обида и фактически имеющееся железо сохраняются. Открытая именно эта печь — более узкая эвристика, не доказательство кражи; несколько зрителей исключают атрибуцию. Подбор учитывает права Drops.availableTo; выгруженная печь не считается сломанной. Тесты furnaceVisitAllowsLitChangeButRejectsReplacement, furnaceDebtDoesNotCreateIron, cookingCanClaimOnFirstSearch.
- Инвентарь 534→609 классов; 7922→8817 методов (1202 ADD, 2017 CHANGE, 5598 MATCH, 307 REMOVE); 6624→7130 полей (601 ADD, 7 CHANGE, 6522 MATCH, 95 REMOVE); shape 85/1/523/10. Дополнительные удалённые классы Watch$Pending (очередь больше не нужна), Печка$1 (синтетический switch helper при удалении конфискации). Точные сигнатуры и актуальные 449 группы (349 бинарных владельцев) с происхождением исходников в [AI-05-GROUP-INDEX.md](AI-05-GROUP-INDEX.md).
- Классификация групп по пакетам и Git blob завершена, сопоставлена с целевыми проходами и дополнена проверками памяти/хозяйства. Это не построчная семантическая проверка каждого изменённого метода. Блок 5 🟪 — остаток: индивидуальные объяснения ещё не документированных существенных переходов/побочных эффектов, в первую очередь редкие ветви Follow/Sleep, СвояШахта/Кирка/ДелаетВещи, контекст навыков вне tick и вызовы событий/диалога/анимации. Блок 6 — техническая часть ✅, семантическая приёмка 🟪 до этого остатка. Не начинать сначала реестр, поля, shape, удалённые группы или уже проверенные операции. AI-04/TEST-02 — живые сочетания; WORLD-01/BUILD — права/транзакции, точная принадлежность одинаково заменённого блока, межмировая персистентная идентичность печи, вторая половина сундука и точная атрибуция одинаковых предметов/дропа. P2 — нагрузка. Версия 1.5.18, master, без релиза.

### AI-05 — 07.12.2026: итоговая приёмка 6/6

- [e65f810](https://github.com/MrGlany/myfriend-Borya-reborn/commit/e65f810bb8fc3c05351a3c53d4e2a5fc2a7842ad): заключительные правки Follow/Sleep, СвояШахта/Кирка, ДелаетВещи, BranchPoints, TalkAction/Bubble. CI 47811436839 выявил отсутствующий импорт ServerWorld, исправлен [bdc89c4](https://github.com/MrGlany/myfriend-Borya-reborn/commit/bdc89c40910409b546c668b9b65823794157fb3e).
- [CI 47811694161](https://github.com/MrGlany/myfriend-Borya-reborn/actions/runs/47811694161) на bdc89c4: **74/74 GameTest**, BUILD SUCCESSFUL, оригинальный архив 59/59, 71 активная задача без дубликатов, 465/465 путей реплик, 460 byte-identical, 968 RU/EN ресурсов. Fabric job 146603457468 и cleanup 146604644420 SUCCESS; предыдущий dev-run 47811436839 удалён.
- Блоки 5 и 6 ✅, AI-05 ✅ (6/6). [Итоговая приёмка](AI-05-FINAL-ACCEPTANCE.md) содержит конкретные сопоставления авторских/исторических переходов, изменения, тесты и отдельные профильные остатки. Это плановая сравнительная проверка существенного поведения, не доказательство семантики каждого метода. AI-04 остаётся 🟦, раздел 5 — 5/6. Далее раздел 4 MINE/BUILD/WORLD, полные игровые проверки до релиза. Версия 1.5.18, master, без релиза.
