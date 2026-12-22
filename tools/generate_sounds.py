"""Синтезує оригінальні музику й звуки. Потрібні numpy та ffmpeg. Запуск з кореня: python3 tools/generate_sounds.py"""
import subprocess

import numpy as np

RATE = 44100
OUT = 'src/main/resources/assets/bellwardens/sounds/'
rng = np.random.default_rng(3)
# Обертони литого дзвона відносно основного тону: частота, гучність, швидкість згасання.
PARTIALS = [(0.5, 0.5, 0.35), (1, 1, 0.6), (1.19, 0.55, 0.9), (1.5, 0.35, 1.2), (2, 0.6, 1.5), (2.74, 0.25, 2.4), (3.76, 0.14, 3.6)]


def bell(freq, seconds, damp=1.0, detune=0.0015):
    t = np.arange(int(RATE * seconds)) / RATE
    wave = np.zeros_like(t)
    for ratio, amp, decay in PARTIALS:
        beat = np.sin(2 * np.pi * freq * ratio * t) + np.sin(2 * np.pi * freq * ratio * (1 + detune) * t + 1)
        wave += 0.5 * amp * beat * np.exp(-decay * damp * t)
    return wave * np.minimum(1, t / 0.004) * np.minimum(1, (seconds - t) / 0.05)


def noise(seconds, low, high):
    n = int(RATE * seconds)
    spectrum = np.fft.rfft(rng.normal(size=n))
    f = np.fft.rfftfreq(n, 1 / RATE)
    spectrum[(f < low) | (f > high)] = 0
    wave = np.fft.irfft(spectrum, n)
    return wave / np.abs(wave).max()


def save(wave, name, peak=0.8):
    wave = np.atleast_2d(wave.T).T
    data = (wave / np.abs(wave).max() * peak * 32767).astype('<i2')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(RATE), '-ac', str(data.shape[1]),
                    '-i', '-', '-c:a', 'libvorbis', '-q:a', '3', OUT + name], input=data.tobytes(), check=True)


def music():
    """Повільний передзвін над водою. Хвости нот загорнуті на початок, тому цикл без шва."""
    length = 72
    n = RATE * length
    mix = np.zeros((n, 2))

    def add(wave, start, gain, pan):
        index = (int(start * RATE) + np.arange(len(wave))) % n
        np.add.at(mix[:, 0], index, wave * gain * np.sqrt(1 - pan))
        np.add.at(mix[:, 1], index, wave * gain * np.sqrt(pan))

    # Низькі удари: ре, до, соль, ля.
    for i, freq in enumerate([73.42, 65.41, 98.0, 110.0, 73.42, 87.31]):
        add(bell(freq, 14, 0.5), i * 12, 0.55, 0.5)
    scale = np.array([293.66, 329.63, 349.23, 440.0, 493.88, 587.33])
    step = 0
    for bar in range(24):
        for beat in rng.choice([0, 0.75, 1.5, 2.25], size=rng.integers(1, 3), replace=False):
            step = int(np.clip(step + rng.integers(-2, 3), 0, 5))
            add(bell(scale[step], 6, 0.9), bar * 3 + beat, rng.uniform(0.10, 0.2), rng.uniform(0.2, 0.8))
    t = np.arange(n) / RATE
    for freq, pan in ((73.5, 0.35), (110.25, 0.65), (147, 0.5)):
        # Цілі числа коливань на цикл тримають гудіння неперервним.
        freq = round(freq * length) / length
        swell = 0.5 + 0.5 * np.sin(2 * np.pi * t * 3 / length + freq)
        add(np.sin(2 * np.pi * freq * t) * swell, 0, 0.09, pan)
    for pan in (0.15, 0.85):
        add(noise(length, 120, 700) * (0.6 + 0.4 * np.sin(2 * np.pi * t * 9 / length + pan * 4)), 0, 0.06, pan)
    save(mix, 'music/title.ogg', 0.7)


