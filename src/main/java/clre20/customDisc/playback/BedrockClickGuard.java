package clre20.customDisc.playback;

import clre20.customDisc.CustomDisc;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 基岩版玩家拿著自訂外觀的唱片（Geyser 自訂物品）點唱片機時，用戶端會送兩次點擊（相隔約 120 毫秒，
 * 剛好超過 Geyser 去除重複點擊的 110 毫秒），第一下放進去、第二下又退出來。
 * 同一位基岩版玩家在 350 毫秒內再點同一台唱片機就忽略。Java 版玩家不受影響。
 */
public final class BedrockClickGuard implements Listener {

    private static final long WINDOW_MS = 350;

    private record Last(Location block, long time) {
    }

    private final CustomDisc plugin;
    private final Map<UUID, Last> last = new HashMap<>();

    public BedrockClickGuard(CustomDisc plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || block.getType() != Material.JUKEBOX
                || plugin.bedrock() == null || !plugin.bedrock().isBedrock(event.getPlayer())) {
            return;
        }
        UUID id = event.getPlayer().getUniqueId();
        long now = System.currentTimeMillis();
        Last prev = last.get(id);
        if (prev != null && now - prev.time() < WINDOW_MS && prev.block().equals(block.getLocation())) {
            event.setCancelled(true);
            return;
        }
        last.put(id, new Last(block.getLocation(), now));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        last.remove(event.getPlayer().getUniqueId());
    }
}
