package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultTokenDoor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;

public class ImpVaultTokenDoor implements Scenario {
	public String describe() { return "宝库徽记门和普通锁门分流，宝库骷髅不额外掉残骨"; }

	private void unlock(H h, int cell) {
		h.world("从视野外走到门前继续开锁", () -> {
			HeroAction.Unlock action = new HeroAction.Unlock(cell);
			Dungeon.hero.curAction = action;
			Reflect.call(Dungeon.hero, "actUnlock", new Class<?>[]{HeroAction.Unlock.class}, action);
		});
		h.frames(5);
	}

	public void run(H h) {
		Arena.start(h);
		int ordinary = Arena.c(9, 10), vault = Arena.c(11, 10);
		h.setTerrain(ordinary, Terrain.LOCKED_DOOR);
		h.setTerrain(vault, Terrain.LOCKED_DOOR);
		h.spawn(new VaultTokenDoor(), vault);
		h.give(new DwarfToken().quantity(10));
		ArrayList<String> warnings = new ArrayList<>();
		Signal.Listener<String> listener = line -> {
			if (line.equals(GLog.WARNING + Messages.get(Dungeon.hero, "locked_door"))) warnings.add(line);
			return false;
		};
		GLog.update.add(listener);
		try {
			unlock(h, ordinary);
			h.check(warnings.size() == 1, "普通锁门仍提示缺少钥匙");
			unlock(h, vault);
			h.check(warnings.size() == 1, "徽记门不提示缺少钥匙");
			h.chooseOption(1);
			h.check(h.get(() -> Dungeon.hero.belongings.getItem(DwarfToken.class).quantity() == 10
					&& Dungeon.level.map[vault] == Terrain.LOCKED_DOOR), "取消不会扣徽记或开门");
			h.input("直接点击徽记门", () -> com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.handleCell(vault));
			h.frames(8);
			h.chooseOption(0);
			h.frames(12);
			h.check(h.get(() -> Dungeon.level.map[vault] == Terrain.DOOR
					&& Dungeon.hero.belongings.getItem(DwarfToken.class) == null), "确认后消耗徽记并开门");
		} finally {
			GLog.update.remove(listener);
		}
		h.world("核对两类骷髅掉落", () -> {
			VaultSkeleton guard = new VaultSkeleton();
			h.check(guard.lootChance() == 1 && guard.createLoot() instanceof DwarfToken, "宝库骷髅保留徽记");
			h.check((float)Reflect.call(guard, "bonePileChance", new Class<?>[0]) == 0
					&& (float)Reflect.call(new Skeleton(), "bonePileChance", new Class<?>[0]) == 0.2f,
					"只取消宝库骷髅的残骨堆");
		});
	}
}
