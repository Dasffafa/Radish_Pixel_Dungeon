package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroTrampleGrassEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Camouflage;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.plants.VineTrap;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_RejuvenatedVine implements Scenario {

	@Override
	public String describe() {
		return "荒芜只让复春高草枯萎，守望者仍能延时设陷，普通枯草和复春受限时不设陷";
	}

	private static int trampled;

	private static void onStep(HeroTrampleGrassEvent event) {
		trampled = event.getLevel().map[event.getCell()];
	}

	private void press(int terrain) {
		Hero hero = Dungeon.hero;
		Buff.detach(hero, Talent.RejuvenatingStepsCooldown.class);
		Level.set(hero.pos, terrain);
		Dungeon.level.occupyCell(hero);
	}

	private void checkNoTrap(H h, int terrain, String reason) {
		press(terrain);
		h.check(Dungeon.hero.buff(VineTrap.PlantBuff.class) == null
				&& Dungeon.level.plants.get(Dungeon.hero.pos) == null, reason);
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		int cell = Arena.c(11, 10);
		h.world("守望者在荒芜之地踩上矮草", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.WARDEN;
			hero.talents.get(1).put(Talent.REJUVENATING_STEPS, 2);
			hero.talents.get(2).put(Talent.VINE_TRAP, 3);
			hero.belongings.armor = new ClothArmor().inscribe(new Camouflage());
			Dungeon.challenges |= Challenges.NO_HERBALISM;
			Level.set(cell, Terrain.GRASS);
			Level.set(cell + 1, Terrain.GRASS);
			trampled = -1;
			EventManager.registerSubscriber(HeroTrampleGrassEvent.class, Feedback_RejuvenatedVine.class, "onStep", 0);
			Random.pushGenerator(2483L);
			try {
				hero.move(cell);
			} finally {
				Random.popGenerator();
				EventManager.unregister(Feedback_RejuvenatedVine.class);
			}
			h.require(trampled == Terrain.FURROWED_GRASS, "踩踏前已被荒芜替换为枯草");
			h.check(hero.buff(VineTrap.PlantBuff.class) != null && Dungeon.level.plants.get(cell) == null,
					"与高草相同，踩踏时先登记，稍后才设陷");
			h.check(hero.buff(Talent.RejuvenatingStepsCooldown.class).cooldown() == 5f
					&& hero.buff(Talent.RejuvenatingStepsFurrow.class).count() == 1, "二级复春只消耗一次");
			h.check(hero.buff(Invisibility.class) == null && Dungeon.level.heaps.get(cell) == null,
					"枯草不触发迷彩、露珠和种子掉落");
		});
		h.walkTo(cell + 1);
		h.check(h.get(() -> Dungeon.level.plants.get(cell) instanceof VineTrap
				&& Dungeon.level.map[cell + 1] == Terrain.GRASS && Dungeon.level.plants.get(cell + 1) == null
				&& Dungeon.hero.buff(Talent.RejuvenatingStepsCooldown.class).cooldown() == 4f),
				"走一步后原格已设陷，冷却中的下一格仍是矮草");
		Rat rat = Arena.dummy(h, Arena.c(11, 9));
		h.world("敌人踏入藤蔓陷阱", () -> {
			rat.move(cell);
			h.check(rat.buff(Weakness.class) != null && rat.buff(Hex.class) != null
					&& rat.buff(Vulnerable.class) != null && Dungeon.level.plants.get(cell) == null,
					"三级藤蔓使敌人虚弱、幻惑、易伤并消耗陷阱");
		});
		h.world("普通枯草、无天赋和复春受限时不设陷", () -> {
			Hero hero = Dungeon.hero;
			checkNoTrap(h, Terrain.FURROWED_GRASS, "原有枯草不能设陷");
			hero.talents.get(1).put(Talent.REJUVENATING_STEPS, 0);
			checkNoTrap(h, Terrain.GRASS, "无复春时踩矮草不能设陷");
			hero.talents.get(1).put(Talent.REJUVENATING_STEPS, 1);
			Buff.affect(hero, LockedFloor.class).removeTime(100);
			checkNoTrap(h, Terrain.EMBERS, "禁回时只能催生普通枯草");
			Buff.detach(hero, LockedFloor.class);
			Buff.detach(hero, Talent.RejuvenatingStepsFurrow.class);
			Buff.count(hero, Talent.RejuvenatingStepsFurrow.class, 200);
			checkNoTrap(h, Terrain.GRASS, "复春计数达到 200 时不能设陷");
			Buff.detach(hero, Talent.RejuvenatingStepsFurrow.class);
			hero.talents.get(2).put(Talent.VINE_TRAP, 0);
			checkNoTrap(h, Terrain.EMBERS, "无藤蔓天赋时复春不能设陷");
			h.check(hero.buff(Talent.RejuvenatingStepsCooldown.class).cooldown() == 10f
					&& hero.buff(Talent.RejuvenatingStepsFurrow.class).count() == 2, "一级复春冷却和计数不变");
		});
		h.world("真正的高草仍触发迷彩，延时设陷不能覆盖新植物", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(2).put(Talent.VINE_TRAP, 1);
			Dungeon.challenges &= ~Challenges.NO_HERBALISM;
			Buff.detach(hero, Invisibility.class);
			press(Terrain.EMBERS);
			h.check(hero.buff(Invisibility.class) != null && hero.buff(VineTrap.PlantBuff.class) != null,
					"复春催生的正常高草可同时触发迷彩和设陷");
			Dungeon.level.plant(new Sungrass.Seed(), hero.pos);
		});
		h.rest(1);
		h.check(h.get(() -> Dungeon.level.plants.get(cell + 1) instanceof Sungrass
				&& Dungeon.hero.buff(VineTrap.PlantBuff.class) == null), "等待结束后保留新种下的阳春草");
	}
}
