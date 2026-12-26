package ru.auracode.expansion.auranick;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Встроенный каталог готовых градиентов: 7 категорий по 12 палитр.
 */
public final class GradientCatalog {
    public static final String ALL_ID = "all";

    public record Category(String id, String name, String accent, List<GradientPreset> presets) {
        public Category {
            presets = presets == null ? List.of() : List.copyOf(presets);
        }
    }

    private static final List<Category> CATEGORIES = List.of(
            new Category("neon", "Неон", "#FF2A85", List.of(
                    preset("neon-aurora", "Аврора", "Неон", List.of("#00F5A0", "#00D9F5"), false, false),
                    preset("neon-classic", "Неон", "Неон", List.of("#FF00FF", "#00FFFF"), true, false),
                    preset("cyberpunk", "Киберпанк", "Неон", List.of("#FCEE09", "#FF2A85", "#00E5FF"), true, false),
                    preset("glitch", "Глитч", "Неон", List.of("#FF3CAC", "#784BA0", "#2B86C5"), false, false),
                    preset("pulse", "Пульс", "Неон", List.of("#FF0055", "#FF9900"), true, false),
                    preset("matrix", "Матрица", "Неон", List.of("#00FF41", "#008F11"), false, false),
                    preset("volt", "Вольт", "Неон", List.of("#F9F871", "#00F0FF"), false, false),
                    preset("pink-laser", "Розовый лазер", "Неон", List.of("#FF6EC7", "#FF2D95"), false, false),
                    preset("electric", "Электрик", "Неон", List.of("#00E5FF", "#7C4DFF"), true, false),
                    preset("fuchsia", "Фуксия", "Неон", List.of("#FF00AA", "#FFCC00"), false, false),
                    preset("hologram", "Голограмма", "Неон", List.of("#A18CD1", "#FBC2EB", "#8EC5FC"), false, false),
                    preset("acid", "Кислота", "Неон", List.of("#CCFF00", "#00FFCC"), true, false)
            )),
            new Category("nature", "Природа", "#34D399", List.of(
                    preset("spring", "Весна", "Природа", List.of("#56AB2F", "#A8E063"), false, false),
                    preset("forest", "Лес", "Природа", List.of("#134E5E", "#71B280"), false, false),
                    preset("emerald", "Изумруд", "Природа", List.of("#0F2027", "#2C5364", "#00B09B"), false, false),
                    preset("foliage", "Листва", "Природа", List.of("#7CB342", "#C0CA33"), false, false),
                    preset("mint", "Мята", "Природа", List.of("#43C6AC", "#F8FFAE"), false, false),
                    preset("pine", "Хвоя", "Природа", List.of("#1D976C", "#93F9B9"), false, false),
                    preset("lime", "Лайм", "Природа", List.of("#76B852", "#8DC26F"), false, false),
                    preset("bamboo", "Бамбук", "Природа", List.of("#3CA55C", "#B5AC49"), false, false),
                    preset("olive", "Олива", "Природа", List.of("#A8B820", "#6B8E23"), false, false),
                    preset("rain", "Дождь", "Природа", List.of("#00B4DB", "#0083B0"), false, false),
                    preset("grass", "Трава", "Природа", List.of("#11998E", "#38EF7D"), false, false),
                    preset("cactus", "Кактус", "Природа", List.of("#2E7D32", "#A5D6A7"), false, false)
            )),
            new Category("sunset", "Закат", "#FB923C", List.of(
                    preset("sunset", "Закат", "Закат", List.of("#FF512F", "#F09819"), false, false),
                    preset("flame", "Пламя", "Закат", List.of("#F12711", "#F5AF19"), true, false),
                    preset("peach", "Персик", "Закат", List.of("#FFB347", "#FFCC33"), false, false),
                    preset("mango", "Манго", "Закат", List.of("#F7971E", "#FFD200"), false, false),
                    preset("ruby", "Рубин", "Закат", List.of("#EB3349", "#F45C43"), true, false),
                    preset("coral", "Коралл", "Закат", List.of("#FF6A88", "#FF99AC"), false, false),
                    preset("orange", "Апельсин", "Закат", List.of("#FF8008", "#FFC837"), false, false),
                    preset("sunset-soft", "Нежный закат", "Закат", List.of("#EE9CA7", "#FFDDE1"), false, false),
                    preset("autumn", "Осень", "Закат", List.of("#D38312", "#A83279"), false, false),
                    preset("grapefruit", "Грейпфрут", "Закат", List.of("#F0616D", "#FF9A8B"), false, false),
                    preset("dream", "Мечта", "Закат", List.of("#FF9A9E", "#FAD0C4"), false, false),
                    preset("desert", "Пустыня", "Закат", List.of("#FF7E5F", "#FEB47B"), false, false)
            )),
            new Category("space", "Космос", "#818CF8", List.of(
                    preset("space", "Космос", "Космос", List.of("#0F0C29", "#302B63", "#24243E"), false, false),
                    preset("galaxy", "Галактика", "Космос", List.of("#3A1C71", "#D76D77", "#FFAF7B"), false, false),
                    preset("nebula", "Туманность", "Космос", List.of("#41295A", "#2F0743", "#6A0572"), false, false),
                    preset("planet", "Планета", "Космос", List.of("#1E3C72", "#2A5298"), false, false),
                    preset("star", "Звезда", "Космос", List.of("#141E30", "#243B55"), false, false),
                    preset("comet", "Комета", "Космос", List.of("#4B6CB7", "#182848"), false, false),
                    preset("moon", "Луна", "Космос", List.of("#2C3E50", "#4CA1AF"), false, false),
                    preset("milkyway", "Млечный путь", "Космос", List.of("#667EEA", "#764BA2"), true, false),
                    preset("venus", "Венера", "Космос", List.of("#ED4264", "#FFEDBC"), false, false),
                    preset("mars", "Марс", "Космос", List.of("#C33764", "#1D2671"), false, false),
                    preset("saturn", "Сатурн", "Космос", List.of("#0B8793", "#360033"), false, false),
                    preset("astral", "Астрал", "Космос", List.of("#7F00FF", "#E100FF"), true, false)
            )),
            new Category("ocean", "Океан", "#38BDF8", List.of(
                    preset("ocean", "Океан", "Океан", List.of("#2193B0", "#6DD5ED"), false, false),
                    preset("wave", "Волна", "Океан", List.of("#00C6FF", "#0072FF"), false, false),
                    preset("abyss", "Пучина", "Океан", List.of("#0F2027", "#203A43", "#2C5364"), false, false),
                    preset("aquamarine", "Аквамарин", "Океан", List.of("#1A2980", "#26D0CE"), false, false),
                    preset("depth", "Глубина", "Океан", List.of("#000046", "#1CB5E0"), false, false),
                    preset("breeze", "Бриз", "Океан", List.of("#56CCF2", "#2F80ED"), false, false),
                    preset("ice", "Лёд", "Океан", List.of("#83A4D4", "#B6FBFF"), false, false),
                    preset("reef", "Риф", "Океан", List.of("#0575E6", "#00F260"), false, false),
                    preset("foam", "Пена", "Океан", List.of("#E0EAFC", "#CFDEF3"), false, false),
                    preset("storm", "Шторм", "Океан", List.of("#373B44", "#4286F4"), false, false),
                    preset("nimbus", "Нимбус", "Океан", List.of("#2E3192", "#1BFFFF"), false, false),
                    preset("turquoise", "Бирюза", "Океан", List.of("#136A8A", "#267871"), false, false)
            )),
            new Category("classic", "Классика", "#FBBF24", List.of(
                    preset("pastel", "Пастель", "Классика", List.of("#FFDEE9", "#B5FFFC"), false, false),
                    preset("tender", "Нежность", "Классика", List.of("#FDDB92", "#FCB69F"), false, false),
                    preset("lavender", "Лаванда", "Классика", List.of("#C471F5", "#FA71CD"), false, false),
                    preset("rose", "Роза", "Классика", List.of("#F4C4F3", "#FC67FA"), false, false),
                    preset("icecream", "Пломбир", "Классика", List.of("#FFF1EB", "#ACE0F9"), false, false),
                    preset("sodamint", "Мятная сода", "Классика", List.of("#A1FFCE", "#FAFFD1"), false, false),
                    preset("lilac", "Сирень", "Классика", List.of("#B993D6", "#8CA6DB"), false, false),
                    preset("caramel", "Карамель", "Классика", List.of("#F6D365", "#FDA085"), false, false),
                    preset("berry", "Ягода", "Классика", List.of("#FBD3E9", "#BB377D"), false, false),
                    preset("pearl", "Жемчуг", "Классика", List.of("#D9AFD9", "#97D9E1"), false, false),
                    preset("strawberry", "Клубника", "Классика", List.of("#FF758C", "#FF7EB3"), false, false),
                    preset("air", "Воздух", "Классика", List.of("#D4FC79", "#96E6A1"), false, false),
            
                    preset("gold", "Золото", "Классика", List.of("#BF953F", "#FCF6BA", "#B38728"), true, false),
                    preset("silver", "Серебро", "Классика", List.of("#BDC3C7", "#2C3E50"), false, false),
                    preset("bronze", "Бронза", "Классика", List.of("#CD7F32", "#FFE0B2"), false, false),
                    preset("emperor", "Император", "Классика", List.of("#B8860B", "#FFD700"), false, false),
                    preset("sapphire", "Сапфир", "Классика", List.of("#003973", "#E5E5BE"), false, false),
                    preset("amethyst", "Аметист", "Классика", List.of("#9D50BB", "#6E48AA"), true, false),
                    preset("magic", "Магия", "Классика", List.of("#4776E6", "#8E54E9"), false, false),
                    preset("crown", "Корона", "Классика", List.of("#FDEB71", "#F8D800"), true, false),
                    preset("dark", "Тёмный", "Классика", List.of("#232526", "#414345"), false, false),
                    preset("light", "Светлый", "Классика", List.of("#8E9EAB", "#EEF2F3"), false, false),
                    preset("sky", "Небо", "Классика", List.of("#2980B9", "#6DD5FA", "#FFFFFF"), false, false),
                    preset("firebird", "Жар-птица", "Классика", List.of("#FF5F6D", "#FFC371"), false, false)
            ))
    );

