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
            if ( enemy.pos == b.path.get(1) ) Buff.append(enemy, SpikeTrigger.class).setup();
        }

        return result;
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    // Talented Scorpio can generate spikes above a char when attacked, this buff is used to trigger the spike hit after 1 turn.
    public static class SpikeTrigger extends Buff{

        {
            actPriority = MOB_PRIO - 1;
        }

        private int attachPos = -1;

        public void setup(){
            attachPos = target.pos;
            // FIXME This dose not work pretty well with fast chars.
            //  The reason why it is done in this way is because we want to add the buff from the Scorpio defenseProc(),
            //  which is problematic because the attacker doesn't spends action until defense Proc does not return.
            //  This will be fixed when a trigger/timer buff class is added in the next updated.
            spend(target.cooldown() + TICK);
        }

        @Override
        public boolean act() {
            if (target.pos == attachPos && Blob.volumeAt(attachPos, PoisonousSpikes.class) > 0){
                PoisonousSpikes.affectChar(target);
                Dungeon.level.blobs.get(PoisonousSpikes.class).clear(attachPos);
            }
            detach();
            return true;
        }

        private static final String ATTACH_POS = "attach_pos";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(ATTACH_POS, attachPos);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            attachPos = bundle.getInt(ATTACH_POS);
        }
    }

}