music()
save(bell(1174.7, 0.5, 6) * 0.6 + np.pad(noise(0.12, 2000, 6000) * np.linspace(1, 0, int(RATE * 0.12)) * 0.15, (0, int(RATE * 0.5) - int(RATE * 0.12))), 'ui/tag_hover.ogg', 0.35)
n = int(RATE * 0.9)
crack = noise(0.9, 700, 7000) * np.exp(-np.arange(n) / RATE * 26)
save(bell(392, 0.9, 3) * 0.5 + crack, 'ui/tag_press.ogg', 0.6)
rustle = noise(0.8, 900, 5000) * np.interp(np.arange(int(RATE * 0.8)) / RATE, [0, .1, .3, .45, .8], [0, .8, .35, .7, 0])
save(rustle * (1 + 0.5 * noise(0.8, 5, 30)), 'ui/codex_open.ogg', 0.45)
chord = sum(np.roll(np.pad(bell(f, 2.0, 1.6), (0, RATE)), int(RATE * d)) for f, d in ((440, 0), (587.33, .12), (880, .24)))
save(chord, 'ui/skill_unlock.ogg', 0.6)
toll = sum(np.roll(np.pad(bell(f, 4.5, 0.7), (0, RATE * 2)), int(RATE * d)) for f, d in ((146.83, 0), (220, .5), (293.66, 1.0), (440, 1.5)))
save(toll, 'ui/rank_up.ogg', 0.8)


# --- Припливний лад ---
def tone(seconds):
    return np.arange(int(RATE * seconds)) / RATE


t = tone(1.6)
surf = noise(1.6, 150, 2600) * np.interp(t, [0, .25, .6, 1.6], [0, 1, .7, 0]) + 0.5 * noise(1.6, 40, 160) * np.exp(-t * 2)
save(surf, 'tide/wave.ogg', 0.7)
t = tone(1.0)
clank = sum(np.roll(np.pad(bell(f, 0.4, 9, 0.02), (0, int(RATE * 0.6))), int(RATE * d)) for f, d in ((523, 0), (698, .07), (466, .15), (784, .22), (587, .31)))
save(clank + 0.6 * noise(1.0, 900, 5000) * np.exp(-t * 14), 'tide/anchor.ogg', 0.6)
t = tone(1.4)
drops = sum(np.where(t > d, np.sin(2 * np.pi * (f + 900 * (t - d)) * (t - d)) * np.exp(-(np.maximum(t - d, 0)) * 28), 0)
            for f, d in ((500, .05), (720, .2), (430, .34), (860, .5), (610, .72)))
save(0.6 * noise(1.4, 200, 1500) * np.interp(t, [0, .3, 1.4], [0, .8, 0]) + 0.5 * drops, 'tide/shallows.ogg', 0.6)
t = tone(1.2)
thump = np.sin(2 * np.pi * (48 * t + 9 * (1 - np.exp(-t * 14)))) * np.exp(-t * 6)
save(thump + 0.35 * noise(1.2, 100, 1800) * np.exp(-t * 9) + 0.25 * bell(98, 1.2, 2), 'tide/slam.ogg', 0.85)
n = int(RATE * 3.2)
dry = bell(130.81, 3.2, 0.9) + 0.5 * bell(196, 3.2, 1.2)
# Луна з-під води: приглушені повтори.
wet = sum(np.roll(dry, int(RATE * d)) * g * (np.arange(n) > RATE * d) for d, g in ((0, 1), (.13, .35), (.29, .2)))
spectrum = np.fft.rfft(wet)
spectrum *= 1 / (1 + (np.fft.rfftfreq(n, 1 / RATE) / 900) ** 2)
save(np.fft.irfft(spectrum, n), 'tide/toll.ogg', 0.85)