    private static final List<GradientPreset> ALL;
    private static final java.util.Map<String, GradientPreset> BY_ID = new java.util.HashMap<>();

    static {
        List<GradientPreset> all = new ArrayList<>();
        for (Category category : CATEGORIES) {
            for (GradientPreset preset : category.presets()) {
                all.add(preset);
                BY_ID.put(preset.id().toLowerCase(java.util.Locale.ROOT), preset);
            }
        }
        ALL = List.copyOf(all);
    }

    private GradientCatalog() {
    }

    private static GradientPreset preset(String id, String name, String category,
                                         List<String> colors, boolean bold, boolean italic) {
        return new GradientPreset(id, name, category, colors, bold, italic);
    }

    public static List<Category> categories() {
        return CATEGORIES;
    }

    public static List<GradientPreset> all() {
        return ALL;
    }

    public static List<GradientPreset> byCategory(String categoryId) {
        if (categoryId == null || categoryId.isBlank() || ALL_ID.equalsIgnoreCase(categoryId)) {
            return ALL;
        }
        for (Category category : CATEGORIES) {
            if (category.id().equalsIgnoreCase(categoryId)) {
                return category.presets();
            }
        }
        return ALL;
    }

    public static Category category(String categoryId) {
        if (categoryId == null || categoryId.isBlank() || ALL_ID.equalsIgnoreCase(categoryId)) {
            return null;
        }
        for (Category category : CATEGORIES) {
            if (category.id().equalsIgnoreCase(categoryId)) {
                return category;
            }
        }
        return null;
    }

    public static GradientPreset byId(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return BY_ID.get(id.toLowerCase(java.util.Locale.ROOT));
    }

    public static GradientPreset random() {
        if (ALL.isEmpty()) {
            return null;
        }
        return ALL.get(ThreadLocalRandom.current().nextInt(ALL.size()));
    }
}