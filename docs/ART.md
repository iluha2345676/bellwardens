# Графіка й звук: що де лежить і як замінити

Усе нижче вже створене скриптами `generate_art.py`, `generate_models.py`, `generate_sounds.py`, `generate_knot_post.py`, `generate_clock_hive.py`, `generate_rime_rust.py` і `generate_vows.py` з папки `tools/`. Малювати нічого не обов'язково. Якщо захочеш намалювати краще, збережи файл із тією самою назвою й розміром.

Шлях текстур: `src/main/resources/assets/bellwardens/textures/`

## Палітра

| Колір | Код | Де |
|---|---|---|
| Бурштин | `#F0B04E` | енергія, підсвічування, дзвін |
| Світлий бурштин | `#F0C98A` | заголовки |
| Патина світла / середня / темна | `#C4E4CE` / `#86BEA8` / `#548E7E` | мідь, логотип, рамки |
| Відгук патини | `#6FD0B0` | досвід, доступні вузли |
| Береста | `#DDD0B4` | кнопки, кодекс |
| Чорнило | `#182221` | контури |

## Текстури

| Файл | Розмір | Що зображено |
|---|---|---|
| `gui/title/logo_en.png`, `logo_uk.png` | 288×48 | Назва важкими піксельними літерами з насічками, угорі світла патина, унизу темна, посередині смуга оголеної бронзи |
| `gui/title/tag.png` | 180×24 | Берестяна бирка з рваними краями, ліворуч мідне кільце з отвором |
| `gui/codex/scroll.png` | 320×200 | Розгорнутий аркуш берести з двома випаленими лініями |
| `gui/codex/roller.png` | 14×212 | Дерев'яний валик із мідними ковпачками |
| `gui/codex/icons.png` | 128×16 | Вісім білих іконок 16×16: дзвін, гілка, вузол, камертон, постать, око в тумані, велика обіцянка |
| `gui/hud/bell.png` | 34×34 | Мідний контур дзвона з порожньою серединою |
| `mob_effect/exhaustion.png` | 18×18 | Тріснутий дзвін |
| `gui/ability/*.png` | 16×16 | П'ять іконок здібностей: хвиля, якір, калюжа з краплею, чобіт на воді, дзвін. Прозоре тло |
| `mob_effect/heavy_step.png`, `wading.png` | 18×18 | Чобіт на воді; ноги в мілкій воді |
| `entity/anchor.png`, `drowned_bell.png` | 64×64 | Розгортки моделей: мідь у патині, бурштинові вушко та язик дзвона |
| `entity/chain.png` | 8×16 | Одна ланка ланцюга, середина прозора |
| `entity/tidewater.png` | 64×64 | Безшовна вода зі світлими жилами; прозорість додає код |
| `entity/small_circle.png` | 128×16 | Стрічка малого кола: темна напівпрозора патина, світлі краї, 12 бурштинових знаків із насічок. Повторюється по горизонталі |
| `particle/notch_0.png`, `notch_1.png`, `notch_2.png` | 8×8 | Три насічки дзвонарського письма, бурштин від #FFD682 угорі до #FF9043 внизу. Вилітають із цілі від удару в такт |
| `mob_effect/stagger.png` | 18×18 | Приголомшення: патиновий дзвін із бурштиновими дужками звуку й відхиленим язиком |
| `particle/droplet.png`, `foam.png` | 8×8 | Крапля; клапоть піни |
| `gui/ability/shard_fan.png`, `pane.png`, `bubble.png`, `lens.png`, `singing_glass.png` | 16×16 | Іконки Склярського ладу: сім скалок віялом, вікно в мідній рамі, скляна куля на трубці, лінза з цяткою, келих |
| `gui/ability/clay_lump.png`, `makitra.png`, `potters_wheel.png`, `clay_coat.png`, `kiln.png` | 16×16 | Іконки Гончарного ладу: грудка, горщик на ногах, круг, сорочка, піч |
| `mob_effect/shards.png`, `clayed.png`, `baked.png`, `clay_coat.png` | 18×18 | Скалки, потік глини, тріснутий черепок, глиняна сорочка |
| `entity/glass.png` | 32×32 | Світло-сіре скло з діагональними білими відблисками; колір і прозорість додає код |
| `entity/pane.png` | 320×56 | Шибка, п'ять кадрів 64×56 в ряд: від цілої до майже розбитої. Мідна рама в патині, скло з тріщинами |
| `entity/window.png`, `window_broken.png` | 48×96 | Високе вікно «Тисячі вікон» у мідній рамі: світиться бурштином; розбите темне, з гострими рештками скла |
| `entity/clay.png`, `fired_clay.png` | 32×32 | Сира глина сіро-брунатна; випалена руда з білим зубчастим візерунком між двома смугами |
| `entity/potters_wheel.png` | 128×128 | Гончарний круг згори: спіральні борозни від пальців, кути прозорі |
| `entity/makitra.png`, `makitra_fired.png` | 128×128 | Розгортка Макітри: сира сіро-брунатна; випалена руда з білими смугами. Бурштинові очі в темних отворах |
| `entity/kiln.png`, `kiln_glowmask.png` | 128×128 | Розгортка печі з цегли; маска містить лише те, що світиться, тобто вогонь в усті |
| `particle/shard_0.png`, `shard_1.png` | 8×8 | Дрібні скалки |
| `particle/clay_0.png`, `clay_1.png`, `potsherd_0.png`, `potsherd_1.png`, `ember_0.png` | 8×8 | Бризки глини, черепки, жарина |
| `gui/ability/lasso.png`, `trip_line.png`, `swing.png`, `net.png`, `cinch.png` | 16×16 | Іконки Вузлярського ладу: петля на мотузці, линва між двома кілками, стрілка на линві, сітка, затягнутий вузол |
| `gui/ability/letters.png`, `mailbox.png`, `tube.png`, `parcel.png`, `forwarding.png` | 16×16 | Іконки Поштового ладу: конверти, синя скринька, вигнута труба з капсулою, пакунок зі стрічкою, конверт зі стрілками |
| `mob_effect/tangled.png`, `stamped.png`, `forwarding.png` | 18×18 | Витки мотузки; марка; конверт зі стрілками |
| `entity/rope.png` | 8×16 | Скручена червона мотузка з золотистою ниткою, повторюється вздовж |
| `entity/stamp.png` | 32×32 | Синя марка із зубчастим білим краєм і бурштиновим дзвоном |
| `entity/envelope.png` | 48×64 | Бік з адресою й бік із клапаном та червоною сургучевою печаткою |
| `entity/parcel.png` | 32×32 | Бік пакунка: брунатний папір, червона стрічка, наліпка й марка |
| `entity/capsule.png` | 64×64 | Мідна капсула в патині зі скляним віконцем |
| `entity/mailbox.png` | 128×64 | Розгортка скриньки: синій корпус, мідна кришка, дерев'яна ніжка, червоний прапорець |
| `particle/thread_0.png`, `thread_1.png`, `paper_0.png`, `paper_1.png` | 8×8 | Обривки нитки; клаптики паперу |
| `gui/ability/gear.png`, `pendulum.png`, `oil.png`, `cuckoo.png`, `alarm.png` | 16×16 | Іконки Годинникового ладу: шестерня, тягар на стрижні, маслянка з краплею, пташка, будильник із дзвониками |
| `gui/ability/sting.png`, `smoker.png`, `comb.png`, `harvest.png`, `swarming.png` | 16×16 | Іконки Пасічницького ладу: бджола, димар, три чарунки, квітка й слоїк, клубок бджіл |
| `mob_effect/wound.png`, `oiled.png`, `waxed.png`, `smoked.png` | 18×18 | Спіральна пружина; маслянка; воскові чарунки; клуб диму |
| `entity/gear.png` | 64×64 | Шестерня збоку: дванадцять зубців, шість шпиць, патина на западинах, прозоре тло |
| `entity/brass.png` | 32×32 | Латунь із насічками посередині, йде на обід шестерні й тягар маятника |
| `entity/bee.png` | 32×32 | Тільце бджоли в смужку, угорі ніс зі світлими очима, унизу жало |
| `entity/honey.png` | 16×16 | Напівпрозорий мед |
| `entity/cuckoo.png` | 64×32 | Розгортка зозулі: дерев'яне тільце, латунна голова, мідні крила, ключик |
| `entity/alarm_clock.png` | 64×64 | Розгортка будильника: корпус у патині, світлий циферблат, латунні дзвоники, темні ніжки |
| `particle/cog_0.png`, `cog_1.png`, `wax_0.png`, `wax_1.png`, `pollen_0.png`, `pollen_1.png` | 8×8 | Дрібні коліщата; крихти воску; пилок |
| `gui/ability/fern.png`, `eaves.png`, `hoarfrost.png`, `blizzard.png`, `icebreaker.png` | 16×16 | Іконки Інеєвого ладу: морозний листок, дах із бурульками, меч в інеї, вихор снігу, льодяні шпилі |
| `gui/ability/magnet.png`, `beam.png`, `corrosion.png`, `conveyor.png`, `crane.png` | 16×16 | Іконки Іржавого ладу: червона підкова, балка на тросах, щит, який сиплеться іржею, стрічка з ящиком, гак крана |
| `mob_effect/chilled.png`, `hoarfrost.png`, `scrap.png`, `corroded.png` | 18×18 | Сніжинка; меч в інеї; купка деталей; щит в іржі |
| `entity/frost_fern.png` | 64×64 | Морозний листок папороті, стебло знизу догори, тло прозоре. Лягає на землю |
| `entity/ice.png` | 32×32 | Світлий лід із білими косими прожилками: бурульки й шпилі |
| `entity/iron.png` | 32×32 | Світла сталь без кольору. Колір додає код: червоний магніт, темна стрічка, ланцюги |
| `entity/rusted.png` | 32×32 | Сталь у плямах іржі із заклепками по кутах: балка, преси, вантаж крана |
| `particle/flake_0.png`, `flake_1.png`, `rust_0.png`, `rust_1.png` | 8×8 | Сніжинки; лусочки іржі |
| `gui/ability/wool_ball.png`, `footsteps.png`, `nook.png`, `sidestep.png`, `great_hush.png` | 16×16 | Прийоми Безголосих: клубок вовни, сліди чобіт, дві ковдри на жердині, темна постать над білою дугою, обмотаний дзвін |
| `gui/hud/bell_mute.png` | 34×34 | Рамка шкали Безголосого: сірий дзвін без язика, вінця у вовні. Середина прозора |
| `mob_effect/muffled.png` | 18×18 | Темна голова, вуха обмотані вовною |
| `entity/broken_word.png` | 128×128 | Розгортка Порушеного слова: береста з рисками ліворуч угорі, мотузка праворуч, мідь дзвона внизу, бурштинові очі |
| `entity/footprint.png` | 16×16 | Відбиток лівого чобота, носок угору, тло прозоре |
| `entity/quilt.png` | 32×32 | Стьобана ковдра з латок, унизу смужка вати |
| `entity/hush_floor.png` | 128×128 | Коло молочного туману з розірваними колами звуку |
| `particle/lint_0.png`, `lint_1.png` | 8×8 | Пушинки вовни |
| `particle/ring.png` | 128×128 | Біле кільце звукової хвилі, колір дає код |
| `item/gear_materials.png`, `block/gear_materials.png` | 64×64 | Шістнадцять клаптиків матеріалів 16×16 для моделей зброї й столу: дерево, бронза, патина, залізо, мотузка, скло ліхтаря, крейда, береста, шкіра, глина |
| `block/chime_ore.png`, `deepslate_chime_ore.png` | 16×16 | Камінь і глибосланець із бронзовими прожилками, вигнутими як кола звуку |
| `block/bell_bronze_block.png` | 16×16 | Литий бронзовий блок із насічками |
| `item/raw_chime.png`, `bell_bronze_ingot.png` | 16×16 | Грудка бронзи з патиною; злиток із насічкою |
| `item/ringer_*.png`, `founder_*.png` | 16×16 | Вісім предметів двох строїв |
| `models/armor/ringer_layer_1.png`, `_2`, `founder_layer_1.png`, `_2` | 64×32 | Строї на тілі, стандартна розгортка броні Minecraft |
| `item/memory_knot.png`, `clapper_pendant.png`, `stray_button.png`, `shard_belt.png` | 16×16 | Чотири прикраси |
| `item/shard_*.png` | 16×16 | Дванадцять уламків, кожен своєї форми |
| `gui/codex/bell_shards.png` | 512×384 | Дванадцять кадрів 128×128: кожен уламок стоїть там, де був у цілому Дзвоні. Тріщини сходяться в точці 64, 72 |
| `entity/<істота>.png` | від 32×32 до 256×256 | П'ятнадцять Нечутих: дерево, мідь, вовна, папір, камінь. На кожному червоний вузлик, замість очей дві скісні насічки |
| `entity/match_glowmask.png`, `kettle_`, `wardrobe_`, `lighthouse_`, `choir_` | як у самої текстури | Пікселі, що світяться в темряві. Мають збігатися з текстурою за кольором і місцем |
| `gui/hud/boss_bar.png` | 256×64 | Довга мідна рамка з вістрями, дві зарубки на третинах, бурштинова й бліда смуги заповнення |
| `entity/field_watch.png`, `fair.png`, `fair_tent.png`, `switchman.png`, `silent.png` | 256×256 | Синя свита, солом'яний бриль і ліхтар; смугастий віз із гойдалками; смугастий намет; залізний сигнал із крилами й двома ліхтарями; дерев'яна дзвіниця під ґонтом, замок і червона мотузка |
| `entity/classroom.png` | 128×128 | Дошка в рамі на ніжках парт, стільці, глобус |
| `entity/<бос>_glowmask.png` | як у самої текстури | Пікселі, що світяться в темряві. Мають збігатися з текстурою за місцем |
| `item/reminder_<бос>.png` | 16×16 | Оберіг із колосся, паперовий намет, шкільний дзвоник, старий розклад, тріснутий дзвоник |
| `item/crow_feather.png`, `fair_ticket.png`, `chalk_stub.png`, `signal_lens.png`, `torn_rope.png` | 16×16 | Трофеї: перо, квиток, недогризок крейди, червоно-зелена лінза, обірвана мотузка |
| `entity/odarka.png` | 128×128 | Одарка: червона хустка, фартух у підпалинах, ківш |
| `entity/yukhym.png` | 128×128 | Юхим: солом'яний бриль, зелена свита, лічильна паличка |
| `entity/mokryna.png` | 128×128 | Мокрина: сива коса зі спицями, вишивана плахта, кошик |
| `entity/sava.png` | 128×128 | Сава: смушева шапка, безрукавка, ціпок із дзвоником |
| `entity/hnat.png` | 64×64 | Гнат: шахтарський капелюх зі свічкою, червоний шарф, молоток |
| `entity/stray.png` | 128×128 | Заблукала людина: брунатна шапка, синя безрукавка |
| `entity/muffled_bell.png` | 128×128 | Рама, чотири шари вовни, під ними дзвін |
| `entity/bundle.png` | 64×64 | Полотняний вузлик |
| `entity/mist.png` | 64×64 | М'який клапоть туману. Прозорість має плавно сходити до нуля з усіх боків |
| `entity/mist_wall.png` | 128×64 | Смуга туману для межі. Ліва й права сторони мають сходитися |
| `block/request_board.png` | 16×16 | Дошка з паперами |
| `block/request_board_frame.png` | 16×16 | Рама дошки |
| `block/echo_stone_still.png` | 16×16 | Відлунник мовчить |
| `block/echo_stone_knocking.png` | 16×16 | Відлунник стукає |
| `block/echo_stone_listening.png` | 16×16 | Відлунник слухає |
| `block/echo_stone_answered.png` | 16×16 | Відлунник почув |
| `block/salt_block.png` | 16×16 | Сіль |
| `block/salt_bricks.png` | 16×16 | Соляна цегла |
| `block/salt_lamp.png` | 16×16 | Соляний світильник |
| `block/salt_seal.png` | 16×16 | Мутна соляна плівка |
| `block/window_candle.png` | 16×16 | Віск свічки |
| `block/window_candle_flame.png` | 16×16 | Вогник |
| `block/window_candle_saucer.png` | 16×16 | Блюдце |
| `block/word_bucket.png` | 16×16 | Цеберко криниці |

