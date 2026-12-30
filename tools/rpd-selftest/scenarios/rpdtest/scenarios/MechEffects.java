package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb.Payload;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechEffects implements Scenario {
	public String describe() { return "预热弹同刻爆炸和环境生效，开盾撤销扫射"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static void arm() {
		mech().aggro(Dungeon.hero);
		Reflect.set(Dungeon.hero, "defenseSkill", 0);
		Buff.prolong(mech(), DwarfMech.BombCooldown.class, 20);
		Buff.prolong(mech(), DwarfMech.GunCooldown.class, 20);
		Buff.prolong(mech(), DwarfMech.ShellCooldown.class, 20);
	}

	private static PrimedBomb due(int cell, PrimedBomb.Payload payload) {
		PrimedBomb bomb = new PrimedBomb();
		bomb.pos = cell;
		bomb.HT = bomb.HP = 500;
		Reflect.set(bomb, "payload", payload);
		Reflect.set(bomb, "fuse", 1);
		GameScene.add(bomb, 1);
		bomb.buff(PrimedBomb.Fuse.class).time = mech().time;
		return bomb;
	}

	private static void roll(Payload[] colors) {
		Reflect.call(mech(), "ensureRegrowth", new Class[]{Payload[].class}, (Object) colors);
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		int start = h.get(() -> mech().pos);
		int w = h.get(() -> Dungeon.level.width());
		move(h, start+4*w);
		h.world("同刻绿光弹与机枪", () -> {
			arm();
			Buff.detach(mech(), DwarfMech.GunCooldown.class);
			for (int i=1; i<=3; i++) Level.set(start+i*w, Terrain.EMPTY);
			due(start+2*w, PrimedBomb.Payload.REGROWTH);
		});
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.buff(Roots.class) != null && !Dungeon.level.heroFOV[start]),
				"爆炸时立即长草、缠绕，遮住机甲");
		h.check(h.get(() -> !pending(mech()).equals("GUN")), "新长出的草阻止机枪起瞄");
		h.screenshot("grass");

		MechBattle.reenter(h);
		move(h, start+4*w);
		h.world("橙光弹覆盖双方", () -> {
			arm();
			// 隔离首次燃烧伤害触发的开盾净化。
			Buff.prolong(mech(), DwarfMech.ShieldCooldown.class, 10);
			due(start+2*w, PrimedBomb.Payload.FIRE);
		});
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.buff(Burning.class) != null && mech().buff(Burning.class) != null),
				"英雄和机甲在爆炸当刻点燃");
		h.world("灭火", () -> Buff.detach(Dungeon.hero, Burning.class));

		MechBattle.reenter(h);
		move(h, start+4*w);
		h.world("已有远处火场", () -> {
			arm();
			Fire fire = Blob.seed(start-2*w, 8, Fire.class);
			GameScene.add(fire);
			fire.time = mech().time + 1;
			due(start+2*w, PrimedBomb.Payload.FIRE);
		});
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.buff(Burning.class) != null && Blob.volumeAt(start-2*w, Fire.class) == 8),
				"只点燃爆区，远处旧火不提前衰减");
		h.world("灭火", () -> Buff.detach(Dungeon.hero, Burning.class));

		MechBattle.reenter(h);
		move(h, start+5*w);
		h.world("同刻相邻冰弹", () -> {
			arm();
			due(start+2*w, PrimedBomb.Payload.FROST);
			due(start+2*w+1, PrimedBomb.Payload.FROST);
		});
		advance(h, 1);
		h.check(h.get(() -> Dungeon.level.mobs.stream().noneMatch(PrimedBomb.class::isInstance)
				&& Blob.volumeAt(start+2*w-2, Freezing.class)>0 && Blob.volumeAt(start+2*w+3, Freezing.class)>0), "同时到期的两枚冰弹都爆炸");

		MechBattle.reenter(h);
		move(h, start+4*w);
		h.world("准备扫射", () -> {
			arm();
			Buff.detach(mech(), DwarfMech.GunCooldown.class);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("GUN") && marks()>0), "扫射已经预警");
		h.world("绿弹挡枪", () -> {
			for (int i=1; i<=3; i++) Level.set(start+i*w, Terrain.EMPTY);
			PrimedBomb blocker = due(start+w, PrimedBomb.Payload.REGROWTH);
			blocker.HP = 1;
			Reflect.set(blocker, "fuse", 4);
		});
		advance(h, 1);
		h.check(h.get(() -> !Dungeon.level.heroFOV[start] && !pending(mech()).equals("GUN")),
				"扫射击破绿弹后草丛阻止追射");
		MechBattle.reenter(h);
		move(h, start+4*w);
		h.world("重新准备扫射", () -> {
			arm();
			Buff.detach(mech(), DwarfMech.GunCooldown.class);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("GUN") && marks()>0), "开盾前已有预警");
		h.world("受到环境伤害", () -> mech().damage(DamageInfo.of(10, DamageType.BURNING_STATUS, Dungeon.hero, new Burning())));
		h.check(h.get(() -> mech().shielding()>0 && !pending(mech()).equals("GUN")
				&& mech().buff(DwarfMech.GunCooldown.class) != null), "开盾取消扫射并开始冷却");
		h.saveAndReload();
		h.check(h.get(() -> marks()==0 && !pending(mech()).equals("GUN")), "读档不恢复预警");

		MechBattle.reenter(h);
		move(h, start+4*w);
		h.world("准备勾爪", () -> {
			arm();
			Buff.detach(mech(), DwarfMech.HookCooldown.class);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("HOOK")), "已进入勾爪准备");
		h.world("开盾并连续四轮无绿弹", () -> {
			mech().damage(DamageInfo.of(10, DamageType.BURNING_STATUS, Dungeon.hero, new Burning()));
			h.check(pending(mech()).equals("null") && mech().buff(DwarfMech.HookCooldown.class) != null,
					"开盾撤销勾爪，保留已开始的冷却");
			for (int i = 0; i < 4; i++) {
				Payload[] colors = {Payload.FLASH, Payload.FIRE, Payload.FROST};
				roll(colors);
				h.check(colors[0] == Payload.FLASH && colors[1] == Payload.FIRE && colors[2] == Payload.FROST,
						"每批三枚只算一次，前四次不替换");
			}
		});
		h.saveAndReload();
		advance(h, 1);
		h.world("第五轮与自然绿弹", () -> {
			h.check(Dungeon.hero.pos == start+4*w && pending(mech()).equals("null"), "读档后不补拉");
			Payload[] colors = {Payload.FLASH, Payload.FIRE, Payload.FROST};
			roll(colors);
			int green = 0;
			for (Payload color : colors) if (color == Payload.REGROWTH) green++;
			h.check(green == 1 && Reflect.<Integer>get(mech(), "volleysWithoutGreen") == 0,
					"读档第五轮只补一枚并重置");
			for (int i = 0; i < 4; i++) roll(new Payload[]{Payload.FIRE});
			Payload[] natural = {Payload.FROST, Payload.REGROWTH};
			roll(natural);
			h.check(natural[0] == Payload.FROST && natural[1] == Payload.REGROWTH
					&& Reflect.<Integer>get(mech(), "volleysWithoutGreen") == 0, "自然抽中不改其他炉色");
		});
	}
}
