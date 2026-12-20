/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.expanded.actors.mobs.stronger;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TargetActTriggerBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.expanded.actors.blobs.PoisonousSpikes;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;

public class StrongScorpio extends Scorpio {

    protected void applyWebToCell(int cell){
        GameScene.add(PoisonousSpikes.seed(cell, 4, PoisonousSpikes.class));
    }

    @Override
    protected boolean getFurther(int target) {
        applyWebToCell(pos);
        return super.getFurther(target);
    }

    @Override
    public int defenseProc(Char enemy, int damage) {
        int result = super.defenseProc(enemy, damage);

        Ballistica b = new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE);
        if (b.path != null && b.path.size() > 1 && !Dungeon.level.solid[b.path.get(1)]){
            applyWebToCell(b.path.get(1));
            if ( enemy.pos == b.path.get(1) ) Buff.append(enemy, SpikeTrigger.class);
        }

        return result;
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    public static class SpikeTrigger extends TargetActTriggerBuff {

        private int attachPos = -1;
        private boolean defProcTrigger = true;

        @Override
        public boolean attachTo(Char target) {
            attachPos = target.pos;
            return super.attachTo(target);
        }

        @Override
        public void onTargetAct() {
            // Ignore the first activation because this buff is affected to an attacker inside a mob defenseProc
            // Without this it will instantly trigger after the defenseProc return
            if (defProcTrigger) {
                defProcTrigger = false;
                return;
            }
            super.onTargetAct();

            if (target.pos == attachPos && Blob.volumeAt(attachPos, PoisonousSpikes.class) > 0) {
                PoisonousSpikes.affectChar(target);
                Dungeon.level.blobs.get(PoisonousSpikes.class).clear(attachPos);
            }
        }

        private static final String ATTACH_POS = "attach_pos";
        private static final String DEF_PROC_TRIGGER = "def_proc_trigger";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(ATTACH_POS, attachPos);
            bundle.put(DEF_PROC_TRIGGER, defProcTrigger);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            attachPos = bundle.getInt(ATTACH_POS);
            defProcTrigger = bundle.getBoolean(DEF_PROC_TRIGGER);
        }
    }

}
