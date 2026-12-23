package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroEatFoodEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.ItemUseEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.ReadScrollEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.watabou.utils.Random;

public class DesperateAdventurer extends RegionalMob {
	{
		spriteClass = RegionalSprite.Adventurer.class;
		HP = HT = 25;
		minDamage = 2;
		maxDamage = 12;
		minArmor = 2;
		maxArmor = 6;
		defenseSkill = 8;
		accuracy = 10;
		EXP = 8;
		maxLvl = 13;
	}

	@Override
	protected void onAdd() {
		// 图鉴、放置器和读档也会构造实例，只有首次入场才能掷生命上限。
		if (firstAdded) HP = HT = Random.IntRange(25, 50);
		super.onAdd();
	}

	@SubscribeEvent(event = ReadScrollEvent.class)
	public static void read(ReadScrollEvent event) {
		alert(event.getUser());
	}

	@SubscribeEvent(event = HeroEatFoodEvent.class)
	public static void eat(HeroEatFoodEvent event) {
		if (event.getFoodSource() instanceof Food || event.getFoodSource() instanceof Plant.Seed) {
			alert(event.getHero());
		}
	}

	@SubscribeEvent(event = ItemUseEvent.class)
	public static void used(ItemUseEvent event) {
		alert(event.getUser());
	}

	private static void alert(Char user) {
		if (user != Dungeon.hero || Dungeon.level == null) return;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof DesperateAdventurer && mob.isActive()) {
				Buff.prolong(mob, Adrenaline.class, 5f);
			}
		}
	}
}