Якщо змінити форму порожнини в `bell.png`, онови таблицю `PROFILE` у `ResonanceGauge.java`.

## Звуки

Шлях: `src/main/resources/assets/bellwardens/sounds/`, формат OGG Vorbis.

| Файл | Тривалість | Що звучить |
|---|---|---|
| `music/title.ogg` | 72 с, цикл без шва | Повільний передзвін, низьке гудіння, вода |
| `ui/tag_hover.ogg` | 0,5 с | Малий дзвоник |
| `ui/tag_press.ogg` | 0,9 с | Тріск берести й дзвін |
| `ui/codex_open.ogg` | 0,8 с | Шурхіт берести |
| `ui/skill_unlock.ogg` | 3 с | Акорд із трьох дзвонів |
| `ui/rank_up.ogg` | 6,5 с | Чотири удари великого дзвона |
| `tide/wave.ogg` | 1,6 с | Вал води накочується |
| `tide/anchor.ogg` | 1 с | Брязкіт ланцюга й глухий удар |
| `tide/shallows.ogg` | 1,4 с | Вода розтікається |
| `tide/slam.ogg` | 1,2 с | Важкий удар об землю |
| `tide/toll.ogg` | 3,2 с | Удар затонулого дзвона |
| `expanse/charge.ogg` | 2 с | Шум мушлі біля вуха наростає |
| `expanse/open.ogg` | 3,6 с | Дзвін навпаки, глибокий удар, вода |
| `expanse/close.ogg` | 2 с | Вода сходить, дзвін згасає |
| `expanse/crack.ogg` | 0,9 с | Тріск межі |
| `expanse/clash.ogg` | 2,6 с | Два близькі тони б'ються один об одного |
| `expanse/toll.ogg` | 4,5 с | Найглибший дзвін, удар «Дна без моря» |
| `expanse/seabed_surge.ogg` | 2,8 с | Море мчить здалеку й накриває |
| `expanse/seabed_ambient.ogg` | 24 с, цикл без шва | Далекий вітер, скрип корпусів, рідкі дзвони |
| `circle/open.ogg` | 1,2 с | Два світлі дзвоники |
| `circle/counter.ogg` | 1,8 с | Дзвінкий акорд і сплеск |
| `beat/hit.ogg` | 1,6 с | Язик б'є об стінку, дзвін відповідає квінтою. З кожним влучанням тон вищий |
| `beat/miss.ogg` | 0,4 с | Глухий удар без відлуння |
| `beat/full.ogg` | 3,6 с | П'ять дзвонів згори вниз |
| `combo/swing.ogg`, `combo/round.ogg`, `combo/toll.ogg` | 0,6 / 0,9 / 1,8 с | Свист поштовху, гудіння кола, важкий удар із низьким дзвоном |
| `combat/dodge.ogg` | 0,5 с | Короткий порив |
| `combat/guard.ogg`, `combat/guard_break.ogg` | 0,45 / 0,9 с | Глухий метал, тріск розбитого блоку |
| `combat/parry.ogg` | 1,3 с | Чистий високий дзвін |
| `breath/in.ogg`, `breath/out.ogg` | 1,9 с | Вдих із биттям серця, видих із тихим дзвоном |
| `breath/awaken.ogg` | 4 с | Чотири дзвони знизу вгору |
| `glass/shards.ogg` | 0,9 с | Дзенькіт жмені скалок |
| `glass/pane.ogg` | 0,9 с | Вікно стає на місце |
| `glass/bubble.ogg` | 1,1 с | Видих у склодувну трубку |
| `glass/lens.ogg` | 2 с | Тонке скляне гудіння |
| `glass/sing.ogg` | 3 с | Спів мокрого пальця по вінцях келиха |
| `glass/shatter.ogg` | 1,5 с | Скло розбивається |
| `clay/splat.ogg` | 0,7 с | Мокрий ляпас глини |
| `clay/knead.ogg` | 1 с | Глину місять |
| `clay/wheel.ogg` | 3,6 с | Круг розганяється й скрипить |
| `clay/kiln.ogg` | 2,6 с | Гудіння вогню в печі |
| `clay/bake.ogg` | 1,2 с | Глина застигає з тріском |
| `clay/crack.ogg` | 1,1 с | Горщик розбивається |
| `expanse/window_aim.ogg`, `window_flash.ogg` | 2,8 / 2,2 с | Світло наростає; спалах |
| `expanse/workshop_spin.ogg`, `workshop_heat.ogg` | 4,6 / 3 с | Велетенський круг рушає; жар наростає |
| `knot/throw.ogg`, `knot/snare.ogg` | 0,8 / 0,9 с | Свист петлі; мотузка стискається |
| `knot/stretch.ogg`, `knot/pluck.ogg` | 1,3 / 1,2 с | Линва напинається; бринить, як струна |
| `knot/swing.ogg`, `knot/cinch.ogg` | 1,2 / 1,5 с | Порив повітря; рипіння й тугий ривок |
| `post/letter.ogg`, `post/stamp.ogg` | по 0,6 с | Шурхіт конверта; удар штемпеля |
| `post/box.ogg`, `post/tube.ogg` | 1,1 / 1,5 с | Грюкіт кришки; гудіння труби |
| `post/parcel.ogg`, `post/burst.ogg` | 0,7 / 1,4 с | Пакунок падає; розривається |
| `expanse/loom_lift.ogg`, `loom_beat.ogg` | 3,4 / 2,4 с | Нитки здіймаються; удар берда |
| `expanse/hall_dispatch.ogg` | 3 с | Дзвоник і зграя паперу |
| `expanse/loom_ambient.ogg`, `hall_ambient.ogg` | по 24 с, цикл без шва | Розмірений стукіт верстата; гулка зала з далеким папером |
| `clock/wind.ogg`, `clock/tick.ogg` | 0,5 / 0,25 с | Пружина накручується; клацання |
| `clock/gear.ogg`, `clock/pendulum.ogg` | 1,2 / 1,8 с | Шестерня рушає; важкий хід маятника |
| `clock/oil.ogg`, `clock/cuckoo.ogg`, `clock/alarm.ogg` | 1,2 / 0,9 / 1,6 с | Булькання мастила; два тони зозулі; дзвін будильника |
| `hive/buzz.ogg`, `hive/sting.ogg` | 0,9 / 0,4 с | Гудіння; короткий укол |
| `hive/smoke.ogg`, `hive/wax.ogg`, `hive/cell.ogg` | 1,6 / 1,1 / 0,8 с | Видих димаря; віск застигає; чарунка ламається |
| `hive/honey.ogg`, `hive/swarm.ogg` | 0,9 / 2,4 с | Крапає мед; рій здіймається |
| `expanse/dial_wind.ogg`, `dial_strike.ogg` | 3,6 / 4,5 с | Механізм заводиться; годинник б'є |
| `expanse/comb_warn.ogg`, `comb_swarm.ogg` | 2,4 / 2,2 с | Гудіння наростає; рій перелітає |
| `expanse/dial_ambient.ogg`, `comb_ambient.ogg` | по 24 с, цикл без шва | Хід великого годинника; тепле гудіння вулика |
| `rime/fern.ogg`, `rime/eaves.ogg` | по 1,2 с | Лід тріщить і росте; сніг осідає, дзенькають бурульки |
| `rime/icicle.ogg`, `rime/hoar.ogg` | 0,7 / 1,4 с | Бурулька розбивається; подих морозу |
| `rime/blizzard.ogg`, `rime/shatter.ogg` | 3 / 1,8 с | Виття завірюхи; лід вибухає шпилями |
| `rust/magnet.ogg`, `rust/clank.ogg` | 1,1 / 0,8 с | Гудіння магніта; брязкіт металу |
| `rust/beam.ogg`, `rust/corrode.ogg` | 2 / 1,2 с | Важкий удар балки; шурхіт іржавого пилу |
| `rust/belt.ogg`, `rust/crane.ogg` | 2,2 / 1,6 с | Мотор і стукіт роликів; тріскачка й скрип крана |
| `expanse/night_warn.ogg`, `night_fall.ogg` | 3,6 / 3,4 с | Вітер наростає; холод накриває озеро |
| `expanse/yard_warn.ogg`, `yard_strike.ogg` | 3 / 3,2 с | Три гудки сирени; удар великої машини |
| `expanse/night_ambient.ogg`, `yard_ambient.ogg` | по 24 с, цикл без шва | Нічний вітер і потріскування льоду; далекі машини й скрип металу |
| `vow/swear.ogg`, `vow/fray.ogg` | 2 / 0,9 с | Мотузка затягується, м'який дзвін; тріскає пасмо |
| `vow/break.ogg`, `vow/kept.ogg` | 2,6 / 2,4 с | Глухий тріснутий дзвін; чотири чисті дзвони вгору |
| `word/rise.ogg`, `word/whisper.ogg`, `word/rest.ogg` | 2,6 / 1,6 / 3 с | Вітер зі скрипом і шепотом; нерозбірливий шепіт; спокійний акорд |
| `voiceless/vow.ogg`, `voiceless/catch.ogg` | 3 / 0,7 с | Дзвін, який глухне з кожним ударом; удар крізь вату |
| `voiceless/wool.ogg`, `voiceless/step.ogg`, `voiceless/slip.ogg` | 0,6 / 0,35 / 0,6 с | Шурхіт вовни; крок; подув повз вухо |
| `voiceless/drape.ogg` | 1,3 с | Розгортається важка тканина |
| `voiceless/hush.ogg`, `voiceless/return.ogg` | 2,2 / 2,8 с | Дзвін уривається в гул; увесь гуркіт повертається одним ударом |
| `ore/answer.ogg` | 2,4 с | Чотири далекі дзвони з-під землі |
| `casting/pour.ogg`, `ring.ogg`, `dull.ogg` | 2,4 / 2,4 / 1 с | Шипить і ллється метал; чистий виливок дзвенить; невдалий гупає |
| `gear/yoke.ogg`, `lantern.ogg`, `vane.ogg`, `oar.ogg` | від 1 до 1,8 с | Сплеск; палиця стає в землю; порив вітру; поштовх веслом |
| `gear/chalk.ogg`, `chalk_close.ogg`, `bells.ogg` | 0,45 / 1,3 / 1,5 с | Скрип крейди; замкнена межа; розсип дрібних дзвіночків |
| `shard/find.ogg`, `wear.ogg`, `whole.ogg` | 3,2 / 1 / 6 с | Уламок озивається; клацає гніздо; увесь Перший Дзвін |
| `unheard/voice/<ранг>.ogg` | від 1,1 до 3,6 с | Голоси п'яти рангів: від шепоту до протяжного гулу з низьким дзвоном |
| `unheard/act/<істота>.ogg` | від 0,5 до 3 с | Звук прийому кожної з п'ятнадцяти істот |
| `unheard/hurt.ogg`, `fade.ogg`, `gift.ogg`, `whistle.ogg` | 0,5 / 1,8 / 1,2 / 1,9 с | Скрип від удару; згасання; подяка за подарунок; свист чайника |
| `music/boss/<бос>.ogg` | Польовий Сторож 46 с; Ярмарок 34 с; Порожній Клас 33 с; Стрілочник 28 с; Мовчальник 34 с | П'ять циклів без шва: калатало й вітер; розладнана катеринка; дитяча лічилка на дзвіночках; ритм коліс; низькі удари без дзвона |
| `boss/*.ogg` | від 0,6 до 5,0 с | Звуки прийомів: `barker`, `chalk`, `crows`, `fall`, `hoop`, `hush`, `note`, `rattle`, `rise`, `school_bell`, `stomp`, `stun`, `sweep`, `switch`, `train`, `whistle` |
| `zone/ambient.ogg`, `zone/bundle.ogg`, `zone/free.ogg`, `zone/lift.ogg`, `zone/lose.ogg`, `zone/unwrap.ogg` | 12,0 / 0,9 / 4,0 / 4,5 / 2,0 / 0,7 с | Тиха зона: глухе гудіння й звуки вовни |
| `bell_night/dawn.ogg`, `bell_night/fall.ogg` | 6,5 / 6,0 с | Дзвін замовкає; дзвін повертається |
| `quest/done.ogg`, `quest/step.ogg`, `quest/take.ogg` | 3,0 / 1,4 / 0,8 с | Прохання взято; крок; виконано |
| `folk/rest.ogg`, `folk/trade.ogg`, `folk/wake.ogg` | 4,0 / 0,6 / 1,1 с | Чай; обмін; людина прокидається |
| `echo/knock.ogg`, `echo/open.ogg` | 1,3 / 3,4 с | Стукіт у сіль; печать тане |
| `house/knock.ogg` | 2,0 с | Стукіт у двері Хати, де чекають |
| `well/answer.ogg` | 3,6 с | Криниця відповідає |
| `expanse/window_ambient.ogg`, `workshop_ambient.ogg` | по 24 с, цикл без шва | Тиха зала зі скляними відгуками; низьке гудіння печі |

