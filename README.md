# Дзвонарі: Тиха Безодня

[English below](#bellwardens-the-quiet-deep)

Мод для Minecraft 1.21.1 про дзвонарів, які чують забуті обіцянки. Десять ладів, 50 здібностей, дев'ять обширів, п'ять великих обіцянок (босів), артефакти, прохання й тихі зони.

## Встановлення

1. Встановіть NeoForge 21.1.268 або новіший для Minecraft 1.21.1.
2. Покладіть у папку `mods` три файли: `bellwardens-neoforge-1.21.1-1.0.0.jar`, GeckoLib 4.9.6 або новіший (4.x) і Curios 9.6.1 або новіший (9.x).
3. Якщо там лежить старий `bellwardens-neoforge-1.21.1-0.1.0.jar`, заберіть його. Дві версії разом гру не запустять.

На сервері потрібні ті самі три файли, і версія моду в гравців має збігатися з версією на сервері.

## Перші кроки

Під час першого входу ви дістаєте випадковий лад. Кодекс відкриває клавіша K, колесо здібностей R, обшир (з 10 рівня) Z. Швидкі здібності за замовчуванням на Alt+1–4. Усі клавіші можна змінити в налаштуваннях керування.

## Команди

Усі команди, крім `info`, потребують прав оператора другого рівня.

| Команда | Що робить |
|---|---|
| `/bellwardens info` | показати свої числа (доступно всім) |
| `/bellwardens attunement <name>` | обрати лад |
| `/bellwardens level <1-100>, xp <n>, points <n>` | рівень, досвід, очки навичок |
| `/bellwardens energy <n>, spend <n>, ready` | відгін і скидання перезарядок |
| `/bellwardens expanse open / close / rival <level>` | обшир і суперник для перевірки |
| `/bellwardens unheard <name>, boss <name>, shard <name>` | істота, бос, уламок |
| `/bellwardens quest <kind> [1-5], night, dread [0-100]` | прохання, ніч без дзвонів, страх села |
| `/bellwardens breath, vow, reset` | Друге дихання, обітниці, повне скидання |

## Налаштування сервера

Файл `bellwardens-server.toml` або екран «Моди» в грі. Клієнтські налаштування (якість, ефекти екрана, спалахи, тряска) кожен гравець має свої.

| Налаштування | Типово | Що робить |
|---|---|---|
| `baseMaxEnergy` | 100.0 | Найбільший запас відгону на 1 рівні |
| `baseRegenPerSecond` | 1.5 | Скільки відгону відновлюється за секунду на 1 рівні |
| `exhaustionSeconds` | 30 | Скільки секунд триває виснаження, коли відгін падає до нуля |
| `reinforceCostPerSecond` | 4.0 | Скільки відгону витрачається за секунду |
| `reinforcePower` | 0.3 | Надбавка до шкоди на 1 рівні (0.3 = +30%) |
| `meditationRegenMultiplier` | 4.0 | Множник відновлення під час медитації |
| `meditationDailyXp` | 60 | Скільки досвіду медитація дає за день у грі |
| `xpMultiplier` | 1.0 | Множник усього досвіду дзвонаря |
| `damageMultiplier` | 1.0 | Множник шкоди всіх здібностей |
| `abilityPvp` | true | Чи діють здібності на інших гравців |
| `pvpDamageMultiplier` | 0.5 | У скільки разів здібності, обшири й удари в такт сильніші чи слабші проти інших гравців |
| `bindRespite` | 40 | Скільки тіків гравця не можна знову приголомшити чи заглушити після такого ефекту. 0 вимикає захист |
| `randomAttunement` | true | Давати випадковий лад при першому вході |
| `ritualCost` | 4 | Скільки аметистових уламків забирає ритуал |
| `expanseLevel` | 10 | З якого рівня дзвонаря можна відкрити обшир |
| `expanseDurationMultiplier` | 1.0 | Множник тривалості всіх обширів |
| `beatWindow` | 3 | Скільки тіків можна влучити в такт |
| `beatDamageMultiplier` | 1.0 | Множник шкоди удару в такт |
| `parryWindow` | 5 | Скільки тіків після початку блоку він парирує |
| `dodgeCost` | 6.0 | Скільки відгону забирає ривок |
| `hitStop` | true | Сильний удар змушує ціль на мить завмерти |
| `breathKills` | 5 | Скільки ворогів треба здолати, поки відгін або лад мовчить |
| `breathHealingMultiplier` | 1.0 | Множник лікування |
| `vowDays` | 3 | Скільки днів у грі треба тримати слово |
| `unheardSpawnRate` | 1.0 | Як часто Нечуті з'являються вночі. 0 вимикає їхню появу |
| `unheardHidden` | true | Нечуті лише мерехтять, доки дзвонар не підійде досить близько, щоб їх відчути |
| `bossHealthMultiplier` | 1.0 | Множник здоров'я босів |
| `bossDamageMultiplier` | 1.0 | Множник шкоди босів |
| `bellNightChance` | 0.25 | Щовечора налякане село може втратити голос свого дзвона. 0 вимикає подію |

Мод не ламає блоків світу жодною здібністю, тож окремого вимикача руйнувань немає. Обшири й арени босів живуть у власному вимірі.

Числа кожної здібності описано в `docs/BALANCE.md`. Їх можна змінити датапаком.

## Збирання

Потрібна Java 21. Команда `./gradlew build` складає jar у `build/libs`, а `./gradlew runGameTestServer` запускає автоматичні перевірки.

---

# Bellwardens: The Quiet Deep

A Minecraft 1.21.1 mod about bellwardens who hear forgotten promises. Ten attunements, 50 abilities, nine expanses, five Great Promises (bosses), artifacts, quests and quiet zones.

## Installation

1. Install NeoForge 21.1.268 or newer for Minecraft 1.21.1.
2. Put three files into `mods`: `bellwardens-neoforge-1.21.1-1.0.0.jar`, GeckoLib 4.9.6 or newer (4.x) and Curios 9.6.1 or newer (9.x).
3. Remove the old `bellwardens-neoforge-1.21.1-0.1.0.jar` if it is there. The game will not start with both.

A server needs the same three files, and players must have the same version of the mod as the server.

## First steps

You get a random attunement when you first join. K opens the codex, hold R for the ability wheel, hold Z for the expanse (from level 10). Quick abilities are on Alt+1–4 by default. Every key can be rebound.

## Commands

Everything except `info` needs operator level 2.

| Command | What it does |
|---|---|
| `/bellwardens info` | show your numbers (available to everyone) |
| `/bellwardens attunement <name>` | set the attunement |
| `/bellwardens level <1-100>, xp <n>, points <n>` | level, experience, skill points |
| `/bellwardens energy <n>, spend <n>, ready` | energy and cooldown reset |
| `/bellwardens expanse open / close / rival <level>` | expanse and a sparring rival |
| `/bellwardens unheard <name>, boss <name>, shard <name>` | creature, boss, shard |
| `/bellwardens quest <kind> [1-5], night, dread [0-100]` | quest, night without bells, village dread |
| `/bellwardens breath, vow, reset` | Second Breath, vows, full reset |

## Server settings

File `bellwardens-server.toml` or the Mods screen in game.

| Setting | Default | What it does |
|---|---|---|
| `baseMaxEnergy` | 100.0 | Maximum resonance at level 1 |
| `baseRegenPerSecond` | 1.5 | Resonance restored per second at level 1 |
| `exhaustionSeconds` | 30 | Seconds of exhaustion after resonance drops to zero |
| `reinforceCostPerSecond` | 4.0 | Resonance spent per second |
| `reinforcePower` | 0.3 | Attack damage bonus at level 1 (0.3 = +30%) |
| `meditationRegenMultiplier` | 4.0 | Regeneration multiplier while meditating |
| `meditationDailyXp` | 60 | Experience meditation can give per Minecraft day |
| `xpMultiplier` | 1.0 | Multiplier for all warden experience |
| `damageMultiplier` | 1.0 | Multiplier for the damage of all abilities |
| `abilityPvp` | true | Whether abilities can affect other players |
| `pvpDamageMultiplier` | 0.5 | Damage multiplier of abilities, expanses and on-beat strikes against other players |
| `bindRespite` | 40 | How many ticks a player cannot be stunned or silenced again after such an effect ends. 0 turns it off |
| `randomAttunement` | true | Give a random attunement on first join |
| `ritualCost` | 4 | Amethyst shards spent by the ritual |
| `expanseLevel` | 10 | Warden level required to open an expanse |
| `expanseDurationMultiplier` | 1.0 | Multiplier for the duration of all expanses |
| `beatWindow` | 3 | Length of the on-beat window, in ticks |
| `beatDamageMultiplier` | 1.0 | Damage multiplier of on-beat strikes |
| `parryWindow` | 5 | How many ticks after raising the guard a hit is parried |
| `dodgeCost` | 6.0 | Resonance spent by a dodge |
| `hitStop` | true | Heavy hits freeze the target for a moment |
| `breathKills` | 5 | Enemies to defeat while exhausted or burnt out |
| `breathHealingMultiplier` | 1.0 | Healing multiplier |
| `vowDays` | 3 | How many Minecraft days a vow must be kept |
| `unheardSpawnRate` | 1.0 | How often the Unheard appear at night. 0 turns natural spawning off |
| `unheardHidden` | true | The Unheard are only a flicker until a warden comes close enough to sense them |
| `bossHealthMultiplier` | 1.0 | Health multiplier of the bosses |
| `bossDamageMultiplier` | 1.0 | Damage multiplier of the bosses |
| `bellNightChance` | 0.25 | Each dusk a frightened village may lose the voice of its bell. 0 turns the event off |

No ability breaks world blocks, so there is no block destruction toggle. Expanses and boss arenas live in a dimension of their own. Ability numbers are listed in `docs/BALANCE.md` and can be changed with a data pack.

## Building

Requires Java 21. `./gradlew build` puts the jar into `build/libs`, `./gradlew runGameTestServer` runs the automated tests.
