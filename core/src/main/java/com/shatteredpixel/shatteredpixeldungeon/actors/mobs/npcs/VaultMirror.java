/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.ClassSpecificItems;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SmallWoodenCross;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.VaultMirrorSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Locale;

public class VaultMirror extends NPC {

	{
		spriteClass = VaultMirrorSprite.class;

		properties.add(Property.IMMOVABLE);
		properties.add(Property.INORGANIC);
	}

	@Override
	protected void throwItems() {
		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap != null) {
			Dungeon.level.drop( heap.pickUp(), pos+Dungeon.level.width() ).sprite.drop( pos );
		}
	}

	public Item reward = null;

	public void createReward(HeroClass cls){

		Random.pushGenerator(Random.Long());
		try {
			// 杂散只在生成镜子时抽一次。已有的奖励随楼层一起保存，不因读档或变身重抽。
			if (cls == HeroClasses.JUMBLE) {
				ArrayList<HeroClass> options = new ArrayList<>();
				for (HeroClass candidate : HeroClasses.ALL) {
					if (ClassSpecificItems.canMirror(Dungeon.hero, candidate)) options.add(candidate);
				}
				cls = Random.element(options);
			}
			switch (cls.name()) {
				case "WARRIOR":
					reward = new BrokenSeal().upgrade().identify(false);
					((BrokenSeal)reward).setGlyph(Armor.Glyph.random());
					break;
				case "MAGE":
					reward = new MagesStaff().upgrade(3).identify(false);
					((MagesStaff)reward).enchant();
					break;
				case "ROGUE":
					reward = new CloakOfShadows().upgrade(8).identify(false);
					((CloakOfShadows) reward).directCharge(8);
					break;
				case "HUNTRESS":
					reward = new SpiritBow().identify(false);
					((SpiritBow)reward).enchant();
					break;
				case "RECTOR":
					reward = new SmallWoodenCross().identify(false);
					break;
				case "MOONLIGHT":
					reward = new Wheelchair.Mirror().identify(false);
					break;
				case "CARDTRICKSTER":
					reward = new CardDrawer.Mirror();
					break;
				case "ENGINEER":
					reward = new PulseWand().identify(false);
					break;
				default:
					reward = new MirrorSword().upgrade(3).identify(false);
					((MeleeWeapon)reward).enchant();
					break;

			}
		} finally {
			Random.popGenerator();
		}
	}

	private String sceneText(Hero hero) {
		// 从实际保存的奖励取文案，旧档已经生成的巨剑继续对应巨剑。
		HeroClass owner = ClassSpecificItems.ownerOf(reward);
		String key = owner == null ? "other" : owner.name().toLowerCase(Locale.ROOT);
		if (hero.heroClass == HeroClasses.JUMBLE && owner != null) {
			return Messages.get(VaultMirror.class, "scene_jumble", reward.name());
		}
		String text = Messages.get(VaultMirror.class, "scene_" + key);
		if (reward instanceof Wheelchair && Wheelchair.equippedOn(hero) != null) {
			text += "\n\n" + Messages.get(VaultMirror.class, "scene_wheels");
		}
		return Messages.get(VaultMirror.class, "approach") + "\n\n" + text
				+ "\n\n" + Messages.get(VaultMirror.class, "scene_final");
	}

	private void takeReward(Hero hero) {
		if (reward == null) return;
		Item gift = reward;
		reward = null;
		Imp.Quest.mirrorUsed = true;
		Wheelchair chair = Wheelchair.equippedOn(hero);
		if (gift instanceof Wheelchair && chair != null) {
			chair.addMirrorCharge();
			GLog.p(Messages.get(VaultMirror.class, "wheels"));
			hero.spendAndNext(TICK);
		} else if (gift.doPickUp(hero)) {
			GLog.i(Messages.capitalize(Messages.get(hero, "you_now_have", gift.name())));
		} else {
			Dungeon.level.drop(gift, hero.pos).sprite.drop();
		}
	}

	@Override
	public boolean interact(Char c) {
		if (c instanceof Hero) {
			ShatteredPixelDungeon.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					if (reward != null) {

						GameScene.show(new WndOptions.Wide(sprite(),
								Messages.titleCase(name()),
								sceneText((Hero) c),
								Messages.get(VaultMirror.class, "take")) {
							@Override
							protected void onSelect(int index) {
								super.onSelect(index);
								if (index == 0 && reward != null) {
									GameScene.show(new WndTitledMessage(sprite(), Messages.titleCase(name()), Messages.get(VaultMirror.class, "scene_take")));
									takeReward((Hero) c);
								}
							}
						});
					} else {
						GameScene.show(new WndTitledMessage(sprite(), Messages.titleCase(name()), Messages.get(VaultMirror.class, "scene_nothing")));
					}
				}
			});
		}
		return false;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return INFINITE_EVASION;
	}

	@Override
	public void damage(DamageInfo info) {

	}

	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	@Override
	public boolean reset() {
		return true;
	}

	private static final String REWARD = "reward";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (reward != null) {
			bundle.put(REWARD, reward);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(REWARD)){
			reward = (Item) bundle.get(REWARD);
		}
	}

	public static class MirrorSword extends Greatsword {

		{

			unique = true;
		}

	}

}
