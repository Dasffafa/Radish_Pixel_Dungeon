package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WardenPrototype;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Image;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_PrototypeOwners implements Scenario {

	@Override
	public String describe() {
		return "原型机显示双方归属，激活、查看与读档不改变控制状态";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		int left = Arena.c(7, 10), right = Arena.c(13, 10);
		WardenPrototype ally = h.spawn(new WardenPrototype(100), left);
		WardenPrototype foe = h.spawn(new WardenPrototype(175), right);
		WardenPrototype heavyAlly = h.spawn(new WardenPrototype(175), Arena.c(7, 12));
		WardenPrototype lightFoe = h.spawn(new WardenPrototype(100), Arena.c(13, 12));
		h.world("分属两方的原型机", () -> {
			h.check(ally.info().contains(Messages.get(ally, "desc")), "停机时保留原说明");
			ally.activateByHero();
			foe.activateByWarden();
			heavyAlly.activateByHero();
			lightFoe.activateByWarden();
			heavyAlly.state = heavyAlly.PASSIVE;
			lightFoe.state = lightFoe.PASSIVE;
			ally.HP--;
			lightFoe.HP--;
			ally.state = ally.PASSIVE;
			foe.state = foe.PASSIVE;
		});
		h.frames(90);
		h.screenshot("prototype-owners");
		verify(h, left, right);
		h.examine(left);
		h.frames(6);
		h.screenshot("hero-owner");
		h.closeWindows();
		h.examine(right);
		h.frames(6);
		h.screenshot("warden-owner");
		h.closeWindows();
		h.saveAndReload();
		h.frames(10);
		h.screenshot("after-load");
		verify(h, left, right);
	}

	private void verify(H h, int left, int right) {
		h.world("检查显示和归属", () -> {
			WardenPrototype ally = (WardenPrototype) Actor.findChar(left);
			WardenPrototype foe = (WardenPrototype) Actor.findChar(right);
			h.check(ally.isHeroAlly() && ally.info().contains(Messages.get(ally, "desc_hero"))
					&& ally.buff(Corruption.class) == null, "友方说明正确，不靠沉沦改变行为");
			h.check(foe.isWardenAlly() && foe.info().contains(Messages.get(foe, "desc_warden")), "敌方说明正确");
			h.check(Reflect.hasField(ally.sprite.getClass(), "ownerIcon")
					&& Reflect.get(ally.sprite, "ownerIcon") != null && Reflect.get(foe.sprite, "ownerIcon") != null,
					"两种机体都在地图上显示标记");
			for (int cell : new int[]{left, right, Arena.c(7, 12), Arena.c(13, 12)}) {
				WardenPrototype machine = (WardenPrototype) Actor.findChar(cell);
				Image icon = (Image) Reflect.get(machine.sprite, "ownerIcon");
				h.check(icon != null && icon.y + icon.height() < machine.sprite.y - 2,
						"归属图标避开血条 " + machine.model + "/" + machine.isHeroAlly());
			}
		});
	}
}
