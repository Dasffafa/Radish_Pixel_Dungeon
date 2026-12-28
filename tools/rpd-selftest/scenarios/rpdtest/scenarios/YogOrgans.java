package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogOrgan;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.journal.MobBestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static rpdtest.scenarios.RegionBossSupport.find;

public class YogOrgans implements Scenario {
	public String describe() { return "心的分圈回复、脑的伤害判定、邪恶之影与牙的流血"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		for (Class<?> type : new Class<?>[]{YogOrgan.Heart.class, YogOrgan.Brain.class,
				YogOrgan.Teeth.class, YogOrgan.Shadow.class}) {
			h.check(MobBestiary.BOSSES.entities().contains(type), "图鉴 " + type.getSimpleName());
		}
		heart(h);
		brain(h);
		teeth(h);
	}

	private static void heart(H h) {
		YogOrgan.Heart heart = h.spawn(new YogOrgan.Heart(), Arena.c(13, 8));
		Rat[] allies = new Rat[6];
		for (int i = 0; i < 5; i++) allies[i] = Arena.dummy(h, heart.pos + i + 1);
		allies[5] = Arena.dummy(h, Arena.c(17, 12));
		Rat friend = Arena.dummy(h, Arena.c(13, 9));
		h.world("四圈同阵营、外圈和对角", () -> {
			heart.state = heart.PASSIVE;
			heart.HP = 560;
			for (Rat rat : allies) rat.HP = 100;
			friend.alignment = Char.Alignment.ALLY;
			friend.HP = 100;
			Reflect.call(heart, "act", new Class<?>[0]);
			h.check(heart.HT == 600 && heart.HP == 576, "古神之心自身恢复16点");
			int[] expected = {16, 8, 4, 2, 0, 0};
			for (int i = 0; i < expected.length; i++) {
				h.check(allies[i].HP == 100 + expected[i], "第" + (i + 1) + "组回复 " + (allies[i].HP - 100));
			}
			h.check(friend.HP == 100, "不治疗敌对单位");
			for (Mob m : new ArrayList<>(Dungeon.level.mobs)) m.die(Dungeon.hero);
		});
	}

	private static void brain(H h) {
		YogOrgan.Brain brain = h.spawn(new YogOrgan.Brain(), Arena.c(15, 8));
		h.setTerrain(brain.pos + 1, Terrain.WALL);
		Rat block = Arena.dummy(h, brain.pos - 1);
		h.world("只有实际生命损失才会唤出邪恶之影", () -> {
			brain.state = brain.PASSIVE;
			Buff.affect(brain, Barrier.class).setShield(50);
			int[] dmg = {70, 21, 60, 61, 101};
			int[] expected = {0, 1, 1, 2, 3};
			for (int i = 0; i < dmg.length; i++) {
				brain.damage(DamageInfo.of(dmg[i], DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, Dungeon.hero));
				Set<Integer> positions = new HashSet<>();
				for (Mob m : new ArrayList<>(Dungeon.level.mobs)) {
					if (!(m instanceof YogOrgan.Shadow)) continue;
					h.check(positions.add(m.pos) && m.pos != block.pos && !Dungeon.level.solid[m.pos],
							"影子不叠怪、不进墙");
					h.check(m.HT == 50 && m.HP == 50 && m.speed() == 1.5f, "影子血量与移速");
					if (i < dmg.length - 1) m.die(Dungeon.hero);
				}
				h.check(positions.size() == expected[i], "原伤害 " + dmg[i] + " 召唤数 " + positions.size());
			}
		});
		h.frames(20);
		h.saveAndReload();
		h.world("读档沿用召唤", () -> {
			h.check(find(YogOrgan.Brain.class).HP == 37, "脑的血量保留");
			h.check(Dungeon.level.mobs.stream().filter(YogOrgan.Shadow.class::isInstance).count() == 3, "影子没有重复生成");
			for (Mob m : new ArrayList<>(Dungeon.level.mobs)) m.die(Dungeon.hero);
		});
	}

	private static void teeth(H h) {
		YogOrgan.Teeth teeth = h.spawn(new YogOrgan.Teeth(), Arena.c(15, 12));
		Rat target = Arena.dummy(h, teeth.pos + 1);
		h.world("撕咬与护盾", () -> {
			target.alignment = Char.Alignment.ALLY;
			Buff.affect(target, Barrier.class).setShield(400);
			teeth.attack(target, 1, 0, Char.INFINITE_ACCURACY);
			h.check(target.HP == target.HT && target.buff(Bleeding.class) == null, "护盾完全吸收时不流血");
			Buff.detach(target, Barrier.class);
			h.require(teeth.attack(target, 1, 0, Char.INFINITE_ACCURACY), "撕咬命中");
			int lost = target.HT - target.HP;
			Bleeding bleed = target.buff(Bleeding.class);
			float strength = bleed == null ? 0 : Reflect.get(bleed, "level");
			h.check(lost > 0 && strength >= lost * 0.5f && strength <= lost, "扣血 " + lost + " 流血 " + strength);
		});
	}
}