## Моделі

Моделі GeckoLib лежать у `geo/entity/`, анімації в `animations/entity/`. Їх можна відкрити в Blockbench із плагіном GeckoLib. Не змінюй назв кісток і анімацій, бо на них спирається код.

| Модель | Кістки | Анімації |
|---|---|---|
| `anchor` | `anchor` | `anchor.fly`, `anchor.settle` |
| `drowned_bell` | `root`, `bell`, `clapper` | `drowned_bell.rise`, `drowned_bell.toll`, `drowned_bell.sink` |
| `makitra` | `root`, `body`, `ear_left`, `ear_right`, `leg_left`, `leg_right` | `makitra.appear`, `makitra.idle`, `makitra.walk`, `makitra.butt` |
| `kiln` | `root`, `dome`, `fire` | `kiln.rise`, `kiln.breathe`, `kiln.sink` |
| `mailbox` | `root`, `box`, `lid`, `flag` | `mailbox.rise`, `mailbox.idle`, `mailbox.send`, `mailbox.shut`, `mailbox.fold` |
| `cuckoo` | `root`, `body`, `head`, `wing_left`, `wing_right`, `key` | `cuckoo.fly`, `cuckoo.peck` |
| `alarm_clock` | `root`, `body`, `hand`, `bell_left`, `bell_right`, `hammer`, `leg_left`, `leg_right` | `alarm_clock.stand`, `alarm_clock.run`, `alarm_clock.ring` |
| `broken_word` | `root`, `body`, `bell`, `head`, `curl`, `arm_left`, `arm_right`, `hand_left`, `hand_right`, `tail_0` … `tail_4` | `broken_word.idle`, `broken_word.drift`, `broken_word.speak`, `broken_word.lash`, `broken_word.leave` |

