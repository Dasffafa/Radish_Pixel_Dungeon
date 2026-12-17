package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.ImpactBurst;
import com.shatteredpixel.shatteredpixeldungeon.effects.ImpactBurst.Kind;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import java.util.ArrayList;
import java.util.EnumSet;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CombatBursts implements Scenario {
	public String describe() { return "水花、法术、护盾、恒动粒子的可见性和回收"; }

	private EnumSet<Kind> active() {
		Group effects = Reflect.get(Game.scene(), "effects");
		ArrayList<Gizmo> list = Reflect.get(effects, "members");
		EnumSet<Kind> kinds = EnumSet.noneOf(Kind.class);
		for (Gizmo g : list) if (g instanceof ImpactBurst && g.alive) kinds.add(Reflect.get(g, "kind"));
		return kinds;
	}

	public void run(H h) {
		Arena.start(h);
		h.fillTerrain(7, 11, 13, 12, Terrain.WATER);
		Rat block = Arena.dummy(h, Arena.c(7, 9));
		Rat broken = Arena.dummy(h, Arena.c(9, 9));
		Rat magic = Arena.dummy(h, Arena.c(11, 9));
		Rat stored = Arena.dummy(h, Arena.c(13, 9));
		Rat hit = Arena.dummy(h, Arena.c(7, 10));
		Rat poison = Arena.dummy(h, Arena.c(13, 10));
		EnumSet<Kind> seen = EnumSet.noneOf(Kind.class);
		h.world("可见目标", () -> {
			hit.damage(DamageInfo.of(5, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, Dungeon.hero));
			poison.damage(DamageInfo.of(5, DamageType.POISON, Dungeon.hero, Dungeon.hero));
			h.check(hit.HP == 495 && poison.HP == 495, "命中和持续伤害不变");
			Buff.affect(block, Barrier.class).setShield(10);
			Buff.affect(broken, Barrier.class).setShield(5);
			for (Rat rat : new Rat[]{block, broken, magic}) {
				rat.damage(DamageInfo.of(5, DamageType.MAGICAL, Dungeon.hero, Dungeon.hero));
			}
			h.check(block.shielding() == 5 && block.HP == 500, "格挡只扣护盾");
			h.check(broken.shielding() == 0 && broken.HP == 500, "破盾无溢出");
			h.check(magic.HP == 495, "法术实际伤害不变");
			ImpactBurst.hit(stored.sprite, stored.pos, Kind.KINETIC, 0xFFD264);
			// 命中特效异步入队，水花在同一渲染帧采样，避免慢帧使短水花先消失。
			Game.runOnRenderThread(() -> {
				ImpactBurst.water(Arena.c(8, 11), false);
				ImpactBurst.water(Arena.c(12, 11), true);
				seen.addAll(active());
			});
		});
		h.check(h.get(() -> seen.equals(EnumSet.allOf(Kind.class))), "八类特效同屏 " + seen);
		h.screenshot("combat-bursts");
		h.frames(100);
		h.check(h.get(() -> active().isEmpty()), "特效已回收");
		h.world("隐藏位置", () -> {
			ImpactBurst.water(Arena.c(1, 1), true);
			h.check(active().isEmpty(), "不显示视野外特效");
			ImpactBurst.water(Arena.c(8, 11), true);
			h.check(active().contains(Kind.SPLASH), "再次激活");
		});
	}
}
