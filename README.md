<div align="center">

<img src="assets/assets/mcfriend/icon.png" width="112" alt="Боря">

# McFriend (MyFriend Borya)

**Мир Minecraft. Один маленький друг. Тысячи совместных историй.**

Боря — не просто питомец. Он учится у тебя, обживает мир, добывает ресурсы, строит, сражается и живёт собственной жизнью.

[![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-598B4C?style=for-the-badge)](https://www.minecraft.net/)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-B49B68?style=for-the-badge)](https://fabricmc.net/)
![Java 21](https://img.shields.io/badge/Java-21-D7A94D?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-In%20development-725A9C?style=for-the-badge)
[![License](https://img.shields.io/badge/License-Non--commercial-444444?style=for-the-badge)](docs/AUTHOR_PERMISSION.md)

<br>

[![Релизы](https://img.shields.io/badge/GitHub-%D0%A0%D0%B5%D0%BB%D0%B8%D0%B7%D1%8B-D4A64A?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MrGlany/myfriend-Borya-reborn/releases)
[![Сборки](https://img.shields.io/badge/GitHub-Actions-52555E?style=for-the-badge&logo=githubactions&logoColor=white)](https://github.com/MrGlany/myfriend-Borya-reborn/actions)

**[Возможности](#features)** · **[Установка](#install)** · **[Управление](#controls)** · **[Разработка](#development)** · **[English](README.en.md)**

<sub>Независимый некоммерческий форк McFriend от MrGlany · Оригинальный автор: DoNila</sub>

<br>

<img src="docs/readme/hero.svg" width="1100" alt="Пиксельная иллюстрация: Боря в ночном лесу, рядом его дом">

<sub>Иллюстрация проекта, не игровой скриншот.</sub>

</div>

---

<a id="features"></a>

## 🐾 Больше, чем спутник

<table>
<tr>
<td width="50%" valign="top">

### 🌿 Собственная жизнь

У Бори есть дом, кровать, потребности, настроение и занятия. Он гуляет, отдыхает, ухаживает за огородом и реагирует на происходящее вокруг.

</td>
<td width="50%" valign="top">

### ⛏️ Помощь в приключениях

Попроси добыть блоки, рубить деревья или собрать добычу в данже. Боря использует доступные инструменты, переносит предметы и разгружает свой мешок.

</td>
</tr>
<tr>
<td valign="top">

### 🛡️ Друг, который растёт

Развивай навыки боя, шахты, строительства, садовничества, животноводства и дружбы. Новые умения открывают инструменты и дополнительные возможности.

</td>
<td valign="top">

### 🏡 Дом и строительство

Боря умеет строить по встроенным чертежам, искать материалы, складывать ресурсы, выращивать деревья и заниматься хозяйством.

</td>
</tr>
<tr>
<td valign="top">

### 💬 Общение и характер



</td>
<td valign="top">

### 🌍 Одиночная игра и сервер

У каждого хозяина — собственный Боря и отдельный профиль прокачки. Настройка `ownerOnly` ограничивает управление хозяином.

</td>
</tr>
</table>

### Учись и развивайся вместе с Борей

<div align="center">

<img src="assets/assets/mcfriend/textures/gui/skills/mine/icon_diamond_pickaxe.png" width="56" alt="Кирка">
&nbsp;&nbsp;
<img src="assets/assets/mcfriend/textures/gui/skills/fight/icon_netherite_sword.png" width="56" alt="Меч">
&nbsp;&nbsp;
<img src="assets/assets/mcfriend/textures/gui/skills/fight/icon_shield.png" width="56" alt="Щит">
&nbsp;&nbsp;
<img src="assets/assets/mcfriend/textures/gui/skills/mine/icon_enchanted_book.png" width="56" alt="Книга навыков">

**Добыча · Бой · Защита · Прогресс**

</div>

| Система | Что умеет Боря |
|:--|:--|
| Шахта | Учится владеть киркой, добывает руду и блоки по заказу. |
| Бой | Осваивает оружие, щиты и броню; защищается и участвует в сражениях. |
| Хозяйство | Сажает деревья, ухаживает за растениями, кормит животных и готовит еду. |
| Строительство | Выполняет заказы по чертежам фермы, дома и торговой зоны. |
| Отношения | Запоминает взаимодействия, реагирует на подарки и развивается вместе с хозяином. |
| Навигация | Использует собственный поиск пути, обход препятствий и прогрузку ближайших чанков. |

---

<a id="install"></a>

## 📦 Установка

<div align="center">

**Minecraft 1.21.1 · Fabric · Java 21**

[**Релизы форка**](https://github.com/MrGlany/myfriend-Borya-reborn/releases) · [**Тестовые сборки GitHub Actions**](https://github.com/MrGlany/myfriend-Borya-reborn/actions) · [Fabric API](https://modrinth.com/mod/fabric-api)

</div>

> [!IMPORTANT]
> Проект находится в активной разработке. Если собственных релизов ещё нет, готовая стабильная сборка форка пока не опубликована. Артефакты успешных CI-запусков могут содержать экспериментальные изменения.

1. Установи [Fabric Loader](https://fabricmc.net/use/installer/) для Minecraft **1.21.1**.
2. Установи Fabric API для той же версии Minecraft.
3. Скачай подходящий JAR форка из Releases или артефакт **успешной** сборки в Actions, если он доступен.
4. Закрой игру и помести JAR в папку `mods`. Удали прежний JAR McFriend, если он там есть.
5. Перед обновлением существующего мира сделай резервную копию.

| Платформа | Статус |
|:--|:--|
| Fabric 1.21.1 | Единственная поддерживаемая платформа |

> [!NOTE]
> Внутренний ID остаётся `mcfriend`. Форк заменяет оригинальный мод, а не устанавливается одновременно с ним. Совместимость с конкретной сборкой и старыми мирами необходимо проверять.

---

<a id="controls"></a>

## 🎮 Первые шаги

| Действие | Управление |
|:--|:--|
| Открыть дерево навыков | `K` |
| Колесо взаимодействия | `R` |
| Заказать добычу блоков | Shift + ПКМ по Боре |
| Переключить лёгкую графику | `G` |
| Заказать ферму / дом / торговую зону | `/боря строй фарма` / `/боря строй дом` / `/боря строй торг` |
| Отменить строительство | `/боря строй стоп` |
| Собрать диагностику | `/боря баг <описание>` |

Клавиши можно переназначить в настройках управления Minecraft. Часть команд требует прав оператора.

<details>
<summary><b>Как заказать строительство?</b></summary>

<br>

Поставь рядом сундук или бочку с материалами, выбери место и введи одну из команд `/боря строй`. С навыком «Сам добывает» Боря может самостоятельно добывать основные материалы. Сложные предметы всё ещё нужно предоставить.

</details>

<details>
<summary><b>Как работает добыча?</b></summary>

<br>

Открой окно заказа, укажи блок-образец и подтверди действие. Боря отправится искать подходящие блоки и складывать добычу в свой мешок. Заказ сохраняется между перезаходами. Возможности зависят от инструментов и навыков.

</details>

<details>
<summary><b>Нужен ли Боре интернет?</b></summary>

<br>

Нет. Внешняя языковая модель удалена. Боря использует встроенные реплики и оригинальную систему поведения; старые поля внешнего диалога удаляются при загрузке конфигурации. Единственная необязательная интернет-проверка — запрос публичного релиза форка на GitHub при входе в мир. При наличии новой стабильной версии для Fabric 1.21.1 в чат придёт уведомление со ссылкой; игра не зависит от ответа GitHub. Отключение: `checkForUpdates: false` в `config/mcfriend.json`. Проверка не отправляет игровые данные и не устанавливает файлы.

</details>

---

<a id="development"></a>

## 🛠️ Почему существует этот форк?

MyFriend Borya — независимое продолжение community-ремейка. Цель — сохранить характер оригинального Бори и сделать техническую основу более предсказуемой, удобной для сопровождения и расширения.

| Направление | Приоритет |
|:--|:--|
| Навигация | Устранение зависаний, повторных поисков и конфликтов задач |
| Самостоятельность | Надёжная работа вдали от хозяина и управление чанками |
| Производительность | Профилирование, безопасный фоновый поиск, контроль нагрузки |
| Архитектура | Небольшие читаемые классы, разделение обязанностей, автоматические тесты |
| Совместимость | Интеграции с модпаками, в том числе Lootr (планируется перенос) |
| Выпуск сборок | Воспроизводимая сборка Fabric и проверка изменений до релиза |

> [!NOTE]
> Это направления работы, а не обещание, что все перечисленные улучшения уже выпущены. Ход разработки доступен в [Pull Requests](https://github.com/MrGlany/myfriend-Borya-reborn/pulls) и [Issues](https://github.com/MrGlany/myfriend-Borya-reborn/issues).

### Сборка из исходников

Понадобятся Git и JDK 21. Используется Gradle Wrapper и Fabric Loom.

```bash
git clone https://github.com/MrGlany/myfriend-Borya-reborn.git
cd myfriend-Borya-reborn
bash gradlew build
```

**Важно:** начиная с 1.5.18, обновляй клиент и сервер одновременно: изменён протокол колеса и заказов добычи.

Готовый мод: `build/libs/myfriend-Borya-reborn-1.5.18-fabric-1.21.1.jar`. Исходники (`-sources.jar`) в папку mods не устанавливаются.

```bash
python3 tools/check_code.py
```

<details>
<summary><b>Карта проекта</b></summary>

<br>

| Каталог | Назначение |
|:--|:--|
| `src/net/donila/friend/entity/` | Сущности и состояние Бори |
| `src/net/donila/friend/task/` | Планировщик и поведенческие задачи |
| `src/net/donila/friend/move/` | Навигация и движение |
| `src/net/donila/friend/skills/` | Навыки и сохранение прогресса |
| `src/net/donila/friend/client/` | Интерфейсы, графика и управление |
| `src/net/donila/friend/mind/` | Настройки поведения |
| `assets/` | Текстуры, локализация, реплики и ресурсы |
| `tools/` | Сборочные и диагностические инструменты |

История восстановления исходников и технические детали upstream сохранены в [предыдущей документации](https://github.com/MrGlany/myfriend-Borya-reborn/blob/e973c728c6c68c127592a8e7f00216921b02bc0f/README.md).

</details>

**Рабочая документация:** [аудит и чек-лист](DOCS%20FOR%20WORK/2026-12-06-AUDIT.md) · [история изменений upstream](https://github.com/MrGlany/myfriend-Borya-reborn/blob/301bcaf32da00e9522d4585281c7172f808ece27/FIXES.md)

---

## 🐛 Нашёл проблему?

Сообщи об ошибке в [Issues этого форка](https://github.com/MrGlany/myfriend-Borya-reborn/issues/new). Укажи версию мода, Minecraft, загрузчик, шаги воспроизведения и, если возможно, приложи `logs/latest.log` и `config/mcfriend-last-bugreport.md` после проверки на личные данные и токены.



---

## 🤝 Авторы и условия распространения

| Роль | Проект |
|:--|:--|
| Оригинальная идея, персонаж и мод | **DoNila** |
| Восстановление исходников и community-ремейк | [Serj-Kir / mcfriend-remake](https://github.com/Serj-Kir/mcfriend-remake) |
| Разработка этого независимого форка | [MrGlany](https://github.com/MrGlany) |

Оригинальный мод сохраняет лицензию **All Rights Reserved**. Унаследованный [документ о разрешении автора](docs/AUTHOR_PERMISSION.md) описывает публичное разрешение на некоммерческие доработки и порты. Проект не является официальным релизом DoNila, не меняет исходную лицензию и не предназначен для монетизации. См. [LICENSE](LICENSE).

---

## ⭐ История проекта

<div align="center">
  
[![Stars](https://img.shields.io/github/stars/MrGlany/myfriend-Borya-reborn?style=flat-square&color=E2B34F)](https://github.com/MrGlany/myfriend-Borya-reborn/stargazers)
[![Issues](https://img.shields.io/github/issues/MrGlany/myfriend-Borya-reborn?style=flat-square&color=9E8460)](https://github.com/MrGlany/myfriend-Borya-reborn/issues)
[![Last commit](https://img.shields.io/github/last-commit/MrGlany/myfriend-Borya-reborn?style=flat-square&color=598B4C)](https://github.com/MrGlany/myfriend-Borya-reborn/commits/master/)
[![Release](https://img.shields.io/github/v/release/MrGlany/myfriend-Borya-reborn?style=flat-square&color=E2B34F)](https://github.com/MrGlany/myfriend-Borya-reborn/releases)

</div>

<div align="center">
<a href="https://www.star-history.com/?repos=MrGlany%2Fmyfriend-Borya-reborn&type=date&legend=bottom-right">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=MrGlany/myfriend-Borya-reborn&type=date&legend=bottom-right&theme=dark">
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=MrGlany/myfriend-Borya-reborn&type=date&legend=bottom-right">
    <img alt="Star history" src="https://api.star-history.com/chart?repos=MrGlany/myfriend-Borya-reborn&type=date&legend=bottom-right" width="780">
  </picture>
</a>
</div>

---

<div align="center">

**Пусть в твоём мире всегда будет кто-то, кто ждёт тебя дома.**

🐾 **MyFriend Borya** · Community fork

[Релизы](https://github.com/MrGlany/myfriend-Borya-reborn/releases) · [Обсуждение ошибок](https://github.com/MrGlany/myfriend-Borya-reborn/issues) · [Upstream](https://github.com/Serj-Kir/mcfriend-remake) · [English](README.en.md)

</div>
