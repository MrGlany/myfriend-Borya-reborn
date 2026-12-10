package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;

/**
 * Единственное место, где собирается список задач Бори.
 * Планировщик {@link Tasks} больше не знает о конкретных задачах.
 */
public final class TaskRegistry {
    private TaskRegistry() {
    }

    public static List<Task> all() {
        ArrayList<Task> tasks = new ArrayList<Task>(List.of(
                new Fallen(), new Faint(), new Тушится(), new Fight(), new Foe(), new Замурован(),
                new Разгрузиться(), new ДомойПешком(), new УчитсяКопать(), new ГрустьОКирке(),
                new НоваяКирка(), new РудуТебе(), new ПослеСна(), new Уступает(), new Цветок(),
                new ПоказываетРуду(), new ПодбираетРуду(), new Добывает(), new Прислушивается(),
                new ОтдаётРуду(), new Разглядывает(), new ИграетСКристаллами(), new Ягоды(),
                new ДержитРыбу(), new ЗаПодарком(), new Получил(), new Вернуть(), new Инструмент(),
                new ДержитЦенное(), new Поесть(), new Готовит(), new CraterRepair(), new GardenRepair(), new Земледелие(), new Животноводство(),
                new Рыбалка(), new Дозор(), new Маршрут(), new Строит(), new ДобычаПоЗаказу(),
                new ПроситКусочек(), new ПроситсяВШахту(), new ПроситсяДнём(), new ПроситсяНочью(),
                new Follow(), new КБлоку(), new ЛутаетДанж(), new Boom(), new Ashore(), new Fear(), new Sleep(), new Pickup(),
                new BedCarry(), new Grumble(), new Tell(), new Hide(), new Wood(), new СамВШахту(),
                new Afar(), new Разобрать(), new Разгрузка(), new РудаВСундук(), new ЗаСаженцами(),
                new СажаетРощу(), new СаженцыВСундук(), new КопаетКамень(), new Блоки(),
                new ДелаетВещи(), new StockSurvey(), new Скука(), new Оффлайн(), new HomeIdle(), new УВхода(), new NothingToDo()));
        // Built.all() currently contains only the legacy Poest graph.
        // The Java Поесть above implements the active hunger/food-order behavior.
        // Keep the graph available to tooling, but do not schedule two eating tasks.
        return tasks;
    }
}