П'ятнадцять Нечутих мають однаковий набір анімацій: `<істота>.idle`, `.walk`, `.attack`, `.windup` (замах), `.act` (прийом), `.calm` (слухає) і `.leave` (відходить). Тривалість `.windup` має збігатися із замахом у коді істоти.

| Модель | Кістки |
|---|---|
| `match` | `root`, `body`, `head`, `arm_left`, `arm_right`, `leg_a`, `leg_b` |
| `mitten` | `root`, `body`, `thumb`, `yarn`, `yarn_end` |
| `key` | `root`, `body`, `tag` |
| `inkwell` | `root`, `body`, `quill`, `leg_a`, `leg_b`, `leg_c`, `leg_d` |
| `rocking_chair` | `root`, `body`, `back` |
| `kite` | `root`, `body`, `sail`, `sticks`, `tail_0`, `tail_1`, `tail_2`, `tail_3` |
| `carousel_horse` | `root`, `pole`, `body`, `neck`, `head`, `tail`, `leg_a`, `leg_a_low`, `leg_b`, `leg_b_low`, `leg_c`, `leg_c_low`, `leg_d`, `leg_d_low` |
| `kettle` | `root`, `body`, `lid`, `spout`, `handle`, `leg_a`, `leg_b`, `leg_c`, `leg_d` |
| `wardrobe` | `root`, `body`, `coat`, `door_left`, `door_right`, `leg_a`, `leg_b`, `leg_c`, `leg_d` |
| `lighthouse` | `root`, `body`, `rail`, `lamp`, `roof`, `leg_a`, `leg_b`, `leg_c`, `leg_d` |
| `accordion` | `root`, `body`, `left`, `right`, `fold_0`, `fold_1`, `fold_2`, `fold_3`, `fold_4`, `fold_5`, `fold_6`, `fold_7`, `strap`, `leg_a`, `leg_b`, `leg_c`, `leg_d` |
| `windmill` | `root`, `body`, `sack`, `blades`, `blade_0`, `blade_1`, `blade_2`, `blade_3`, `leg_a`, `leg_b` |
| `bridge` | `root`, `body`, `front`, `rails`, `lantern`, `tail`, `leg_a`, `leg_b`, `leg_c`, `leg_d` |
| `choir` | `root`, `stage`, `stand`, `singer_0`, `sleeve_left_0`, `sleeve_right_0`, `flame_0`, `singer_1`, `sleeve_left_1`, `sleeve_right_1`, `flame_1`, `singer_2`, `sleeve_left_2`, `sleeve_right_2`, `flame_2`, `singer_3`, `sleeve_left_3`, `sleeve_right_3`, `flame_3` |
| `long_table` | `root`, `body`, `cloth`, `dishes`, `leg_a`, `leg_b`, `leg_c`, `leg_d` |

