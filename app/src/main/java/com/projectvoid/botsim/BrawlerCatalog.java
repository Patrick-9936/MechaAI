package com.projectvoid.botsim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Brawler catalogue: list of maps (brawl ball arene) and brawler metadata.
 * (was BrawlerCatalog)
 */
public abstract class BrawlerCatalog {
    /** All brawlers ordered by rarity. */
    public static final List a;

    static {
        Collections.unmodifiableList(Arrays.asList("Back Pocket", "Backnet Bonanza", "Backyard Bowl", "Bank Shot", "Barrel Vault", "Bb Augcomp1", "Beach Ball", "Binary Coding", "Boxing Day", "Center Field", "Center Stage", "Circular Motion", "Clean Shot", "Coarse Course", "Crossing", "Curveball", "Deadly Deflections", "Double Jeopardy", "Encirclement", "Extra Bouncy", "Fast Fork", "Field Goal", "Firm Grip", "Flute Chutes", "Fox in the Box", "Full Tilt", "Galaxy Arena", "Goalies", "Goalkeeper's Dream", "Goalmouth Scramble", "Grab the Moment", "Grass Knot", "Hairdryer Treatment", "Happy Feet", "High Score", "Impossible Arena", "Iron Bars", "Iron Corridor", "Jumping Beans", "Keeper's Corner", "Kickoff Coliseum", "Make it Bounce", "Match 1123581321", "Midfield Madness", "No Good Deed", "Nutmeg", "Off the Line", "Offside Trap", "Penalty Kick", "Penalty Park", "Pinball Dreams", "Ping Pong", "Pinhole Punt", "Playbox", "Pool Party", "Post Haste", "Power Shot", "Priceless Cactus", "Puddle Splash", "Razzle Dazzle", "Retina", "Rooftop Runners", "Rush", "Second Try", "Shoulder Bash", "Side Jump", "Side Strike", "Sidetrack", "Singed Earth", "Slalom Slam", "Sneaky Fields", "Spider Crawler", "Spiraling Out", "Square Off", "Stepping Stones", "Sticky Notes", "Strange", "Substitute", "Sunny Soccer", "Super Beach", "Trickey", "Triple Dribble", "Turtle Shell", "Warped Beach", "Wavedash", "Weak Foot", "Well Cut", "Winter Party"));
        ArrayList arrayList = new ArrayList();
        a(arrayList, "НАЧАЛЬНЫЙ", -11559459, "shelly:Шелли");
        a(arrayList, "РЕДКИЙ", -11225780, "barley:Барли", "brock:Брок", "bull:Булл", "colt:Кольт", "elprimo:Эль Примо", "nita:Нита", "poco:Поко", "rosa:Роза");
        a(arrayList, "СВЕРХРЕДКИЙ", -13456920, "8bit:8-Бит", "carl:Карл", "darryl:Дэррил", "dynamike:Динамайк", "gus:Гас", "jacky:Джеки", "jessie:Джесси", "penny:Пенни", "rico:Рико", "tick:Тик");
        a(arrayList, "ЭПИЧЕСКИЙ", -6597176, "angelo:Анджело", "ash:Эш", "bea:Беа", "belle:Белль", "berry:Берри", "bibi:Биби", "bo:Бо", "bolt:Болт", "bonnie:Бонни", "colette:Колетт", "edgar:Эдгар", "emz:Эмз", "frank:Фрэнк", "gale:Гэйл", "griff:Грифф", "grom:Гром", "hank:Хэнк", "larrylawrie:Ларри и Лори", "lola:Лола", "maisie:Мэйси", "mandy:Мэнди", "meeple:Мипл", "nani:Нани", "pam:Пэм", "pearl:Пёрл", "piper:Пайпер", "sam:Сэм", "shade:Шейд", "stu:Сту", "trunk:Транк");
        a(arrayList, "МИФИЧЕСКИЙ", -2012816, "alli:Алли", "buster:Бастер", "buzz:Базз", "byron:Байрон", "charlie:Чарли", "chuck:Чак", "clancy:Клэнси", "cosmo:Космо", "damian:Дэмиан", "doug:Даг", "eve:Ева", "fang:Фэнг", "finx:Финкс", "gene:Джин", "gigi:Джиджи", "glowy:Глоуи", "gray:Грей", "jaeyong:Джей-Йонг", "janet:Джанет", "juju:Джуджу", "lily:Лили", "lou:Лу", "lumi:Луми", "max:Макс", "melodie:Мелоди", "mico:Мико", "mina:Мина", "moe:Мо", "mortis:Мортис", "mrp:Мистер П.", "najia:Najia", "ollie:Олли", "otis:Отис", "rt:R-T", "ruffs:Гавс", "sprout:Спраут", "squeak:Скуик", "starrnova:Старр Нова", "tara:Тара", "willow:Уиллоу", "ziggy:Зигги", "wendy:Венди", "vince:Винс", "rey:Рей", "ruby:Руби");
        a(arrayList, "ЛЕГЕНДАРНЫЙ", -805826, "amber:Амбер", "chester:Честер", "cordelius:Корделиус", "crow:Ворон", "draco:Драко", "kenji:Кэндзи", "kit:Кит", "leon:Леон", "meg:Мэг", "pierce:Пирс", "sandy:Сэнди", "spike:Спайк", "surge:Вольт", "nori:Нори", "thunderfrogs:Громовые лягушки");
        a(arrayList, "УЛЬТРАЛЕГЕНДАРНЫЙ", -39588, "kaze:Кадзэ", "sirius:Сириус");
        a = Collections.unmodifiableList(arrayList);
    }