# --- Обшири ---
t = tone(2.0)
# Шум мушлі біля вуха наростає, під ним прокидається низький тон.
shell = noise(2.0, 250, 1100) * (t / 2) ** 1.5 * (0.7 + 0.3 * np.sin(2 * np.pi * 1.5 * t))
rise = np.sin(2 * np.pi * (55 * t + 12 * t ** 2)) * (t / 2) ** 2 * 0.7
save((shell + rise) * np.minimum(1, (2.0 - t) / 0.05), 'expanse/charge.ogg', 0.6)
t = tone(3.6)
reverse = np.pad(bell(98, 1.4, 1.5)[::-1], (0, int(RATE * 3.6) - int(RATE * 1.4)))
boom = np.roll(np.pad(bell(65.41, 2.2, 0.7), (0, int(RATE * 3.6) - int(RATE * 2.2))), int(RATE * 1.4))
wash = noise(3.6, 80, 1400) * np.interp(t, [0, 1.3, 1.5, 3.6], [0, .5, 1, 0])
save(0.8 * reverse + 1.3 * boom + 0.9 * wash, 'expanse/open.ogg', 0.85)
t = tone(2.0)
save(noise(2.0, 100, 2200) * np.interp(t, [0, .15, 2], [0, 1, 0]) * 0.7 + 0.6 * bell(196, 2.0, 1.4) * np.linspace(1, 0.2, len(t)), 'expanse/close.ogg', 0.65)
t = tone(0.9)
save(noise(0.9, 1200, 9000) * np.exp(-t * 18) + 0.6 * bell(311, 0.9, 4, 0.03) + 0.4 * np.roll(noise(0.9, 2000, 8000) * np.exp(-t * 30), int(RATE * .12)), 'expanse/crack.ogg', 0.6)
t = tone(2.6)
save(bell(110, 2.6, 0.9) + bell(116.5, 2.6, 0.9) + 0.5 * noise(2.6, 60, 900) * np.exp(-t * 1.5), 'expanse/clash.ogg', 0.8)
save(bell(82.41, 4.5, 0.6) + 0.4 * bell(123.47, 4.5, 0.8), 'expanse/toll.ogg', 0.9)
t = tone(2.8)
# Море здалеку мчить назад, накриває й глухне.
roar = noise(2.8, 60, 1800) * np.interp(t, [0, 1.1, 1.3, 2.5, 2.8], [0, .8, 1, .5, 0])
save(roar + 0.6 * noise(2.8, 30, 120) * np.interp(t, [0, 1.2, 2.8], [0, 1, 0]), 'expanse/seabed_surge.ogg', 0.75)


def seabed():
    """Тиша дна: далекий вітер, скрип корпусів і рідкі дзвони. Цикл без шва."""
    length = 24
    n = RATE * length
    t = np.arange(n) / RATE
    mix = noise(length, 60, 420) * (0.6 + 0.4 * np.sin(2 * np.pi * t * 2 / length))

    def add(wave, start, gain):
        np.add.at(mix, (int(start * RATE) + np.arange(len(wave))) % n, wave * gain)

    for start, freq in ((2, 130.81), (11.5, 98), (18, 146.83)):
        add(bell(freq, 7, 0.6), start, 0.16)
    for start in (5.5, 9, 15, 21.5):
        c = tone(1.3)
        creak = np.sign(np.sin(2 * np.pi * (46 * c + 9 * np.sin(c * 4)))) * np.sin(np.pi * c / 1.3) ** 2
        spectrum = np.fft.rfft(creak)
        spectrum[np.fft.rfftfreq(len(c), 1 / RATE) > 700] = 0
        add(np.fft.irfft(spectrum, len(c)), start, 0.12)
    save(mix, 'expanse/seabed_ambient.ogg', 0.45)


seabed()
t = tone(1.2)
save(bell(523.25, 1.2, 2.2) + 0.6 * np.roll(bell(783.99, 1.2, 2.5) * (t < 1.0), int(RATE * .1)), 'circle/open.ogg', 0.5)
t = tone(1.8)
save(bell(261.63, 1.8, 1.4) + 0.8 * bell(392, 1.8, 1.4) + noise(1.8, 300, 4000) * np.exp(-t * 7), 'circle/counter.ogg', 0.8)


