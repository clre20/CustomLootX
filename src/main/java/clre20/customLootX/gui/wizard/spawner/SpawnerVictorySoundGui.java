package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.SpawnerTemplate;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 試煉生怪磚 - 完成提示音效專屬設定介面 (精選音效、直接輸入、即時試聽、音量與音調微調)
 */
public class SpawnerVictorySoundGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;

    public record CuratedSound(String soundName, String displayName, Material icon, String category, String desc) {}

    public static final List<CuratedSound> CURATED_SOUNDS = List.of(
            // 試煉大廳與獎勵類
            new CuratedSound("UI_TOAST_CHALLENGE_COMPLETE", Lang.t("text.spawner-victory-sound-gui.curated-sound.m1"), Material.BELL, Lang.t("text.spawner-victory-sound-gui.curated-sound.m2"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m3")),
            new CuratedSound("ENTITY_PLAYER_LEVELUP", Lang.t("text.spawner-victory-sound-gui.curated-sound.m4"), Material.EXPERIENCE_BOTTLE, Lang.t("text.spawner-victory-sound-gui.curated-sound.m5"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m6")),
            new CuratedSound("BLOCK_TRIAL_SPAWNER_OPEN_SHUTTER", Lang.t("text.spawner-victory-sound-gui.curated-sound.m7"), Material.IRON_TRAPDOOR, Lang.t("text.spawner-victory-sound-gui.curated-sound.m8"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m9")),
            new CuratedSound("BLOCK_TRIAL_SPAWNER_DETECT_PLAYER", Lang.t("text.spawner-victory-sound-gui.curated-sound.m10"), Material.FIRE_CHARGE, Lang.t("text.spawner-victory-sound-gui.curated-sound.m11"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m12")),
            new CuratedSound("BLOCK_VAULT_OPEN_SHUTTER", Lang.t("text.spawner-victory-sound-gui.curated-sound.m13"), Material.CHEST, Lang.t("text.spawner-victory-sound-gui.curated-sound.m14"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m15")),
            new CuratedSound("BLOCK_VAULT_EJECT_ITEM", Lang.t("text.spawner-victory-sound-gui.curated-sound.m16"), Material.DISPENSER, Lang.t("text.spawner-victory-sound-gui.curated-sound.m17"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m18")),
            new CuratedSound("UI_TOAST_IN", Lang.t("text.spawner-victory-sound-gui.curated-sound.m19"), Material.GOLD_INGOT, Lang.t("text.spawner-victory-sound-gui.curated-sound.m20"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m21")),

            // 號角與慶祝類
            new CuratedSound("ITEM_GOAT_HORN_SOUND_0", Lang.t("text.spawner-victory-sound-gui.curated-sound.m22"), Material.GOAT_HORN, Lang.t("text.spawner-victory-sound-gui.curated-sound.m23"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m24")),
            new CuratedSound("ITEM_GOAT_HORN_SOUND_1", Lang.t("text.spawner-victory-sound-gui.curated-sound.m25"), Material.GOAT_HORN, Lang.t("text.spawner-victory-sound-gui.curated-sound.m26"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m27")),
            new CuratedSound("ITEM_GOAT_HORN_SOUND_2", Lang.t("text.spawner-victory-sound-gui.curated-sound.m28"), Material.GOAT_HORN, Lang.t("text.spawner-victory-sound-gui.curated-sound.m29"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m30")),
            new CuratedSound("ITEM_GOAT_HORN_SOUND_7", Lang.t("text.spawner-victory-sound-gui.curated-sound.m31"), Material.GOAT_HORN, Lang.t("text.spawner-victory-sound-gui.curated-sound.m32"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m33")),
            new CuratedSound("ENTITY_FIREWORK_ROCKET_BLAST", Lang.t("text.spawner-victory-sound-gui.curated-sound.m34"), Material.FIREWORK_ROCKET, Lang.t("text.spawner-victory-sound-gui.curated-sound.m35"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m36")),
            new CuratedSound("ENTITY_FIREWORK_ROCKET_TWINKLE", Lang.t("text.spawner-victory-sound-gui.curated-sound.m37"), Material.GLOWSTONE_DUST, Lang.t("text.spawner-victory-sound-gui.curated-sound.m38"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m39")),
            new CuratedSound("EVENT_RAID_HORN", Lang.t("text.spawner-victory-sound-gui.curated-sound.m40"), Material.CROSSBOW, Lang.t("text.spawner-victory-sound-gui.curated-sound.m41"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m42")),

            // 魔法與史詩首領類
            new CuratedSound("ENTITY_ENDER_DRAGON_GROWL", Lang.t("text.spawner-victory-sound-gui.curated-sound.m43"), Material.DRAGON_HEAD, Lang.t("text.spawner-victory-sound-gui.curated-sound.m44"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m45")),
            new CuratedSound("ENTITY_WITHER_SPAWN", Lang.t("text.spawner-victory-sound-gui.curated-sound.m46"), Material.NETHER_STAR, Lang.t("text.spawner-victory-sound-gui.curated-sound.m47"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m48")),
            new CuratedSound("BLOCK_BEACON_ACTIVATE", Lang.t("text.spawner-victory-sound-gui.curated-sound.m49"), Material.BEACON, Lang.t("text.spawner-victory-sound-gui.curated-sound.m50"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m51")),
            new CuratedSound("BLOCK_BEACON_POWER_SELECT", Lang.t("text.spawner-victory-sound-gui.curated-sound.m52"), Material.DIAMOND, Lang.t("text.spawner-victory-sound-gui.curated-sound.m53"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m54")),
            new CuratedSound("BLOCK_ENCHANTMENT_TABLE_USE", Lang.t("text.spawner-victory-sound-gui.curated-sound.m55"), Material.ENCHANTING_TABLE, Lang.t("text.spawner-victory-sound-gui.curated-sound.m56"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m57")),
            new CuratedSound("BLOCK_END_PORTAL_SPAWN", Lang.t("text.spawner-victory-sound-gui.curated-sound.m58"), Material.ENDER_EYE, Lang.t("text.spawner-victory-sound-gui.curated-sound.m59"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m60")),
            new CuratedSound("BLOCK_RESPAWN_ANCHOR_SET_SPAWN", Lang.t("text.spawner-victory-sound-gui.curated-sound.m61"), Material.RESPAWN_ANCHOR, Lang.t("text.spawner-victory-sound-gui.curated-sound.m62"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m63")),
            new CuratedSound("ITEM_TOTEM_USE", Lang.t("text.spawner-victory-sound-gui.curated-sound.m64"), Material.TOTEM_OF_UNDYING, Lang.t("text.spawner-victory-sound-gui.curated-sound.m65"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m66")),

            // 清脆樂器與音階類
            new CuratedSound("BLOCK_NOTE_BLOCK_CHIME", Lang.t("text.spawner-victory-sound-gui.curated-sound.m67"), Material.NOTE_BLOCK, Lang.t("text.spawner-victory-sound-gui.curated-sound.m68"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m69")),
            new CuratedSound("BLOCK_NOTE_BLOCK_BELL", Lang.t("text.spawner-victory-sound-gui.curated-sound.m70"), Material.NOTE_BLOCK, Lang.t("text.spawner-victory-sound-gui.curated-sound.m71"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m72")),
            new CuratedSound("BLOCK_NOTE_BLOCK_FLUTE", Lang.t("text.spawner-victory-sound-gui.curated-sound.m73"), Material.NOTE_BLOCK, Lang.t("text.spawner-victory-sound-gui.curated-sound.m74"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m75")),
            new CuratedSound("BLOCK_NOTE_BLOCK_PLING", Lang.t("text.spawner-victory-sound-gui.curated-sound.m76"), Material.NOTE_BLOCK, Lang.t("text.spawner-victory-sound-gui.curated-sound.m77"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m78")),
            new CuratedSound("BLOCK_AMETHYST_BLOCK_CHIME", Lang.t("text.spawner-victory-sound-gui.curated-sound.m79"), Material.AMETHYST_SHARD, Lang.t("text.spawner-victory-sound-gui.curated-sound.m80"), Lang.t("text.spawner-victory-sound-gui.curated-sound.m81"))
    );

    public SpawnerVictorySoundGui(SpawnerWizardContext context) {
        this.context = context;
        this.inventory = Bukkit.createInventory(this, 54, TextUtil.parse(Lang.t("text.spawner-victory-sound-gui.spawner-victory-sound-gui.m1")));
        render();
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private void render() {
        inventory.clear();

        SpawnerTemplate template = context.getTemplate();

        // 頂部控制面板背景
        String fillerName = context.getPlugin().getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null, false);
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, filler);
        }

        // Slot 0: 開關切換按鈕
        boolean soundOn = template.isVictorySoundEnabled();
        String toggleTitle = soundOn ? Lang.t("text.spawner-victory-sound-gui.render.m1") : Lang.t("text.spawner-victory-sound-gui.render.m2");
        List<String> toggleLore = List.of(
                Lang.t("text.spawner-victory-sound-gui.render.m3"),
                Lang.t("text.spawner-victory-sound-gui.render.m4", "sound-on", (soundOn ? Lang.t("text.spawner-victory-sound-gui.extra.render.m1") : Lang.t("text.spawner-victory-sound-gui.extra.render.m2"))),
                Lang.t("text.spawner-victory-sound-gui.render.m5"),
                Lang.t("text.spawner-victory-sound-gui.render.m6")
        );
        inventory.setItem(0, createButton(soundOn ? Material.LIME_DYE : Material.RED_DYE, toggleTitle, toggleLore, false));

        // Slot 2: 當前設定音效與即時試聽
        String currentSound = template.getVictorySound();
        String currentTitle = Lang.t("text.spawner-victory-sound-gui.render.m7", "current-sound", currentSound);
        List<String> currentLore = List.of(
                Lang.t("text.spawner-victory-sound-gui.render.m8"),
                Lang.t("text.spawner-victory-sound-gui.render.m9"),
                Lang.t("text.spawner-victory-sound-gui.render.m10", "sound-on", (soundOn ? Lang.t("text.spawner-victory-sound-gui.extra.render.m3") : Lang.t("text.spawner-victory-sound-gui.extra.render.m4"))),
                Lang.t("text.spawner-victory-sound-gui.render.m11", "victory-sound-volume", String.format("%.1f", template.getVictorySoundVolume())),
                Lang.t("text.spawner-victory-sound-gui.render.m12", "victory-sound-pitch", String.format("%.1f", template.getVictorySoundPitch())),
                Lang.t("text.spawner-victory-sound-gui.render.m13"),
                Lang.t("text.spawner-victory-sound-gui.render.m14")
        );
        inventory.setItem(2, createButton(Material.JUKEBOX, currentTitle, currentLore, true));

        // Slot 4: 聊天欄手動輸入按鈕
        String inputTitle = Lang.t("text.spawner-victory-sound-gui.render.m15");
        List<String> inputLore = List.of(
                Lang.t("text.spawner-victory-sound-gui.render.m16"),
                Lang.t("text.spawner-victory-sound-gui.render.m17"),
                Lang.t("text.spawner-victory-sound-gui.render.m18"),
                Lang.t("text.spawner-victory-sound-gui.render.m19"),
                Lang.t("text.spawner-victory-sound-gui.render.m20")
        );
        inventory.setItem(4, createButton(Material.WRITABLE_BOOK, inputTitle, inputLore, false));

        // Slot 6: 音量單擊循環調整
        String volTitle = Lang.t("text.spawner-victory-sound-gui.render.m21", "victory-sound-volume", String.format("%.1f", template.getVictorySoundVolume()));
        List<String> volLore = List.of(
                Lang.t("text.spawner-victory-sound-gui.render.m22"),
                Lang.t("text.spawner-victory-sound-gui.render.m23", "victory-sound-volume", String.format("%.1f", template.getVictorySoundVolume())),
                Lang.t("text.spawner-victory-sound-gui.render.m24"),
                Lang.t("text.spawner-victory-sound-gui.render.m25"),
                Lang.t("text.spawner-victory-sound-gui.render.m26"),
                Lang.t("text.spawner-victory-sound-gui.render.m27")
        );
        inventory.setItem(6, createButton(Material.BELL, volTitle, volLore, false));

        // Slot 7: 音調單擊循環調整
        String pitchTitle = Lang.t("text.spawner-victory-sound-gui.render.m28", "victory-sound-pitch", String.format("%.1f", template.getVictorySoundPitch()));
        List<String> pitchLore = List.of(
                Lang.t("text.spawner-victory-sound-gui.render.m29"),
                Lang.t("text.spawner-victory-sound-gui.render.m30", "victory-sound-pitch", String.format("%.1f", template.getVictorySoundPitch())),
                Lang.t("text.spawner-victory-sound-gui.render.m31"),
                Lang.t("text.spawner-victory-sound-gui.render.m32"),
                Lang.t("text.spawner-victory-sound-gui.render.m33"),
                Lang.t("text.spawner-victory-sound-gui.render.m34")
        );
        inventory.setItem(7, createButton(Material.NOTE_BLOCK, pitchTitle, pitchLore, false));

        // Slot 8: 還原預設
        String resetTitle = Lang.t("text.spawner-victory-sound-gui.render.m35");
        List<String> resetLore = List.of(
                Lang.t("text.spawner-victory-sound-gui.render.m36"),
                Lang.t("text.spawner-victory-sound-gui.render.m37"),
                Lang.t("text.spawner-victory-sound-gui.render.m38"),
                Lang.t("text.spawner-victory-sound-gui.render.m39")
        );
        inventory.setItem(8, createButton(Material.HOPPER, resetTitle, resetLore, false));

        // 分隔線 (Row 1: Slots 9 ~ 17)
        for (int i = 9; i < 18; i++) {
            inventory.setItem(i, filler);
        }

        // 精選音效列表 (Row 2 ~ Row 4: Slots 18 ~ 44，共 27 格)
        for (int i = 0; i < CURATED_SOUNDS.size() && i < 27; i++) {
            CuratedSound sound = CURATED_SOUNDS.get(i);
            int slot = 18 + i;
            boolean isSelected = sound.soundName().equalsIgnoreCase(currentSound);

            String title = (isSelected ? Lang.t("text.spawner-victory-sound-gui.render.m40") : Lang.t("text.spawner-victory-sound-gui.render.m41")) + sound.displayName();
            List<String> lore = new ArrayList<>();
            lore.add(Lang.t("text.spawner-victory-sound-gui.render.m42"));
            if (isSelected) {
                lore.add(Lang.t("text.spawner-victory-sound-gui.render.m43"));
            }
            lore.add(Lang.t("text.spawner-victory-sound-gui.render.m44", "sound-name", sound.soundName()));
            lore.add(Lang.t("text.spawner-victory-sound-gui.render.m45", "category", sound.category()));
            lore.add(Lang.t("text.spawner-victory-sound-gui.render.m46", "desc", sound.desc()));
            lore.add(Lang.t("text.spawner-victory-sound-gui.render.m47"));
            lore.add(isSelected ? Lang.t("text.spawner-victory-sound-gui.render.m48") : Lang.t("text.spawner-victory-sound-gui.render.m49"));

            inventory.setItem(slot, createButton(sound.icon(), title, lore, isSelected));
        }

        // 底部工具列 (Row 5: Slots 45 ~ 53)
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, filler);
        }

        // Slot 45: 返回步驟三
        inventory.setItem(45, createButton(Material.ARROW, Lang.t("text.spawner-victory-sound-gui.render.m50"), List.of(Lang.t("text.spawner-victory-sound-gui.render.m51")), false));

        // Slot 53: 完成設定並返回
        inventory.setItem(53, createButton(Material.LIME_CONCRETE, Lang.t("text.spawner-victory-sound-gui.render.m52"), List.of(Lang.t("text.spawner-victory-sound-gui.render.m53")), false));
    }

    private ItemStack createButton(Material mat, String name, List<String> loreLines, boolean glint) {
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
            if (glint) {
                meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private void playPreview(Player player, String soundName) {
        float volume = context.getTemplate().getVictorySoundVolume();
        float pitch = context.getTemplate().getVictorySoundPitch();
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            player.playSound(player.getLocation(), soundName.toLowerCase(), volume, pitch);
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        SpawnerTemplate template = context.getTemplate();

        if (slot == 0) {
            // 切換開啟/關閉
            template.setVictorySoundEnabled(!template.isVictorySoundEnabled());
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else if (slot == 2) {
            // 試聽當前音效
            playPreview(player, template.getVictorySound());
        } else if (slot == 4) {
            // 聊天欄手動輸入
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            context.getPlugin().getChatInputManager().requestInput(
                    player,
                    Lang.t("text.spawner-victory-sound-gui.handle-click.m1"),
                    input -> {
                        if (input == null || input.trim().isEmpty() || input.equalsIgnoreCase("cancel")) {
                            open();
                            context.setTransitioning(false);
                            return;
                        }
                        String soundName = input.trim();
                        try {
                            Sound testSound = Sound.valueOf(soundName.toUpperCase());
                            template.setVictorySound(testSound.name());
                            playPreview(player, testSound.name());
                            player.sendMessage(TextUtil.parse(Lang.t("text.spawner-victory-sound-gui.handle-click.m2", "name", testSound.name())));
                        } catch (IllegalArgumentException e) {
                            template.setVictorySound(soundName);
                            playPreview(player, soundName);
                            player.sendMessage(TextUtil.parse(Lang.t("text.spawner-victory-sound-gui.handle-click.m3", "sound-name", soundName)));
                        }
                        open();
                        context.setTransitioning(false);
                    },
                    () -> {
                        open();
                        context.setTransitioning(false);
                    }
            );
        } else if (slot == 6) {
            // 單擊循環調整音量 (+0.2)
            float v = template.getVictorySoundVolume() + 0.2f;
            if (v > 2.01f) {
                v = 0.2f;
            }
            v = Math.round(v * 10.0f) / 10.0f;
            template.setVictorySoundVolume(v);
            playPreview(player, template.getVictorySound());
            render();
        } else if (slot == 7) {
            // 單擊循環調整音調 (+0.2)
            float p = template.getVictorySoundPitch() + 0.2f;
            if (p > 2.01f) {
                p = 0.6f;
            }
            p = Math.round(p * 10.0f) / 10.0f;
            template.setVictorySoundPitch(p);
            playPreview(player, template.getVictorySound());
            render();
        } else if (slot == 8) {
            // 還原預設值 (音量 1.0, 音調 1.2)
            template.setVictorySoundVolume(1.0f);
            template.setVictorySoundPitch(1.2f);
            context.getPlugin().getConfigManager().playSound(player, "click");
            playPreview(player, template.getVictorySound());
            render();
        } else if (slot >= 18 && slot <= 44) {
            // 精選音效點擊選取
            int index = slot - 18;
            if (index >= 0 && index < CURATED_SOUNDS.size()) {
                CuratedSound selected = CURATED_SOUNDS.get(index);
                template.setVictorySound(selected.soundName());
                playPreview(player, selected.soundName());
                render();
            }
        } else if (slot == 45 || slot == 53) {
            // 返回步驟二
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep2WavesGui(context).open();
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

