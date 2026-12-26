package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb.Payload;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BombColors implements Scenario {
	public String describe() { return "四种炉眼随引信缩减，读档后文字、贴图和爆炸种类相符"; }

	private static final int[] CELLS = {Arena.c(7,7), Arena.c(13,7), Arena.c(7,13), Arena.c(13,13)};
	private static final int[] OFFSETS = {0,16,28,40};

	private PrimedBomb at(int i) {
		return (PrimedBomb) Actor.findChar(CELLS[i]);
	}

	private void verify(H h, int fuse) {
		for (Payload payload : Payload.values()) {
			int i = payload.ordinal();
			PrimedBomb b = at(i);
			h.require(b != null && b.payload() == payload && b.remaining() == fuse, payload + " 引信 " + fuse + " 实际 " + (b == null ? "无" : b.payload() + " " + b.remaining()));
			String color = Messages.get(b, "glow_" + payload.name());
			h.check(!color.contains(Messages.NO_TEXT_FOUND) && b.description().endsWith(
					color + "\n" + Messages.get(b, "fuse", fuse)), "颜色在倒计时上一行 " + color);
			MovieClip.Animation pose = Reflect.get(b.sprite, "curAnim");
			TextureFilm film = Reflect.get(b.sprite, "film");
			int start = OFFSETS[i] + 4 - fuse;
			CharSprite icon = b.sprite();
			MovieClip.Animation iconPose = Reflect.get(icon, "curAnim");
			TextureFilm iconFilm = Reflect.get(icon, "film");
			h.check(iconPose.frames[0] == iconFilm.get(start) && b.sprite != icon, "详情头像同步 " + payload);
			icon.destroy();
			h.check(pose.frames.length == 4 && pose.frames[0] == film.get(start)
					&& pose.frames[1] == film.get(start+4) && pose.frames[2] == film.get(start+8)
					&& pose.frames[3] == film.get(start+4), "三帧炉眼和回程 " + payload);
		}
	}

	public void run(H h) {
		Arena.start(h);
		h.world("不为图鉴或未入场的对象预选弹种", () -> {
			PrimedBomb test = new PrimedBomb();
			Bundle old = new Bundle();
			test.storeInBundle(old);
			old.remove("bomb_payload");
			PrimedBomb legacy = new PrimedBomb();
			legacy.restoreFromBundle(old);
			h.check(legacy.payload() == null && !legacy.description().contains(Messages.NO_TEXT_FOUND), "旧档缺字段");
			legacy.pos = Arena.c(8,10);
			GameScene.add(legacy, 1);
			h.check(legacy.payload() != null, "首次入场补抽");
			legacy.banish();
			for (Payload type : Payload.values()) {
				PrimedBomb b = new PrimedBomb();
				Reflect.set(b, "payload", type);
				b.pos = CELLS[type.ordinal()];
				GameScene.add(b, 1);
			}
			verify(h, 4);
		});
		RegionBossSupport.advance(h, 1);
		h.world("投放当回合不扣引信", () -> verify(h, 4));
		h.screenshot("four");
		for (int fuse : new int[]{3,2,1}) {
			RegionBossSupport.advance(h, 1);
			h.world("逐回合亮灯", () -> verify(h, fuse));
			if (fuse == 3) {
				h.saveAndReload();
				h.world("读档后不变色", () -> verify(h, fuse));
				h.world("查看炸弹", () -> GameScene.show(new WndInfoMob(at(1))));
				h.frames(6);
				h.screenshot("frost");
				h.closeWindows();
			}
		}
		h.screenshot("one");
		h.world("提前引爆", () -> {
			at(0).detonate();
			at(1).detonate();
			at(2).detonate();
			at(3).detonate();
			h.check(Blob.volumeAt(CELLS[0], Fire.class)>0, "橙光点火");
			h.check(Blob.volumeAt(CELLS[1], Freezing.class)>0, "蓝光冻结");
			h.check(Dungeon.hero.buff(Blindness.class)!=null, "白光致盲");
			h.check(Blob.volumeAt(CELLS[3], Regrowth.class)>0, "绿光再生");
		});
	}
}
