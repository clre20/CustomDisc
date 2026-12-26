package clre20.customDisc.gui;

import clre20.customDisc.data.CustomSound;
import clre20.customDisc.data.SoundType;
import clre20.customDisc.util.Vanilla;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 自訂外觀：從 ItemSkin 的外觀裡挑一個（檔名以 cd. 開頭，放在 plugins/ItemSkin/skins/2d 或 3d），
 * 物品上記下外觀 id，ItemSkin 看到後套用（Java 版與基岩版）。
 */
final class SkinMenu extends EditorMenu {

    static final String PREFIX = "cd.";
    private static final int PER_PAGE = 45;

    SkinMenu(EditSession session) {
        super(session, 6, "gui.skin.title", 0);
    }

    static boolean itemSkinInstalled() {
        return Bukkit.getPluginManager().getPlugin("ItemSkin") != null;
    }

    /** ItemSkin 裡可以用的外觀 id（2d/cd.xxx、3d/cd.xxx），依名稱排序。 */
    static List<String> available() {
        List<String> out = new ArrayList<>();
        Plugin is = Bukkit.getPluginManager().getPlugin("ItemSkin");
        if (is == null) {
            return out;
        }
        File skins = new File(is.getDataFolder(), "skins");
        File[] d2 = new File(skins, "2d").listFiles((dir, n) -> n.startsWith(PREFIX) && n.toLowerCase(Locale.ROOT).endsWith(".png"));
        if (d2 != null) {
            for (File f : d2) {
                out.add("2d/" + f.getName().substring(0, f.getName().length() - 4));
            }
        }
        File[] d3 = new File(skins, "3d").listFiles((dir, n) -> n.startsWith(PREFIX) && new File(dir, n).isDirectory());
        if (d3 != null) {
            for (File f : d3) {
                out.add("3d/" + f.getName());
            }
        }
        out.sort(String::compareTo);
        return out;
    }

    /** 顯示用名稱：去掉 2d/、cd. 前綴。 */
    static String label(String skinId) {
        String n = skinId.length() > 3 ? skinId.substring(3) : skinId;
        return n.startsWith(PREFIX) ? n.substring(PREFIX.length()) : n;
    }

    /** 介面圖示直接換成這個外觀（Java 版看得到；基岩版的介面圖示由 ItemSkin 處理）。 */
    static void preview(ItemStack icon, String skinId) {
        ItemMeta meta = icon.getItemMeta();
        if (meta != null) {
            meta.setItemModel(new NamespacedKey("itemskin", skinId));
            icon.setItemMeta(meta);
        }
    }

    @Override
    protected void build() {
        CustomSound d = session.draft();
        Material base = d.type() == SoundType.DISC ? Vanilla.material(d.appearance()) : Material.GOAT_HORN;
        List<String> skins = available();
        if (skins.isEmpty()) {
            set(22, icon(Material.PAPER, text("gui.skin.empty-name"), lines("gui.skin.empty-lore")), null);
        }
        for (int i = 0; i < Math.min(PER_PAGE, skins.size()); i++) {
            String id = skins.get(i);
            boolean selected = id.equals(d.skin());
            ItemStack item = new ItemStack(base);
            preview(item, id);
            ItemStack icon = icon(item, text("gui.skin.option-name", "name", label(id)),
                    join(lines("gui.skin.option-lore", "id", id), one(selectLine(selected))));
            set(i, selected ? glow(icon) : icon, p -> {
                d.skin(id);
                editor().overview(p);
            });
        }
        ItemStack none = icon(new ItemStack(base), text("gui.skin.none-name"),
                join(lines("gui.skin.none-lore"), one(""), one(selectLine(d.skin() == null))));
        set(45, d.skin() == null ? glow(none) : none, p -> {
            d.skin(null);
            editor().overview(p);
        });
        set(49, icon(Material.ARROW, text("gui.back-overview"), List.of()), p -> editor().overview(p));
        fill(45, 53);
    }
}
