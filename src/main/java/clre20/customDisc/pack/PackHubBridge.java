package clre20.customDisc.pack;

import clre20.customDisc.CustomDisc;
import clre20.mCPackHub.api.PackHubSendEvent;
import clre20.mCPackHub.api.PackHubService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

import java.util.UUID;

/** MCPackHub 的實作。只有在 MCPackHub 啟用時才會載入這個類別。 */
final class PackHubBridge implements PackHubLink, Listener {

    private final CustomDisc plugin;
    private final PackHubService hub;

    private PackHubBridge(CustomDisc plugin, PackHubService hub) {
        this.plugin = plugin;
        this.hub = hub;
    }

    /** MCPackHub 沒有提供服務時回傳 null。 */
    static PackHubLink create(CustomDisc plugin) {
        PackHubService hub = PackHubService.get();
        if (hub == null) {
            return null;
        }
        PackHubBridge bridge = new PackHubBridge(plugin, hub);
        Bukkit.getPluginManager().registerEvents(bridge, plugin);
        return bridge;
    }

    @Override
    public void expect() {
        hub.expect(plugin);
    }

    @Override
    public void submit(byte[] java, byte[] bedrock) {
        hub.submit(plugin, java, bedrock);
    }

    @Override
    public void withdraw() {
        hub.withdraw(plugin);
    }

    @Override
    public void resend(Player player) {
        hub.resend(player);
    }

    @Override
    public UUID packId() {
        return hub.javaPackId();
    }

    @Override
    public void close() {
        HandlerList.unregisterAll(this);
    }

    /** MCPackHub 送出合併包：唱片機等載入完成再播。 */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSend(PackHubSendEvent event) {
        plugin.jukebox().packSent(event.getPlayer());
    }
}
