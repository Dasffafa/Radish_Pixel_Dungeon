package com.shatteredpixel.shatteredpixeldungeon.events;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** 主动消耗物品成功后发布。读卷轴和进食继续使用已有的专属事件。 */
public class ItemUseEvent extends GameEvent {

	public static void consumed(Char user, Item item) {
		if (user != null && item != null) EventManager.emit(new ItemUseEvent(user, item));
	}

	private final Char user;
	private final Item item;
	private final Char target;

	public ItemUseEvent(@NotNull Char user, @NotNull Item item) {
		this(user, item, null);
	}

	public ItemUseEvent(@NotNull Char user, @NotNull Item item, @Nullable Char target) {
		this.user = user;
		this.item = item;
		this.target = target;
	}

	public @NotNull Char getUser() { return user; }

	public @NotNull Item getItem() { return item; }

	public @Nullable Char getTarget() { return target; }
}