# --- Бій ---
t = tone(1.6)
# Удар у такт: язик б'є об стінку, дзвін відповідає чистою квінтою.
save(bell(329.63, 1.6, 1.6) + 0.7 * bell(493.88, 1.6, 2) + 0.8 * noise(1.6, 1500, 8000) * np.exp(-t * 55), 'beat/hit.ogg', 0.8)
t = tone(0.4)
save(np.sin(2 * np.pi * 95 * t) * np.exp(-t * 22) + 0.4 * noise(0.4, 150, 900) * np.exp(-t * 30), 'beat/miss.ogg', 0.5)
peal = sum(np.roll(np.pad(bell(f, 2.6, 1), (0, RATE)), int(RATE * d)) for f, d in ((659.25, 0), (493.88, .13), (392, .26), (329.63, .39), (164.81, .55)))
save(peal, 'beat/full.ogg', 0.9)
t = tone(0.6)
save(noise(0.6, 300, 3000) * np.interp(t, [0, .08, .6], [0, 1, 0]) ** 2 + 0.5 * bell(196, 0.6, 5), 'combo/swing.ogg', 0.6)
t = tone(0.9)
save(noise(0.9, 400, 2500) * np.sin(np.pi * t / 0.9) ** 2 * (0.6 + 0.4 * np.sin(2 * np.pi * 9 * t)) + 0.5 * bell(246.94, 0.9, 3), 'combo/round.ogg', 0.65)
t = tone(1.8)
save(1.2 * np.sin(2 * np.pi * (52 * t + 8 * (1 - np.exp(-t * 16)))) * np.exp(-t * 5) + 0.7 * bell(110, 1.8, 1.2) + 0.5 * noise(1.8, 100, 2500) * np.exp(-t * 16), 'combo/toll.ogg', 0.9)
t = tone(0.5)
save(noise(0.5, 500, 4500) * np.interp(t, [0, .06, .5], [0, 1, 0]) ** 1.5, 'combat/dodge.ogg', 0.5)
t = tone(0.45)
save(bell(220, 0.45, 9, 0.02) + noise(0.45, 400, 3500) * np.exp(-t * 35), 'combat/guard.ogg', 0.6)
t = tone(0.9)
save(noise(0.9, 800, 7000) * np.exp(-t * 14) + 0.7 * bell(146.83, 0.9, 4, 0.05), 'combat/guard_break.ogg', 0.7)
t = tone(1.3)
save(bell(783.99, 1.3, 2.2) + 0.6 * bell(1174.66, 1.3, 3) + 0.9 * noise(1.3, 3000, 11000) * np.exp(-t * 60), 'combat/parry.ogg', 0.75)
t = tone(1.9)
heart = sum(np.where(t > d, np.sin(2 * np.pi * 50 * (t - d)) * np.exp(-np.maximum(t - d, 0) * 16), 0) for d in (.25, .5, 1.25, 1.5))
save(0.5 * noise(1.9, 500, 1900) * np.sin(np.pi * t / 1.9) ** 2 * (0.3 + 0.7 * t / 1.9) + 0.8 * heart, 'breath/in.ogg', 0.5)
save(0.6 * noise(1.9, 200, 1000) * np.interp(t, [0, .2, 1.9], [0, 1, 0]) + 0.6 * bell(261.63, 1.9, 1.6), 'breath/out.ogg', 0.55)
wake = sum(np.roll(np.pad(bell(f, 3, 0.9), (0, RATE)), int(RATE * d)) for f, d in ((130.81, 0), (196, .4), (261.63, .8), (392, 1.2)))
save(wake, 'breath/awaken.ogg', 0.7)


# --- Склярський лад ---
# Власний генератор чисел: старі звуки не залежать від нових.
rng = np.random.default_rng(66)


def mixed(seconds, *parts):
    """Складає звуки з різним початком: (хвиля, початок у секундах, гучність)."""
    out = np.zeros(int(RATE * seconds))
    for wave, start, gain in parts:
        at = int(RATE * start)
        piece = wave[:max(0, len(out) - at)]
        out[at:at + len(piece)] += piece * gain
    return out


def clink(freq, seconds=0.5, decay=14):
    """Дзенькіт скла: негармонійні високі тони, що швидко гаснуть."""
    t = tone(seconds)
    return sum(a * np.sin(2 * np.pi * freq * r * t) * np.exp(-decay * d * t)
               for r, a, d in ((1, 1, 1), (2.32, .6, 1.4), (4.25, .35, 2), (6.63, .2, 3))) * np.minimum(1, t / 0.001)


