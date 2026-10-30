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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class StrongDM100 extends DM100 {

	{
        HUNTING = new Hunting();
	}

    public class Hunting extends Mob.Hunting{

        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            enemySeen = enemyInFOV;

            if (enemySeen && new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos != enemy.pos){
                ArrayList<Integer> candidates = new ArrayList<>();

                for (int n : PathFinder.NEIGHBOURS24){
                    int cell = pos + n;
                    if (!Dungeon.level.passable[cell]) continue;
                    if (new Ballistica( cell, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos &&
                            Dungeon.level.distance(cell, enemy.pos) <= viewDistance &&
                            targetVisibleFrom(cell, enemy.pos)){
                        candidates.add(cell);
                    }
                }

                int bestCell = -1;
                int bestDist = -1;
                int distToTarget = distance(enemy);

                for (int cell : candidates){
                    int dist = Dungeon.level.distance(cell, enemy.pos);
                    // Try not maintain the same distance
                    if (dist == distToTarget){
                        // If two cells are perfect, choose one randomly
                        if (bestDist == distToTarget){
                            // If same distance it is perfect
                            if (Random.Int(2) == 0) continue;
                            bestCell = cell;
                        }else {
                            bestCell = cell;
                            bestDist = dist;
                        }
                    } else if (dist > distToTarget) {
                        // Only if can't maintain same distance, get far
                        bestCell = cell;
                        bestDist = dist;
                    }
                }

                if (bestCell != -1){
                    int oldPos = pos;
                    if (getCloser(bestCell)) {
                        spend(1 / speed());
                        return moveSprite(oldPos, pos);
                    }
                }

            }

            return super.act(enemyInFOV, justAlerted);
        }
    }

    public boolean targetVisibleFrom(int cell, int target){
        // Checks whether the target will be visible from a different position
        // We use the same character to ensure that buffs to other attributes do not alter the result
        int lastPos = this.pos;
        boolean[] lastFieldOfView = this.fieldOfView;

        this.pos = cell;
        Dungeon.level.updateFieldOfView(this, fieldOfView);
        boolean targetVisible = fieldOfView[target];

        this.pos = lastPos;
        this.fieldOfView = lastFieldOfView;
        return targetVisible;
    }

}
