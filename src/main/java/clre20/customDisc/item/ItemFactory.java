package clre20.customDisc.item;

import clre20.customDisc.CustomDisc;
import clre20.customDisc.data.CustomSound;
import clre20.customDisc.data.SoundType;
import clre20.customDisc.pack.DatapackService;
import clre20.customDisc.util.McVersion;
import clre20.customDisc.util.Text;
import clre20.customDisc.util.Vanilla;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.MusicInstrument;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.inventory.meta.components.JukeboxPlayableComponent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * 產生自訂唱片／號角物品。
 * 物品只記錄 ID（例如 disc:my_song）和版本簽章，名稱、描述等都從 yml 讀取，
 * 所以編輯之後，玩家手上的舊物品在下次被看到時會自動更新。
 */
public final class ItemFactory {

    private final CustomDisc plugin;
    private final NamespacedKey idKey;
    private final NamespacedKey sigKey;
    private final NamespacedKey skinKey;

    public ItemFactory(CustomDisc plugin) {
        this.plugin = plugin;
        this.idKey = new NamespacedKey(plugin, "id");
        this.sigKey = new NamespacedKey(plugin, "sig");
        this.skinKey = new NamespacedKey(plugin, "skin");
    }

    /** 物品上的 ID（disc:xxx / horn:xxx），不是自訂物品則回傳 null。 */
    public String idOf(ItemStack item) {
        // 快速過濾：只有唱片和山羊角才可能是自訂物品，其他物品不讀 ItemMeta（避免建立物件）
        if (item == null || !maybeCustom(item.getType()) || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
    }

    private static boolean maybeCustom(Material type) {
        return type == Material.GOAT_HORN || Vanilla.isDisc(type);
    }

    public boolean isCustom(ItemStack item) {
        return idOf(item) != null;
    }

    /** 找出物品對應的資料；物品不是自訂物品或已被刪除時回傳 null。 */
    public CustomSound soundOf(ItemStack item) {
        String id = idOf(item);
        if (id == null) {
            return null;
        }
        int cut = id.indexOf(':');
        if (cut < 0) {
            return null;
        }
        SoundType type = SoundType.fromId(id.substring(0, cut));
        if (type == null) {
            return null;
        }
        return plugin.store().get(type, id.substring(cut + 1));
    }

    /** 自訂物品但資料已被刪除。 */
    public boolean isInvalid(ItemStack item) {
        return isCustom(item) && soundOf(item) == null;
    }

    public ItemStack create(CustomSound s, int amount) {
        ItemStack item = new ItemStack(s.type() == SoundType.DISC ? Vanilla.material(s.appearance()) : Material.GOAT_HORN);
        item.setAmount(Math.max(1, Math.min(amount, item.getMaxStackSize())));
        apply(item, s);
        return item;
    }

    private String signature(CustomSound s) {
        if (s == null) {
            return "x";
        }
        // p2：1.3.1 起插件播放模式的號角不帶樂器；p3：1.5.2 起明確移除樂器元件。舊物品要更新
        return s.revision() + ":" + (plugin.datapack().isNative(s) ? "n" : "p3");
    }

    private void apply(ItemStack item, CustomSound s) {
        boolean nativeMode = plugin.datapack().isNative(s);
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.item(s.displayName()));
        meta.lore(Text.itemLines(s.lore()));
        hideExtraTooltip(meta);

        if (s.type() == SoundType.DISC) {
            // 1.21.5 起歌名提示改由 tooltip_display 隱藏（上面的旗標）；舊版要在元件裡關掉
            boolean oldTooltip = !McVersion.current().atLeast(1, 21, 5);
            if (nativeMode || oldTooltip) {
                JukeboxPlayableComponent jukebox = meta.getJukeboxPlayable();
                if (nativeMode) {
                    jukebox.setSongKey(DatapackService.key(s));
                }
                if (oldTooltip) {
                    try {
                        jukebox.setShowInTooltip(false);
                    } catch (Throwable ignored) {
                    }
                }
                meta.setJukeboxPlayable(jukebox);
            }
        } else if (meta instanceof MusicInstrumentMeta horn) {
            MusicInstrument instrument = null;
            if (nativeMode) {
                instrument = Registry.INSTRUMENT.get(DatapackService.key(s));
            }
            // 插件播放模式不帶樂器：客戶端按下去時會依物品上的樂器自己先播一次聲音，
            // 帶原版樂器的話吹的人會聽到原版號角聲。沒有樂器的山羊角客戶端不會播任何聲音，
            // 只聽得到插件送的自訂聲音。（原生模式的樂器就是自訂聲音，照常保留）
            horn.setInstrument(nativeMode ? (instrument != null ? instrument : Vanilla.instrument(s.appearance())) : null);
        }

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(idKey, PersistentDataType.STRING, s.id());
        pdc.set(sigKey, PersistentDataType.STRING, signature(s));
        // 自訂外觀：ItemSkin 看到 customdisc:skin 後套用（沒裝 ItemSkin 時沒有作用）
        if (s.skin() != null) {
            pdc.set(skinKey, PersistentDataType.STRING, s.skin());
        } else {
            pdc.remove(skinKey);
        }
        item.setItemMeta(meta);
        if (s.type() == SoundType.HORN && !nativeMode) {
            removeInstrument(item);
        }
    }