def rim(freq, seconds):
    """Спів келиха: чистий тон, що наростає й ледь тремтить."""
    t = tone(seconds)
    swell = np.interp(t, [0, seconds * .3, seconds * .75, seconds], [0, 1, .8, 0])
    return swell * (1 + .18 * np.sin(2 * np.pi * 5.2 * t)) * (np.sin(2 * np.pi * freq * t) + .22 * np.sin(2 * np.pi * freq * 2.01 * t)
                                                             + .05 * noise(seconds, 2500, 6000))


save(mixed(0.9, (noise(0.3, 2500, 11000) * np.exp(-tone(0.3) * 14), 0, .7),
           *[(clink(f, .4, 20), d, .5) for f, d in ((2100, 0), (2600, .03), (1850, .06), (3100, .09), (2350, .13))]), 'glass/shards.ogg', 0.55)
save(mixed(0.9, (clink(1250, .9, 7), 0, 1), (noise(.2, 1500, 7000) * np.exp(-tone(.2) * 30), 0, .4)), 'glass/pane.ogg', 0.55)
t = tone(1.1)
save(noise(1.1, 300, 1500) * np.sin(np.pi * t / 1.1) ** 2 * .7 + .6 * np.sin(2 * np.pi * (260 * t + 150 * t ** 2)) * np.sin(np.pi * t / 1.1) ** 2
     + mixed(1.1, (clink(1700, .4, 12), .7, .4)), 'glass/bubble.ogg', 0.55)
save(mixed(2.0, (rim(740, 2.0), 0, 1), (clink(1480, .8, 6), 0, .5)), 'glass/lens.ogg', 0.45)
save(mixed(3.0, (rim(587.33, 3.0), 0, 1), (rim(880, 2.6), .25, .7), (rim(1174.66, 2.0), .6, .45)), 'glass/sing.ogg', 0.7)
save(mixed(1.5, (noise(1.0, 1800, 12000) * np.exp(-tone(1.0) * 9), 0, 1),
           *[(clink(rng.uniform(1500, 4200), .5, 16), rng.uniform(0, .6), rng.uniform(.25, .6)) for _ in range(14)]), 'glass/shatter.ogg', 0.7)


# --- Гончарний лад ---
def squelch(seconds, pitch):
    """М'яка мокра глина: низький шум, що чавкає."""
    t = tone(seconds)
    gulp = np.sin(2 * np.pi * (pitch * t + pitch * .5 * np.exp(-t * 18))) * np.exp(-t * 12)
    return noise(seconds, 120, 1100) * np.exp(-t * 11) + .9 * gulp


def pot(freq, seconds=.8, decay=9):
    """Стукіт черепка: глухий короткий тон без дзвінкого хвоста."""
    t = tone(seconds)
    return (np.sin(2 * np.pi * freq * t) + .5 * np.sin(2 * np.pi * freq * 1.71 * t) * np.exp(-t * 6)) * np.exp(-decay * t) + .3 * noise(seconds, 400, 2600) * np.exp(-t * 45)


