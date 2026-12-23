package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental.ElementalForm;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault.VaultFinalRoom;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultWarning implements Scenario {
	public String describe() { return "巨型元素预警持续至实际结算，换形清理，读档仍保留"; }

	private static VaultBossElemental boss() {
		return (VaultBossElemental) Dungeon.level.mobs.stream()
				.filter(VaultBossElemental.class::isInstance).findFirst().orElseThrow();
	}

	private static int target() {
		return Reflect.get(boss(), "spTargetCell");
	}

	private static List<Integer> markedCells() {
		List<Integer> marked = new ArrayList<>();
		for (String layer : new String[]{"effects", "mobs"}) {
			Group group = Reflect.get(Game.scene(), layer);
			List<Gizmo> children = Reflect.get(group, "members");
			for (Gizmo child : children) {
				if (child instanceof TargetedCell && child.alive && child.visible) {
					TargetedCell marker = (TargetedCell) child;
					marked.add((int) marker.x / DungeonTilemap.SIZE + (int) marker.y / DungeonTilemap.SIZE * Dungeon.level.width());
				}
			}
		}
		Collections.sort(marked);
		return marked;
	}

	private static int marks() {
		return markedCells().size();
	}

	private static int pushSideways(H h) {
		int origin = h.get(() -> boss().pos);
		int delta = h.get(() -> {
			int step = Math.abs(target() - origin) < Dungeon.level.width() ? Dungeon.level.width() : 1;
			if (Dungeon.level.openSpace[origin + step] && Actor.findChar(origin + step) == null) return step;
			return -step;
		});
		h.input("横向击退蓄力中的巨型元素", () -> {
			Ballistica path = new Ballistica(origin, origin + delta, Ballistica.STOP_SOLID);
			WandOfBlastWave.throwChar(boss(), path, 1, false, false, new WandOfBlastWave());
			Dungeon.hero.spendAndNext(0f);
		});
		h.waitReady();
		h.frames(8);
		h.check(h.get(() -> boss().pos == origin + delta && target() >= 0), "蓄力中实际侧移一格");
		return origin;
	}

	@Override
	public void run(H h) {
		ImpVault.enter(h, "VAULT", 20);
		h.setHeroHP(500, 500);
		h.world("在宝库最后房间唤醒巨型元素", () -> {
			VaultFinalRoom room = ((VaultLevel)Dungeon.level).finalRoom();
			Dungeon.hero.pos = Dungeon.level.pointToCell(room.lockedDoor);
			room.processHeroStep(Dungeon.hero);
		});
		h.frames(5);
		int aim = h.get(() -> {
			for (int offset : PathFinder.NEIGHBOURS4) {
				int cell = boss().pos + 3 * offset;
				if (Dungeon.level.passable[cell] && Actor.findChar(cell) == null) return cell;
			}
			throw new AssertionError("找不到直线施法位置");
		});
		h.placeHero(aim);
		h.world("远处致盲，同时满足瞄准和场地技能条件", () -> {
			boss().setElementalForm(ElementalForm.SHOCK);
			boss().aggro(Dungeon.hero);
			Reflect.set(boss(), "spAttackCooldown", 1);
			Reflect.set(boss(), "envAttackCooldown", 1);
			Buff.affect(boss(), Blindness.class, 10f);
		});
		for (int i = 0; i < 2 && h.get(() -> boss().buff(VaultBossElemental.LightningChase.class) == null && target() < 0); i++) h.rest(1);
		h.waitReady();
		h.check(h.get(() -> boss().buff(Blindness.class) != null && target() < 0 && marks() == 0),
				"看不见远处目标时不能新锁定");
		h.check(h.get(() -> boss().buff(VaultBossElemental.LightningChase.class) != null), "致盲不禁用场地技能");
		h.world("恢复视野后重新瞄准", () -> {
			for (Buff b : boss().buffs(VaultBossElemental.LightningChase.class)) b.detach();
			Buff.detach(boss(), Blindness.class);
			Reflect.set(boss(), "envAttackCooldown", 50);
			boss().aggro(Dungeon.hero);
		});
		int hp = Dungeon.hero.HP;
		for (int i = 0; i < 3 && h.get(ImpVaultWarning::target) < 0; i++) h.rest(1);
		h.waitReady();
		h.check(h.get(() -> target() == aim && Dungeon.hero.HP == hp), "锁定后先给玩家行动机会");
		List<Integer> area = h.get(ImpVaultWarning::markedCells);
		int marked = area.size();
		h.check(marked > 0, "施法前能看见弹道预警 " + marked);
		h.frames(65);
		h.check(h.get(ImpVaultWarning::marks) == marked && marked > 0, "思考数秒，预警不会自己消失");
		h.screenshot("lightning");
		int origin = pushSideways(h);
		h.check(h.get(() -> markedCells().equals(area)), "击退不移动蓄力预警");
		h.saveAndReload();
		h.frames(30);
		h.check(h.get(() -> target() == aim && markedCells().equals(area) && area.contains(aim)), "读档重建相同预警且不重复");
		h.screenshot("reloaded");
		Rat dummy = Arena.dummy(h, origin);
		h.world("已锁定后再致盲", () -> Buff.affect(boss(), Blindness.class, 10f));
		h.rest(1);
		h.waitReady();
		h.frames(4);
		h.check(h.get(() -> target() < 0 && marks() == 0 && Dungeon.hero.HP < hp), "锁定后致盲仍会击中原格，结算后预警撤去");
		h.check(h.get(() -> dummy.HP < dummy.HT), "闪电击中原来标记的施法格");
		h.world("移除测试目标", () -> {
			Buff.detach(boss(), Blindness.class);
			dummy.destroy();
			if (dummy.sprite != null) dummy.sprite.killAndErase();
		});
		h.setHeroHP(500, 500);
		h.world("受击跨过生命阈值，旧瞄准立即取消", () -> {
			VaultBossElemental boss = boss();
			boss.setupLightningBolt(Dungeon.hero);
			boss.HP = boss.HT * 4 / 5 + 1;
			boss.damage(DamageInfo.trueDamage(10));
			h.check(boss.curForm() != ElementalForm.SHOCK && target() == -1, "真实转阶段丢弃原锁定");
			boss.setElementalForm(ElementalForm.SHOCK);
			Reflect.set(boss, "envAttackCooldown", 50);
			Reflect.set(boss, "spAttackCooldown", 2);
			boss.damage(DamageInfo.trueDamage(30));
			boss.aggro(Dungeon.hero);
			Buff.detach(Dungeon.hero, VaultBossElemental.ShockResist.class);
		});
		h.frames(3);
		h.check(h.get(ImpVaultWarning::marks) == 0, "新形态不会保留上一道弹道");
		int before = Dungeon.hero.HP;
		h.input("在一次耗时较长的行动中进入施法预警", () -> Dungeon.hero.spendAndNext(6f));
		h.waitReady();
		h.frames(5);
		h.check(h.get(() -> target() == Dungeon.hero.pos && marks() > 0 && Dungeon.hero.HP == before),
				"转阶段并连续受击加速后，长行动也有机会闪避，实际扣血 " + (before - Dungeon.hero.HP));
		if (h.get(ImpVaultWarning::target) >= 0) {
			int safe = h.get(() -> {
				List<Integer> danger = markedCells();
				for (int delta : PathFinder.CIRCLE8) {
					int cell = aim + delta;
					if (Dungeon.level.passable[cell] && !danger.contains(cell) && Actor.findChar(cell) == null) return cell;
				}
				throw new AssertionError("无相邻安全格");
			});
			h.tap(safe);
			h.waitReady();
			h.frames(3);
			h.check(h.get(() -> Dungeon.hero.pos == safe && Dungeon.hero.HP == before && target() < 0 && marks() == 0),
					"移出已标记区域能躲开闪电");
		}
		h.placeHero(h.get(() -> {
			for (int offset : PathFinder.NEIGHBOURS4) {
				int cell = boss().pos + 5 * offset;
				if (Dungeon.level.insideMap(cell) && Dungeon.level.passable[cell] && Actor.findChar(cell) == null
						&& Dungeon.level.passable[cell - offset] && Dungeon.level.passable[cell - 2 * offset]
						&& Dungeon.level.passable[cell - 3 * offset] && Dungeon.level.passable[cell - 4 * offset]) return cell;
			}
			throw new AssertionError("找不到冰锥测试位置");
		}));
		h.world("准备火球", () -> {
			boss().setElementalForm(ElementalForm.FIRE);
			boss().setupFireBall(Dungeon.hero);
		});
		h.frames(55);
		h.check(h.get(ImpVaultWarning::marks) > 0, "火球预警保持");
		h.world("转阶段取消火球", () -> boss().setElementalForm(ElementalForm.FROST));
		h.frames(3);
		h.check(h.get(() -> target() < 0 && marks() == 0), "转阶段清理旧预警");
		h.world("准备冰锥", () -> boss().setupFrostCone(Dungeon.hero));
		h.frames(55);
		h.check(h.get(ImpVaultWarning::marks) > 0, "冰锥首轮预警保持");
		List<Integer> frost = h.get(ImpVaultWarning::markedCells);
		int frostOrigin = pushSideways(h);
		h.saveAndReload();
		h.frames(10);
		h.check(h.get(() -> markedCells().equals(frost)), "冰锥击退读档后预警不漂移");
		for (int i = 0; i < 2 && h.get(ImpVaultWarning::target) >= 0; i++) h.rest(1);
		h.waitReady();
		h.frames(40);
		h.check(h.get(() -> {
			VaultBossElemental.FrostCone cone = boss().buff(VaultBossElemental.FrostCone.class);
			return cone != null && (int) Reflect.get(cone, "startPos") == frostOrigin;
		}), "冰锥从预警起点发出");
		int wave = h.get(ImpVaultWarning::marks);
		h.screenshot("wave");
		h.check(wave > 0, "冰锥后续预警随波前进 " + wave);
		h.saveAndReload();
		h.frames(25);
		h.check(h.get(ImpVaultWarning::marks) == wave && wave > 0, "读档保留冰锥下一波预警");
	}
}
