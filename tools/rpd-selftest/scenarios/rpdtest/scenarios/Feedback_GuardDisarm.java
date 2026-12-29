package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.StoneSpirit;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;

import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_GuardDisarm implements Scenario {

	@Override
	public String describe() {
		return "国王卫兵缴械只转移一件武器，诅咒免疫，空手状态能存档";
	}

	private static int swords() {
		int count = 0;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (item instanceof Greatsword) count++;
		}
		return count;
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.placeHero(Arena.c(9, 10));
		int cell = Arena.c(12, 10);
		RoyalGuard guard = h.spawn(new RoyalGuard(), cell);
		ArrayList<String> alerts = new ArrayList<>();
		Signal.Listener<String> monitor = line -> {
			if (line.equals(GLog.WARNING + Messages.get(DisarmingTrap.class, "guard_disarm"))) alerts.add(line);
			return false;
		};
		GLog.update.add(monitor);
		try {
			h.world("诅咒、无可用落点与正常传送", () -> {
				Greatsword sword = new Greatsword();
				guard.mobEquipment.weapon = sword;
				DisarmingTrap trap = new DisarmingTrap();
				trap.set(cell);
				sword.cursed = true;
				trap.activate();
				h.check(guard.equipment() == sword && swords() == 0, "诅咒武器不被缴械");
				sword.cursed = false;
				int landing = Dungeon.level.entrance();
				Dungeon.level.pit[landing] = true;
				trap.activate();
				h.check(guard.equipment() == sword && swords() == 0, "无落点时不移除武器");
				h.check(alerts.isEmpty(), "缴械失败不提示");
				Dungeon.level.pit[landing] = false;
				trap.activate();
				h.check(guard.isAlive() && guard.attackingWeapon() == null && swords() == 1, "空手存活且本层只有一把武器");
				h.check(Dungeon.level.heaps.valueList().stream().anyMatch(heap -> heap.items.contains(sword)
						&& heap.pos != cell && heap.seen && Dungeon.level.mapped[heap.pos] && !Dungeon.level.pit[heap.pos]),
						"原件传到有标记的安全落点");
				trap.activate();
				h.check(swords() == 1, "重复触发不复制武器");
				h.check(alerts.size() == 1, "只有成功传送卫兵武器时提示一次");
				String verb = new Skeleton().defenseVerb();
				h.check(verb.equals(guard.defenseVerb()) && verb.equals(new StoneSpirit().defenseVerb())
						&& verb.equals(new ClusteredSkeleton().defenseVerb()), "三种敌人使用与骷髅一致的格挡文字");
			});
		} finally {
			GLog.update.remove(monitor);
		}
		h.saveAndReload();
		h.world("读档后检查攻击、防御、说明和战利品", () -> {
			RoyalGuard loaded = (RoyalGuard) Actor.findChar(cell);
			h.check(loaded != null && loaded.equipment() == null && swords() == 1, "读档不补发武器");
			h.check(loaded.description() != null && !loaded.description().contains("NO TEXT FOUND"), "空手描述可用");
			boolean rolls = true;
			for (int n = 0; n < 200; n++) {
				int damage = loaded.damageRoll();
				int dr = loaded.drRoll();
				rolls &= damage >= 5 && damage <= 10 && dr >= 1 && dr <= 8;
			}
			h.check(rolls, "空手伤害为 5～10，防御不叠加武器");
			h.check(loaded.lootChance() == 0 && loaded.createLoot() == null, "已缴械的卫兵不能再出同一武器");
			loaded.die(Dungeon.hero);
			h.check(swords() == 1, "击杀不再掉落第二把武器");
		});
		h.world("受肉武器可用于战斗，缴械不能带走", () -> {
			KingAltars.Guard vessel = new KingAltars.Guard();
			vessel.pos = cell;
			GameScene.add(vessel);
			h.require(vessel.equipment() != null, "受肉卫兵有武器");
			vessel.equipment().cursed = false;
			int before = RegionBossSupport.items(Weapon.class);
			DisarmingTrap trap = new DisarmingTrap();
			trap.set(vessel.pos);
			int landing = Dungeon.level.entrance();
			Dungeon.level.mapped[landing] = false;
			trap.activate();
			h.check(!Dungeon.level.mapped[landing], "受肉武器消散时不标记虚假的传送落点");
			h.check(vessel.equipment() == null && RegionBossSupport.items(Weapon.class) == before, "缴械只让受肉时的武器消失");
			Greatsword replacement = new Greatsword();
			vessel.mobEquipment.weapon = replacement;
			trap.activate();
			h.check(vessel.equipment() == null && Dungeon.level.mapped[landing]
					&& Dungeon.level.heaps.get(landing).items.contains(replacement),
					"玩家交给受肉卫兵的武器照常标记并传送原件");
			vessel.banish();
		});
		RoyalGuard armed = h.spawn(new RoyalGuard() {
			@Override public float lootChance() { return 1; }
		}, Arena.c(14, 10));
		h.world("同时触发战利品与装备掉落", () -> {
			armed.mobEquipment.weapon = new Greatsword();
			int before = swords();
			armed.die(Dungeon.hero);
			h.check(swords() == before + 1, "持械卫兵死亡时同一把武器只落地一次");
		});
		Statue statue = h.spawn(new Statue(), Arena.c(7, 11));
		h.world("石像和英雄仍走原有缴械规则", () -> {
			DisarmingTrap trap = new DisarmingTrap();
			trap.set(statue.pos);
			trap.activate();
			h.check(!statue.isAlive(), "石像仍被缴械陷阱击杀");
			Greatsword sword = new Greatsword();
			Dungeon.hero.belongings.weapon = sword;
			Dungeon.quickslot.setSlot(1, sword);
			trap.set(Dungeon.hero.pos);
			sword.cursed = true;
			trap.activate();
			h.check(Dungeon.hero.belongings.weapon == sword, "英雄的诅咒武器免疫");
			sword.cursed = false;
			int prior = swords();
			trap.activate();
			h.check(Dungeon.hero.belongings.weapon == null && Dungeon.quickslot.getItem(1) == null
					&& swords() == prior + 1, "英雄的武器移走，快捷栏清空");
		});
	}
}
