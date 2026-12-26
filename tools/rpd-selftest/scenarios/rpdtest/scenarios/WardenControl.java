package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warden;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WardenPrototype;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorruption;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class WardenControl implements Scenario {

	@Override
	public String describe() {
		return "典狱长唤醒耗时、原型机被腐化或沉沦后的归属与读档";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Warden boss = h.spawn(new Warden(), Arena.c(14, 10));
		h.world("尚差一点触发加速", () -> boss.damage(DamageInfo.of(59, DamageType.TRUE, Dungeon.hero)));
		h.require(h.get(() -> boss.HP == 141), "典狱长已损失59点生命");
		wake(h, 100, 2);
		wake(h, 175, 4);
		h.world("达到加速阈值", () -> boss.damage(DamageInfo.of(1, DamageType.TRUE, Dungeon.hero)));
		h.require(h.get(() -> boss.HP == 140), "典狱长已损失60点生命");
		wake(h, 175, 3);
		wake(h, 100, 1);
		Warden warden = pending(h, boss);

		WardenPrototype light = h.spawn(new WardenPrototype(100), Arena.c(12, 10));
		WardenPrototype heavy = h.spawn(new WardenPrototype(175), Arena.c(10, 12));
		h.world("预先启动两台敌机", () -> {
			light.activateByWarden();
			heavy.activateByWarden();
			light.HP = 2;
			heavy.state = heavy.PASSIVE;
		});
		h.frames(15);
		owner(h, light, false, "施法前");
		owner(h, heavy, false, "施法前");
		h.screenshot("warden-machines");
		h.zap(h.give(new WandOfCorruption()), h.get(() -> light.pos));
		ScrollOfSirensSong song = h.give(new ScrollOfSirensSong());
		h.use(song, ScrollOfSirensSong.AC_READ);
		h.selectCell(h.get(() -> heavy.pos));
		h.frames(30);
		h.require(h.get(() -> light.buff(Corruption.class) != null
				&& heavy.buff(ScrollOfSirensSong.Enthralled.class) != null), "腐化与沉沦均生效");
		owner(h, light, true, "腐化");
		owner(h, heavy, true, "塞壬之歌");
		h.check(h.get(() -> warden.activatedAllies() == 0), "夺取后典狱长不再计入友军");
		h.screenshot("hero-machines");

		WardenPrototype confused = h.spawn(new WardenPrototype(100), Arena.c(8, 10));
		h.world("临时狂乱不改归属", () -> {
			Buff.affect(confused, ScrollOfSirensSong.Enthralled.class);
			h.check(confused.isInactive(), "停机时不会因塞壬之歌自行启动");
			confused.activateByWarden();
			h.check(confused.buffs(AllyBuff.class).isEmpty(), "正式启动清理停机时残留的控制状态");
			Buff.affect(confused, Amok.class, 2f);
			confused.HP = confused.HT = 300;
		});
		int[] ids = h.get(() -> new int[]{warden.id(), light.id(), heavy.id(), confused.id()});
		h.saveAndReload();
		h.frames(20);
		Warden loaded = h.get(() -> (Warden)Actor.findById(ids[0]));
		WardenPrototype first = h.get(() -> (WardenPrototype)Actor.findById(ids[1]));
		WardenPrototype second = h.get(() -> (WardenPrototype)Actor.findById(ids[2]));
		WardenPrototype third = h.get(() -> (WardenPrototype)Actor.findById(ids[3]));
		h.require(loaded != null && first != null && second != null && third != null, "读回原来四个角色");
		owner(h, first, true, "腐化读档");
		owner(h, second, true, "塞壬之歌读档");
		owner(h, third, false, "狂乱读档");
		h.check(h.get(() -> loaded.activatedAllies() == 1 && third.buff(Amok.class) != null),
				"狂乱期间仍只有一台机体属于典狱长");
		h.screenshot("control-reload");
		h.rest(3);
		h.check(h.get(() -> third.buff(Amok.class) == null && third.alignment == Char.Alignment.ENEMY
				&& loaded.activatedAllies() == 1), "狂乱结束后仍为敌机");
		h.check(h.get(() -> !first.isTargeting(Dungeon.hero) && !second.isTargeting(Dungeon.hero)),
				"转为友军的机体不会攻击英雄");
	}

	private void wake(H h, int model, int turns) {
		WardenPrototype machine = h.spawn(new WardenPrototype(model), Arena.c(13, 10));
		if (turns > 1) h.rest(turns - 1);
		h.check(h.get(machine::isInactive), "DM-" + model + " 在第" + turns + "回合前仍停机");
		h.rest(1);
		h.check(h.get(machine::isWardenAlly), "DM-" + model + " 恰好第" + turns + "回合启动");
		remove(h, machine);
	}

	private Warden pending(H h, Warden boss) {
		int cell = Arena.c(13, 10);
		WardenPrototype idle = h.spawn(new WardenPrototype(100), cell);
		h.world("还原旧档已扣完回合但尚未启动的轻型机", () -> {
			Reflect.set(boss, "activating", idle);
			Reflect.set(boss, "activatingTurnsLeft", 0);
			Buff.affect(boss, Paralysis.class, 3f);
		});
		h.saveAndReload();
		Warden loaded = h.get(() -> (Warden)Actor.findChar(Arena.c(14, 10)));
		WardenPrototype machine = h.get(() -> (WardenPrototype)Actor.findChar(cell));
		h.rest(1);
		h.check(h.get(() -> loaded.paralysed > 0 && machine.isInactive()), "读档后麻痹仍会阻止启动");
		h.world("解除麻痹", () -> Buff.detach(loaded, Paralysis.class));
		h.rest(1);
		h.check(h.get(() -> machine.isWardenAlly() && loaded.activatedAllies() == 1),
				"旧档剩余零回合的机体在恢复行动后正常启动");
		remove(h, machine);
		return loaded;
	}

	private void remove(H h, WardenPrototype machine) {
		h.world("清出下一个唤醒位置", () -> {
			machine.destroy();
			machine.sprite.killAndErase();
		});
	}

	private void owner(H h, WardenPrototype machine, boolean hero, String tag) {
		h.check(h.get(() -> machine.isHeroAlly() == hero && machine.isWardenAlly() != hero
				&& machine.alignment == (hero ? Char.Alignment.ALLY : Char.Alignment.ENEMY)
				&& machine.info().contains(Messages.get(machine, hero ? "desc_hero" : "desc_warden"))),
				tag + " 阵营和说明一致");
		h.check(h.get(() -> {
			Image icon = Reflect.get(machine.sprite, "ownerIcon");
			Image expected = Icons.get(hero ? Icons.COMPASS : Icons.SKULL);
			boolean matches = icon != null && icon.frame().top == expected.frame().top;
			expected.destroy();
			return matches;
		}), tag + " 头顶标识与阵营一致");
	}
}
