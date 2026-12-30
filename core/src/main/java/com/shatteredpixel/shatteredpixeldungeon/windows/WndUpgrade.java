/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.MagicalInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatshield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Reflection;

public class WndUpgrade extends Window {

    private static final int WIDTH = 120;

    private static final float COL_1 = WIDTH/4f;
    private static final float COL_2 = 5*WIDTH/8f;
    private static final float COL_3 = 7*WIDTH/8f;

    private static final int GAP	= 2;
    private static final int ITEMSLOT_SIZE = 18;

    private Item upgrader;
    private boolean force;

    private RedButton btnUpgrade;
    private RedButton btnCancel;

    public WndUpgrade( Item upgrader, Item toUpgrade, boolean force){

        this.upgrader = upgrader;
        this.force = force;

        IconTitle title = new IconTitle( new ItemSprite(upgrader), Messages.get(this, "title") );

        title.setRect(0, 0, WIDTH, 0);
        add(title);

        int quantity = upgrader.quantity();
        Item moreUpgradeItem = Dungeon.hero.belongings.getItem(upgrader.getClass());

        if (moreUpgradeItem != null && moreUpgradeItem != upgrader){
            quantity += moreUpgradeItem.quantity();
        }

        // 等级角标仍显示永久等级。只在已鉴定时把沉重、超轻和装备自身的力量修正计入面板。
        int tempLevel = 0;
        int strengthModifier = 0;
        boolean tempCurse = false;
        if (toUpgrade.isIdentified() && toUpgrade.cursedKnown) {
            if (toUpgrade instanceof Weapon) {
                Weapon item = (Weapon) toUpgrade;
                tempLevel = item.curseTempLevel();
                strengthModifier = item.itemStrengthModifier();
                tempCurse = tempLevel != 0 || item.curseStrReqMod() != 0;
            } else if (toUpgrade instanceof Armor) {
                Armor item = (Armor) toUpgrade;
                tempLevel = item.curseTempLevel();
                strengthModifier = item.itemStrengthModifier();
                tempCurse = tempLevel != 0 || item.curseStrReqMod() != 0;
            }
        }
        boolean gear = toUpgrade instanceof Weapon || toUpgrade instanceof Armor || toUpgrade instanceof SecondaryArmor;
        String mainText = Messages.get(this, tempCurse ? "curse_stats" : gear ? "gear_stats" : "desc");
        if (quantity > 1){
            mainText += "\n" + Messages.get(this, "remaining", quantity);
        }

        RenderedTextBlock message = PixelScene.renderTextBlock( 6 );
        message.text( mainText, WIDTH);
        message.setPos(0, title.bottom()+GAP);
        add(message);

        // *** Computing current and next level to display ***

        boolean knownLevel = toUpgrade.isIdentified();
        int levelFrom = knownLevel ? toUpgrade.level() : 0;
        if (knownLevel && toUpgrade instanceof SecondaryArmor) {
            tempLevel = toUpgrade.buffedLvl() - levelFrom;
            strengthModifier = ((SecondaryArmor) toUpgrade).itemStrengthModifier();
        }
        int levelTo = levelFrom + 1;

        if (toUpgrade instanceof Wand && ((Wand) toUpgrade).resinBonus > 0){
            levelTo--;
        }

        boolean curseInfused = (toUpgrade instanceof Weapon && ((Weapon) toUpgrade).curseInfusionBonus)
                || (toUpgrade instanceof Armor && ((Armor) toUpgrade).curseInfusionBonus)
                || (toUpgrade instanceof Wand && ((Wand) toUpgrade).curseInfusionBonus);

        if (curseInfused && toUpgrade.isIdentified()){
            if (toUpgrade.trueLevel()/6 < (toUpgrade.trueLevel()+1)/6){
                //new level bracket for curse infusion bonus
                levelTo++;
            }
        }

        // *** Sprites, showing item at current level and with +1 ***

        ColorBlock bg1 = new ColorBlock(ITEMSLOT_SIZE, ITEMSLOT_SIZE, 0x9953564D);
        bg1.x = COL_2 - ITEMSLOT_SIZE/2f;
        bg1.y = message.bottom() + 2*GAP;
        add(bg1);

        ColorBlock bg2 = new ColorBlock(ITEMSLOT_SIZE, ITEMSLOT_SIZE, 0x9953564D);
        bg2.x = COL_3 - ITEMSLOT_SIZE/2f;
        bg2.y = message.bottom() + 2*GAP;
        add(bg2);

        if (!toUpgrade.isIdentified()){
            if (!toUpgrade.cursed && toUpgrade.cursedKnown){
                bg1.hardlight(1f, 1, 2f);
                bg2.hardlight(1f, 1, 2f);
            } else {
                bg1.hardlight(2f, 1, 2f);
                bg2.hardlight(2f, 1, 2f);
            }
        } else if (toUpgrade.cursed && toUpgrade.cursedKnown){
            bg1.hardlight(2f, 0.5f, 1f);
            bg2.hardlight(2f, 0.5f, 1f);
        }

        ItemSprite i1 = new ItemSprite();
        add(i1);
        i1.view(toUpgrade);
        i1.x = COL_2 - i1.width()/2f;
        i1.y = bg1.y + (ITEMSLOT_SIZE-i1.height())/2f;
        PixelScene.align(i1);
        add(i1);

        ItemSprite i2 = new ItemSprite();
        add(i2);
        i2.view(toUpgrade);
        i2.x = COL_3 - i2.width()/2f;
        i2.y = i1.y;
        PixelScene.align(i2);
        add(i2);

        BitmapText t1 = new BitmapText(PixelScene.pixelFont);
        BitmapText t2 = new BitmapText(PixelScene.pixelFont);
        if (knownLevel){
            if (levelFrom > 0){
                t1.text("+" + levelFrom);
            } else {
                t1.text("");
            }
            t1.hardlight(ItemSlot.UPGRADED);
            t2.text("+" + levelTo);
            t2.hardlight(ItemSlot.UPGRADED);

            if (curseInfused){
                t1.hardlight(ItemSlot.CURSE_INFUSED);
                t2.hardlight(ItemSlot.CURSE_INFUSED);
            }

        } else {
            t1.text("?");
            t2.text("+1?");
            t2.hardlight(ItemSlot.UPGRADED);
        }
        t1.measure();
        t1.x = COL_2 + ITEMSLOT_SIZE/2f - t1.width();
        t1.y = bg1.y + ITEMSLOT_SIZE - t1.baseLine() - 1;
        add(t1);

        t2.measure();
        t2.x = COL_3 + ITEMSLOT_SIZE/2f - t2.width();
        t2.y = bg2.y + ITEMSLOT_SIZE - t2.baseLine() - 1;
        add(t2);

        float bottom = i1.y + ITEMSLOT_SIZE;

        // *** Various lines for stats, highlighting differences between current level and +1 ***

        int gearFrom = levelFrom + tempLevel;
        int gearTo = levelTo + tempLevel;
        //physical damage
        if (toUpgrade instanceof Weapon){
            Weapon weapon = (Weapon) toUpgrade;
            bottom = fillFields(Messages.get(this, "damage"),
                    weapon.augmentedDamage(gearFrom, false) + "-" + weapon.augmentedDamage(gearFrom, true),
                    weapon.augmentedDamage(gearTo, false) + "-" + weapon.augmentedDamage(gearTo, true),
                    bottom);
        }

//		if (Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.DUELIST
//				&& toUpgrade instanceof MeleeWeapon && ((MeleeWeapon) toUpgrade).upgradeAbilityStat(levelFrom) != null){
//			bottom = fillFields(Messages.get(MeleeWeapon.class, "upgrade_ability_stat_name"),
//					((MeleeWeapon) toUpgrade).upgradeAbilityStat(levelFrom),
//					((MeleeWeapon) toUpgrade).upgradeAbilityStat(levelTo),
//					bottom);
//		}

        //blocking (armor and shields)
        if (toUpgrade instanceof Armor){
            Armor armor = (Armor) toUpgrade;
            bottom = fillFields(Messages.get(this, "blocking"),
                    armor.displayBlock(gearFrom, false) + "-" + armor.displayBlock(gearFrom, true),
                    armor.displayBlock(gearTo, false) + "-" + armor.displayBlock(gearTo, true),
                    bottom);
        } else if (toUpgrade instanceof SecondaryArmor) {
            SecondaryArmor armor = (SecondaryArmor) toUpgrade;
            bottom = fillFields(Messages.get(this, "blocking"),
                    armor.DRMin(gearFrom) + "-" + armor.DRMax(gearFrom),
                    armor.DRMin(gearTo) + "-" + armor.DRMax(gearTo), bottom);
        } else if (toUpgrade instanceof RoundShield){
            bottom = fillFields(Messages.get(this, "blocking"),
                    0 + "-" + ((RoundShield) toUpgrade).DRMax(gearFrom),
                    0 + "-" + ((RoundShield) toUpgrade).DRMax(gearTo),
                    bottom);
        } else if (toUpgrade instanceof Greatshield){
            bottom = fillFields(Messages.get(this, "blocking"),
                    0 + "-" + ((Greatshield) toUpgrade).DRMax(gearFrom),
                    0 + "-" + ((Greatshield) toUpgrade).DRMax(gearTo),
                    bottom);
        }

        //weight (i.e. strength requirement)
        if (toUpgrade instanceof Weapon){
            bottom = fillFields(Messages.get(this, "weight"),
                    Integer.toString(((Weapon) toUpgrade).STRReq(gearFrom) + strengthModifier),
                    Integer.toString(((Weapon) toUpgrade).STRReq(gearTo) + strengthModifier),
                    bottom);
        } else if (toUpgrade instanceof Armor) {
            bottom = fillFields(Messages.get(this, "weight"),
                    Integer.toString(((Armor) toUpgrade).STRReq(gearFrom) + strengthModifier),
                    Integer.toString(((Armor) toUpgrade).STRReq(gearTo) + strengthModifier),
                    bottom);
        } else if (toUpgrade instanceof SecondaryArmor) {
            SecondaryArmor armor = (SecondaryArmor) toUpgrade;
            bottom = fillFields(Messages.get(this, "weight"),
                    Integer.toString(armor.STRReq(levelFrom) + strengthModifier),
                    Integer.toString(armor.STRReq(levelTo) + strengthModifier),
                    bottom);
        }

        if (toUpgrade instanceof Trinket){
            bottom = fillFields(Messages.get(this, "lvl"),"","",
                    bottom);
        }

        //durability
        if (toUpgrade instanceof MissileWeapon){
            //missile weapons are always IDed currently, so we always use true level
            int uses1 = (int)Math.ceil(100f/((MissileWeapon) toUpgrade).durabilityPerUse());
            int uses2 = (int)Math.ceil(300f/((MissileWeapon) toUpgrade).durabilityPerUse());
            bottom = fillFields(Messages.get(this, "durability"),
                    uses1 >= 100 ? "∞" : Integer.toString(uses1),
                    uses2 >= 100 ? "∞" : Integer.toString(uses2),
                    bottom);
        }

        //we use a separate reference for wand properties so that mage's staff can include them
        Item wand = toUpgrade;
        if (toUpgrade instanceof MagesStaff && ((MagesStaff) toUpgrade).wandClass() != null){
            wand = Reflection.newInstance(((MagesStaff) toUpgrade).wandClass());
        }

        //Various wand stats (varies by wand)
        if (wand instanceof Wand){
            if (((Wand) wand).upgradeStat1(levelFrom) != null){
                bottom = fillFields(Messages.get(wand, "upgrade_stat_name_1"),
                        ((Wand) wand).upgradeStat1(levelFrom),
                        ((Wand) wand).upgradeStat1(levelTo),
                        bottom);
            }
            if (((Wand) wand).upgradeStat2(levelFrom) != null){
                bottom = fillFields(Messages.get(wand, "upgrade_stat_name_2"),
                        ((Wand) wand).upgradeStat2(levelFrom),
                        ((Wand) wand).upgradeStat2(levelTo),
                        bottom);
            }
            if (((Wand) wand).upgradeStat3(levelFrom) != null){
                bottom = fillFields(Messages.get(wand, "upgrade_stat_name_3"),
                        ((Wand) wand).upgradeStat3(levelFrom),
                        ((Wand) wand).upgradeStat3(levelTo),
                        bottom);
            }
        }

        //max charges
        if (wand instanceof Wand){
            int chargeboost = levelFrom + (toUpgrade instanceof MagesStaff ? 1 : 0);
            bottom = fillFields(Messages.get(this, "charges"),
                    Integer.toString(Math.min(10, ((Wand) wand).initialCharges() + chargeboost)),
                    Integer.toString(Math.min(10, ((Wand) wand).initialCharges() + chargeboost + 1)),
                    bottom);
        }

        //Various ring stats (varies by ring)
        if (toUpgrade instanceof Ring){
            if (((Ring) toUpgrade).isKnown()) {
                if (((Ring) toUpgrade).upgradeStat1(levelFrom) != null) {
                    bottom = fillFields(Messages.get(toUpgrade, "upgrade_stat_name_1"),
                            ((Ring) toUpgrade).upgradeStat1(levelFrom),
                            ((Ring) toUpgrade).upgradeStat1(levelTo),
                            bottom);
                }
                if (((Ring) toUpgrade).upgradeStat2(levelFrom) != null) {
                    bottom = fillFields(Messages.get(toUpgrade, "upgrade_stat_name_2"),
                            ((Ring) toUpgrade).upgradeStat2(levelFrom),
                            ((Ring) toUpgrade).upgradeStat2(levelTo),
                            bottom);
                }
                if (((Ring) toUpgrade).upgradeStat3(levelFrom) != null) {
                    bottom = fillFields(Messages.get(toUpgrade, "upgrade_stat_name_3"),
                            ((Ring) toUpgrade).upgradeStat3(levelFrom),
                            ((Ring) toUpgrade).upgradeStat3(levelTo),
                            bottom);
                }
            }
        }

        //visual separators for each column
        ColorBlock sep = new ColorBlock(1, 1, 0xFF222222);
        sep.size(1, bottom - message.bottom());
        sep.x = WIDTH/2f;
        sep.y = message.bottom() + GAP;
        add(sep);

        sep = new ColorBlock(1, 1, 0xFF222222);
        sep.size(1, bottom - message.bottom());
        sep.x = 3*WIDTH/4f;
        sep.y = message.bottom() + GAP;
        add(sep);

        // *** Various extra info texts that can appear underneath stats ***

        //warning relating to identification
        if (!knownLevel){
            if (toUpgrade instanceof Ring && !((Ring) toUpgrade).isKnown()){
                bottom = addMessage(Messages.get(this, "unknown_ring"), CharSprite.WARNING, bottom);
            } else {
                bottom = addMessage(Messages.get(this, "unided"), CharSprite.WARNING, bottom);
            }
        }

        if (!(upgrader instanceof MagicalInfusion)) {
            Weapon weapon = toUpgrade instanceof Weapon ? (Weapon) toUpgrade : null;
            Armor armor = toUpgrade instanceof Armor ? (Armor) toUpgrade : null;
            boolean hardened = weapon != null && weapon.enchantHardened || armor != null && armor.glyphHardened;
            boolean protectedByTalent = weapon != null && weapon.preservesEnchantOnUpgrade();
            boolean good = weapon != null && weapon.hasGoodEnchant() || armor != null && armor.hasGoodGlyph();
            boolean curse = toUpgrade.cursedKnown && (weapon != null && weapon.hasCurseEnchant()
                    || armor != null && armor.hasCurseGlyph());
            if (!protectedByTalent && (good || hardened && curse)) {
                int lossChance = EquipableItem.upgradeLossChance(levelFrom, hardened);
                if (lossChance > 0) {
                    String key = hardened ? "harden" : weapon != null ? "enchant" : "glyph";
                    String warning = lossChance == 100 ? Messages.get(this, key + "_lost")
                            : Messages.get(this, key, lossChance);
                    bottom = addMessage(warning, CharSprite.WARNING, bottom);
                }
            }

            // 解除穿戴限制和抹去诅咒附魔是两件事。硬化损耗当次不会再抹去附魔。
            boolean bound = toUpgrade.cursedKnown && toUpgrade.cursed;
            if (bound || curse) {
                boolean protectedCurse = curse && (hardened || protectedByTalent);
                String key;
                if (protectedCurse) key = bound ? "weaken_only" : "curse_stays";
                else if (curse) key = bound ? "cursed_weaken" : "remove_curse";
                else key = weapon != null || armor != null ? "unbind" : "cursed";
                bottom = addMessage(Messages.get(this, key),
                        protectedCurse && !bound ? CharSprite.WARNING : CharSprite.POSITIVE, bottom);

                if (curseInfused && !protectedCurse) {
                    bottom = addMessage(Messages.get(this, "curse_infusion"), CharSprite.WARNING, bottom);
                }
            }
        }

        //warning relating to arcane resin
        if (toUpgrade instanceof Wand && ((Wand) toUpgrade).resinBonus > 0){
            bottom = addMessage(Messages.get(this, "resin"), CharSprite.WARNING, bottom);
        }

        // *** Buttons for confirming/cancelling ***

        btnUpgrade = new RedButton(Messages.get(this, "upgrade")){
            @Override
            protected void onClick() {
                super.onClick();

                // 精制附魔无法升级：不消耗卷轴/法术，也不执行升级
                if (toUpgrade instanceof Weapon
                        && ((Weapon) toUpgrade).enchantment
                        instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Refined) {
                    com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( Messages.get(
                            com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Refined.class,
                            "cannot_upgrade" ) );
                    //回到选物窗让玩家改选别的装备，而不是只关窗：卷轴是「读了才认出来」的那种时（force），
                    //它在打开这个窗口之前就已经从背包里扣掉了，直接关窗等于白白吞掉一张升级卷轴
                    onBackPressed();
                    return;
                }

                ScrollOfUpgrade.upgrade(Dungeon.hero);

                Item upgraded = toUpgrade;
                if (upgrader instanceof ScrollOfUpgrade){
                    ((ScrollOfUpgrade) upgrader).readAnimation();
                    upgraded = ((ScrollOfUpgrade) upgrader).upgradeItem(toUpgrade);
                    Sample.INSTANCE.play( Assets.Sounds.READ );
                } else if (upgrader instanceof MagicalInfusion){
                    ((MagicalInfusion) upgrader).useAnimation();
                    upgraded = ((MagicalInfusion) upgrader).upgradeItem(toUpgrade);
                }

                if (!force){
                    upgrader.detach(Dungeon.hero.belongings.backpack);
                }
                Item moreUpgradeItem = Dungeon.hero.belongings.getItem(upgrader.getClass());

                hide();

                if (moreUpgradeItem != null && toUpgrade.isUpgradable()){
                    GameScene.show(new WndUpgrade(moreUpgradeItem, upgraded, false));
                }
            }
        };
        btnUpgrade.setRect(0, bottom+2*GAP, WIDTH/2f, 16);
        add(btnUpgrade);

        btnCancel = new RedButton(Messages.get(this, "back")){
            @Override
            protected void onClick() {
                super.onClick();
                hide();
                if (upgrader instanceof ScrollOfUpgrade) {
                    ((ScrollOfUpgrade) upgrader).reShowSelector(force);
                } else if (upgrader instanceof MagicalInfusion){
                    ((MagicalInfusion)upgrader).reShowSelector();
                }
            }

        };
        btnCancel.setRect(btnUpgrade.right()+1, bottom+2*GAP, WIDTH/2f, 16);
        add(btnCancel);

        btnUpgrade.enable(Dungeon.hero.ready);

        btnUpgrade.icon(new ItemSprite(upgrader));
        btnCancel.icon(Icons.EXIT.get());

        bottom = (int)btnCancel.bottom();

        resize(WIDTH, (int)bottom);

    }

