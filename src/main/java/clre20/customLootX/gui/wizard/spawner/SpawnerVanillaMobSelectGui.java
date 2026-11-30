package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.SpawnerMobEntry;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 試煉生怪磚 - 原版生物挑選介面 (代表物全面使用生怪蛋，支援敵對/中立/被動友好分類與分頁)
 */
public class SpawnerVanillaMobSelectGui extends CustomGuiHolder {

    /**
     * 生物分類枚舉
     */
    public enum MobCategory {
        ALL(Lang.t("text.spawner-vanilla-mob-select-gui.misc.m1"), Material.NETHER_STAR, Lang.t("text.spawner-vanilla-mob-select-gui.misc.m2")),
        HOSTILE(Lang.t("text.spawner-vanilla-mob-select-gui.misc.m3"), Material.IRON_SWORD, Lang.t("text.spawner-vanilla-mob-select-gui.misc.m4")),
        NEUTRAL(Lang.t("text.spawner-vanilla-mob-select-gui.misc.m5"), Material.ENDER_PEARL, Lang.t("text.spawner-vanilla-mob-select-gui.misc.m6")),
        PASSIVE(Lang.t("text.spawner-vanilla-mob-select-gui.misc.m7"), Material.WHEAT, Lang.t("text.spawner-vanilla-mob-select-gui.misc.m8"));

        private final String displayName;
        private final Material icon;
        private final String desc;

        MobCategory(String displayName, Material icon, String desc) {
            this.displayName = displayName;
            this.icon = icon;
            this.desc = desc;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Material getIcon() {
            return icon;
        }

        public String getDesc() {
            return desc;
        }
    }

    public record MobOption(EntityType type, Material icon, String name, String desc, MobCategory category) {}

