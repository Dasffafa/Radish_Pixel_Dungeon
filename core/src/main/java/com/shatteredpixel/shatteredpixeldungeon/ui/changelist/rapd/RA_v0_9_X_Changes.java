package com.shatteredpixel.shatteredpixeldungeon.ui.changelist.rapd;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeInfo;
import com.watabou.noosa.Image;

import java.util.ArrayList;

public class RA_v0_9_X_Changes {

    public static void addAllChanges(ArrayList<ChangeInfo> changeInfos) {
        add_v09_62_Changes(changeInfos);
        add_v09_61_Changes(changeInfos);
        add_v09_60_Changes(changeInfos);
        add_v09_59_Changes(changeInfos);
        add_v09_58_Changes(changeInfos);
        add_v09_57_Changes(changeInfos);
        add_v09_56_Changes(changeInfos);
        add_v09_55_Changes(changeInfos);
        add_v09_54_Changes(changeInfos);
        add_v09_53_Changes(changeInfos);
        add_v09_52_Changes(changeInfos);
        add_v09_51_Changes(changeInfos);
        add_v09_50_Changes(changeInfos);
        add_v09_49_Changes(changeInfos);
        add_v09_48_Changes(changeInfos);
        add_v09_47_Changes(changeInfos);
        add_v09_46_Changes(changeInfos);
        add_v09_45_Changes(changeInfos);
        add_v09_44_Changes(changeInfos);
        add_v09_43_Changes(changeInfos);
        add_v09_42_Changes(changeInfos);
        add_v09_41_Changes(changeInfos);
        add_v09_40_Changes(changeInfos);
        add_v09_39_Changes(changeInfos);
        add_v09_38_Changes(changeInfos);
        add_v09_37_Changes(changeInfos);
        add_v09_36_Changes(changeInfos);
        add_v09_35_Changes(changeInfos);
        add_v09_34_Changes(changeInfos);
        add_v09_33_Changes(changeInfos);
        add_v09_32_Changes(changeInfos);
        add_v09_31_Changes(changeInfos);
        add_v09_30_Changes(changeInfos);
        add_v09_29_Changes(changeInfos);
        add_v09_28_Changes(changeInfos);
        add_v09_27_Changes(changeInfos);
        add_v09_26_Changes(changeInfos);
        add_v09_25_Changes(changeInfos);
        add_v09_24_Changes(changeInfos);
        add_v09_23_Changes(changeInfos);
        add_v09_22_Changes(changeInfos);
        add_v09_21_Changes(changeInfos);
        add_v09_20_Changes(changeInfos);
        add_v09_19_Changes(changeInfos);
        add_v09_18_Changes(changeInfos);
        add_v09_17_Changes(changeInfos);
        add_v09_16_Changes(changeInfos);
        add_v09_15_Changes(changeInfos);
        add_v09_14_Changes(changeInfos);
        add_v09_13_Changes(changeInfos);
        add_v09_12_Changes(changeInfos);
        add_v09_11_Changes(changeInfos);
        add_v09_10_Changes(changeInfos);
        add_v09_9_Changes(changeInfos);
        add_v09_8_Changes(changeInfos);
        add_v09_7_Changes(changeInfos);
        add_v09_6_Changes(changeInfos);
        add_v09_5_Changes(changeInfos);
        add_v09_4_Changes(changeInfos);
        add_v09_3_Changes(changeInfos);
        add_v09_2_Changes(changeInfos);
        add_v09_1_Changes(changeInfos);
        add_v09_0_Changes(changeInfos);
    }