Боси мають власні набори анімацій. Назви прийомів мають збігатися з назвами в коді боса, а тривалість замаху з його тривалістю в коді.

| Модель | Кістки | Анімації |
|---|---|---|
| `field_watch` | `root`, `pole`, `body`, `hem_0`, `hem_1`, `hem_2`, `hem_3`, `hem_4`, `hem_5`, `arm_left`, `cuff_left`, `arm_right`, `cuff_right`, `lantern`, `rattle`, `head`, `hat`, `crow_a`, `crow_b` | `idle`, `walk`, `attack`, `stunned`, `rattle_windup`, `rattle`, `reap_windup`, `reap`, `vault_windup`, `vault`, `gather`, `leave` |
| `fair` | `root`, `body`, `wheel_a`, `wheel_a_rim_0`, `wheel_a_rim_1`, `wheel_a_rim_2`, `wheel_a_rim_3`, `wheel_b`, `wheel_b_rim_0`, `wheel_b_rim_1`, `wheel_b_rim_2`, `wheel_b_rim_3`, `wheel_c`, `wheel_c_rim_0`, `wheel_c_rim_1`, `wheel_c_rim_2`, `wheel_c_rim_3`, `wheel_d`, `wheel_d_rim_0`, `wheel_d_rim_1`, `wheel_d_rim_2`, `wheel_d_rim_3`, `top`, `flag`, `lights_0`, `lights_1`, `lights_2`, `lights_3`, `horn`, `spoke_0`, `swing_0`, `spoke_1`, `swing_1`, `spoke_2`, `swing_2`, `spoke_3`, `swing_3`, `spoke_4`, `swing_4`, `spoke_5`, `swing_5`, `spoke_6`, `swing_6`, `spoke_7`, `swing_7` | `idle`, `walk`, `attack`, `stunned`, `hoops_windup`, `hoops`, `swings_windup`, `swings`, `roll_windup`, `roll`, `gather`, `leave` |
| `classroom` | `root`, `body`, `leg_a`, `leg_a_shin`, `leg_b`, `leg_b_shin`, `leg_c`, `leg_c_shin`, `leg_d`, `leg_d_shin`, `board`, `bell`, `pointer`, `globe`, `orbit`, `desk_0`, `seat_0`, `desk_1`, `seat_1`, `desk_2`, `seat_2` | `idle`, `walk`, `attack`, `stunned`, `chalk_windup`, `chalk`, `pointer_windup`, `pointer`, `desks_windup`, `desks`, `dictation_windup`, `dictation`, `gather`, `leave` |
| `switchman` | `root`, `cart`, `wheel_a`, `wheel_a_rim_0`, `wheel_a_rim_1`, `wheel_a_rim_2`, `wheel_a_rim_3`, `wheel_b`, `wheel_b_rim_0`, `wheel_b_rim_1`, `wheel_b_rim_2`, `wheel_b_rim_3`, `wheel_c`, `wheel_c_rim_0`, `wheel_c_rim_1`, `wheel_c_rim_2`, `wheel_c_rim_3`, `wheel_d`, `wheel_d_rim_0`, `wheel_d_rim_1`, `wheel_d_rim_2`, `wheel_d_rim_3`, `body`, `tail`, `head`, `arm_left`, `arm_right`, `lever` | `idle`, `walk`, `attack`, `stunned`, `signal_left_windup`, `signal_left`, `signal_right_windup`, `signal_right`, `handcar_windup`, `handcar`, `trolley_windup`, `trolley`, `gather`, `leave` |
| `silent` | `root`, `post_a`, `post_a_foot`, `post_b`, `post_b_foot`, `post_c`, `post_c_foot`, `post_d`, `post_d_foot`, `body`, `shutter_left`, `shutter_right`, `lock`, `gap`, `rope`, `roof` | `idle`, `walk`, `attack`, `stunned`, `stomp_windup`, `stomp`, `lash_windup`, `lash`, `hush_windup`, `hush`, `shingles_windup`, `shingles`, `gather`, `leave` |
| `fair_tent` | `root`, `tent`, `flap_left`, `flap_right` | `idle`, `open` |