    public static final List<MobOption> MOBS = List.of(
            new MobOption(EntityType.BREEZE, Material.BREEZE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m1"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m2"), MobCategory.HOSTILE),
            new MobOption(EntityType.BOGGED, Material.BOGGED_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m3"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m4"), MobCategory.HOSTILE),
            new MobOption(EntityType.ZOMBIE, Material.ZOMBIE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m5"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m6"), MobCategory.HOSTILE),
            new MobOption(EntityType.SKELETON, Material.SKELETON_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m7"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m8"), MobCategory.HOSTILE),
            new MobOption(EntityType.STRAY, Material.STRAY_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m9"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m10"), MobCategory.HOSTILE),
            new MobOption(EntityType.WITHER_SKELETON, Material.WITHER_SKELETON_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m11"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m12"), MobCategory.HOSTILE),
            new MobOption(EntityType.CREEPER, Material.CREEPER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m13"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m14"), MobCategory.HOSTILE),
            new MobOption(EntityType.SLIME, Material.SLIME_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m15"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m16"), MobCategory.HOSTILE),
            new MobOption(EntityType.MAGMA_CUBE, Material.MAGMA_CUBE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m17"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m18"), MobCategory.HOSTILE),
            new MobOption(EntityType.BLAZE, Material.BLAZE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m19"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m20"), MobCategory.HOSTILE),
            new MobOption(EntityType.PIGLIN, Material.PIGLIN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m21"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m22"), MobCategory.HOSTILE),
            new MobOption(EntityType.PIGLIN_BRUTE, Material.PIGLIN_BRUTE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m23"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m24"), MobCategory.HOSTILE),
            new MobOption(EntityType.ZOMBIFIED_PIGLIN, Material.ZOMBIFIED_PIGLIN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m25"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m26"), MobCategory.HOSTILE),
            new MobOption(EntityType.WITCH, Material.WITCH_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m27"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m28"), MobCategory.HOSTILE),
            new MobOption(EntityType.DROWNED, Material.DROWNED_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m29"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m30"), MobCategory.HOSTILE),
            new MobOption(EntityType.HUSK, Material.HUSK_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m31"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m32"), MobCategory.HOSTILE),
            new MobOption(EntityType.SPIDER, Material.SPIDER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m33"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m34"), MobCategory.HOSTILE),
            new MobOption(EntityType.CAVE_SPIDER, Material.CAVE_SPIDER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m35"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m36"), MobCategory.HOSTILE),
            new MobOption(EntityType.ENDERMAN, Material.ENDERMAN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m37"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m38"), MobCategory.HOSTILE),
            new MobOption(EntityType.SILVERFISH, Material.SILVERFISH_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m39"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m40"), MobCategory.HOSTILE),
            new MobOption(EntityType.ENDERMITE, Material.ENDERMITE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m41"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m42"), MobCategory.HOSTILE),
            new MobOption(EntityType.PILLAGER, Material.PILLAGER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m43"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m44"), MobCategory.HOSTILE),
            new MobOption(EntityType.VINDICATOR, Material.VINDICATOR_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m45"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m46"), MobCategory.HOSTILE),
            new MobOption(EntityType.RAVAGER, Material.RAVAGER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m47"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m48"), MobCategory.HOSTILE),
            new MobOption(EntityType.EVOKER, Material.EVOKER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m49"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m50"), MobCategory.HOSTILE),
            new MobOption(EntityType.VEX, Material.VEX_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m51"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m52"), MobCategory.HOSTILE),
            new MobOption(EntityType.PHANTOM, Material.PHANTOM_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m53"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m54"), MobCategory.HOSTILE),
            new MobOption(EntityType.WARDEN, Material.WARDEN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m55"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m56"), MobCategory.HOSTILE),
            new MobOption(EntityType.GUARDIAN, Material.GUARDIAN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m57"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m58"), MobCategory.HOSTILE),
            new MobOption(EntityType.ELDER_GUARDIAN, Material.ELDER_GUARDIAN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m59"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m60"), MobCategory.HOSTILE),
            new MobOption(EntityType.SHULKER, Material.SHULKER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m61"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m62"), MobCategory.HOSTILE),
            new MobOption(EntityType.GHAST, Material.GHAST_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m63"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m64"), MobCategory.HOSTILE),
            new MobOption(EntityType.HOGLIN, Material.HOGLIN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m65"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m66"), MobCategory.HOSTILE),
            new MobOption(EntityType.ZOGLIN, Material.ZOGLIN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m67"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m68"), MobCategory.HOSTILE),
            new MobOption(EntityType.ZOMBIE_VILLAGER, Material.ZOMBIE_VILLAGER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m69"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m70"), MobCategory.HOSTILE),
            new MobOption(EntityType.WITHER, Material.WITHER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m71"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m72"), MobCategory.HOSTILE),
            new MobOption(EntityType.ENDER_DRAGON, Material.ENDER_DRAGON_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m73"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m74"), MobCategory.HOSTILE),
            new MobOption(EntityType.ILLUSIONER, Material.BOW, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m75"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m76"), MobCategory.HOSTILE),
            new MobOption(EntityType.GIANT, Material.ZOMBIE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m77"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m78"), MobCategory.HOSTILE),
            new MobOption(EntityType.CREAKING, Material.CREAKING_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m79"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m80"), MobCategory.HOSTILE),
            new MobOption(EntityType.PARCHED, Material.PARCHED_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m81"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m82"), MobCategory.HOSTILE),
            new MobOption(EntityType.CAMEL_HUSK, Material.CAMEL_HUSK_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m83"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m84"), MobCategory.HOSTILE),
            new MobOption(EntityType.ZOMBIE_HORSE, Material.ZOMBIE_HORSE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m85"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m86"), MobCategory.HOSTILE),
            new MobOption(EntityType.BEE, Material.BEE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m87"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m88"), MobCategory.NEUTRAL),
            new MobOption(EntityType.CAVE_SPIDER, Material.CAVE_SPIDER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m89"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m90"), MobCategory.NEUTRAL),
            new MobOption(EntityType.DOLPHIN, Material.DOLPHIN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m91"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m92"), MobCategory.NEUTRAL),
            new MobOption(EntityType.ENDERMAN, Material.ENDERMAN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m93"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m94"), MobCategory.NEUTRAL),
            new MobOption(EntityType.FOX, Material.FOX_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m95"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m96"), MobCategory.NEUTRAL),
            new MobOption(EntityType.GOAT, Material.GOAT_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m97"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m98"), MobCategory.NEUTRAL),
            new MobOption(EntityType.IRON_GOLEM, Material.IRON_GOLEM_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m99"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m100"), MobCategory.NEUTRAL),
            new MobOption(EntityType.LLAMA, Material.LLAMA_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m101"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m102"), MobCategory.NEUTRAL),
            new MobOption(EntityType.TRADER_LLAMA, Material.TRADER_LLAMA_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m103"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m104"), MobCategory.NEUTRAL),
            new MobOption(EntityType.PANDA, Material.PANDA_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m105"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m106"), MobCategory.NEUTRAL),
            new MobOption(EntityType.PIGLIN, Material.PIGLIN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m107"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m108"), MobCategory.NEUTRAL),
            new MobOption(EntityType.POLAR_BEAR, Material.POLAR_BEAR_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m109"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m110"), MobCategory.NEUTRAL),
            new MobOption(EntityType.PUFFERFISH, Material.PUFFERFISH_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m111"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m112"), MobCategory.NEUTRAL),
            new MobOption(EntityType.SPIDER, Material.SPIDER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m113"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m114"), MobCategory.NEUTRAL),
            new MobOption(EntityType.WOLF, Material.WOLF_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m115"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m116"), MobCategory.NEUTRAL),
            new MobOption(EntityType.ZOMBIFIED_PIGLIN, Material.ZOMBIFIED_PIGLIN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m117"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m118"), MobCategory.NEUTRAL),
            new MobOption(EntityType.ALLAY, Material.ALLAY_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m119"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m120"), MobCategory.PASSIVE),
            new MobOption(EntityType.ARMADILLO, Material.ARMADILLO_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m121"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m122"), MobCategory.PASSIVE),
            new MobOption(EntityType.AXOLOTL, Material.AXOLOTL_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m123"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m124"), MobCategory.PASSIVE),
            new MobOption(EntityType.BAT, Material.BAT_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m125"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m126"), MobCategory.PASSIVE),
            new MobOption(EntityType.CAMEL, Material.CAMEL_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m127"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m128"), MobCategory.PASSIVE),
            new MobOption(EntityType.CAT, Material.CAT_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m129"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m130"), MobCategory.PASSIVE),
            new MobOption(EntityType.CHICKEN, Material.CHICKEN_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m131"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m132"), MobCategory.PASSIVE),
            new MobOption(EntityType.COW, Material.COW_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m133"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m134"), MobCategory.PASSIVE),
            new MobOption(EntityType.DONKEY, Material.DONKEY_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m135"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m136"), MobCategory.PASSIVE),
            new MobOption(EntityType.FROG, Material.FROG_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m137"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m138"), MobCategory.PASSIVE),
            new MobOption(EntityType.GLOW_SQUID, Material.GLOW_SQUID_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m139"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m140"), MobCategory.PASSIVE),
            new MobOption(EntityType.HORSE, Material.HORSE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m141"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m142"), MobCategory.PASSIVE),
            new MobOption(EntityType.MOOSHROOM, Material.MOOSHROOM_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m143"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m144"), MobCategory.PASSIVE),
            new MobOption(EntityType.MULE, Material.MULE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m145"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m146"), MobCategory.PASSIVE),
            new MobOption(EntityType.OCELOT, Material.OCELOT_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m147"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m148"), MobCategory.PASSIVE),
            new MobOption(EntityType.PARROT, Material.PARROT_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m149"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m150"), MobCategory.PASSIVE),
            new MobOption(EntityType.PIG, Material.PIG_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m151"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m152"), MobCategory.PASSIVE),
            new MobOption(EntityType.RABBIT, Material.RABBIT_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m153"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m154"), MobCategory.PASSIVE),
            new MobOption(EntityType.SHEEP, Material.SHEEP_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m155"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m156"), MobCategory.PASSIVE),
            new MobOption(EntityType.SNIFFER, Material.SNIFFER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m157"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m158"), MobCategory.PASSIVE),
            new MobOption(EntityType.SNOW_GOLEM, Material.SNOW_GOLEM_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m159"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m160"), MobCategory.PASSIVE),
            new MobOption(EntityType.STRIDER, Material.STRIDER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m161"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m162"), MobCategory.PASSIVE),
            new MobOption(EntityType.TURTLE, Material.TURTLE_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m163"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m164"), MobCategory.PASSIVE),
            new MobOption(EntityType.VILLAGER, Material.VILLAGER_SPAWN_EGG, Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m165"), Lang.t("text.spawner-vanilla-mob-select-gui.mob-option.m166"), MobCategory.PASSIVE)

    );

    private final SpawnerWizardContext context;
    private final MobCategory category;
    private final int page;
    private static final int ITEMS_PER_PAGE = 45;

    public SpawnerVanillaMobSelectGui(SpawnerWizardContext context, int page) {
        this(context, MobCategory.HOSTILE, page);
    }

    public SpawnerVanillaMobSelectGui(SpawnerWizardContext context, MobCategory category, int page) {
        this.context = context;
        this.category = (category != null) ? category : MobCategory.HOSTILE;
        this.page = Math.max(1, page);
        this.inventory = Bukkit.createInventory(this, 54, TextUtil.parse(Lang.t("text.spawner-vanilla-mob-select-gui.spawner-vanilla-mob-select-gui.m1", "display-name", this.category.getDisplayName())));
        render();
    }

    public static List<MobOption> getMobsForCategory(MobCategory category) {
        if (category == MobCategory.ALL) {
            return MOBS;
        }
        List<MobOption> list = new ArrayList<>();
        for (MobOption mob : MOBS) {
            if (mob.category() == category) {
                list.add(mob);
            }
        }
        return list;
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private void render() {
        inventory.clear();

        List<MobOption> currentList = getMobsForCategory(category);
        int totalPages = Math.max(1, (int) Math.ceil((double) currentList.size() / ITEMS_PER_PAGE));
        int startIndex = (page - 1) * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, currentList.size());

        for (int i = startIndex; i < endIndex; i++) {
            MobOption opt = currentList.get(i);
            int slot = i - startIndex;

            List<String> lore = new ArrayList<>();
            lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render.m1", "desc", opt.desc()));
            lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render.m2", "display-name", opt.category().getDisplayName()));
            lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render.m3", "name", opt.type().name()));
            lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render.m4"));
            lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render.m5"));

            ItemStack item = createButton(opt.icon(), Lang.t("text.spawner-vanilla-mob-select-gui.render.m6", "name", opt.name()), lore);
            inventory.setItem(slot, item);
        }

        // 底部工具列背景 (45 ~ 53)
        String fillerName = context.getPlugin().getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null);
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, filler);
        }

        // Slot 45: 返回怪物池
        inventory.setItem(45, createButton(Material.ARROW, Lang.t("text.spawner-vanilla-mob-select-gui.render.m7"), List.of(Lang.t("text.spawner-vanilla-mob-select-gui.render.m8"))));

        // Slot 46: 全部生物 (83種)
        renderCategoryButton(46, MobCategory.ALL, 83);

        // Slot 47: 敵對生物 (43種)
        renderCategoryButton(47, MobCategory.HOSTILE, 43);

        // Slot 48: 中立生物 (16種)
        renderCategoryButton(48, MobCategory.NEUTRAL, 16);

        // Slot 49: 被動與友好 (24種)
        renderCategoryButton(49, MobCategory.PASSIVE, 24);

        // Slot 50: 上一頁
        if (page > 1) {
            inventory.setItem(50, createButton(Material.FEATHER, Lang.t("text.spawner-vanilla-mob-select-gui.render.m9"), List.of(Lang.t("text.spawner-vanilla-mob-select-gui.render.m10", "page", (page - 1)))));
        }

        // Slot 51: 頁碼指示
        inventory.setItem(51, createButton(Material.PAPER, Lang.t("text.spawner-vanilla-mob-select-gui.render.m11", "page", page, "total-pages", totalPages), List.of(
                Lang.t("text.spawner-vanilla-mob-select-gui.render.m12", "current-list", currentList.size()),
                Lang.t("text.spawner-vanilla-mob-select-gui.render.m13", "display-name", category.getDisplayName())
        )));

        // Slot 52: 下一頁
        if (page < totalPages) {
            inventory.setItem(52, createButton(Material.FEATHER, Lang.t("text.spawner-vanilla-mob-select-gui.render.m14"), List.of(Lang.t("text.spawner-vanilla-mob-select-gui.render.m15", "page", (page + 1)))));
        }
    }

    private void renderCategoryButton(int slot, MobCategory targetCategory, int count) {
        boolean isSelected = (this.category == targetCategory);
        String title = isSelected
                ? Lang.t("text.spawner-vanilla-mob-select-gui.render-category-button.m1", "display-name", targetCategory.getDisplayName(), "count", count)
                : Lang.t("text.spawner-vanilla-mob-select-gui.render-category-button.m2", "display-name", targetCategory.getDisplayName(), "count", count);
        List<String> lore = new ArrayList<>();
        lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render-category-button.m3", "desc", targetCategory.getDesc()));
        lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render-category-button.m4", "count", count));
        lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render-category-button.m5"));
        if (isSelected) {
            lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render-category-button.m6"));
        } else {
            lore.add(Lang.t("text.spawner-vanilla-mob-select-gui.render-category-button.m7"));
        }
        ItemStack item = createButton(targetCategory.getIcon(), title, lore);
        if (isSelected) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                item.setItemMeta(meta);
            }
        }
        inventory.setItem(slot, item);
    }

    private ItemStack createButton(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.parse(name));
            if (loreLines != null) {
                List<Component> lore = new ArrayList<>();
                for (String line : loreLines) {
                    lore.add(TextUtil.parse(line));
                }
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        List<MobOption> currentList = getMobsForCategory(category);
        int totalPages = Math.max(1, (int) Math.ceil((double) currentList.size() / ITEMS_PER_PAGE));

        if (slot >= 0 && slot < ITEMS_PER_PAGE) {
            int index = (page - 1) * ITEMS_PER_PAGE + slot;
            if (index < currentList.size()) {
                MobOption opt = currentList.get(index);
                double currentTotal = context.getTemplate().getTotalMobChance();
                double remain = TextUtil.roundChance(100.0 - currentTotal);
                double defaultChance = (remain > 0.0) ? Math.min(remain, 10.0) : 10.0;

                context.getTemplate().getMobPool().add(new SpawnerMobEntry(opt.type(), defaultChance));
                context.getPlugin().getConfigManager().playSound(player, "success");
                player.sendMessage(TextUtil.parse(Lang.t("text.spawner-vanilla-mob-select-gui.handle-click.m1", "name", opt.name())));
                context.setTransitioning(true);
                new SpawnerWizardStep3MobGui(context, 1).open();
                context.setTransitioning(false);
            }
        } else if (slot == 45) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep3MobGui(context, 1).open();
            context.setTransitioning(false);
        } else if (slot == 46) {
            if (category != MobCategory.ALL) {
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerVanillaMobSelectGui(context, MobCategory.ALL, 1).open();
                context.setTransitioning(false);
            }
        } else if (slot == 47) {
            if (category != MobCategory.HOSTILE) {
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerVanillaMobSelectGui(context, MobCategory.HOSTILE, 1).open();
                context.setTransitioning(false);
            }
        } else if (slot == 48) {
            if (category != MobCategory.NEUTRAL) {
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerVanillaMobSelectGui(context, MobCategory.NEUTRAL, 1).open();
                context.setTransitioning(false);
            }
        } else if (slot == 49) {
            if (category != MobCategory.PASSIVE) {
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerVanillaMobSelectGui(context, MobCategory.PASSIVE, 1).open();
                context.setTransitioning(false);
            }
        } else if (slot == 50 && page > 1) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerVanillaMobSelectGui(context, category, page - 1).open();
            context.setTransitioning(false);
        } else if (slot == 52 && page < totalPages) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerVanillaMobSelectGui(context, category, page + 1).open();
            context.setTransitioning(false);
        }
    }

    @Override
    public void handleClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (!context.isTransitioning() && !context.isSavedSuccessfully() && !context.isDraftAbandoned()) {
            context.saveAsDraft();
        }
    }
}
