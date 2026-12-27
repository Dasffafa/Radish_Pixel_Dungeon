package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlowerPriority implements Scenario {
	@Override public String describe() { return "印刻者近战优先，可直射时借花，引导必中且火球可闪避，花被牵制时改为直射"; }

	public static class Caster extends Deminion {
		boolean shoot() { return doAttack(Dungeon.hero); }
		Char select() { return chooseEnemy(); }
	}

	private static Char miss;
	private static int checks;
	private static void aim(HitCheckEvent event) {
		checks++;
		if (event.getAttacker() == miss) event.forceMiss();
		else event.forceHit();
	}

	private FireCrystalFlower via(Caster caster) {
		return Reflect.call(caster, "guideFor", new Class[]{Char.class}, Dungeon.hero);
	}

	@Override public void run(H h) {
		Arena.start(h);
		Caster caster = h.spawn(new Caster(), Arena.c(15, 10));
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(13, 12));
		h.world("印刻者和英雄相互可见，且能直射", () -> {
			Char hero = Dungeon.hero;
			caster.aggro(hero);
			caster.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(caster, caster.fieldOfView);
			caster.sprite.visible = flower.sprite.visible = hero.sprite.visible = false;
			h.check(via(caster) == null, "未烙印不借花");
			Buff.prolong(hero, Deminion.Sigil.class, 5);
			h.require(via(caster) == flower, "直射畅通仍优先借花");
			EventManager.registerSubscriber(HitCheckEvent.class, FlowerPriority.class, "aim", 0);
			try {
				checks = 0;
				miss = flower;
				h.require(caster.shoot(), "不可见时立即结算");
				h.check(checks == 1 && flower.HP == flower.HT - 1 && hero.HP == hero.HT
						&& hero.buff(Burning.class) == null, "引导没有命中检定，英雄闪避火球后不受伤也不点燃");
				miss = caster;
				caster.shoot();
				h.check(checks == 2 && flower.HP == flower.HT - 2 && hero.HT - hero.HP >= 4 && hero.HT - hero.HP <= 8
						&& hero.buff(Burning.class) != null, "印刻者即使必失手也能引导，只有花射击目标时判定命中");
				Buff.detach(hero, Burning.class);
				int cell = Arena.c(12, 11);
				Level.set(cell, Terrain.WALL);
				h.check(via(caster) == null, "花与目标之间有墙");
				Level.set(cell, Terrain.EMPTY);
				Buff.affect(caster, ChampionEnemy.Giant.class);
				h.check(via(caster) == null, "花在印刻者近战范围内，改为直射");
				Buff.detach(caster, ChampionEnemy.Giant.class);
			} finally {
				EventManager.unregister(FlowerPriority.class);
			}
		});
		Rat ally = Arena.dummy(h, Arena.c(13, 13));
		h.world("花已被牵制", () -> {
			ally.alignment = Char.Alignment.ALLY;
			h.check(via(caster) == null, "花有近战目标时不引导");
			caster.sprite.visible = Dungeon.hero.sprite.visible = false;
			int before = Dungeon.hero.HP;
			EventManager.registerSubscriber(HitCheckEvent.class, FlowerPriority.class, "aim", 0);
			try {
				caster.shoot();
				h.check(before == Dungeon.hero.HP && checks == 3, "改为直射后，目标可以闪避印刻者的法术");
				miss = null;
				caster.shoot();
				h.check(before - Dungeon.hero.HP == 9 && checks == 4 && flower.HP == flower.HT - 2, "改为直接法术，已有烙印追加八点");
			} finally {
				EventManager.unregister(FlowerPriority.class);
			}
			ally.invisible++;
			h.check(via(caster) == flower, "隐身者不能牵制火晶花");
			ally.banish();
		});
		Rat close = Arena.dummy(h, Arena.c(16, 10));
		h.world("近战目标优先", () -> {
			close.alignment = Char.Alignment.ALLY;
			caster.aggro(Dungeon.hero);
			Dungeon.level.updateFieldOfView(caster, caster.fieldOfView);
			h.check(caster.select() == close, "已锁定远方英雄也会先对付贴身目标");
		});
	}
}
