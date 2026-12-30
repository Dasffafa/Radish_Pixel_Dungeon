package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechIce implements Scenario {
	public String describe() { return "预热炸弹的冻伤、冻结、冰杖击杀与地面投武"; }

	static PrimedBomb spawn(int cell, PrimedBomb.Payload type) {
		PrimedBomb bomb = new PrimedBomb();
		Reflect.set(bomb, "payload", type);
		bomb.pos = cell;
		GameScene.add(bomb, 1);
		return bomb;
	}

	public void run(H h) {
		MechBattle.enter(h);
		int cell = h.get(() -> Dungeon.hero.pos + 1);
		h.world("引信与异常", () -> {
			PrimedBomb bomb = spawn(cell, PrimedBomb.Payload.FLASH);
			PrimedBomb.Fuse fuse = bomb.buff(PrimedBomb.Fuse.class);
			fuse.act();
			h.check(bomb.remaining() == 3 && bomb.isImmune(Paralysis.class), "保留普通计时和麻痹免疫");
			Chill.chillOrFreeze(bomb, 4);
			fuse.act();
			h.check(bomb.buff(Chill.class) != null && bomb.remaining() == 3, "冻伤停表");
			Buff.affect(bomb, Frost.class, 2f);
			h.check(bomb.buff(Frost.class) != null && bomb.remaining() == 4, "冻结立即重置引信");
			fuse.act();
			h.check(bomb.remaining() == 4, "冻结中不再计时");
		});
		h.saveAndReload();
		h.world("解冻引信", () -> {
			PrimedBomb bomb = find(PrimedBomb.class);
			h.check(bomb.remaining() == 4 && bomb.buff(Frost.class) != null, "读档保留冻结和满格引信");
			Buff.detach(bomb, Frost.class);
			Buff.detach(bomb, Chill.class);
			bomb.buff(PrimedBomb.Fuse.class).act();
			h.check(bomb.remaining() == 3, "解冻后倒计时继续");
			bomb.HP = 1;
			Buff.prolong(find(DwarfMech.class), DwarfMech.BombCooldown.class, 20);
		});
		int old = h.get(() -> Dungeon.hero.HP);
		h.zap(h.give(new WandOfFrost()), cell);
		h.check(h.get(() -> Dungeon.hero.HP == old && Dungeon.level.mobs.stream().noneMatch(PrimedBomb.class::isInstance)),
				"真正冰杖施法击杀，身旁没有爆炸");
		h.world("普通炸弹与预热炸弹都保护地面投武", () -> {
			int floor = Dungeon.hero.pos - 1;
			ThrowingKnife knife = new ThrowingKnife();
			Dungeon.level.drop(knife, floor);
			spawn(floor, PrimedBomb.Payload.FLASH).detonate();
			h.check(Dungeon.level.heaps.get(floor) != null && Dungeon.level.heaps.get(floor).items.contains(knife),
					"地面投武未被炸毁");
			new Bomb().explode(floor);
			h.check(Dungeon.level.heaps.get(floor) != null && Dungeon.level.heaps.get(floor).items.contains(knife),
					"普通炸弹也不炸毁投武");
			int before = Dungeon.hero.HP;
			PrimedBomb other = spawn(floor, PrimedBomb.Payload.FLASH);
			other.damage(DamageInfo.of(100, DamageType.FROST, Dungeon.hero, new Bomb()));
			h.check(Dungeon.hero.HP < before, "其他冰霜伤害击破仍会爆炸");
		});
	}
}