    @Override
    public synchronized void update() {
        super.update();
        if (!btnUpgrade.active && Dungeon.hero.ready){
            btnUpgrade.enable(true);
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        if (upgrader instanceof ScrollOfUpgrade) {
            ((ScrollOfUpgrade) upgrader).reShowSelector(force);
        } else if (upgrader instanceof MagicalInfusion){
            ((MagicalInfusion)upgrader).reShowSelector();
        }
    }

    private float fillFields(String title, String msg1, String msg2, float bottom){

        if (Messages.lang() == Languages.CHINESE){
            msg1 = msg1.replaceAll("(?<=[0-9])-(?=[0-9])", "~");
            msg2 = msg2.replaceAll("(?<=[0-9])-(?=[0-9])", "~");
        }

        RenderedTextBlock ttl = PixelScene.renderTextBlock(6);
        ttl.align(RenderedTextBlock.CENTER_ALIGN);
        ttl.text(title, WIDTH/2);
        ttl.setPos(COL_1 - ttl.width() / 2f, bottom + GAP);
        PixelScene.align(ttl);
        add(ttl);

        RenderedTextBlock m1 = PixelScene.renderTextBlock(msg1, 6);
        m1.setPos(COL_2 - m1.width() / 2f, ttl.top());
        PixelScene.align(m1);
        add(m1);

        RenderedTextBlock m2 = PixelScene.renderTextBlock(msg2, 6);
        m2.setPos(COL_3 - m2.width() / 2f, ttl.top());
        PixelScene.align(m2);
        add(m2);

        return ttl.bottom() + GAP;

    }

    private float addMessage(String text, int color, float bottom){
        RenderedTextBlock message = PixelScene.renderTextBlock(6);
        message.text(text, WIDTH);
        message.setPos(0, bottom + GAP);
        message.hardlight(color);
        add(message);

        return message.bottom();
    }

}