save(mixed(1.0, (squelch(.5, 110), 0, 1), (squelch(.5, 90), .28, .9), (squelch(.4, 130), .55, .7)), 'clay/knead.ogg', 0.6)
save(mixed(0.7, (squelch(.6, 75), 0, 1), (noise(.3, 300, 2500) * np.exp(-tone(.3) * 16), .01, .5)), 'clay/splat.ogg', 0.7)
t = tone(3.6)
hum = np.sin(2 * np.pi * (38 * t + 7 * t ** 2 * np.exp(-t * .3))) + .4 * noise(3.6, 90, 500) * (.6 + .4 * np.sin(2 * np.pi * 4.5 * t))
save(hum * np.interp(t, [0, .5, 3.0, 3.6], [0, 1, .9, 0]), 'clay/wheel.ogg', 0.6)
t = tone(2.6)
fire = noise(2.6, 60, 900) * np.interp(t, [0, .5, 1.0, 2.6], [0, 1, .7, 0])
save(mixed(2.6, (fire, 0, 1), (pot(70, .8, 6), 0, .8), *[(noise(.03, 900, 6000), rng.uniform(.4, 2.2), .5) for _ in range(12)]), 'clay/kiln.ogg', 0.7)
t = tone(1.2)
save(noise(1.2, 900, 6000) * np.interp(t, [0, .15, 1.2], [0, .6, 0]) + mixed(1.2, (pot(330, .8, 7), .1, .9), (pot(415, .6, 9), .25, .5)), 'clay/bake.ogg', 0.6)
save(mixed(1.1, (noise(.5, 500, 5000) * np.exp(-tone(.5) * 22), 0, 1), (pot(240), 0, .9),
           *[(pot(rng.uniform(300, 900), .3, 20), rng.uniform(.05, .6), rng.uniform(.3, .6)) for _ in range(8)]), 'clay/crack.ogg', 0.75)

# --- Їхні обшири ---
save(mixed(2.8, *[(clink(f, .9, 6), d, .5) for f, d in ((880, 0), (1108.7, .25), (1318.5, .5), (1760, .75), (2217.5, 1.0))], (rim(440, 2.8), 0, .7)), 'expanse/window_aim.ogg', 0.55)
save(mixed(2.2, (clink(659.25, 2.0, 2.5), 0, 1), (clink(987.77, 1.6, 3), .02, .7), (noise(1.0, 3000, 12000) * np.exp(-tone(1.0) * 7), 0, .5), (bell(164.81, 2.2, 1.4), 0, .5)), 'expanse/window_flash.ogg', 0.8)
t = tone(4.6)
turn = 1 + np.clip(t, 0, 1.2) * 1.5
save((noise(4.6, 50, 420) * (.55 + .45 * np.sin(2 * np.pi * np.cumsum(turn) / RATE)) + .5 * np.sin(2 * np.pi * np.cumsum(28 + 8 * turn) / RATE))
     * np.interp(t, [0, .8, 3.8, 4.6], [0, 1, .9, 0]), 'expanse/workshop_spin.ogg', 0.75)
t = tone(3.0)
save(noise(3.0, 50, 1400) * np.interp(t, [0, 2.4, 2.75, 3.0], [0, .8, 1, 0]) ** 1.6 + .5 * np.sin(2 * np.pi * (40 * t + 6 * t ** 2)) * (t / 3) ** 2 * np.minimum(1, (3 - t) / .1), 'expanse/workshop_heat.ogg', 0.75)


def ambience(name, length, base, events):
    """Тло без шва: базовий шум і рідкі звуки, хвости яких переходять на початок."""
    n = RATE * length
    mix = base(np.arange(n) / RATE, length)
    for wave, start, gain in events:
        np.add.at(mix, (int(start * RATE) + np.arange(len(wave))) % n, wave * gain)
    save(mix, name, 0.42)


ambience('expanse/window_ambient.ogg', 24,
         lambda t, length: .35 * noise(length, 200, 900) * (.6 + .4 * np.sin(2 * np.pi * t * 3 / length)) + .10 * np.sin(2 * np.pi * 220 * t) * (.5 + .5 * np.sin(2 * np.pi * t * 2 / length)),
         [(clink(f, 1.6, 3), s, .22) for f, s in ((1318.5, 1.5), (987.8, 5), (1760, 9.2), (1174.7, 13), (1480, 17.4), (880, 21))] + [(rim(440, 5), 7, .12), (rim(329.63, 6), 15, .12)])
ambience('expanse/workshop_ambient.ogg', 24,
         lambda t, length: .6 * noise(length, 40, 260) * (.7 + .3 * np.sin(2 * np.pi * t * 4 / length)),
         [(pot(f, .8, 7), s, .3) for f, s in ((150, 3), (190, 3.6), (130, 10), (210, 16.5), (160, 17), (140, 22))]
         + [(noise(.04, 700, 5000), float(s), .25) for s in rng.uniform(0, 23.5, 34)])
