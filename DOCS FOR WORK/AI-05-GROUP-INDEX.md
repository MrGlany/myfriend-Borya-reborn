# AI-05 — актуальный индекс CHANGED/ADDED и доказательства

Код bdc89c40910409b546c668b9b65823794157fb3e, оригинальный архив из e973c728c6c68c127592a8e7f00216921b02bc0f, CI 47811694161 (74/74). Здесь 450 групп по 349 бинарным владельцам. Git blob сравнивается только с именованным pre-fork src, не с авторским JAR. Группа — владелец + ADD/CHANGE, а не количество алгоритмов. SAME не означает доказанную семантику. Итоговый статус AI-05 ✅, см. AI-05-FINAL-ACCEPTANCE.md.

## Происхождение групп

| Пакет | same | modified | new | no-source |
|---|---:|---:|---:|---:|
| McFriend | 0 | 2 | 0 | 0 |
| box | 2 | 2 | 0 | 0 |
| build | 1 | 6 | 0 | 0 |
| diary | 1 | 3 | 0 | 0 |
| drop | 0 | 6 | 0 | 0 |
| entity | 11 | 17 | 0 | 0 |
| face | 3 | 4 | 0 | 0 |
| food | 0 | 1 | 0 | 0 |
| home | 6 | 14 | 1 | 0 |
| item | 2 | 20 | 1 | 0 |
| meter | 0 | 3 | 0 | 0 |
| mind | 0 | 2 | 0 | 0 |
| mixin | 3 | 3 | 0 | 0 |
| move | 5 | 22 | 6 | 0 |
| net | 0 | 1 | 3 | 0 |
| nodes | 8 | 3 | 0 | 0 |
| note | 1 | 0 | 0 | 0 |
| okno | 9 | 5 | 0 | 0 |
| perception | 3 | 0 | 0 | 0 |
| place | 1 | 3 | 0 | 0 |
| skills | 8 | 3 | 2 | 0 |
| talk | 6 | 14 | 0 | 0 |
| task | 52 | 141 | 24 | 0 |
| wheel | 0 | 6 | 2 | 0 |
| wood | 7 | 1 | 0 | 0 |
| Всего | 129 | 282 | 39 | 0 |

## Сопоставление с целевыми проходами

| Группы пакетов | Подтверждённые операции / записи в AI-05-AUDIT.md | Граница |
|---|---|---|
| McFriend, entity, mixin, net, okno, wheel, item | Жизненный цикл, идентичность владельца, tickets, охрана запросов, scopes Placed, сессии инструментов, выбор и выдача заказа; проходы 1 и 5 | Не доказаны все живые события и межмировые переходы, клиентские сценарии TEST-02 |
| move | Маршрут, владелец движения, отмена, snapshot и поиск, escape и проверка поверхности; NAV и проходы 1/2/5 | Редкие сочетания препятствий/движений и нагрузка NAV-06/P2 |
| task, meter, food | 59/59 первичный просмотр, ранги/прерывания, голод/сон/страх/бой, показ/возврат, добыча, сад/стадо; проходы 1–4, точечные исправления 5, новые печи и рыбалка | Индивидуальная сверка оставшихся существенных методов, не все ветви закрыты тестами |
| box, drop, build, wood, nodes | Общая вставка/извлечение, двойной сундук, адресат, временные блоки, строительство, legacy граф; проходы 4/5 | WORLD-01/BUILD: сторонние права, откаты, точное происхождение дропа, многочастные блоки |
| home, place, diary, note | BedTransfer, принадлежность блока и фактическая постановка, HomeMemory/HomeEvents, Presence, Book/Watch, дневник/NBT; предыдущий и текущий проход | Память в длительной игре, точная атрибуция одинаковой подмены, редкие переходы |
| skills | Профильный контекст, обучение, изоляция; проход 4 и прежние регрессии | Контекст вне tick, живые события двух игроков |
| talk, face, perception, mind | Встроенные реплики, настройки, адресат, слух, показ, осмотр, реакции, разрешения EyeWand; проходы 3/5 | Индивидуальные редкие вызовы и визуальные/игровые сценарии; не утверждается полная эквивалентность |

Таблица связывает группы с доказательствами по подсистемам, а не присваивает каждому методу статус «проверен». Заключительная предметная сверка перечисленных остаточных переходов и техническая приёмка завершены в AI-05-FINAL-ACCEPTANCE.md. Не считать машинный индекс независимой ручной проверкой каждой строки.

## Дополнительные удалённые члены

Watch$Pending и очередь replaced фактическим событием Placed; конфискация Печка удалена намеренно. Точные актуальные записи (включают ранее уже удалённые члены этих классов):

```text
AUDIT SHAPE REMOVED net.donila.friend.place.Watch$Pending class 
AUDIT SHAPE REMOVED net.donila.friend.task.Печка$1 class 
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch <clinit> ()V
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch box (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;)Lnet/minecraft/class_1263;
AUDIT METHOD REMOVED synthetic net.donila.friend.place.Watch lambda$register$0 (Lnet/minecraft/class_1657;Lnet/minecraft/class_1937;Lnet/minecraft/class_1268;Lnet/minecraft/class_3965;)Lnet/minecraft/class_1269;
AUDIT METHOD REMOVED synthetic net.donila.friend.place.Watch lambda$register$1 (Lnet/minecraft/server/MinecraftServer;)V
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch look ()V
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch register ()V
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch watch (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;Lnet/minecraft/class_1657;)V
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending <init> (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;Lnet/minecraft/class_1657;)V
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending equals (Ljava/lang/Object;)Z
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending hashCode ()I
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending level ()Lnet/minecraft/class_3218;
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending toString ()Ljava/lang/String;
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending where ()Lnet/minecraft/class_2338;
AUDIT METHOD REMOVED declared net.donila.friend.place.Watch$Pending who ()Lnet/minecraft/class_1657;
AUDIT METHOD REMOVED synthetic net.donila.friend.task.Печка lambda$сломал$2 (JLnet/donila/friend/task/Печка$Сломал;)Z
AUDIT METHOD REMOVED declared net.donila.friend.task.Печка отнять (Lnet/minecraft/class_3222;Lnet/donila/friend/task/ЗапасЖелеза$Что;Lnet/minecraft/class_1792;I)I
AUDIT METHOD REMOVED declared net.donila.friend.task.Печка подходит (Lnet/minecraft/class_1799;Lnet/donila/friend/task/ЗапасЖелеза$Что;Lnet/minecraft/class_1792;)Z
AUDIT METHOD REMOVED declared net.donila.friend.task.Печка убратьМоё (Lnet/minecraft/class_3218;Lnet/minecraft/class_2338;I)V
AUDIT METHOD REMOVED declared net.donila.friend.task.Печка$1 <clinit> ()V
AUDIT FIELD REMOVED declared net.donila.friend.place.Watch waiting Ljava/util/List;
AUDIT FIELD REMOVED declared net.donila.friend.place.Watch$Pending level Lnet/minecraft/class_3218;
AUDIT FIELD REMOVED declared net.donila.friend.place.Watch$Pending where Lnet/minecraft/class_2338;
AUDIT FIELD REMOVED declared net.donila.friend.place.Watch$Pending who Lnet/minecraft/class_1657;
AUDIT FIELD REMOVED synthetic net.donila.friend.task.Печка$1 $SwitchMap$net$donila$friend$task$ЗапасЖелеза$Что [I
```

## Актуальный машинный индекс

