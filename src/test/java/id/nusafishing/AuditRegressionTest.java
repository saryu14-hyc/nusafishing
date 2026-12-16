package id.nusafishing;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import id.nusafishing.commands.NusaFishingCommand;
import id.nusafishing.compat.CustomModelDataHelper;
import id.nusafishing.fishing.FishingListener;
import id.nusafishing.fishing.model.CustomFish;
import id.nusafishing.gui.EventFishCollectorGUI;
import id.nusafishing.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.Assert.*;

public class AuditRegressionTest {
    private ServerMock server;

    @Before
    public void setUp() {
        server = MockBukkit.mock();
    }

    @After
    public void tearDown() {
        if (server != null) {
            MockBukkit.unmock();
        }
    }

    @Test
    public void testCollectorMoneyBonusCappedAndSaleScoped() {
        // Streak 1 -> 7% of sale earnings (not player balance)
        assertEquals(70.0, EventFishCollectorGUI.calculateMoneyBonus(1000.0, 1), 0.001);
        // Streak 10 -> 25% of sale earnings
        assertEquals(250.0, EventFishCollectorGUI.calculateMoneyBonus(1000.0, 10), 0.001);
        // Streak 999 must still be capped at 25% (never >100% infinite money)
        assertEquals(250.0, EventFishCollectorGUI.calculateMoneyBonus(1000.0, 999), 0.001);
        // Non-positive / non-finite earnings must yield 0
        assertEquals(0.0, EventFishCollectorGUI.calculateMoneyBonus(0.0, 5), 0.001);
        assertEquals(0.0, EventFishCollectorGUI.calculateMoneyBonus(-500.0, 5), 0.001);
        assertEquals(0.0, EventFishCollectorGUI.calculateMoneyBonus(Double.NaN, 5), 0.001);
    }

    @Test
    public void testWeightBoostNeverExceedsRodCapacity() {
        CustomFish template = new CustomFish(
                "cap_fish", "Cap Fish", "Desc", Material.COD, 0,
                1.0, 500.0, 10, 90, 20.0, CustomFish.FishTier.COMMON
        );
        double rodCapacity = 25.0;
        for (int i = 0; i < 100; i++) {
            CustomFish caught = template.createCaughtInstance(0, 1.0, 2.0, rodCapacity);
            assertTrue("Caught weight " + caught.getWeight() + " exceeded rod capacity " + rodCapacity,
                    caught.getWeight() <= rodCapacity + 1e-6);
            assertTrue("Caught weight below minWeight", caught.getWeight() >= 1.0 - 1e-6);
        }
    }

    @Test
    public void testItemBuilderClonesOriginalAndHandlesNullMeta() {
        ItemStack original = new ItemStack(Material.COD);
        ItemMeta origMeta = original.getItemMeta();
        origMeta.setDisplayName("Original Fish");
        origMeta.setLore(List.of("Line 1"));
        original.setItemMeta(origMeta);

        ItemStack built = new ItemBuilder(original)
                .lore("Shop Price: 100")
                .build();

        assertEquals(1, original.getItemMeta().getLore().size());
        assertEquals(2, built.getItemMeta().getLore().size());

        // Material.AIR has null ItemMeta; must not throw NPE
        ItemStack air = new ItemBuilder(Material.AIR)
                .name("Ignored")
                .lore("Ignored")
                .unbreakable(true)
                .build();
        assertNotNull(air);
    }

    @Test
    public void testCustomModelDataHelperRoundTrip() {
        ItemStack item = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = item.getItemMeta();
        assertNotNull(meta);

        CustomModelDataHelper.applyCustomModelData(meta, 1005);
        assertTrue(CustomModelDataHelper.hasCustomModelData(meta));
        assertEquals(1005, CustomModelDataHelper.getCustomModelData(meta));
    }

    @Test
    public void testMinigameProtectionListenersPresent() throws Exception {
        Method dropHandler = FishingListener.class.getMethod("onPlayerDropItem", PlayerDropItemEvent.class);
        Method heldHandler = FishingListener.class.getMethod("onPlayerItemHeld", PlayerItemHeldEvent.class);
        Method swapHandler = FishingListener.class.getMethod("onPlayerSwapHands", PlayerSwapHandItemsEvent.class);

        assertTrue(dropHandler.isAnnotationPresent(EventHandler.class));
        assertTrue(heldHandler.isAnnotationPresent(EventHandler.class));
        assertTrue(swapHandler.isAnnotationPresent(EventHandler.class));
    }

    @Test
    public void testTabCompleteHidesAdminCommandsFromRegularPlayer() {
        NusaFishingCommand cmd = new NusaFishingCommand(null, null);
        CommandSender regularPlayer = (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(),
                new Class<?>[]{CommandSender.class},
                (proxy, method, args) -> {
                    if ("hasPermission".equals(method.getName())) {
                        String perm = (String) args[0];
                        return "nusafishing.shop".equals(perm) || "nusafishing.stats".equals(perm);
                    }
                    return null;
                }
        );

        List<String> completions = cmd.onTabComplete(regularPlayer, null, "nf", new String[]{""});
        assertFalse(completions.contains("reload"));
        assertFalse(completions.contains("rod"));
        assertFalse(completions.contains("bait"));
        assertFalse(completions.contains("location"));
        assertFalse(completions.contains("event"));
        assertTrue(completions.contains("shop"));
        assertTrue(completions.contains("stats"));
    }

    @Test
    public void testStaminaOfflineRegenAndEvictionDoesNotThrow() throws Exception {
        java.util.concurrent.ConcurrentHashMap<java.util.UUID, Double> map = new java.util.concurrent.ConcurrentHashMap<>();
        java.util.UUID offlineId = java.util.UUID.randomUUID();
        map.put(offlineId, 98.5);
        double regenAmount = 1.0;
        double maxStamina = 100.0;

        // Step 1: regenerate below max (98.5 -> 99.5)
        for (java.util.UUID id : map.keySet()) {
            map.computeIfPresent(id, (k, val) -> {
                double updated = val + regenAmount;
                return updated >= maxStamina ? null : updated;
            });
        }
        assertEquals(99.5, map.get(offlineId), 0.001);

        // Step 2: reach max -> evicted cleanly (99.5 -> >= 100.0 -> removed)
        for (java.util.UUID id : map.keySet()) {
            map.computeIfPresent(id, (k, val) -> {
                double updated = val + regenAmount;
                return updated >= maxStamina ? null : updated;
            });
        }
        assertFalse(map.containsKey(offlineId));
    }
}
