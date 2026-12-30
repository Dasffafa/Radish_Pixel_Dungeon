package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechLull implements Scenario {
	public String describe() { return "机甲空场五回合、开盾、勾爪、留场效果与跨存档计时"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }
	private static boolean armed() {
		return Dungeon.level.mobs.stream().anyMatch(PrimedBomb.class::isInstance);
	}

	private static void ready(H h) {
		advance(h, 1);
		h.checkFatal(h.get(() -> armed() && mech().buff(DwarfMech.BombCooldown.class).cooldown() == 19),
				"重新投弹按原规则消耗一回合并恢复完整冷却");
		h.world("拆除炸弹", () -> find(PrimedBomb.class).banish());
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		isolate(h);
		advance(h, 4);
		h.world("机甲身上还有掷弹兵的鞭炮", () -> Reflect.call(new Noisemaker(), "onGrenadierThrow",
				new Class[]{Hero.class, int.class}, Dungeon.hero, mech().pos));
		advance(h, 1);
		h.require(h.get(() -> mech().buff(Noisemaker.Attached.class) != null), "鞭炮仍在响");
		h.check(h.get(() -> !armed() && mech().buff(DwarfMech.BombCooldown.class).cooldown() == 14), "附着的鞭炮不算空场");

		MechBattle.reenter(h);
		// 连续站桩会把校准维持在上限，留够生命测完所有空场冷却。
		h.setHeroHP(6000, 6000);
		checkTimers(h);
	}

	private static void isolate(H h) {
		h.world("留出空档，近身不用勾爪", () -> {
			mech().aggro(Dungeon.hero);
			Buff.prolong(mech(), DwarfMech.ShellCooldown.class, 50);
			Buff.prolong(mech(), DwarfMech.GunCooldown.class, 50);
			Buff.detach(mech(), DwarfMech.HookCooldown.class);
		});
		ready(h);
	}

	private static void checkTimers(H h) {
		isolate(h);
		advance(h, 4);
		h.check(h.get(() -> !armed() && mech().buff(DwarfMech.BombCooldown.class).cooldown() == 15),
				"前四次行动不刷新");
		h.saveAndReload();
		h.require(h.get(() -> mech().buff(DwarfMech.HookCooldown.class) == null), "勾爪已就绪");
		ready(h);

		advance(h, 3);
		h.world("空场第四回合触发免疫护盾", () -> {
			mech().damage(DamageInfo.of(10, DamageType.BURNING_STATUS, Dungeon.hero, new Burning()));
			h.require(mech().shielding() == 50, "实际开盾");
		});
		advance(h, 2.25f);
		h.saveAndReload();
		advance(h, 2.75f);
		h.check(h.get(() -> !armed() && mech().buff(DwarfMech.BombCooldown.class).cooldown() == 11),
				"开盾重新计五回合，小数回合读档不提前投弹");
		ready(h);

		h.world("英雄在场边放烟雾", () ->
				GameScene.add(Blob.seed(Dungeon.hero.pos + 4, 200, SmokeScreen.class)));
		advance(h, 6);
		h.check(h.get(() -> !armed() && mech().buff(DwarfMech.BombCooldown.class).cooldown() == 13),
				"场上有烟雾就不刷新");
		h.world("烟雾散去，场上还有待爆炸弹", () -> {
			Dungeon.level.blobs.get(SmokeScreen.class).fullyClear();
			PrimedBomb b = new PrimedBomb();
			b.pos = Dungeon.hero.pos + 2;
			GameScene.add(b, 1);
		});
		advance(h, 1);
		h.check(h.get(() -> mech().buff(DwarfMech.BombCooldown.class).cooldown() == 12), "有未爆炸弹不刷新");
		h.world("拆除残弹", () -> find(PrimedBomb.class).banish());
		ready(h);

		advance(h, 3);
		move(h, h.get(() -> mech().pos - 4*Dungeon.level.width()));
		h.world("远处引出勾爪", () -> {
			mech().aggro(Dungeon.hero);
			Reflect.set(Dungeon.hero, "defenseSkill", 0);
		});
		advance(h, 1);
		h.checkFatal(h.get(() -> pending(mech()).equals("HOOK")), "实际准备勾爪");
		advance(h, 1);
		h.check(h.get(() -> mech().distance(Dungeon.hero) == 1), "实际出钩并拉回英雄");
		advance(h, 4);
		h.check(h.get(() -> !armed()), "从出钩而非瞄准时起等满五回合");
		ready(h);

		advance(h, 4);
		h.world("只有机枪就绪", () -> Buff.detach(mech(), DwarfMech.GunCooldown.class));
		advance(h, 1);
		h.checkFatal(h.get(() -> !armed() && pending(mech()).equals("GUN")), "机枪就绪时优先按常规选招");
		for (int turn = 0; turn < 3; turn++) advance(h, 1);
		h.check(h.get(() -> pending(mech()).equals("null") && mech().buff(DwarfMech.GunCooldown.class) != null), "三轮扫射全部打完");
		advance(h, 4);
		h.check(h.get(() -> !armed()), "最后一次开枪也会重新计时");
		ready(h);

		advance(h, 4);
		h.world("只有冲击弹就绪", () -> Buff.detach(mech(), DwarfMech.ShellCooldown.class));
		advance(h, 1);
		h.check(h.get(() -> !armed() && pending(mech()).equals("SHELL")), "冲击弹就绪时不提前投弹");
	}
}