Люди, дзвін у вовні й вузлик:

| Модель | Кістки | Анімації |
|---|---|---|
| `odarka` | `root`, `body`, `head`, `arm_left`, `leg_left`, `arm_right`, `leg_right`, `skirt`, `apron`, `apron_low`, `scarf`, `glove_left`, `glove_right`, `ladle` | `idle`, `walk`, `greet` |
| `yukhym` | `root`, `body`, `head`, `arm_left`, `leg_left`, `arm_right`, `leg_right`, `tail_left`, `tail_right`, `belt`, `tally`, `moustache`, `hat`, `tablet` | `idle`, `walk`, `greet` |
| `mokryna` | `root`, `body`, `head`, `arm_left`, `leg_left`, `arm_right`, `leg_right`, `skirt`, `shawl`, `apron`, `hair`, `basket` | `idle`, `walk`, `greet` |
| `sava` | `root`, `body`, `head`, `arm_left`, `leg_left`, `arm_right`, `leg_right`, `coat`, `hat`, `bag`, `staff`, `small_bell` | `idle`, `walk`, `greet` |
| `hnat` | `root`, `body`, `head`, `arm_left`, `leg_left`, `arm_right`, `leg_right`, `crust`, `muffler`, `helmet`, `hammer` | `idle`, `walk`, `greet` |
| `stray` | `root`, `body`, `head`, `arm_left`, `leg_left`, `arm_right`, `leg_right`, `blanket`, `hair`, `boot`, `lantern` | `sit`, `idle`, `walk` |
| `muffled_bell` | `root`, `frame`, `bell`, `clapper`, `wool1`, `wool2`, `wool3`, `wool4` | `idle`, `tug`, `ring` |
| `bundle` | `root`, `sack`, `knot`, `stick` | `idle`, `open` |

