package clre20.customDisc.pack;

import org.bukkit.entity.Player;

import java.util.UUID;

/** 交給 MCPackHub 合併發送。用介面隔開，沒裝 MCPackHub 時不會載入它的類別。 */
interface PackHubLink {

    /** 開機時告訴 MCPackHub 要等這個插件的資源包。 */
    void expect();

    /** 提交 Java 版 zip 與基岩版 .mcpack（沒有的給 null）。任何執行緒都可以呼叫。 */
    void submit(byte[] java, byte[] bedrock);

    /** 移除提交的資源包。 */
    void withdraw();

    /** 請 MCPackHub 重新送合併包給這位玩家。 */
    void resend(Player player);

    /** 合併包在玩家端的資源包 ID。 */
    UUID packId();

    /** 取消註冊的監聽器。 */
    void close();
}