    public static void add_v09_62_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.62", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0962_passages");
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_AZURE), "rpd0962_water", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.IRON_KEY), "rpd0962_prison", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.PICKAXE), "rpd0962_mine", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_HOURGLASS), "rpd0962_clock", 1);

        changes = group(changeInfos, "rpd0962_depths");
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_JADE), "rpd0962_bridge", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SCROLL_RAIDO), "rpd0962_shadow", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.TORCH), "rpd0962_flame", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.TRAP_MECHANISM), "rpd0962_devices", 1);

        changes = group(changeInfos, "rpd0962_battles");
        entry(changes, new ItemSprite(ItemSpriteSheet.STEAMED_FISH), "rpd0962_croc", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.DRAGON_ORB), "rpd0962_dragon", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.MECHANICAL_FRAGMENT), "rpd0962_mech", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_ROTBERRY), "rpd0962_troll", 3);

        changes = group(changeInfos, "rpd0962_other");
        entry(changes, new ItemSprite(ItemSpriteSheet.IMP_STATUE), "rpd0962_guide", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.PULSE), "rpd0962_pulse", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_STORMVINE), "rpd0962_vertigo", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_HORN1), "rpd0962_music", 3);
    }

    public static void add_v09_61_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.61", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0961_wing");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_SUNGRASS), "rpd0961_sewer", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.IRON_KEY), "rpd0961_prison", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.PICKAXE), "rpd0961_echo", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ), "rpd0961_city", 2);

        changes = group(changeInfos, "rpd0961_lair");
        entry(changes, new ItemSprite(ItemSpriteSheet.DRAGON_BLOOD), "rpd0961_rock", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_FIREBLOOM), "rpd0961_magma", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.DRAGON_ORB), "rpd0961_orb", 2);

        changes = group(changeInfos, "rpd0961_foes");
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_TURQUOISE), "rpd0961_croc", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MECHANICAL_FRAGMENT), "rpd0961_mech", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CROWN), "rpd0961_king", 1);

        changes = group(changeInfos, "rpd0961_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.THROWING_HAMMER), "rpd0961_forge", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.TAIKIG), "rpd0961_weapon", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.IMP_STATUE), "rpd0961_imp", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SCROLL_RAIDO), "rpd0961_view", 2);
    }

    public static void add_v09_60_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.60", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0960_idol");
        entry(changes, new ItemSprite(ItemSpriteSheet.MECHANICAL_FRAGMENT), "rpd0960_mask", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.BOOKSHELF_BLOCK), "rpd0960_beam", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_TURQUOISE), "rpd0960_feast", 1);

        changes = group(changeInfos, "rpd0960_path");
        entry(changes, new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ), "rpd0960_rooms", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MOSSY_CLUMP), "rpd0960_water", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE), "rpd0960_magic", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_STORMVINE), "rpd0960_stumble", 1);

        changes = group(changeInfos, "rpd0960_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.PULSE), "rpd0960_pulse", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.BONE_SPEAR), "rpd0960_req", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.FLASH_CRYSTAL), "rpd0960_crystal", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SCROLL_RAIDO), "rpd0960_image", 1);
    }

    public static void add_v09_59_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.59", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0959_work");
        entry(changes, new ItemSprite(ItemSpriteSheet.MULTITOOL), "rpd0959_knife", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.PULSE), "rpd0959_pulse", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.METAL_PART), "rpd0959_parts", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.RATION), "rpd0959_meal", 2);

        changes = group(changeInfos, "rpd0959_heroes");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_SUNGRASS), "rpd0959_plant", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_EARTHROOT), "rpd0959_oak", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SPIRIT_ARROW), "rpd0959_spirits", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_SPIN), "rpd0959_spin", 1);

        changes = group(changeInfos, "rpd0959_battle");
        entry(changes, new ItemSprite(ItemSpriteSheet.MECHANICAL_FRAGMENT), "rpd0959_titan", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_FROST), "rpd0959_ice", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.BREW_AQUA), "rpd0959_marsh", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.ROUND_SHIELD), "rpd0959_recovery", 2);

        changes = group(changeInfos, "rpd0959_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.FLASH_CRYSTAL), "rpd0959_crack", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_PLATE), "rpd0959_crown", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.BONE_SPEAR), "rpd0959_spear", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.BOMB), "rpd0959_blast", 2);

        changes = group(changeInfos, "rpd0959_field");
        entry(changes, new ItemSprite(ItemSpriteSheet.SPACE_FRAGMENT), "rpd0959_rift", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_STORMVINE), "rpd0959_roots", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.AMULET), "rpd0959_ascent", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_TURQUOISE), "rpd0959_clean", 1);

        changes = group(changeInfos, "rpd0959_reading");
        entry(changes, new ItemSprite(ItemSpriteSheet.MOSSY_CLUMP), "rpd0959_floor", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.TRAP_MECHANISM), "rpd0959_pickup", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CROSSBOW), "rpd0959_readout", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.GUIDE_PAGE), "rpd0959_credit", 1);
    }

    public static void add_v09_58_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.58", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0958_pool");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEWER_PAGE), "rpd0958_lair", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.AQUA_BLAST), "rpd0958_hunt", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.BREW_AQUA), "rpd0958_tears", 1);

        changes = group(changeInfos, "rpd0958_fixes");
        entry(changes, new ItemSprite(ItemSpriteSheet.MECHANICAL_FRAGMENT), "rpd0958_menu", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SKELETON_KEY), "rpd0958_underwater", 1);
    }

    public static void add_v09_57_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.57", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0957_path");
        entry(changes, new ItemSprite(ItemSpriteSheet.GOLD), "rpd0957_news", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.GLOVES), "rpd0957_troll", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CROWN), "rpd0957_court", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.BOMB), "rpd0957_signals", 3);

        changes = group(changeInfos, "rpd0957_power");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_CLOAK), "rpd0957_shadow", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_SUNGRASS), "rpd0957_grove", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.DAGGER), "rpd0957_sentence", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.STYLUS), "rpd0957_paint", 1);

        changes = group(changeInfos, "rpd0957_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_GARNET), "rpd0957_arcana", 4);
        entry(changes, new ItemSprite(ItemSpriteSheet.KATANA), "rpd0957_blades", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.SCROLL_YNGVI), "rpd0957_bless", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.NAMELESS_SWORD), "rpd0957_scar", 1);

        changes = group(changeInfos, "rpd0957_field");
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_PRISMATIC_LIGHT), "rpd0957_floor", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SPEAR), "rpd0957_battle", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.TORCH), "rpd0957_book", 2);
    }

    public static void add_v09_56_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.56", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0956_city");
        entry(changes, new ItemSprite(ItemSpriteSheet.CROWN), "rpd0956_guard", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.BONES), "rpd0956_ward", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_CHAINS), "rpd0956_hook", 1);

        changes = group(changeInfos, "rpd0956_hunt");
        entry(changes, new ItemSprite(ItemSpriteSheet.SWORD), "rpd0956_mastery", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.TORCH), "rpd0956_lamp", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_BOOTS), "rpd0956_path", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_SUNGRASS), "rpd0956_druid", 1);
    }

    public static void add_v09_55_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.55", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0955_armor");
        entry(changes, new ItemSprite("black_belt"), "rpd0955_guard", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_AMETHYST), "rpd0955_pair", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_PLATE), "rpd0955_block", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_ENCHANT), "rpd0955_pool", 1);

        changes = group(changeInfos, "rpd0955_attack");
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGES_STAFF), "rpd0955_throw", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_ROSE3), "rpd0955_rose", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SPIRIT_BOW_AWAKENED), "rpd0955_bow", 1);
    }

    public static void add_v09_54_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.54", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0954_supplies");
        entry(changes, new ItemSprite(ItemSpriteSheet.LIFE_DEW), "rpd0954_quick", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.SOUL_THREAD), "rpd0954_bag", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_MARROW), "rpd0954_formula", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CONTROLLER), "rpd0954_device", 1);

        changes = group(changeInfos, "rpd0954_field");
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_FIREBOLT), "rpd0954_druid", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CHARGED_COIL), "rpd0954_mech", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SPEAR), "rpd0954_hit", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_BLAST), "rpd0954_stats", 1);
    }

    public static void add_v09_53_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.53", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd0953_boss");
        entry(changes, new ItemSprite(ItemSpriteSheet.AMULET), "rpd0953_yog", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CHARGED_COIL), "rpd0953_mech", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.WATERSKIN), "rpd0953_croc", 1);

        changes = group(changeInfos, "rpd0953_route");
        entry(changes, new ItemSprite(ItemSpriteSheet.MOSSY_CLUMP), "rpd0953_moss", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.IRON_KEY), "rpd0953_depth", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_FIREBLOOM), "rpd0953_flower", 1);

        changes = group(changeInfos, "rpd0953_kit");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_SCALE), "rpd0953_guard", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.BOOMERANG), "rpd0953_throw", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_RUBY), "rpd0953_ring", 1);

        changes = group(changeInfos, "rpd0953_detail");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_MAGEROYAL), "rpd0953_hud", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEAL), "rpd0953_seal", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WHITE_KING_GOD_SWORD), "rpd0953_weapon", 1);
    }

    public static void add_v09_52_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.52", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0952_battle");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_ROSE1), "rpd0952_ghost", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CHARGED_COIL), "rpd0952_mech", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE), "rpd0952_aim", 1);
        changes = group(changeInfos, "rpd0952_items");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_LEATHER), "rpd0952_upgrade", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEAL), "rpd0952_gear", 1);
        entry(changes, Icons.get(Icons.BACKPACK), "rpd0952_window", 1);
    }

    public static void add_v09_51_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.51", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0951_enemies");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_FIREBLOOM), "rpd0951_flower", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.PICKAXE), "rpd0951_rock", 1);
        changes = group(changeInfos, "rpd0951_items");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_SCALE), "rpd0951_ranking", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.POUL_WATER), "rpd0951_slime", 1);
    }

    public static void add_v09_50_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.50", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0950_enemies");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_FIREBLOOM), "rpd0950_flower", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE), "rpd0950_mark", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_FIREBOLT), "rpd0950_power", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.IRON_KEY), "rpd0950_prison", 1);
        changes = group(changeInfos, "rpd0950_equipment");
        entry(changes, new ItemSprite(ItemSpriteSheet.LAW_FRAGMENT), "rpd0950_law", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGNETIC_CROWN), "rpd0950_crown", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MEAT), "rpd0950_companion", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.BLOODBLADE1), "rpd0950_sacrifice", 1);
    }

    public static void add_v09_49_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.49", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0949_journey");
        entry(changes, new ItemSprite(ItemSpriteSheet.PICKAXE), "rpd0949_floor", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_EARTHROOT), "rpd0949_routes", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_FIREBOLT), "rpd0949_lair", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_BLAST_WAVE), "rpd0949_sheep", 1);
        changes = group(changeInfos, "rpd0949_skills");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_SPELLBOOK), "rpd0949_words", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_SUNGRASS), "rpd0949_recovery", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGES_STAFF), "rpd0949_moves", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_SCALE), "rpd0949_trade", 1);
    }

    public static void add_v09_48_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.48", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0948_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_DISINTEGRATION), "rpd0948_warning", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.GAUNTLETS), "rpd0948_fists", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_SUNGRASS), "rpd0948_spirit", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_SCALE), "rpd0948_shell", 1);
    }

    public static void add_v09_47_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.47", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0947_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.TENGU_BOMB), "rpd0947_boss", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_FIREBLOOM), "rpd0947_flower", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_FIREBOLT), "rpd0947_brand", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_PLATE), "rpd0947_guard", 1);
    }

    public static void add_v09_46_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.46", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0946_fight");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_HOURGLASS), "rpd0946_mech", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.DRAGON_ORB), "rpd0946_dragon", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.FLASH_CRYSTAL), "rpd0946_ghoul", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_GNOLL), "rpd0946_twins", 1);
        changes = group(changeInfos, "rpd0946_battle");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_FIREBLOOM), "rpd0946_flower", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_SKYLUE), "rpd0946_accuracy", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.RATION), "rpd0946_stomach", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.BREAK_BALL_1), "rpd0946_ball", 1);
        changes = group(changeInfos, "rpd0946_other");
        entry(changes, new ItemSprite(ItemSpriteSheet.DARKSWORD), "rpd0946_blade", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_EARTHROOT), "rpd0946_vine", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_SPIN), "rpd0946_card", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ELIXIR_FEATHER), "rpd0946_tools", 1);
    }

    public static void add_v09_45_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.45", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0945_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.BOMB), "rpd0945_fuse", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_HOURGLASS), "rpd0945_impact", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_BLAST_WAVE), "rpd0945_flight", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.BREW_AQUA), "rpd0945_water", 1);
    }

    public static void add_v09_44_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.44", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0944_lair");
        entry(changes, new ItemSprite(ItemSpriteSheet.PICKAXE), "rpd0944_mine", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_CLAIRVOYANCE), "rpd0944_cores", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.AQUA_BLAST), "rpd0944_attacks", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.DRAGON_ORB), "rpd0944_orb", 1);
        changes = group(changeInfos, "rpd0944_hero");
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_SKYLUE), "rpd0944_evasion", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.PAPER_CUTTER), "rpd0944_cards", 1);
    }

    public static void add_v09_43_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.43", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0943_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.BOMB), "rpd0943_bomb", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_MAGENTA), "rpd0943_shield", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_BLANK), "rpd0943_cards", 1);
    }

    public static void add_v09_42_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.42", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0942_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_CHAINS), "rpd0942_claw", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.BOMB), "rpd0942_shield", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_CRIMSON), "rpd0942_evasion", 1);
    }

    public static void add_v09_41_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.41", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0941_group");
        entry(changes, new Image(Assets.Sprites.DWARF_MECH, 2, 1, 16, 16), "rpd0941_gun", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.NOISEMAKER), "rpd0941_fuse", 1);
    }

    public static void add_v09_40_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.40", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0940_group");
        entry(changes, new Image(Assets.Sprites.DWARF_MECH, 2, 1, 16, 16), "rpd0940_gun", 1);
        entry(changes, new Image(Assets.Sprites.PRIMED_BOMB, 48, 0, 16, 16), "rpd0940_shell", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_CHAINS), "rpd0940_hook", 1);
        entry(changes, Icons.get(Icons.AUDIO), "rpd0940_hall", 1);
    }

    public static void add_v09_39_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.39", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0939_group");
        entry(changes, Icons.get(Icons.AUDIO), "rpd0939_tracks", 1);
        entry(changes, Icons.get(Icons.PREFS), "rpd0939_choose", 1);
        entry(changes, new Image(Assets.Sprites.PRIMED_BOMB, 48, 160, 16, 16), "rpd0939_fuse", 1);
    }

    public static void add_v09_38_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.38", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0938_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_SPIN), "rpd0938_spin", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_FINALE), "rpd0938_finale", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_PREPARED), "rpd0938_swap", 1);
        entry(changes, new Image(Assets.Sprites.PRIMED_BOMB, 0, 64, 16, 16), "rpd0938_bomb", 1);
    }

    public static void add_v09_37_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.37", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0937_battles");
        entry(changes, new Image(Assets.Sprites.CAVE_DRAGON, 16, 2, 16, 16), "rpd0937_dragon", 2);
        entry(changes, new Image(Assets.Sprites.DWARF_MECH, 2, 1, 16, 16), "rpd0937_mech", 1);
        entry(changes, new Image(Assets.Sprites.SEWER_CROCODILE, 4, 80, 16, 16), "rpd0937_croc", 1);
        changes = group(changeInfos, "rpd0937_items");
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DRAWER), "rpd0937_cards", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.BREAK_BALL_1), "rpd0937_ball", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_WHEELCHAIR), "rpd0937_chair", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_PRISM), "rpd0937_armor", 1);
    }

    public static void add_v09_36_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.36", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0936_group");
        entry(changes, new Image(Assets.Sprites.DM100, 0, 0, 16, 14), "rpd0936_warden", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_WHEELCHAIR), "rpd0936_chair", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DRAWER), "rpd0936_trap", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.TORCH), "rpd0936_lamp", 2);
    }

    public static void add_v09_35_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.35", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0935_group");
        entry(changes, new Image(Assets.Sprites.CAVE_DRAGON, 16, 2, 16, 16), "rpd0935_dragon", 2);
        entry(changes, new Image(Assets.Sprites.DWARF_MECH, 2, 1, 16, 16), "rpd0935_mech", 1);
        entry(changes, new Image(Assets.Sprites.PRIMED_BOMB, 0, 0, 16, 16), "rpd0935_info", 1);
    }

    public static void add_v09_34_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.34", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0934_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.SENBON), "rpd0934_tiers", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.BREAK_BALL_1), "rpd0934_ball", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.HEALING_DART), "rpd0934_darts", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.THROWING_CHAIN), "rpd0934_chain", 1);
    }

    public static void add_v09_33_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.33", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0933_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.NAMELESS_SWORD), "rpd0933_scar", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.RIVER_GLASS), "rpd0933_glass", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.LIGHT_KING), "rpd0933_crown", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ALCHEMIZE), "rpd0933_gear", 1);
    }

    public static void add_v09_32_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.32", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0932_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.THROWING_SPEAR), "rpd0932_force", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.RIVER_GLASS), "rpd0932_glass", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ALCHEMIZE), "rpd0932_sale", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.RETURN_BEACON), "rpd0932_beacon", 1);
    }

    public static void add_v09_31_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.31", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0931_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.SOUL_EMBER), "rpd0931_ember", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.DUST), "rpd0931_dust", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.LONGSWORD), "rpd0931_grudge", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.NAMELESS_SWORD), "rpd0931_scar", 1);
    }

    public static void add_v09_30_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.30", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0930_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_DISINTEGRATION), "rpd0930_laser", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.PICKAXE), "rpd0930_alchemy", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SOUL_THREAD), "rpd0930_soul", 1);
    }

    public static void add_v09_29_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.29", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0929_group");
        entry(changes, new Image(Assets.Sprites.DWARF_MECH, 2, 1, 16, 16), "rpd0929_mech", 2);
        entry(changes, new Image(Assets.Sprites.PRIMED_BOMB, 0, 0, 16, 16), "rpd0929_bomb", 1);
        entry(changes, new Image(Assets.Sprites.CAVE_DRAGON, 16, 2, 16, 16), "rpd0929_dragon", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_LIGHTNING), "rpd0929_other", 1);
    }

    public static void add_v09_28_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.28", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0928_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGNETIC_CROWN), "rpd0928_pull", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.TRAP_MECHANISM), "rpd0928_curse", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.NAMELESS_SWORD), "rpd0928_scar", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_COLDIRON), "rpd0928_coat", 1);
    }

    public static void add_v09_27_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.27", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0927_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.LOCKED_CHEST), "rpd0927_kit", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SPEAR), "rpd0927_fear", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SPOTOA), "rpd0927_toxin", 1);
    }

    public static void add_v09_26_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.26", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0926_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DRAWER), "rpd0926_card", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SWORD), "rpd0926_crit", 1);
    }

    public static void add_v09_25_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.25", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0925_group");
        entry(changes, new Image(Assets.Sprites.GOBLIN_RIDER, 0, 0, 16, 16), "rpd0925_rider", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_PRISM), "rpd0925_armor", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_SUNGRASS), "rpd0925_wood", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGNETIC_CROWN), "rpd0925_prose", 1);
    }

    public static void add_v09_24_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.24", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0924_boss");
        entry(changes, new Image(Assets.Sprites.SEWER_CROCODILE, 4, 0, 16, 16), "rpd0924_croc", 1);
        entry(changes, new Image(Assets.Sprites.DWARF_MECH, 2, 1, 16, 16), "rpd0924_look", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SEED_SUNGRASS), "rpd0924_wood", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SWORD), "rpd0924_storm", 1);
        entry(changes, new ItemSprite("andromeda"), "rpd0924_guard", 1);
    }

    public static void add_v09_23_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.23", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0923_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.HOLY_DECREE), "rpd0923_types", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CUTTERHEAD), "rpd0923_styles", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.SWORD), "rpd0923_magic", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_IDENTIFY), "rpd0923_identify", 1);
    }

    public static void add_v09_22_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.22", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0922_boss");
        entry(changes, new Image(Assets.Sprites.SEWER_CROCODILE, 4, 0, 16, 16), "rpd0922_croc", 1);
        entry(changes, new Image(Assets.Sprites.CAVE_DRAGON, 16, 2, 16, 16), "rpd0922_dragon", 1);
        entry(changes, new Image(Assets.Sprites.DWARF_MECH, 2, 1, 16, 16), "rpd0922_mech", 2);
    }

    public static void add_v09_21_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.21", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0921_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.ZOMBIE_HAND), "rpd0921_hand", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.NAMELESS_SWORD), "rpd0921_sword", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.STEEL_BLADE), "rpd0921_steel", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.LIFE_DEW), "rpd0921_brew", 1);
        changes = group(changeInfos, "rpd0921_adjust");
        entry(changes, new ItemSprite(ItemSpriteSheet.IRON_KEY), "rpd0921_tengu", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DRAWER), "rpd0921_card", 1);
        entry(changes, new Image(new RegionalSprite.Crab()), "rpd0921_art", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_PRISM), "rpd0921_stats", 1);
    }

    public static void add_v09_20_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.20", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0920_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DRAWER), "rpd0920_compress", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_PREPARED), "rpd0920_draw", 1);
        entry(changes, new Image(new RegionalSprite.Fiend()), "rpd0920_fiend", 1);
    }

    public static void add_v09_19_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.19", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0919_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DRAWER), "rpd0919_vault", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.GREATSWORD), "rpd0919_melee", 1);
        entry(changes, Icons.BUFFS.get(), "rpd0919_adjust", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ABERFORTH), "rpd0919_blade", 2);
    }

    public static void add_v09_18_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.18", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0918_group");
        entry(changes, Icons.CATALOG.get(), "rpd0918_preview", 1);
        entry(changes, Icons.BUFFS.get(), "rpd0918_effects", 1);
    }

    public static void add_v09_17_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.17", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0917_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.AMULET), "rpd0917_route", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.IRON_KEY), "rpd0917_saves", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.TORCH), "rpd0917_quests", 1);
        changes = group(changeInfos, "rpd0917_creatures");
        entry(changes, new Image(new RegionalSprite.Rabbit()), "rpd0917_upper", 2);
        entry(changes, new Image(new RegionalSprite.Spirit()), "rpd0917_caves", 1);
        entry(changes, new Image(new RegionalSprite.Machine()), "rpd0917_city", 1);
        entry(changes, new Image(new RegionalSprite.Flower()), "rpd0917_halls", 1);
    }

    public static void add_v09_16_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.16", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0916_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_FINALE), "rpd0916_speed", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_RATION), "rpd0916_supplies", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_IDENTIFY), "rpd0916_identify", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.BLESS_SCROLL), "rpd0916_revive", 1);
        changes = group(changeInfos, "rpd0916_weapons");
        entry(changes, new ItemSprite(ItemSpriteSheet.ZEN_STAFF), "rpd0916_staff", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ROTTEN_LANCE), "rpd0916_lance", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.RAVENOUS_HYDRA), "rpd0916_values", 1);
    }

    public static void add_v09_15_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.15", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0915_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.RAVENOUS_HYDRA), "rpd0915_hydra", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DEFENSE), "rpd0915_card", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.ELIXIR_TOXIC), "rpd0915_dm", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MEAT), "rpd0915_crab", 1);
    }

    public static void add_v09_14_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.14", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0914_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_NEWSTAR), "rpd0914_nova", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_ATTACK), "rpd0914_card", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_ENCHANT), "rpd0914_rend", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.DAUGHTER_WINE), "rpd0914_prison", 2);
    }

    public static void add_v09_13_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.13", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0913_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_TRANSFUSION), "rpd0913_shield", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_RUBY), "rpd0913_ring", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_NEWSTAR), "rpd0913_wands", 1);
        entry(changes, Icons.get(Icons.SKULL), "rpd0913_mobs", 1);

        changes = group(changeInfos, "rpd0913_heroes");
        entry(changes, new ItemSprite(ItemSpriteSheet.MASK), "rpd0913_talents", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_ATTACK), "rpd0913_vault", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_SKYLUE), "rpd0913_mirror", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_LIGHTNING), "rpd0913_elemental", 2);
    }

    public static void add_v09_12_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.12", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0912_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_WHEELCHAIR), "rpd0912_vault", 1);
        entry(changes, Icons.get(Icons.SKULL), "rpd0912_kings", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_CHALICE1), "rpd0912_chalice", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGIC_FEATHER), "rpd0912_feather", 1);
    }

    public static void add_v09_11_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.11", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0911_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_CHALICE1), "rpd0911_chalice", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_TRANSFUSION), "rpd0911_guard", 1);
    }

    public static void add_v09_10_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.10", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd0910_group");
        entry(changes, Icons.get(Icons.SKULL), "rpd0910_panel", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.PAPER_CUTTER), "rpd0910_cutter", 1);
    }

    public static void add_v09_9_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.9", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        changes = group(changeInfos, "rpd099_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_ENCHANT), "rpd099_sparks", 1);
    }

    public static void add_v09_8_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.8", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd098_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_ENCHANT), "rpd098_glow", 1);
        entry(changes, Icons.get(Icons.CHALLENGE_ON), "rpd098_trophy", 1);
    }

    public static void add_v09_7_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.7", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd097_group");
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGIC_FEATHER), "rpd097_feather", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_CHAINS), "rpd097_reach", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_ENCHANT), "rpd097_border", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CRYSTAL_KEY), "rpd097_rewards", 1);
    }

    public static void add_v09_6_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.6", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd096_ui");
        entry(changes, Icons.get(Icons.PREFS), "rpd096_toolbar", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_ENCHANT), "rpd096_glow", 1);
        entry(changes, Icons.get(Icons.MAGNIFY), "rpd096_trap", 1);
    }

    public static void add_v09_5_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.5", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd095_fixes");
        entry(changes, Icons.get(Icons.PREFS), "rpd095_toolbar", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CROSSBOW_S), "rpd095_bolts", 1);
    }

    public static void add_v09_4_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.4", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd094_combat");
        entry(changes, new ItemSprite(ItemSpriteSheet.GLOVES), "rpd094_rolls", 2);
        entry(changes, Icons.get(Icons.PREFS), "rpd094_hints", 1);
        entry(changes, new Image(new BatSprite()), "rpd094_bat", 1);

        changes = group(changeInfos, "rpd094_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGES_STAFF), "rpd094_artisan", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_ATTACK), "rpd094_collect", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CIRCLE_SWORD), "rpd094_knight", 1);

        changes = group(changeInfos, "rpd094_visuals");
        entry(changes, HeroSprite.avatar(HeroClasses.JUMBLE, 0, 0), "rpd094_jumble", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_ROSE1), "rpd094_evasion", 1);
        entry(changes, Icons.get(Icons.INFO), "rpd094_stats", 1);
    }

    public static void add_v09_3_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.3", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd093_fixes");
        entry(changes, new ItemSprite(ItemSpriteSheet.RLYEH_BOOK), "rpd093_reflect", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARMOR_COUNTESS), "rpd093_dress", 1);
        entry(changes, Icons.get(Icons.BACKPACK), "rpd093_slots", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.DEWDROP), "rpd093_moss", 2);
    }

    public static void add_v09_2_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.2", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd092_interface");
        entry(changes, Icons.get(Icons.CHANGES), "rpd092_shattered", 1);
        entry(changes, Icons.get(Icons.SEED), "rpd092_menu", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_RUBY), "rpd092_rings", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.GUIDE_PAGE), "rpd092_guide", 1);
    }

    public static void add_v09_1_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.1", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd091_timing");
        entry(changes, new ItemSprite(ItemSpriteSheet.RING_RUBY), "rpd091_furor", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD), "rpd091_momentum", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.KILL_BOAT), "rpd091_strongman", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.SCROLL_RAIDO), "rpd091_mirror", 1);

        changes = group(changeInfos, "rpd091_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.MORELLO_BOOK), "rpd091_tome", 2);
    }

    public static void add_v09_0_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.0", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "rpd090_highlights");
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGIC_PAPER), "rpd090_painter", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.IMP_STATUE), "rpd090_vault", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.GREATSHIELD), "rpd090_forms", 2);
        entry(changes, Icons.get(Icons.COPY), "rpd090_backup", 2);

        changes = group(changeInfos, "rpd090_latest");
        entry(changes, new ItemSprite(ItemSpriteSheet.SPIRIT_BOW), "rpd090_seeking", 4);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE), "rpd090_trade", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_ENCHANT), "rpd090_rim", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MOSSY_CLUMP), "rpd090_moss", 1);

        changes = group(changeInfos, "rpd090_heroes");
        entry(changes, new ItemSprite(ItemSpriteSheet.MULTITOOL), "rpd090_engineer", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.PULSE), "rpd090_hacking", 3);
        entry(changes, Icons.get(Icons.TALENT), "rpd090_jumble", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_SPELLBOOK), "rpd090_spells", 2);

        changes = group(changeInfos, "rpd090_gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEAL), "rpd090_seal", 4);
        entry(changes, new ItemSprite(ItemSpriteSheet.HOLY_DECREE), "rpd090_combat", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CROSSBOW), "rpd090_bows", 4);
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGNETIC_CROWN), "rpd090_utility", 2);

        changes = group(changeInfos, "rpd090_foes");
        entry(changes, new ItemSprite(ItemSpriteSheet.BOMB), "rpd090_convict", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.TENGU_BOMB), "rpd090_wardens", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CROWN), "rpd090_kings", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.BONES), "rpd090_monsters", 2);

        changes = group(changeInfos, "rpd090_rules");
        entry(changes, new ItemSprite(ItemSpriteSheet.PHANTOM_MEAT), "rpd090_wounds", 2);
        entry(changes, Icons.get(Icons.CHALLENGE_ON), "rpd090_challenges", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_CRIMSON), "rpd090_alchemy", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_BOMBWAVES), "rpd090_damage", 2);

        changes = group(changeInfos, "rpd090_interface");
        entry(changes, new ItemSprite(ItemSpriteSheet.RATION), "rpd090_hunger", 2);
        entry(changes, Icons.get(Icons.PREFS), "rpd090_controls", 2);
        entry(changes, Icons.get(Icons.JOURNAL), "rpd090_journal", 2);
        entry(changes, Icons.get(Icons.INFO), "rpd090_stats", 2);

        changes = group(changeInfos, "rpd090_effects");
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DRAWER), "rpd090_cards", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.DART), "rpd090_effects_shots", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.WATERSKIN), "rpd090_world", 1);
        entry(changes, Icons.get(Icons.CHANGES), "rpd090_language", 2);
    }

    private static ChangeInfo group(ArrayList<ChangeInfo> changeInfos, String key) {
        ChangeInfo changes = new ChangeInfo(Messages.get(ChangesScene.class, key), false, null);
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        return changes;
    }

    private static void entry(ChangeInfo group, Image icon, String prefix, int count) {
        String[] pages = new String[count];
        for (int i = 0; i < count; i++) {
            pages[i] = Messages.get(ChangesScene.class, prefix + "_" + (i + 1));
        }
        group.addButton(new ChangeButton(icon, Messages.get(ChangesScene.class, prefix), pages));
    }
}