Споруди лежать у `data/bellwardens/structure/` як звичайні файли NBT. Їх створює `tools/generate_structures.py`. Щоб змінити споруду руками, поставте її командою `/place template bellwardens:foundry`, перебудуйте й збережіть структурним блоком під тією самою назвою. Після цього не запускайте скрипт, бо він запише свій варіант. Кімнати Соляної Луни з'єднують блоки-пазли, їх треба лишати на місцях.

Зброя й ливарний стіл мають звичайні моделі Minecraft у `models/item/` та `models/block/casting_table.json`. Їх можна відкрити в Blockbench як Java Block/Item. Руків'я зброї йде вздовж осі Y. Позначки ділянки, світло ліхтаря й відгук руди малює код.

Скалки, шибку, кулю, лінзу, гончарний круг, черепок на ворогах, вікна й промінь малює код із текстур вище. Хвилю, мілину й ланцюг малює код, тому моделей для них немає. Мотузки, сітку, вузол, конверти, марки, пакунок і капсулу теж складає код. Так само зроблено шестерню, маятник, бджіл і стрілки циферблата, а в частині 7.3 стріху, бурульки, магніт, балку, конвеєр, гак, ліхтарі й машини двору. Клубок, ковдри, сліди й Велику тишу етапу 8 теж малює код.

