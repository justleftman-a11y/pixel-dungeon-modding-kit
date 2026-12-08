/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.aircombat;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/** 낙법 준비 표시. 실제 착지 여부와 넉백은 Aerial.land()가 결정한다. */
public class AerialRecovery extends Buff {
    { type = buffType.NEUTRAL; }
    @Override public int icon() { return BuffIndicator.ARMOR; }
    @Override public String name() { return "낙법 준비"; }
    @Override public String desc() { return "착지할 때 주변 캐릭터를 최대 2칸 밀어냅니다."; }
}