```text
modified   AUDIT GROUP ADDED net.donila.friend.McFriend synthetic=27 declared=safeTick
modified   AUDIT GROUP CHANGED net.donila.friend.McFriend synthetic=0 declared=<clinit>,onInitialize
modified   AUDIT GROUP ADDED net.donila.friend.box.Box synthetic=0 declared=available,insert,partner
modified   AUDIT GROUP CHANGED net.donila.friend.box.Box synthetic=0 declared=at,count,fit,has,lid,move,moveOne,trapped
same       AUDIT GROUP ADDED net.donila.friend.box.Сортировка synthetic=0 declared=<init>,есть,категория,категорияСундука
same       AUDIT GROUP ADDED net.donila.friend.box.Сундуки synthetic=0 declared=<init>,вРядом
same       AUDIT GROUP ADDED net.donila.friend.build.BuildSkills synthetic=0 declared=<clinit>,<init>,есть,сам,склад,скорость
modified   AUDIT GROUP ADDED net.donila.friend.build.Проект synthetic=0 declared=<init>,bindDimension,coordinates,inDimension,readNbt,writeNbt,вид,готов,место,сундук,хозяин,шаг
modified   AUDIT GROUP ADDED net.donila.friend.build.СтройкаКоманда synthetic=10 declared=<init>,register,заказать,материалы,площадка,природное,свободно,свой,сундук
modified   AUDIT GROUP ADDED net.donila.friend.build.Стройки synthetic=0 declared=<init>,bindDimension,clear,load,save,все,заказать,первый,убрать
modified   AUDIT GROUP ADDED net.donila.friend.build.Чертёж synthetic=3 declared=<init>,of,вид,вода,добавить,дом,торг,фарма,цена,элементы
modified   AUDIT GROUP ADDED net.donila.friend.build.Чертёж$Вид synthetic=1 declared=<clinit>,<init>,valueOf,values,из
modified   AUDIT GROUP ADDED net.donila.friend.build.Чертёж$Элемент synthetic=0 declared=<init>,equals,hashCode,toString,x,y,z,ресурс,смещение,состояние
modified   AUDIT GROUP CHANGED net.donila.friend.diary.Diary synthetic=1 declared=amount,last,load,save,times
modified   AUDIT GROUP ADDED net.donila.friend.diary.Trifles synthetic=0 declared=clear
modified   AUDIT GROUP CHANGED net.donila.friend.diary.Trifles synthetic=0 declared=сжать
same       AUDIT GROUP CHANGED net.donila.friend.diary.Where synthetic=0 declared=вода,залить,крыша,открытаяВода,разобрать,рельеф,сверху,яма
modified   AUDIT GROUP ADDED net.donila.friend.drop.Drops synthetic=0 declared=availableTo
modified   AUDIT GROUP CHANGED net.donila.friend.drop.Drops synthetic=0 declared=gather
modified   AUDIT GROUP ADDED net.donila.friend.drop.Drops$Taken synthetic=0 declared=<init>,entityId
modified   AUDIT GROUP CHANGED net.donila.friend.drop.Drops$Taken synthetic=0 declared=<init>,equals,hashCode,toString
modified   AUDIT GROUP ADDED net.donila.friend.drop.Toss synthetic=2 declared=returnMatching,returnMatchingTo,returnTo,transferMatching,бросить
modified   AUDIT GROUP CHANGED net.donila.friend.drop.Toss synthetic=0 declared=take,бросить,вверх,дугаВверх,чисто
modified   AUDIT GROUP ADDED net.donila.friend.entity.BoryaBag synthetic=3 declared=method_7593,миромКлиент
modified   AUDIT GROUP CHANGED net.donila.friend.entity.BoryaBag synthetic=1 declared=<clinit>,<init>,method_7597,method_7601,register,можно,открыть
modified   AUDIT GROUP ADDED net.donila.friend.entity.BoryaEntity synthetic=31 declared=boundedFloat,boundedLevel,clearOffhand,finishMovement,hasGuaranteedOffhandDrop,mayChangeEndingRoute,method_6079,method_6099,mineThreatMemory,shelterMemory,showOffhand,shownOffhand,teleportMemory,tickSelf,workshopBlocks,выбратьсяИзОгня,дальнийОпыт,дальнийУровень,доверие,доверить,доляВыносливости,доляЕды,доляХп,дружит,задумался,задуматься,заказДобычи,закончитьИдти,закончитьЛутать,засчитатьДальнийВыстрел,здоровался,идтиК,лутатьДанж,мой,обида,обидеть,отметитьЕду,отношение,перецелиться,плохоОтносится,повышение,попроситьИдти,попроситьЛутать,применитьБонусХп,применитьНавыки,прогрессТик,рыбачить,рыбачитьПросили,сбойВТике,свойРядом,скука,скукаТик,скукуСбросить,смотрелПитч,смотрюС,стройки,уважение,уважить,уровеньВыносливости,уровеньЕды,уровеньХп,хозяин
modified   AUDIT GROUP CHANGED net.donila.friend.entity.BoryaEntity synthetic=0 declared=<clinit>,<init>,body,fled,gather,method_42147,method_5643,method_5650,method_5652,method_5693,method_5697,method_5749,method_5773,method_5958,method_6078,sendTo,stop,tryHarder,брошеноМне,вШахтеКопает,держатьПослеПереноса,дроваОтказПроверить,естьКирка,ждётОтвета,заМнойДалекоПроверить,застрял,злыеРядом,короткийПервый,лечьКуда,наверхБезКирки,неВСвоёмМире,нораОткрыть,отвечаетГлядя,очкоБори,очнуться,плывётПоДелу,погибнуть,подЗемлёйКопатьЕсть,положил,послеДракиГлядит,послеСмертиПроверить,притянуть,рядомПроверить,сдачи,сдачиУдар,твоёРядом,тебеГлядит,тебеЗазвучала,тебяНеВидит,тыБылЗаписать,уДомаПроверить,хочетПоднять
modified   AUDIT GROUP CHANGED net.donila.friend.entity.BoryaEntity$1 synthetic=0 declared=method_6224
same       AUDIT GROUP CHANGED net.donila.friend.entity.FriendEntity synthetic=0 declared=<init>,explain,method_5958,pickMiningTarget,reportPaths,watchForFreeze
same       AUDIT GROUP CHANGED net.donila.friend.entity.MineGoal synthetic=0 declared=method_6268,spitChips
same       AUDIT GROUP ADDED net.donila.friend.entity.ModEntities synthetic=3 declared=
same       AUDIT GROUP CHANGED net.donila.friend.entity.ModEntities synthetic=0 declared=register
modified   AUDIT GROUP ADDED net.donila.friend.entity.OwnLoading synthetic=5 declared=clearCorridor,finishWake,forgetMissing,mayForgetMissing,recoveryStatus,requestWake,updateCorridor,wakeTick
modified   AUDIT GROUP CHANGED net.donila.friend.entity.OwnLoading synthetic=0 declared=<clinit>,<init>,load,method_75,register,держать,отпустить
modified   AUDIT GROUP ADDED net.donila.friend.entity.OwnLoading$Wake synthetic=0 declared=<init>,deadline,equals,hashCode,pos,radius,toString
same       AUDIT GROUP ADDED net.donila.friend.entity.PickUpGoal synthetic=1 declared=
same       AUDIT GROUP CHANGED net.donila.friend.entity.PickUpGoal synthetic=0 declared=nearest
same       AUDIT GROUP CHANGED net.donila.friend.entity.SearchGoal synthetic=0 declared=holdGaze
same       AUDIT GROUP CHANGED net.donila.friend.entity.Steering synthetic=0 declared=method_6240
modified   AUDIT GROUP ADDED net.donila.friend.entity.WalkerEntity synthetic=3 declared=WalkTo,exactNavigationRequest,invalidateSurfaceSearch,method_5650,mobTickSafe,navigationRevision,validDestination,кудаПлыть,пересчитатьПуть,плывуПоневоле,сбойВДвижении,свойРядом
modified   AUDIT GROUP CHANGED net.donila.friend.entity.WalkerEntity synthetic=0 declared=<init>,aheadHot,applySpeed,arrived,banned,begin,beside,blame,brick,calm,carryOn,ceiling,chips,closeUp,crash,deepWater,drive,flee,flipMode,howMany,instinct,jammed,kinds,lay,leap,lookAhead,method_5692,method_5773,method_5958,method_5992,method_6099,mine,mustBrake,nextStop,open,place,ponder,pressUp,reached,refreshFlood,rejoin,replan,report,rungDrive,sendTo,sendToExact,standIn,stickyCells,stop,swimLook,take,takeBestFor,tell,towards,unfinished,walk,walledOff,water,безПодСебя,безСтройки,быстроЛомается,вБлоках,вКолодце,вдольХода,вернуться,водаУНог,вторая,выбраться,выбратьсяНаверх,вязкие,гдеСтоит,дверьСтанет,доДна,доПоверхности,запасИлиПоиск,ищетДорогу,клеткаОпоры,кудаВыйти,маршрутГлубже,мимоХода,наКостре,неПоСилам,неУлеглось,объезд,отбег,отдышаться,отходит,перецелиться,плывётПоДелу,подЗемлёй,полосыВыхода,сКлеткиПодНогами,сначалаНаружу,спускСадится,створкаЗадевает,створкуСДороги,толчокТечения,угроза,ходовДоПередышки,ходом
modified   AUDIT GROUP CHANGED net.donila.friend.entity.WalkerEntity$2 synthetic=0 declared=<init>
same       AUDIT GROUP ADDED net.donila.friend.entity.Атрибуты synthetic=1 declared=<clinit>,<init>,зарегистрировать
same       AUDIT GROUP ADDED net.donila.friend.entity.Атрибуты$Приёмник synthetic=0 declared=принять
modified   AUDIT GROUP ADDED net.donila.friend.entity.ЗаказДобычиМеню synthetic=0 declared=<clinit>,<init>,consumeOrderRequest,method_7593,method_7595,method_7597,method_7601,register,target,блок,естьОбразец,заказать
modified   AUDIT GROUP ADDED net.donila.friend.entity.ЗаказДобычиМеню$1 synthetic=0 declared=<init>,method_7680
modified   AUDIT GROUP ADDED net.donila.friend.entity.ЗлыеВокругБори synthetic=6 declared=register
modified   AUDIT GROUP CHANGED net.donila.friend.entity.ЗлыеВокругБори synthetic=0 declared=ближе,злых,игрокБлизко,куски,тик
same       AUDIT GROUP CHANGED net.donila.friend.entity.МешокБори synthetic=0 declared=method_27070,блоковВМешке,блоковВЯчейке,в,вес,главная,добратьБлоки,запасная,лучшееВ,места,прибрать,ранг,ступень
modified   AUDIT GROUP ADDED net.donila.friend.entity.Появление synthetic=14 declared=forgetMissing,reconcileLoaded,recoveryStatus,reservedForOther,unlinkForeign,забыть,закрепить,назвать,найти,найтиПоХозяину,обновитьИмена,память,показыватьХозяина,послеСмерти,ужеЕсть
modified   AUDIT GROUP CHANGED net.donila.friend.entity.Появление synthetic=0 declared=<init>,load,method_75,register,вошёл,загрузился,поздороваться,появиться
same       AUDIT GROUP CHANGED net.donila.friend.face.Clip synthetic=0 declared=band,cut,inside,onSegment,window
modified   AUDIT GROUP CHANGED net.donila.friend.face.EyeWand synthetic=0 declared=method_7836,method_7847,method_7884
same       AUDIT GROUP CHANGED net.donila.friend.face.Eyes synthetic=0 declared=tick,бой,вестиВеки,вестиВыходки,вестиВыходку,вестиГолову,вестиПлавание,выходкаИдёт,выходкаНовая,глазаЗакрыты,дуется,злиться,наТого,наХодуНеДовернуть,наХодуНеДовернутьКакБыло,неРезчеРазгона,пределВверх,пределВниз,сонныеВеки,считатьСкорость,углыОтГлаз,ударили,устал,часы,числа
modified   AUDIT GROUP CHANGED net.donila.friend.face.FacePanel synthetic=0 declared=lanAddresses,num,page,query,skinFile,skinPage,start,startsWith
modified   AUDIT GROUP ADDED net.donila.friend.face.Peepers synthetic=2 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.face.Peepers synthetic=0 declared=register
same       AUDIT GROUP CHANGED net.donila.friend.face.Trick synthetic=0 declared=выбрать,дельта,лицо,прочитатьСвои,свой
modified   AUDIT GROUP CHANGED net.donila.friend.food.Food synthetic=0 declared=best,eat,modest,smallest
new        AUDIT GROUP ADDED net.donila.friend.home.BedTransfer synthetic=0 declared=<init>,available,changePair,place,remove,replaceable
modified   AUDIT GROUP ADDED net.donila.friend.home.BoryaBed synthetic=1 declared=поставить
modified   AUDIT GROUP CHANGED net.donila.friend.home.BoryaBed synthetic=0 declared=load,вДоме,взял,влезет,выбрать,глядеть,изМешка,изРук,кроватиИгроков,кроватиТвои,ктоВней,местоРядом,нетНаМесте,положитьРядом,поставил,проверить
modified   AUDIT GROUP ADDED net.donila.friend.home.BoryaBedSync synthetic=9 declared=register,visibleBeds
modified   AUDIT GROUP CHANGED net.donila.friend.home.BoryaBedSync synthetic=0 declared=кровати,тик
modified   AUDIT GROUP ADDED net.donila.friend.home.BoryaBedSync$Sent synthetic=0 declared=<init>,equals,hashCode,positions,toString,world
modified   AUDIT GROUP ADDED net.donila.friend.home.HomeEvents synthetic=0 declared=validLocation
modified   AUDIT GROUP CHANGED net.donila.friend.home.HomeEvents synthetic=0 declared=load,вОчередь,держалось,зона,место,новыеВещи,проверить,пунктВторой,пунктПервый,пунктТретий,своё,событие
same       AUDIT GROUP CHANGED net.donila.friend.home.HomeGuess synthetic=0 declared=вероятность,внутри,выйти,клетки,крыша,материалом,места,окружена,оценить,признаки,пройти,свод,словами,ступень
modified   AUDIT GROUP CHANGED net.donila.friend.home.HomeMemory synthetic=0 declared=load,tick,ночи,предложить,проверить
same       AUDIT GROUP CHANGED net.donila.friend.home.HomeZones synthetic=0 declared=read,из
same       AUDIT GROUP CHANGED net.donila.friend.home.NightSkip synthetic=0 declared=можно
modified   AUDIT GROUP ADDED net.donila.friend.home.Placed synthetic=0 declared=duringPlacement,placedBy,ставитНачал
modified   AUDIT GROUP CHANGED net.donila.friend.home.Placed synthetic=0 declared=<clinit>,<init>,естьРядом,запомнить,рядом,сброс,свежие,сменился,ставитКончил,ставитНачал
modified   AUDIT GROUP ADDED net.donila.friend.home.Placed$Placement synthetic=0 declared=<init>,equals,hashCode,player,tick,toString
modified   AUDIT GROUP ADDED net.donila.friend.home.Placed$PlacementScope synthetic=0 declared=<init>,equals,hashCode,player,toString,world
modified   AUDIT GROUP ADDED net.donila.friend.home.Presence synthetic=2 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.home.Presence synthetic=0 declared=load,побыть,последний,тает,тик
same       AUDIT GROUP CHANGED net.donila.friend.home.Structures synthetic=0 declared=деревня,естьЧасть,метки,рассадник,уДеревни
same       AUDIT GROUP CHANGED net.donila.friend.home.Structures$Постройка synthetic=0 declared=метки
same       AUDIT GROUP CHANGED net.donila.friend.home.Zones synthetic=0 declared=зона,зоны,оболочка,постройки,разделены,слить
same       AUDIT GROUP ADDED net.donila.friend.item.BoryaEggItem synthetic=0 declared=<init>,method_7836
modified   AUDIT GROUP ADDED net.donila.friend.item.Call synthetic=1 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.item.Call synthetic=0 declared=go,method_7836
modified   AUDIT GROUP CHANGED net.donila.friend.item.Chisel synthetic=0 declared=method_7836,method_7884
modified   AUDIT GROUP ADDED net.donila.friend.item.Exit synthetic=2 declared=go
modified   AUDIT GROUP CHANGED net.donila.friend.item.Exit synthetic=0 declared=method_7836
modified   AUDIT GROUP ADDED net.donila.friend.item.Frame synthetic=1 declared=clearAll,forget
modified   AUDIT GROUP CHANGED net.donila.friend.item.Frame synthetic=0 declared=method_7836,method_7884,save,show
modified   AUDIT GROUP ADDED net.donila.friend.item.Gauge synthetic=0 declared=clearAll,forget
modified   AUDIT GROUP CHANGED net.donila.friend.item.Gauge synthetic=0 declared=method_7836,method_7884
modified   AUDIT GROUP ADDED net.donila.friend.item.Marker synthetic=0 declared=clearAll,forget
modified   AUDIT GROUP CHANGED net.donila.friend.item.Marker synthetic=0 declared=draw,method_7884,report
modified   AUDIT GROUP CHANGED net.donila.friend.item.ModItems synthetic=1 declared=<clinit>,register
modified   AUDIT GROUP ADDED net.donila.friend.item.ModItems$Wand synthetic=2 declared=clearAll,forget
modified   AUDIT GROUP CHANGED net.donila.friend.item.ModItems$Wand synthetic=0 declared=clear,describe,draw,lastPair,method_7836,method_7884,plan,remember,replan,send,watchTools
modified   AUDIT GROUP ADDED net.donila.friend.item.ModItems$Wand$Plan synthetic=0 declared=<init>,tool
modified   AUDIT GROUP CHANGED net.donila.friend.item.ModItems$Wand$Plan synthetic=0 declared=equals,hashCode,toString
modified   AUDIT GROUP ADDED net.donila.friend.item.Recorder synthetic=0 declared=<clinit>,clearAll,forget
modified   AUDIT GROUP CHANGED net.donila.friend.item.Recorder synthetic=0 declared=method_7836,method_7884,toggle
modified   AUDIT GROUP ADDED net.donila.friend.item.Stamp synthetic=0 declared=clearAll,forget
modified   AUDIT GROUP CHANGED net.donila.friend.item.Stamp synthetic=0 declared=mark,method_7836,method_7884,put,worlds
new        AUDIT GROUP ADDED net.donila.friend.item.ToolSessions synthetic=4 declared=<init>,forget,register,reset
same       AUDIT GROUP CHANGED net.donila.friend.item.Чары synthetic=0 declared=уровень
modified   AUDIT GROUP CHANGED net.donila.friend.meter.Meter synthetic=0 declared=add,level,perMinute,set,speed
modified   AUDIT GROUP CHANGED net.donila.friend.meter.Meters synthetic=0 declared=load,tick
modified   AUDIT GROUP CHANGED net.donila.friend.meter.Tiredness synthetic=0 declared=load,tick
modified   AUDIT GROUP ADDED net.donila.friend.mind.Settings synthetic=0 declared=removeLegacyFields
modified   AUDIT GROUP CHANGED net.donila.friend.mind.Settings synthetic=0 declared=<init>,get,load,save
modified   AUDIT GROUP ADDED net.donila.friend.mixin.BlockItemPlacing synthetic=1 declared=mcfriend$placementScope
same       AUDIT GROUP CHANGED net.donila.friend.mixin.ChunkBlockChange synthetic=0 declared=mcfriend$сменился
modified   AUDIT GROUP ADDED net.donila.friend.mixin.ItemAgeAccess synthetic=0 declared=mcfriend$pickupRecipient
modified   AUDIT GROUP CHANGED net.donila.friend.mixin.MobHearsBorya synthetic=0 declared=mcfriend$замечатьБорю,mcfriend$кого,mcfriend$слушать
same       AUDIT GROUP CHANGED net.donila.friend.mixin.MobTargetsBorya synthetic=0 declared=mcfriend$иБорю
same       AUDIT GROUP CHANGED net.donila.friend.mixin.TargetGoalSwitch synthetic=0 declared=mcfriend$кБлижнему
same       AUDIT GROUP CHANGED net.donila.friend.move.Breaking synthetic=0 declared=perHardness
modified   AUDIT GROUP CHANGED net.donila.friend.move.Danger synthetic=0 declared=<init>,ближе
modified   AUDIT GROUP CHANGED net.donila.friend.move.Escape synthetic=0 declared=find,route
modified   AUDIT GROUP ADDED net.donila.friend.move.Flood synthetic=0 declared=holds,moves,spread
modified   AUDIT GROUP CHANGED net.donila.friend.move.Flood synthetic=0 declared=around
modified   AUDIT GROUP ADDED net.donila.friend.move.Heat synthetic=1 declared=section
modified   AUDIT GROUP CHANGED net.donila.friend.move.Heat synthetic=0 declared=at,buried,field,of,sources,spread
modified   AUDIT GROUP ADDED net.donila.friend.move.Heat$Sections synthetic=0 declared=at
new        AUDIT GROUP ADDED net.donila.friend.move.LoadedView synthetic=0 declared=<clinit>,<init>,chunk,known,method_31605,method_31607,method_8316,method_8320,method_8321,wrap
new        AUDIT GROUP ADDED net.donila.friend.move.MovementOwnership synthetic=0 declared=<init>,mayChange,mayRequest,mayRetarget,sameRevision
same       AUDIT GROUP CHANGED net.donila.friend.move.Moves synthetic=0 declared=canLayWith,carved,clearedExits,clearing,climb,column,depth,descend,diagonals,door,dry,dryShaft,dug,fallTicks,fallen,flight,intruders,ladder,land,landing,lavaBelow,laying,leanOn,letGo,onward,openAllAround,parkour,risky,rungBlocked,rungClearing,shaftWalls,stair,stepOut,straight,sweep,swept,swim,swimCost,twins,высоко,подСтруёйБезРаботы,простор
new        AUDIT GROUP ADDED net.donila.friend.move.NavigationCorridor synthetic=0 declared=<init>,plan
new        AUDIT GROUP ADDED net.donila.friend.move.NavigationCorridor$Cell synthetic=0 declared=<init>,equals,hashCode,toString,x,z
new        AUDIT GROUP ADDED net.donila.friend.move.NavigationProfile synthetic=1 declared=<clinit>,<init>,captureBudgetNanos,captureColumns,parse,valueOf,values,workers
modified   AUDIT GROUP CHANGED net.donila.friend.move.Route synthetic=0 declared=<init>,positions,splice
new        AUDIT GROUP ADDED net.donila.friend.move.RouteProgress synthetic=0 declared=<init>,distanceSq,observe,reset,routeAdvanced,shouldRecover,shouldRetry,updateTarget
modified   AUDIT GROUP CHANGED net.donila.friend.move.Router synthetic=0 declared=build
modified   AUDIT GROUP CHANGED net.donila.friend.move.Router$Search synthetic=0 declared=<init>,aimAt,aiming,deepGap,open,relax,route,run,thinkUpTo,поверху
modified   AUDIT GROUP ADDED net.donila.friend.move.Snapshot synthetic=0 declared=available,column,index,matches,section
modified   AUDIT GROUP CHANGED net.donila.friend.move.Snapshot synthetic=0 declared=<init>,around,method_8320,size,top
modified   AUDIT GROUP ADDED net.donila.friend.move.Snapshot$Builder synthetic=1 declared=<init>,captureOne,done,finish
modified   AUDIT GROUP ADDED net.donila.friend.move.Snapshot$Column synthetic=0 declared=<init>,equals,hashCode,sections,toString,tops
modified   AUDIT GROUP ADDED net.donila.friend.move.Surface synthetic=5 declared=capture,fromMap,loaded,register
modified   AUDIT GROUP CHANGED net.donila.friend.move.Surface synthetic=0 declared=farLater,find,near,open,небоРядом
modified   AUDIT GROUP ADDED net.donila.friend.move.Surface$1 synthetic=0 declared=<init>,method_31605,method_31607
modified   AUDIT GROUP ADDED net.donila.friend.move.Surface$MapInput synthetic=0 declared=<init>,east,equals,generator,hashCode,height,inside,noise,north,sea,south,toString,west
modified   AUDIT GROUP ADDED net.donila.friend.move.Surface$MapSearch synthetic=0 declared=<init>,run
same       AUDIT GROUP CHANGED net.donila.friend.move.Terrain synthetic=0 declared=clearBand,edgeHeight,enters,footing,hanging,mechNear,mechPos,narrow,pocket,tntBelow,touches,uneven
same       AUDIT GROUP CHANGED net.donila.friend.move.Terrain$1 synthetic=0 declared=<clinit>
modified   AUDIT GROUP ADDED net.donila.friend.move.Thinker synthetic=1 declared=<init>,captureTick,defer,deferred,fresh,register,startServer,stopServer,waitingMillis
modified   AUDIT GROUP CHANGED net.donila.friend.move.Thinker synthetic=0 declared=<clinit>,answer,chew,drop,start
same       AUDIT GROUP CHANGED net.donila.friend.move.Tools synthetic=0 declared=add,best,of
modified   AUDIT GROUP CHANGED net.donila.friend.move.Стройка synthetic=0 declared=<init>
new        AUDIT GROUP ADDED net.donila.friend.net.BoryaAccess synthetic=0 declared=<init>,authorized,canModify,near,owns
new        AUDIT GROUP ADDED net.donila.friend.net.RequestGuard synthetic=1 declared=<clinit>,<init>,allow,connected,elapsed,forget
new        AUDIT GROUP ADDED net.donila.friend.net.RequestGuard$Action synthetic=1 declared=<clinit>,<init>,valueOf,values
modified   AUDIT GROUP ADDED net.donila.friend.net.ЗаказДобычиПакет synthetic=0 declared=<clinit>,<init>,equals,hashCode,method_56479,read,syncId,toString,write,блок,надо,отмена,принять
same       AUDIT GROUP CHANGED net.donila.friend.nodes.ChestWords synthetic=0 declared=where
same       AUDIT GROUP CHANGED net.donila.friend.nodes.ChestWords$Put synthetic=0 declared=tick
same       AUDIT GROUP CHANGED net.donila.friend.nodes.ChestWords$Walk synthetic=0 declared=go
same       AUDIT GROUP CHANGED net.donila.friend.nodes.Rules synthetic=0 declared=poisons
same       AUDIT GROUP CHANGED net.donila.friend.nodes.Run synthetic=0 declared=bind
modified   AUDIT GROUP CHANGED net.donila.friend.nodes.Tree$Builder synthetic=0 declared=build
modified   AUDIT GROUP ADDED net.donila.friend.nodes.TreeTask synthetic=0 declared=pushCall
modified   AUDIT GROUP CHANGED net.donila.friend.nodes.TreeTask synthetic=0 declared=doing,end,entry,walk
same       AUDIT GROUP CHANGED net.donila.friend.nodes.Words synthetic=2 declared=alike,giveTo,pickOut,sameCount,strip
same       AUDIT GROUP CHANGED net.donila.friend.nodes.Words$PlayerWalk synthetic=0 declared=aim
same       AUDIT GROUP CHANGED net.donila.friend.nodes.built.Belts synthetic=0 declared=of
same       AUDIT GROUP CHANGED net.donila.friend.note.Notes synthetic=0 declared=load,save,tidy
same       AUDIT GROUP ADDED net.donila.friend.okno.ДелоСтрокой synthetic=5 declared=
same       AUDIT GROUP CHANGED net.donila.friend.okno.ДелоСтрокой synthetic=0 declared=<clinit>,вЛевой,вещь,делает,из
same       AUDIT GROUP CHANGED net.donila.friend.okno.КуклаБори synthetic=0 declared=принять
same       AUDIT GROUP ADDED net.donila.friend.okno.МирВокругБори synthetic=1 declared=
same       AUDIT GROUP CHANGED net.donila.friend.okno.МирВокругБори synthetic=0 declared=долить,залить,свет,что
modified   AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБори synthetic=0 declared=<clinit>,method_7597
modified   AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБори$Броня synthetic=0 declared=method_5437,method_5442,method_5447
same       AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБориМир synthetic=0 declared=прочитать
modified   AUDIT GROUP ADDED net.donila.friend.okno.ОкноБориСервер synthetic=5 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБориСервер synthetic=0 declared=register,вРуках,открыть,послатьМир,тик,чей
same       AUDIT GROUP ADDED net.donila.friend.okno.ОкноБориСущества synthetic=1 declared=
same       AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБориСущества synthetic=0 declared=из,прочитать,снять,снятьЖивое
same       AUDIT GROUP CHANGED net.donila.friend.okno.ОкноБориФигура synthetic=0 declared=из,прочитать
modified   AUDIT GROUP CHANGED net.donila.friend.okno.ЧастицыОкну synthetic=0 declared=смотрит,событие,частицы
same       AUDIT GROUP CHANGED net.donila.friend.perception.Ears synthetic=0 declared=взрывы,взять,есть,найти,небо,рванёт,слушаем
same       AUDIT GROUP CHANGED net.donila.friend.perception.Eyes synthetic=0 declared=exposedFace,inspect,look
same       AUDIT GROUP CHANGED net.donila.friend.perception.Weather synthetic=0 declared=ближний,крыша
modified   AUDIT GROUP ADDED net.donila.friend.place.Book synthetic=0 declared=forget
modified   AUDIT GROUP CHANGED net.donila.friend.place.Book synthetic=0 declared=load,maybeTidy,nearest,nearestOwn,own,since,tidy
modified   AUDIT GROUP ADDED net.donila.friend.place.Watch synthetic=0 declared=changed
same       AUDIT GROUP CHANGED net.donila.friend.place.ЦелитсяВБорю synthetic=1 declared=
same       AUDIT GROUP ADDED net.donila.friend.skills.BoryaProgress synthetic=0 declared=взять,доступен
same       AUDIT GROUP CHANGED net.donila.friend.skills.BoryaProgress synthetic=0 declared=<clinit>,взять,естьЧтоВзять,тик
same       AUDIT GROUP ADDED net.donila.friend.skills.BoryaSkills synthetic=0 declared=<init>,есть
same       AUDIT GROUP ADDED net.donila.friend.skills.BranchPerks synthetic=0 declared=<init>,есть
modified   AUDIT GROUP ADDED net.donila.friend.skills.BranchPoints synthetic=2 declared=<clinit>,<init>,взять,доступен,заработано,заработать,название,оповестить,очки,своя
same       AUDIT GROUP CHANGED net.donila.friend.skills.MineProgress synthetic=0 declared=перваяСказана,плюсРуда,скоро,удача
same       AUDIT GROUP CHANGED net.donila.friend.skills.OpenSkills synthetic=0 declared=закрытьВетку,инструменты,открыть,переключить
new        AUDIT GROUP ADDED net.donila.friend.skills.ProfileContext synthetic=0 declared=<init>,clear,current,pop,push,select,state
new        AUDIT GROUP ADDED net.donila.friend.skills.ProfileContext$State synthetic=0 declared=<init>
same       AUDIT GROUP ADDED net.donila.friend.skills.SkillTiers synthetic=0 declared=сохранить,сохранённая
same       AUDIT GROUP CHANGED net.donila.friend.skills.SkillTiers synthetic=0 declared=<clinit>,есть,повысить,показано,показать,поставить,ступень
modified   AUDIT GROUP ADDED net.donila.friend.skills.WorldSkills synthetic=7 declared=все,держать,назад,под,профиль,прочитать,скопироватьВ,стартовые,статьПустым,тело,чей
modified   AUDIT GROUP CHANGED net.donila.friend.skills.WorldSkills synthetic=1 declared=<clinit>,<init>,get,load,method_75,изменено,новая,открыт,строки,числа
modified   AUDIT GROUP ADDED net.donila.friend.talk.Bubble synthetic=2 declared=trimWaiting
modified   AUDIT GROUP CHANGED net.donila.friend.talk.Bubble synthetic=0 declared=tick,замолчать,лицоКуска,моя,начать,оборвать,сказать,спит,стихнуть,числа
modified   AUDIT GROUP ADDED net.donila.friend.talk.Bubble$Ждёт synthetic=0 declared=<init>,когда
modified   AUDIT GROUP CHANGED net.donila.friend.talk.Bubble$Ждёт synthetic=0 declared=equals,hashCode,toString
same       AUDIT GROUP ADDED net.donila.friend.talk.Lines synthetic=0 declared=прочитатьИз
same       AUDIT GROUP CHANGED net.donila.friend.talk.Lines synthetic=0 declared=<clinit>,load,все,выполнено,группа,летает,обстановка,подарки,про,прочитать,разобрать,реплика,ручной,сМетками,сМеткой,сидит,собрать,тексты,цветы
same       AUDIT GROUP CHANGED net.donila.friend.talk.Lines$Фраза synthetic=0 declared=безИспуга,подставить,текст,тон
modified   AUDIT GROUP ADDED net.donila.friend.talk.Met synthetic=2 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.talk.Met synthetic=0 declared=load,встретил,забыть
modified   AUDIT GROUP CHANGED net.donila.friend.talk.Said synthetic=0 declared=load
same       AUDIT GROUP CHANGED net.donila.friend.talk.Sounds synthetic=0 declared=<clinit>,register,завести
modified   AUDIT GROUP ADDED net.donila.friend.talk.Talk synthetic=0 declared=answerNewest,available,clear
modified   AUDIT GROUP CHANGED net.donila.friend.talk.Talk synthetic=1 declared=answer,begin,buttons,finish,gift,hold,settle,tick
modified   AUDIT GROUP ADDED net.donila.friend.talk.Talk$Line synthetic=0 declared=<init>
modified   AUDIT GROUP CHANGED net.donila.friend.talk.TalkAction synthetic=0 declared=aim,fetch,mine,start,stop,thrown,tick
modified   AUDIT GROUP ADDED net.donila.friend.talk.TalkCommand synthetic=5 declared=новейший
modified   AUDIT GROUP CHANGED net.donila.friend.talk.TalkCommand synthetic=0 declared=register,test
modified   AUDIT GROUP CHANGED net.donila.friend.talk.TalkPanel synthetic=0 declared=alive,lan,query,say,start,stop,take,молчание,страница
same       AUDIT GROUP ADDED net.donila.friend.talk.Язык synthetic=0 declared=<clinit>,<init>,английский,код,словарь,т,установить
same       AUDIT GROUP ADDED net.donila.friend.talk.Язык$1 synthetic=0 declared=<init>
modified   AUDIT GROUP CHANGED net.donila.friend.task.Afar synthetic=0 declared=begin,tick,кого
new        AUDIT GROUP ADDED net.donila.friend.task.AnimalPairFeeding synthetic=0 declared=<init>,compatible,eligible,feed,find
new        AUDIT GROUP ADDED net.donila.friend.task.AnimalPairFeeding$Pair synthetic=0 declared=<init>,equals,first,firstSlot,hashCode,second,secondSlot,toString
modified   AUDIT GROUP CHANGED net.donila.friend.task.Ashore synthetic=0 declared=begin,tick
modified   AUDIT GROUP CHANGED net.donila.friend.task.BedCarry synthetic=0 declared=begin,tick,дошёл,идти,поставить
same       AUDIT GROUP CHANGED net.donila.friend.task.BedShelter synthetic=0 declared=tick,вСтолбе,годится,кольца,место,наКольце,уДвери,уНеудачи
new        AUDIT GROUP ADDED net.donila.friend.task.BehaviorMining synthetic=0 declared=<init>,breakExpected,breakOre,canChange,placeFromBag
new        AUDIT GROUP ADDED net.donila.friend.task.BehaviorMining$OreResult synthetic=1 declared=<clinit>,<init>,valueOf,values
new        AUDIT GROUP ADDED net.donila.friend.task.BehaviorTicks synthetic=0 declared=<init>,advance,run
new        AUDIT GROUP ADDED net.donila.friend.task.BehaviorTicks$Stage synthetic=1 declared=<clinit>,<init>,valueOf,values
modified   AUDIT GROUP ADDED net.donila.friend.task.Boom synthetic=4 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.task.Boom synthetic=0 declared=begin,tick,бах,вздрогнуть,видит,горит,грохнуло,ещёГрохнуло,игрок,кКровати,кровать,лицоПоКуску,найтиУкрытие,нашФитиль,обстановка,опасноРядом,отпрыгнуть,прочь,прятаться,смотритНаВзрыв,уРеки,увидел,фитиль
same       AUDIT GROUP CHANGED net.donila.friend.task.Breach synthetic=0 declared=изнутри,итог,найти,улица
modified   AUDIT GROUP ADDED net.donila.friend.task.Bunker synthetic=1 declared=requiredCells,готов
modified   AUDIT GROUP CHANGED net.donila.friend.task.Bunker synthetic=0 declared=<init>,оттолкнуть,расчёт,строить,учесть,чтоЛомать
modified   AUDIT GROUP ADDED net.donila.friend.task.Burrow synthetic=0 declared=cancelDigging,cancelMovement,cleanup,clearDig,открыть
modified   AUDIT GROUP CHANGED net.donila.friend.task.Burrow synthetic=0 declared=tick,блоков,вДом,вСтену,вниз,выкопать,выпадет,дошёл,закрывает,заходит,идёт,копает,копаетДом,лицомКВыходу,лучшийДля,местаДома,никого,поставить,серединаДома,сухо,твёрдое
modified   AUDIT GROUP ADDED net.donila.friend.task.Burrow$ExitResult synthetic=1 declared=<clinit>,<init>,valueOf,values
modified   AUDIT GROUP ADDED net.donila.friend.task.Burrow$Ход synthetic=0 declared=inWorld
new        AUDIT GROUP ADDED net.donila.friend.task.CombatMemory synthetic=3 declared=<init>,companionHit,creeper,damage,death,entry,expectedExplosion,expire,forget,playerHit
new        AUDIT GROUP ADDED net.donila.friend.task.CombatMemory$Credit synthetic=0 declared=<init>,companion,equals,hashCode,owner,toString
new        AUDIT GROUP ADDED net.donila.friend.task.CombatMemory$Entry synthetic=0 declared=<init>
new        AUDIT GROUP ADDED net.donila.friend.task.ContainerVisit synthetic=0 declared=<init>,close,intact,inventory,open,same
modified   AUDIT GROUP ADDED net.donila.friend.task.Enemies synthetic=8 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.task.Enemies synthetic=3 declared=tick,ближеДругой,ближний,вДоме,выбратьКогоСтеречь,забыть,замеритьХод,заметил,злой,злойРядом,злыеУ,знаетКого,наТебя,нацелился,неспокойный,новый,подходит,почемуНеСтережёт,присмотр,про,рядом,слышноНевидных,слышуНевидного,стеречьГлазами,стрелок,уНоры,услышан,шипит
modified   AUDIT GROUP ADDED net.donila.friend.task.Faint synthetic=1 declared=stopFleeTrip
modified   AUDIT GROUP CHANGED net.donila.friend.task.Faint synthetic=0 declared=<init>,begin,end,tick,лежит,прочь,прятаться,убегать,угроза,упасть
modified   AUDIT GROUP CHANGED net.donila.friend.task.Fear synthetic=0 declared=claims,tick,испугаться,куда,назадВПрыжке,страшный,телом,шагНазад
modified   AUDIT GROUP ADDED net.donila.friend.task.Fight synthetic=12 declared=combatPlayer,confirmRangedHit,fighting,memory,ownerDamage,record,порывВетра
modified   AUDIT GROUP CHANGED net.donila.friend.task.Fight synthetic=0 declared=<clinit>,<init>,begin,claims,register,tick,боком,бросил,бьёт,вТолпе,вЯме,вражда,выстрел,держатьСпереди,ждалВзрыва,забыть,злыхНет,кого,летит,луком,мимо,наЛинии,наНегоВПути,опыт,отТолпы,отскочить,победил,подойти,помочь,прыгнуть,размах,ударить,уклоняется
modified   AUDIT GROUP ADDED net.donila.friend.task.Foe synthetic=4 declared=abandonBlockedExit
modified   AUDIT GROUP CHANGED net.donila.friend.task.Foe synthetic=0 declared=<init>,begin,end,tick,бежать,бежатьЕсли,бежитКТебе,вКомнате,вНоре,вУкрытии,выбрать,вызыватель,выкапывается,вылезКТебе,выходит,грохнуло,домСтоит,досмотрел,дыра,заСпиной,загнан,закрытьЕсли,замеритьТебя,заметилМетки,зарылся,зарыться,злойСзади,злойУСтолба,игрок,кДвери,кТебе,комнатаГде,комнатыРядом,кудаДома,лежит,можноВДраку,наСтолб,наСтолбе,неМимо,небо,обход,опасноДома,освежитьДом,отКрипера,отдатьМобов,откопали,отходитОтВызывателя,послать,послеУдараДома,пробита,провожаешь,прочь,прочьОт,проёмК,проёмы,прячется,прячетсяЗа,пятится,пятиться,рядомСТобой,сброс,своюДверь,сидитДома,сказатьКакДоехал,слезает,смотритНаЗлого,стрелаНаБегу,строитКоробку,тыУ,уКомнаты,уТебя,убегает,ударНеСбивает,укрытие,щитОтКрипера
modified   AUDIT GROUP CHANGED net.donila.friend.task.Foe$Поиск synthetic=0 declared=<init>
modified   AUDIT GROUP ADDED net.donila.friend.task.Follow synthetic=0 declared=resetTargetMemory,validPlayer
modified   AUDIT GROUP CHANGED net.donila.friend.task.Follow synthetic=0 declared=aimAt,begin,claims,done,end,look,mine,tick,водаНадТобой,вперёдВТоннеле,глазаВТоннеле,наХоду,рядом,самСтоит,сверитьДорогу,стоитСТобой,столбКТебе
new        AUDIT GROUP ADDED net.donila.friend.task.FollowMovement synthetic=0 declared=<init>,followTask,mayRecover,target
new        AUDIT GROUP ADDED net.donila.friend.task.FurnaceVisit synthetic=0 declared=<init>,open,resolve
same       AUDIT GROUP CHANGED net.donila.friend.task.Gaze synthetic=0 declared=at,вбокДо,отпустить
modified   AUDIT GROUP CHANGED net.donila.friend.task.Grumble synthetic=0 declared=tick
modified   AUDIT GROUP CHANGED net.donila.friend.task.Hide synthetic=0 declared=begin,tick,сТобойПрячется,сухо,сухоУТебя
modified   AUDIT GROUP CHANGED net.donila.friend.task.HomeIdle synthetic=0 declared=begin,tick,знаетЗлых
same       AUDIT GROUP CHANGED net.donila.friend.task.Idle synthetic=0 declared=shuffle,tick
new        AUDIT GROUP ADDED net.donila.friend.task.LongFollowNavigation synthetic=0 declared=<init>,ownsWalk,release,tick
new        AUDIT GROUP ADDED net.donila.friend.task.MineThreatMemory synthetic=0 declared=<init>,bind,cached,clear,invalidateReachability,passages,remember
new        AUDIT GROUP ADDED net.donila.friend.task.MineThreatMemory$Reach synthetic=0 declared=<init>,age,equals,from,hashCode,reachable,target,toString
new        AUDIT GROUP ADDED net.donila.friend.task.MineThreatMemory$Retreat synthetic=0 declared=<init>
modified   AUDIT GROUP ADDED net.donila.friend.task.NothingToDo synthetic=0 declared=walkTo
modified   AUDIT GROUP CHANGED net.donila.friend.task.NothingToDo synthetic=0 declared=afterRest,arrive,notice,player,quit,reached,tick,visit,wanderSpot,ближайшийЗверь,гдеВстать,догнать,думать,зверьПоглазеть,зверьРядом,кПриметному,кудаСмотришь,лицоПоКуску,поПросьбе,поворачивается,поглядывать,пойти,слушает,стоятьУ,тудаЖе
new        AUDIT GROUP ADDED net.donila.friend.task.PendingReturns synthetic=2 declared=<init>,accept,contains,deliver,dropOnDeath,hasRoom,load,release,reserve,save,send,snapshot,storeProduced,tick
new        AUDIT GROUP ADDED net.donila.friend.task.PendingReturns$Entry synthetic=0 declared=<init>,recipient,stack
modified   AUDIT GROUP CHANGED net.donila.friend.task.Pickup synthetic=0 declared=<init>,begin,claims,done,end,tick
modified   AUDIT GROUP ADDED net.donila.friend.task.Pillar synthetic=0 declared=abandon,abandoned,recordPlaced
modified   AUDIT GROUP CHANGED net.donila.friend.task.Pillar synthetic=1 declared=<init>,вверх,под,прыжок,разобрать,строить,ступенька
same       AUDIT GROUP CHANGED net.donila.friend.task.RainTalk synthetic=0 declared=tick,бросить,добежал,есть,занятКроватью,лицоПоКуску,негде,снег,сценка,улица
same       AUDIT GROUP CHANGED net.donila.friend.task.Shelter synthetic=0 declared=tick,вДоме,вСтолбе,вглубь,выход,кольца,наКольце,печка,печкаДома,подЛиствой,следующий,сухихВокруг,сухоТут,уНеудачи,шагнуть
new        AUDIT GROUP ADDED net.donila.friend.task.ShelterMemory synthetic=0 declared=<init>,blockedExit,clear,dimension,exitBlocked,forget,load,matches,mayOpen,positions,record,resetExitAttempt,retryExit,save
same       AUDIT GROUP CHANGED net.donila.friend.task.Sights synthetic=0 declared=around,scan,видитЧасть,видитЧастьСпереди,видноВКлетке,видноЧасть,приметное,точки
modified   AUDIT GROUP ADDED net.donila.friend.task.Sleep synthetic=7 declared=rank
modified   AUDIT GROUP CHANGED net.donila.friend.task.Sleep synthetic=0 declared=begin,claims,doing,end,tick,близко,вместо,ворчать,ворчитСтоя,гнать,естьГдеЛечь,ждётРядом,занявший,кому,кудаЛечь,лечь,ломать,любаяРядом,мирГроза,монстрУКровати,неДошёл,парная,пожелать,пораСпать,разбудить,свободна,сказатьЖителю,спитДолго,тыЛёг,тыЛёгРядом,тыУшёл,уступилИдти,уступить
same       AUDIT GROUP CHANGED net.donila.friend.task.Spots synthetic=0 declared=aside,ground,near,wander
same       AUDIT GROUP CHANGED net.donila.friend.task.Survey synthetic=0 declared=вдаль,наПриметное,наугад,новаяСторона,отСтены,подНоги,приметное,сзади
modified   AUDIT GROUP ADDED net.donila.friend.task.Task synthetic=0 declared=rank
new        AUDIT GROUP ADDED net.donila.friend.task.TaskBackoff synthetic=0 declared=<init>,advance,available,failed
new        AUDIT GROUP ADDED net.donila.friend.task.TaskOrder synthetic=0 declared=<init>,completed,refresh
modified   AUDIT GROUP ADDED net.donila.friend.task.TaskRegistry synthetic=0 declared=<init>,all
modified   AUDIT GROUP ADDED net.donila.friend.task.Tasks synthetic=5 declared=checkCompletion,ending,execute,failed,find,finish,movementRequester,observeNeeds,recordFailure,select
modified   AUDIT GROUP CHANGED net.donila.friend.task.Tasks synthetic=0 declared=<init>,drop,forBorya,now,tick,ведётВТоннеле,прервать,стоитЗаТобой
modified   AUDIT GROUP ADDED net.donila.friend.task.Teleport synthetic=5 declared=memory
modified   AUDIT GROUP CHANGED net.donila.friend.task.Teleport synthetic=0 declared=<clinit>,tick,безопасно,ближний,вМир,выбраться,домой,заСпину,кТебе,кТебеНетДороги,куда,наБегуМожно,наверх,окноОткрыто,отказ,перенести,поближе,тыБежишь,цена,ценаВнизу
new        AUDIT GROUP ADDED net.donila.friend.task.TeleportMemory synthetic=0 declared=<init>,forContext
new        AUDIT GROUP ADDED net.donila.friend.task.TeleportMemory$Sample synthetic=0 declared=<init>,equals,hashCode,player,position,tick,toString
modified   AUDIT GROUP ADDED net.donila.friend.task.Tell synthetic=0 declared=validPlayer
modified   AUDIT GROUP CHANGED net.donila.friend.task.Tell synthetic=0 declared=aimAt,begin,done,end,look,tick,блоки,видна,видный,гдеВстать,дошёл,какиеВещи,комнату,осмотреться,постройку,середина,уПостройки
modified   AUDIT GROUP ADDED net.donila.friend.task.Threat synthetic=1 declared=companionPlayer,present,validTarget
modified   AUDIT GROUP CHANGED net.donila.friend.task.Threat synthetic=0 declared=наНас,угроза,цель
same       AUDIT GROUP CHANGED net.donila.friend.task.TiredTalk synthetic=0 declared=tick
modified   AUDIT GROUP CHANGED net.donila.friend.task.Watched synthetic=0 declared=tick,смотритНа
same       AUDIT GROUP CHANGED net.donila.friend.task.Water synthetic=0 declared=tick,вода,вылез,капать,капля,лицоПоКуску,мокнуть,наБерегу,плюхнулся
modified   AUDIT GROUP ADDED net.donila.friend.task.Wood synthetic=11 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.task.Wood synthetic=0 declared=begin,claims,end,tick,бросьКубик,бросьТебе,брёвенВСундуке,вСундук,вернутьНеУмею,вернутьСвои,взятьТопор,влезетЧтоНесёт,выбрать,вышеЕсть,гдеСтоять,гдеСухо,деревоКончилось,достать,естьКрыша,естьМесто,игрок,идти,изПамяти,изСундука,искать,крафт,лесПоКарте,местоДляСтолба,можноСтоять,мостик,наПути,назадПоМосту,начатьПрыжок,неДерево,нетДеревьев,отдастСейчас,отдать,подобранное,подойти,подойтиРаз,помочьПоКнопке,послать,поставить,прыжок,пусто,разобратьСЗемли,рядомСНизом,своиВМешке,себе,сказатьПроДерево,сколькоНеБрёвен,следующееБревно,слез,спуск,срубил,сундукВДоме,твоёСтоит,удар,чемСтавить
new        AUDIT GROUP ADDED net.donila.friend.task.WorkBlockMemory synthetic=1 declared=<init>,clear,forget,load,matches,record,save
modified   AUDIT GROUP CHANGED net.donila.friend.task.Блоки synthetic=0 declared=begin,claims,done,tick,вЯщик,видно,копаетРядомСТобой,копаетТут,копать,место,местоЕсть,подойти,положить,сундукДома,тыУшёл,уСундука,чтоДома
modified   AUDIT GROUP ADDED net.donila.friend.task.Броски synthetic=1 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.task.Броски synthetic=0 declared=ближнийПодарок,глядеть,мусорРядом,просьба,тик,угол,этоТебе
modified   AUDIT GROUP CHANGED net.donila.friend.task.Вернуть synthetic=0 declared=<init>,begin,done,end,tick,кинуть,сказать,убратьИзРуки
same       AUDIT GROUP CHANGED net.donila.friend.task.Вылазка synthetic=0 declared=дальше,рядомСШахтой
modified   AUDIT GROUP ADDED net.donila.friend.task.Голод synthetic=4 declared=snackMatches
modified   AUDIT GROUP CHANGED net.donila.friend.task.Голод synthetic=0 declared=tick,дали,кусочекЖдёт
modified   AUDIT GROUP ADDED net.donila.friend.task.Готовит synthetic=0 declared=<clinit>,<init>,begin,claims,doing,done,end,name,rank,takeBatch,tick,естьСырое,подошёл,положить,сырое,сырьяБольше
modified   AUDIT GROUP ADDED net.donila.friend.task.Готовит$Шаг synthetic=1 declared=<clinit>,<init>,valueOf,values
same       AUDIT GROUP CHANGED net.donila.friend.task.ГрустьОКирке synthetic=0 declared=begin,claims,tick
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДелаетВещи synthetic=0 declared=begin,claims,done,end,tick,верни,верстак,взятьДерево,взятьЖелезо,взятьКамень,взятьУголь,делаетРядомСТобой,железо,железоПотом,железоСрочно,наУлице,очередь,подойти,показ,положитьДерево,решить,тыУшёл,уСебя,уСундука,щелчок
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДеревянныеВещи synthetic=0 declared=вДоски,вПалки,вСундуках,верстакРядом,влезет,вынуть,вынутьКамень,гдеВстать,готоваяВ,досокНа,досокНаНабор,ждутКамня,забратьВерстак,камняВСундуках,можноПоставить,мои,наДерево,нужныВсегда,поставитьВерстак,сделаетИз,сделать,сделатьВерстак,сундукКуда,сундукС,сундукиДома,тыРядом
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДеревянныеВещи$Вещь synthetic=0 declared=из
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДержитРыбу synthetic=0 declared=end,tick,смотреть,тыПошёл
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДержитЦенное synthetic=0 declared=<init>,begin,end
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДоСундука synthetic=0 declared=закрыть,начать,тик
modified   AUDIT GROUP ADDED net.donila.friend.task.Добывает synthetic=9 declared=находка
modified   AUDIT GROUP CHANGED net.donila.friend.task.Добывает synthetic=0 declared=<clinit>,begin,claims,doing,done,end,name,tick,бить,вес,зажечь,кЦели,показать,показывает,стоя,убратьПоказ
modified   AUDIT GROUP CHANGED net.donila.friend.task.Добывает$1 synthetic=0 declared=<clinit>
modified   AUDIT GROUP ADDED net.donila.friend.task.ДобычаПоЗаказу synthetic=2 declared=<init>,begin,claims,done,end,name,rank,tick,блок,владелец,искать,начатьПоиск,отдатьДобытое,сброситьУдар,убратьЦель
same       AUDIT GROUP ADDED net.donila.friend.task.Дозор synthetic=1 declared=<init>,begin,claims,done,end,name,rank,tick
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДолгийБег synthetic=0 declared=tick,вместе
same       AUDIT GROUP CHANGED net.donila.friend.task.ДомЖителя synthetic=0 declared=найти
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДомойПешком synthetic=0 declared=пойти
same       AUDIT GROUP CHANGED net.donila.friend.task.Дорога synthetic=0 declared=обойти
modified   AUDIT GROUP ADDED net.donila.friend.task.ДругойМир synthetic=3 declared=applyPending,mayTransition,перейти
modified   AUDIT GROUP CHANGED net.donila.friend.task.ДругойМир synthetic=1 declared=<init>,load,save,tick,держим,дорогаДомой,отпустить,подключить,радоватьсяПобеде,тыПерешёл
modified   AUDIT GROUP CHANGED net.donila.friend.task.ЖелезныеВещи synthetic=0 declared=вСундуках,нужен,оставитьСебе,посчитать,сделать,цель
modified   AUDIT GROUP ADDED net.donila.friend.task.Животноводство synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,дальность,рядом,уровень
same       AUDIT GROUP ADDED net.donila.friend.task.ЗаСаженцами synthetic=1 declared=
same       AUDIT GROUP CHANGED net.donila.friend.task.ЗаСаженцами synthetic=0 declared=begin,claims,done,end,tick
same       AUDIT GROUP ADDED net.donila.friend.task.ЗаказДобычи synthetic=0 declared=<init>,load,save,активен,блок,добыл,добыто,надо,начать,сбросить,хозяин
modified   AUDIT GROUP ADDED net.donila.friend.task.Замурован synthetic=0 declared=loadDeparture,saveDeparture,validDeparture
modified   AUDIT GROUP CHANGED net.donila.friend.task.Замурован synthetic=0 declared=<init>,begin,claims,done,end,tick,вПроходе,ворчать,выходит,держать,держу,закладЗаметил,закрывший,закрылСверху,злойРядом,конецИстории,крыша,кто,лаваУ,ломает,можноВыкопать,наверху,началоИстории,обойти,поближе,простил,следующий,снова,стены,уйти,укрытие,уходит,уходить
same       AUDIT GROUP CHANGED net.donila.friend.task.ЗапасБлоков synthetic=0 declared=всего,заДверью,место,найтиМесто,обход,отКраяДома,подарок,прочитать,снаружиВстать,считатьРядом,считатьТут,тик,ямаУВхода
same       AUDIT GROUP CHANGED net.donila.friend.task.ЗапасБлоков$Яма synthetic=0 declared=годных,можноКопать,следующая,снять,уНог
same       AUDIT GROUP CHANGED net.donila.friend.task.ЗапасДерева synthetic=0 declared=просит,считатьДелатьРядом,считатьКамняРядом,тик
modified   AUDIT GROUP ADDED net.donila.friend.task.ЗапасЖелеза synthetic=1 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.task.ЗапасЖелеза synthetic=0 declared=каменьНаПечку,наказать,подобрал,подобратьСЗемли,следить,снять,тик
modified   AUDIT GROUP ADDED net.donila.friend.task.Земледелие synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,дальность,культура,найти,посадить,семена,уровень
modified   AUDIT GROUP ADDED net.donila.friend.task.ЗлойВШахте synthetic=2 declared=ходыЕсть
modified   AUDIT GROUP CHANGED net.donila.friend.task.ЗлойВШахте synthetic=0 declared=блоков,вСчёт,дойдёт,заСтеной,заложить,злойУ,злыхРядом,искать,кудаБежать,лаз,многоЗлых,наБегу,неДобежал,открыта,отстали,пешком,свои,сечение,стена,ходЗлых
modified   AUDIT GROUP CHANGED net.donila.friend.task.ИграетСКристаллами synthetic=0 declared=begin,tick,дальше,подойти,следующий
same       AUDIT GROUP ADDED net.donila.friend.task.Инвентарь synthetic=1 declared=
same       AUDIT GROUP CHANGED net.donila.friend.task.Инвентарь synthetic=0 declared=неВлезло,подбор,ты
modified   AUDIT GROUP CHANGED net.donila.friend.task.Инструмент synthetic=0 declared=<init>,begin,вРуку,сказать,убратьИзРуки
modified   AUDIT GROUP ADDED net.donila.friend.task.Инструменты synthetic=6 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.task.Инструменты synthetic=0 declared=<init>,всеНаПерерыве,выбрать,вынуть,есть,кинуть,метки,некудаИскать,пачка,принять,прочитать,сохранить,тик
modified   AUDIT GROUP ADDED net.donila.friend.task.КБлоку synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick
modified   AUDIT GROUP CHANGED net.donila.friend.task.КСундуку synthetic=0 declared=закрыть,начать,подойти,тик
modified   AUDIT GROUP ADDED net.donila.friend.task.Кирка synthetic=4 declared=learnFromOre,saturatedAdd,подИгроком
modified   AUDIT GROUP CHANGED net.donila.friend.task.Кирка synthetic=1 declared=<init>,load,tick,вместе,водаУ,гдеВстать,гдеВстатьБезЛуча,гдеСтоит,гдеСтроить,годнаПомеха,добыл,докопал,дотянется,естьХозяйкина,естьЧем,жилаНадЛавой,заслон,искать,лаваУ,местоУЛавы,можноПодСобой,мояЖила,опасныеКлетки,осталось,осталосьОткрыто,отдал,открыт,подключить,показная,помеха,пораУчиться,почемуОсталсяБлок,решитьЖилу,рудаЛи,рудноеУНего,своя,сколькоУНего,следующий,сломалась,снятьЗапретыПоМесту,ты,тыВскрылНедавно,тыДобыл,тыПоставилКровать
same       AUDIT GROUP CHANGED net.donila.friend.task.КопаетКамень synthetic=0 declared=begin,claims,done,tick,годна,естьЧтоКопать,копаетРядомСТобой,лесенкаДома,лесенкаРядом,подойти,попробовать,спланировать,стороны,тыУшёл
same       AUDIT GROUP CHANGED net.donila.friend.task.Лаз synthetic=0 declared=жарко,наЗемле,пол,собрать,считать,шаг
modified   AUDIT GROUP CHANGED net.donila.friend.task.Лишнее synthetic=0 declared=вЯщик,выкинуть,забит,лишнее,мест,местоЕсть,положить,своё,сундук,цел
modified   AUDIT GROUP ADDED net.donila.friend.task.ЛутаетДанж synthetic=1 declared=<init>,begin,claims,done,eligible,end,findChest,name,player,rank,tick,validRecipient,вДанже
modified   AUDIT GROUP ADDED net.donila.friend.task.Маршрут synthetic=0 declared=<init>,begin,canTravel,claims,done,end,name,owner,rank,tick
modified   AUDIT GROUP ADDED net.donila.friend.task.Мастерская synthetic=0 declared=показать
modified   AUDIT GROUP CHANGED net.donila.friend.task.Мастерская synthetic=0 declared=<init>,вЛапуЛучшую,подойти,тик,убратьПоказ
same       AUDIT GROUP CHANGED net.donila.friend.task.НоваяКирка synthetic=0 declared=begin,end,tick,какую
modified   AUDIT GROUP CHANGED net.donila.friend.task.ОтдаётРуду synthetic=0 declared=done,tick
modified   AUDIT GROUP ADDED net.donila.friend.task.Оффлайн synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,игрокРядом
modified   AUDIT GROUP ADDED net.donila.friend.task.Печка synthetic=4 declared=дляЕды,свободнаЕда,свободнаяРядомЕда,тутЕда
modified   AUDIT GROUP CHANGED net.donila.friend.task.Печка synthetic=0 declared=<clinit>,горит,естьЧемТопить,забрать,ктоСломал,ктоУПечки,положитьРуду,поставить,свободна,свободнаяРядом,сделать,сломал,топить,тут,чегоБольше
modified   AUDIT GROUP CHANGED net.donila.friend.task.Плавильня synthetic=0 declared=подойти,тик
same       AUDIT GROUP CHANGED net.donila.friend.task.ПоТоннелю synthetic=0 declared=клетка,путьМимо,сбоку,соседи
modified   AUDIT GROUP ADDED net.donila.friend.task.ПодЗемлёй synthetic=17 declared=candidateRecipient,изВыкопанного,тыВыкопал
modified   AUDIT GROUP CHANGED net.donila.friend.task.ПодЗемлёй synthetic=2 declared=load,save,tick,ближнийВЖиле,ближняя,взятьСейчас,виденЗверь,видит,видноЕго,видноЕщё,живое,жила,искатьОброненное,капли,ктоЭто,лаваЗаСтеной,лаваМетки,лаваНаЛуче,лаваТебеВидна,можноНазвать,осмотреть,отдать,подобрал,показГоден,предупредить,приметы,рудное,сказатьПроЗлого,следитьНаверху,темно,темнотаБлиже,ты,тыДляРуды,услышал
modified   AUDIT GROUP ADDED net.donila.friend.task.ПодЗемлёй$Выкопал synthetic=0 declared=<init>,player,world
modified   AUDIT GROUP CHANGED net.donila.friend.task.ПодЗемлёй$Выкопал synthetic=0 declared=equals,hashCode,toString
modified   AUDIT GROUP ADDED net.donila.friend.task.ПодбираетРуду synthetic=0 declared=matchesPickup,recipient
modified   AUDIT GROUP CHANGED net.donila.friend.task.ПодбираетРуду synthetic=0 declared=begin,claims,done,end,tick
modified   AUDIT GROUP ADDED net.donila.friend.task.Поесть synthetic=3 declared=observe,reserveFood,взятьЕду,можноДать,можноОтдать,сырое
modified   AUDIT GROUP CHANGED net.donila.friend.task.Поесть synthetic=0 declared=<init>,begin,claims,done,end,tick,брошено,вМешке,взятьОружие,выбрать,дали,догнать,едаВместе,еды,есть,ждать,загон,заказ,запас,идтиДалеко,кБрошенному,кСундуку,кого,ктоЗабрал,ктоНибудь,найтиЗверя,начатьЕсть,неДостать,обходить,ответ,отдать,отдатьНазад,отложенное,плохая,подбирать,подойти,поел,показать,попутно,просилБыКусочек,просить,рядом,смотреть,снять,сундукСЕдой,ударить
modified   AUDIT GROUP CHANGED net.donila.friend.task.ПоказываетРуду synthetic=0 declared=begin,tick,клеткаУРуды
modified   AUDIT GROUP CHANGED net.donila.friend.task.Получил synthetic=0 declared=begin,end,сказать
modified   AUDIT GROUP CHANGED net.donila.friend.task.ПослеСна synthetic=0 declared=begin,claims,tick,естьКровать,кинуть,показать,снять,убрать
modified   AUDIT GROUP ADDED net.donila.friend.task.Постройка synthetic=0 declared=matches,положил
modified   AUDIT GROUP CHANGED net.donila.friend.task.Постройка synthetic=0 declared=<init>,load,save,забыть,положил
same       AUDIT GROUP CHANGED net.donila.friend.task.Постройки synthetic=3 declared=tick,вЖеоде,видные,вместе,дно,заметил,играть,испытанияИХранилища,кристаллы,кусок,лаваВнизу,лезут,линияРельсов,найтиПортал,начато,обрыв,огромная,осмотреть,отметитьВход,портал,проСпавнер,рельсы,сказатьЧтоВидит,спавнерСломан,темницаЧиста,тыУЖеоды,уСпавнера,цели,чейСпавнер
modified   AUDIT GROUP CHANGED net.donila.friend.task.Посылка synthetic=0 declared=к,кТебе
modified   AUDIT GROUP CHANGED net.donila.friend.task.Прислушивается synthetic=0 declared=tick,место
modified   AUDIT GROUP CHANGED net.donila.friend.task.ПроситКусочек synthetic=0 declared=claims,tick
same       AUDIT GROUP CHANGED net.donila.friend.task.ПроситсяВШахту synthetic=0 declared=tick,идти
same       AUDIT GROUP CHANGED net.donila.friend.task.ПроситсяДнём synthetic=0 declared=tick,идти
same       AUDIT GROUP CHANGED net.donila.friend.task.ПроситсяНочью synthetic=0 declared=tick,идти
modified   AUDIT GROUP CHANGED net.donila.friend.task.Разглядывает synthetic=0 declared=begin,tick,подойти,целиВПещере
same       AUDIT GROUP CHANGED net.donila.friend.task.Разгрузиться synthetic=0 declared=claims,end,tick
same       AUDIT GROUP CHANGED net.donila.friend.task.Разгрузка synthetic=0 declared=claims,end,tick
modified   AUDIT GROUP ADDED net.donila.friend.task.Разобрать synthetic=1 declared=
modified   AUDIT GROUP CHANGED net.donila.friend.task.Разобрать synthetic=0 declared=claims,end,tick,видно,дойдёт,место,наверху,новая,оставить,отОпоры,отложить,падать,следующий,что
modified   AUDIT GROUP ADDED net.donila.friend.task.Роща synthetic=3 declared=неДойти,плохое
modified   AUDIT GROUP CHANGED net.donila.friend.task.Роща synthetic=0 declared=<init>,взять,годно,дляОтметки,заход,клетка,листваВисит,лунка,место,местоЕсть,надо,найти,план,посадить,прочитать,снять,собрал,сохранить,сундукСМестом,сундукССаженцами,сундуки,тик,тёмныйРядом
modified   AUDIT GROUP ADDED net.donila.friend.task.Роща$Плохое synthetic=0 declared=<init>,equals,hashCode,toString,когда,место
modified   AUDIT GROUP ADDED net.donila.friend.task.РудаВСундук synthetic=0 declared=закрыть
modified   AUDIT GROUP CHANGED net.donila.friend.task.РудаВСундук synthetic=0 declared=begin,claims,done,end,tick,дальше,местоЕсть,нести,положить,род,сундук
modified   AUDIT GROUP ADDED net.donila.friend.task.РудуТебе synthetic=0 declared=validRecipient
modified   AUDIT GROUP CHANGED net.donila.friend.task.РудуТебе synthetic=0 declared=done,tick,кинуть,нажал
same       AUDIT GROUP CHANGED net.donila.friend.task.Рыба synthetic=0 declared=подобрал
modified   AUDIT GROUP ADDED net.donila.friend.task.Рыбалка synthetic=1 declared=<init>,begin,claims,done,end,name,rank,returnCooked,tick,validWater,естьУдочка,найтиВоду,свой
same       AUDIT GROUP ADDED net.donila.friend.task.СажаетРощу synthetic=0 declared=сказатьНеДойти
same       AUDIT GROUP CHANGED net.donila.friend.task.СажаетРощу synthetic=0 declared=<init>,claims,done,end,tick,пошёл
same       AUDIT GROUP ADDED net.donila.friend.task.Сажалка synthetic=0 declared=запланировано
same       AUDIT GROUP CHANGED net.donila.friend.task.Сажалка synthetic=0 declared=начать,сброс,тик
same       AUDIT GROUP CHANGED net.donila.friend.task.СаженцыВСундук synthetic=0 declared=claims,end,tick
modified   AUDIT GROUP CHANGED net.donila.friend.task.СамВШахту synthetic=0 declared=claims,end,tick,бить,ближняяЦелая,вниз,вокруг,вход,вылазка,гость,готовить,добывать,естьЕда,идти,кончитьДобычу,копатьСтупень,копнуть,край,лазом,наверх,назадСчитан,найтиМесто,отЗлых,послеОпасности,почемуНет,рядом,сторож,уДыры,удар,чинитьПол,этаж
same       AUDIT GROUP CHANGED net.donila.friend.task.СамПросится synthetic=0 declared=tick,безДела,вчераВШахте,дралисьЭтойНочью,жребий,жребийНочи,оповестить,попросилсяНочью,пораВШахту,пораДраться,прошлойНочьюДрались,тренировочнаяНочь
modified   AUDIT GROUP ADDED net.donila.friend.task.СвояШахта synthetic=0 declared=loadRecent
modified   AUDIT GROUP CHANGED net.donila.friend.task.СвояШахта synthetic=0 declared=load,save,tick,ближняя,былТут,гдеЯ,запретить,засыпатьИЗабыть,обрезать,опасноБлиже,послеДождяПроверить,согнал,ценаОпасности,этажГде
modified   AUDIT GROUP CHANGED net.donila.friend.task.СвояШахта$Поход synthetic=0 declared=выкопал,набрал,перенестиВниз
modified   AUDIT GROUP CHANGED net.donila.friend.task.СвояШахта$Этаж synthetic=0 declared=load,клетки,коридорГде,прошёл,следующий
same       AUDIT GROUP ADDED net.donila.friend.task.Скука synthetic=0 declared=<init>,begin,claims,done,end,name,rank,tick,идтиПоКругу
modified   AUDIT GROUP ADDED net.donila.friend.task.Следит synthetic=1 declared=resetPlayer,твойБлок
modified   AUDIT GROUP CHANGED net.donila.friend.task.Следит synthetic=0 declared=tick
modified   AUDIT GROUP ADDED net.donila.friend.task.Снаряжение synthetic=0 declared=canUseRanged,dropPendingReturns,loadReturns,returns,saveReturns,вернутьСейчас,естьДальнееОружие,навыкАрбалета,умеетБроню,умеетОружие
modified   AUDIT GROUP CHANGED net.donila.friend.task.Снаряжение synthetic=0 declared=<init>,бонус,вРуку,вернутьСейчас,видБрони,видМеча,достатьЛук,достатьЩит,есть,естьБроня,естьМеч,лучшийЛук,лучшийМеч,минусСтрела,навыкЛука,надеть,найти,незеритВесь,обратно,отдатьОбратно,очкиБрони,подарок,подарокЛук,подержатьИВернуть,показать,ступеньБрони,ступеньМеча,тик,убратьЛук,умеетБронюДо,умеетЛук,умеетМечДо,умеетМечом,умеетПрыжок,умеетРазмах,уронБезЧар
modified   AUDIT GROUP ADDED net.donila.friend.task.Снаряжение$Обратно synthetic=0 declared=<init>,entry
modified   AUDIT GROUP CHANGED net.donila.friend.task.Снаряжение$Обратно synthetic=0 declared=equals,hashCode,toString,что
modified   AUDIT GROUP ADDED net.donila.friend.task.Строит synthetic=2 declared=<init>,begin,claims,done,eligible,end,matches,materialSlot,name,pause,placeElement,rank,stopOwned,tick,блокДля,гдеЕсть,готово,добыть,естьРесурс,первыйСломанный,потратить,сундук,счёт,ящикДля
same       AUDIT GROUP CHANGED net.donila.friend.task.Теснота synthetic=0 declared=подЗемлёй,узко
same       AUDIT GROUP CHANGED net.donila.friend.task.Трасса synthetic=0 declared=жарПосле,наложилась,собрать,сторона,считать,шаг
same       AUDIT GROUP CHANGED net.donila.friend.task.Тушится synthetic=0 declared=begin,claims,куда,следующая
same       AUDIT GROUP CHANGED net.donila.friend.task.УВхода synthetic=0 declared=tick,смерить
same       AUDIT GROUP CHANGED net.donila.friend.task.Уверенность synthetic=0 declared=вес,метки,стрелкиВСчёте
same       AUDIT GROUP CHANGED net.donila.friend.task.Уступает synthetic=0 declared=claims,tick,пойти,стройка
modified   AUDIT GROUP ADDED net.donila.friend.task.Уход synthetic=2 declared=blocksOwner,departed,readIds,recordDeparture,writeIds,ушёл
modified   AUDIT GROUP CHANGED net.donila.friend.task.Уход synthetic=0 declared=<init>,load,method_75,register,забытьДляПроверки,предупредить,уйти,ушёл
modified   AUDIT GROUP CHANGED net.donila.friend.task.УчитсяКопать synthetic=0 declared=begin,claims,end,найтиКирку,научиться,послатьОкно
modified   AUDIT GROUP CHANGED net.donila.friend.task.ХодЗлого synthetic=0 declared=доХода,от,открыта,стенки
modified   AUDIT GROUP CHANGED net.donila.friend.task.Цветок synthetic=0 declared=end,tick,вРуку,тыПошёл,убратьИзРуки
same       AUDIT GROUP ADDED net.donila.friend.task.Цветы synthetic=0 declared=очкоПауза,пауза,повтор
same       AUDIT GROUP CHANGED net.donila.friend.task.Цветы synthetic=0 declared=<init>,load,save,выбрать,кончились,подобрал
same       AUDIT GROUP CHANGED net.donila.friend.task.Ценности synthetic=0 declared=подобрал
same       AUDIT GROUP CHANGED net.donila.friend.task.Шахта synthetic=0 declared=tick,вышел,глубоко,можноТуда,спустился
modified   AUDIT GROUP ADDED net.donila.friend.task.Ягоды synthetic=0 declared=checkContext
modified   AUDIT GROUP CHANGED net.donila.friend.task.Ягоды synthetic=1 declared=<init>,begin,claims,tick,гдеВстать,голодКЯгодам,дальше,жевать,лоза,начатьЖевать,недостать,подЛозой,подбирать,рвать,сбить,снятьКостюм,упавшая
modified   AUDIT GROUP ADDED net.donila.friend.wheel.Wheel synthetic=2 declared=prepare,selectForScenario,validTarget,естьВодаРядом,естьУдочка,ответы,рыбалка
modified   AUDIT GROUP CHANGED net.donila.friend.wheel.Wheel synthetic=1 declared=ближний,вШахту,вШахтуПойти,выбрал,дрова,дроваНачать,кровать,открыть,рано
modified   AUDIT GROUP ADDED net.donila.friend.wheel.WheelPick synthetic=0 declared=<init>,session
modified   AUDIT GROUP CHANGED net.donila.friend.wheel.WheelPick synthetic=0 declared=equals,hashCode,read,toString,write
new        AUDIT GROUP ADDED net.donila.friend.wheel.WheelSession synthetic=0 declared=<clinit>,<init>,consume,forget,matches,open
new        AUDIT GROUP ADDED net.donila.friend.wheel.WheelSession$Session synthetic=0 declared=<init>,allowed,borya,equals,hashCode,opened,position,toString,token,world
modified   AUDIT GROUP ADDED net.donila.friend.wheel.WheelShow synthetic=0 declared=<init>,session
modified   AUDIT GROUP CHANGED net.donila.friend.wheel.WheelShow synthetic=0 declared=<clinit>,equals,hashCode,read,toString,write,вПапке
same       AUDIT GROUP CHANGED net.donila.friend.wood.Axes synthetic=0 declared=золотой,лучший,ступень,ступеньУ
same       AUDIT GROUP CHANGED net.donila.friend.wood.Chops synthetic=1 declared=листваРядом,породы
same       AUDIT GROUP ADDED net.donila.friend.wood.Chops$Помнит synthetic=1 declared=
same       AUDIT GROUP CHANGED net.donila.friend.wood.Chops$Помнит synthetic=0 declared=load,method_75,забыть,породы,срубил
modified   AUDIT GROUP CHANGED net.donila.friend.wood.Request synthetic=0 declared=<init>,load,save
same       AUDIT GROUP CHANGED net.donila.friend.wood.Trees synthetic=0 declared=вПостройке,держится,касаетсяПостройки,разглядеть,твоёНаКроне,улейРядом
same       AUDIT GROUP CHANGED net.donila.friend.wood.Trees$Дерево synthetic=0 declared=осталось
same       AUDIT GROUP CHANGED net.donila.friend.wood.Trees$Поиск synthetic=0 declared=кусок,ствол
```