## Шейдери

`shaders/core/title_sky` малює тло головного екрана, `logo` робить сяйво та збій логотипа, `iris` відповідає за перехід між екранами, `expanse_sky` малює небо кожного обширу (море, вежі з вікнами, склепіння гончарні, нитки верстата, стіни поштових комірок, механізм годинника, стільники, зимова ніч із сяйвом, дим над звалищем) й межу двох обширів під час зіткнення.

Місцевість обширів складає код у `SeabedTerrain.java`, `WindowHallTerrain.java`, `WorkshopTerrain.java`, `LoomTerrain.java`, `PostHallTerrain.java`, `DialTerrain.java`, `CombTerrain.java`, `LakeTerrain.java` і `YardTerrain.java` зі звичайних блоків Minecraft. Купол і дзвін межі теж малює код.

`shaders/core/screen` малює ефекти екрана: кола звуку, двоїння, розмиття ривка й берестяні краї. Він бере копію готової картинки, тож текстури не потребує. Колір берести задають два рядки `skin`, а міді й патини множники в рядках `copper` та `patina`.

Аури й кола навколо долонь не мають текстур. Їх малює код у `AuraView.java` і `PalmRings.java`. Обрис великого дзвона задає таблиця `GREAT_BELL`: висота кільця і його радіус у блоках. Маленький дзвіночок описано так само в `SMALL_BELL`.

## Випуск (етап 14)

Логотип моду `src/main/resources/bellwardens_logo.png` (1216×256) зроблено з напису головного меню на темному тлі. Його можна замінити будь-яким PNG з тією самою назвою. Для сторінки моду на сайтах знадобиться ще квадратна іконка 512×512: бронзовий дзвіночок із патиною на темно-синьому тлі, без написів.