    /**
     * 插件播放模式的號角明確移除樂器元件（!minecraft:instrument）。
     * 1.21.5 起山羊角預設帶「沉思」樂器，只是不寫樂器的話 Geyser 會照預設替基岩版玩家播一次原版號角聲，
     * 疊在插件送的自訂聲音上。舊版沒有這個 API 時略過（舊版山羊角沒有預設樂器）。
     */
    private static void removeInstrument(ItemStack item) {
        try {
            item.unsetData(io.papermc.paper.datacomponent.DataComponentTypes.INSTRUMENT);
        } catch (Throwable ignored) {
            // 舊版伺服器沒有資料元件 API
        }
    }

    private static void hideExtraTooltip(ItemMeta meta) {
        try {
            meta.addItemFlags(ItemFlag.valueOf("HIDE_ADDITIONAL_TOOLTIP"));
        } catch (Throwable ignored) {
            // 新版沒有這個旗標時就不隱藏
        }
    }

    /**
     * 物品如果已經過期（資料被編輯、刪除或原生模式狀態改變），回傳更新後的新物品；不需要更新時回傳 null。
     */
    public ItemStack refresh(ItemStack item) {
        String id = idOf(item);
        if (id == null) {
            return null;
        }
        CustomSound s = soundOf(item);
        String want = signature(s);
        String have = item.getItemMeta().getPersistentDataContainer().get(sigKey, PersistentDataType.STRING);
        if (want.equals(have)) {
            return null;
        }
        ItemMeta oldMeta = item.getItemMeta();
        Component customName = oldMeta.hasDisplayName() ? oldMeta.displayName() : null;

        ItemStack fresh;
        if (s == null) {
            fresh = invalid(item, id);
        } else {
            fresh = create(s, item.getAmount());
            fresh.setAmount(item.getAmount());
        }
        if (customName != null) {
            ItemMeta m = fresh.getItemMeta();
            m.displayName(customName);
            fresh.setItemMeta(m);
        }
        return fresh;
    }

    /** 已刪除的唱片／號角：保留外觀，標示已失效。 */
    private ItemStack invalid(ItemStack old, String id) {
        ItemStack item = old.clone();
        ItemMeta meta = item.getItemMeta();
        String typeName = (id.startsWith("horn:") ? SoundType.HORN : SoundType.DISC).displayName();
        meta.itemName(Text.item(plugin.messages().get("item.invalid-name", "type", typeName)));
        meta.lore(Text.itemLines(plugin.messages().list("item.invalid-lore", "type", typeName)));
        meta.getPersistentDataContainer().set(sigKey, PersistentDataType.STRING, "x");
        item.setItemMeta(meta);
        return item;
    }
}