    public static void a(ArrayList list, String rarity, int color, String... entries) {
        for (String entry : entries) {
            String[] parts = entry.split(":", 2);
            String id = parts[0];
            String nameEn;
            if ("thunderfrogs".equals(id)) {
                nameEn = "Thunder Frogs";
            } else if ("larrylawrie".equals(id)) {
                nameEn = "Larry & Lawrie";
            } else if ("jaeyong".equals(id)) {
                nameEn = "Jae-yong";
            } else if ("mrp".equals(id)) {
                nameEn = "Mr. P";
            } else if ("rt".equals(id)) {
                nameEn = "R-T";
            } else if ("starrnova".equals(id)) {
                nameEn = "Starr Nova";
            } else if ("elprimo".equals(id)) {
                nameEn = "El Primo";
            } else if ("8bit".equals(id)) {
                nameEn = "8-Bit";
            } else if ("cosmo".equals(id)) {
                nameEn = "Cosmo";
            } else {
                StringBuilder sb = new StringBuilder();
                for (String word : id.split("[-_]")) {
                    if (!word.isEmpty()) {
                        sb.append(Character.toUpperCase(word.charAt(0)));
                        sb.append(word.substring(1));
                    }
                }
                nameEn = sb.toString();
            }
            list.add(new BrawlerMeta(id, nameEn, parts[1], rarity, color));
        }
    }

    /** Lookup by id / English / Russian name; falls back to the first brawler. */
    public static BrawlerMeta b(String query) {
        BrawlerMeta meta = c(query);
        return meta != null ? meta : (BrawlerMeta) a.get(0);
    }

    /** Case-insensitive lookup by id, English or Russian name; null if unknown. */
    public static BrawlerMeta c(String query) {
        if (query == null) {
            return null;
        }
        String lower = query.trim().toLowerCase(Locale.ROOT);
        for (Object item : a) {
            BrawlerMeta meta = (BrawlerMeta) item;
            if (meta.a.equals(lower)
                    || meta.b.toLowerCase(Locale.ROOT).equals(lower)
                    || meta.c.toLowerCase(Locale.ROOT).equals(lower)) {
                return meta;
            }
        }
        return null;
    }
}