### AI-05 — 07.12.2026: итоговая приёмка 6/6

- [e65f810](https://github.com/MrGlany/myfriend-Borya-reborn/commit/e65f810bb8fc3c05351a3c53d4e2a5fc2a7842ad): заключительные правки Follow/Sleep, СвояШахта/Кирка, ДелаетВещи, BranchPoints, TalkAction/Bubble. CI 47811436839 выявил отсутствующий импорт ServerWorld, исправлен [bdc89c4](https://github.com/MrGlany/myfriend-Borya-reborn/commit/bdc89c40910409b546c668b9b65823794157fb3e).
- [CI 47811694161](https://github.com/MrGlany/myfriend-Borya-reborn/actions/runs/47811694161) на bdc89c4: **74/74 GameTest**, BUILD SUCCESSFUL, оригинальный архив 59/59, 71 активная задача без дубликатов, 465/465 путей реплик, 460 byte-identical, 968 RU/EN ресурсов. Fabric job 146603457468 и cleanup 146604644420 SUCCESS; предыдущий dev-run 47811436839 удалён.
- Блоки 5 и 6 ✅, AI-05 ✅ (6/6). [Итоговая приёмка](AI-05-FINAL-ACCEPTANCE.md) содержит конкретные сопоставления авторских/исторических переходов, изменения, тесты и отдельные профильные остатки. Это плановая сравнительная проверка существенного поведения, не доказательство семантики каждого метода. AI-04 остаётся 🟦, раздел 5 — 5/6. Далее раздел 4 MINE/BUILD/WORLD, полные игровые проверки до релиза. Версия 1.5.18, master, без релиза.
