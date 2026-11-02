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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class StrongDM100 extends DM100 {

	{
        HUNTING = new Hunting();
	}

    boolean enemyWasInFov = false;
    int enemyLastPos = -1;
    int zapAngle = -1;

    public static final String ENEMY_WAS_IN_FOV = "enemy_was_in_fov";
    public static final String ENEMY_LAST_POS = "enemy_last_pos";
    public static final String ZAP_ANGLE = "zap_angle";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ENEMY_WAS_IN_FOV, enemyWasInFov);
        bundle.put(ENEMY_LAST_POS,   enemyLastPos);
        bundle.put(ZAP_ANGLE,        zapAngle);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        enemyWasInFov = bundle.getBoolean(ENEMY_WAS_IN_FOV);
        enemyLastPos  = bundle.getInt(ENEMY_LAST_POS);
        zapAngle      = bundle.getInt(ZAP_ANGLE);
    }

    @Override
    protected boolean act() {
        if (pos == zapAngle) zapAngle = target = -1;
        boolean result = super.act();
        if (state != HUNTING){
            enemyWasInFov = false;
            enemyLastPos = -1;
        }
        return result;
    }

    public class Hunting extends Mob.Hunting{

        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            // We might access enemy even if it is null because of enemyWasInFov
            if (enemy == null) {
                enemyWasInFov = false;
                enemyLastPos = -1;
                zapAngle = -1;
                return super.act(enemyInFOV, justAlerted);
            }

            if (canAttack(enemy)){
                zapAngle = -1;
                enemyLastPos = enemy.pos;
                enemyWasInFov = true;
                return super.act(enemyInFOV, justAlerted);
            }

            if (enemyInFOV){
                enemyLastPos = enemy.pos;
                enemyWasInFov = true;
                enemySeen = true;
            } else {
                enemySeen = false;
            }

            // If enemy in FOV but can't zap, find an angle
            if (enemyInFOV){
                zapAngle = findZapAngle(enemy.pos);
                if (zapAngle != -1){
                    int oldPos = pos;
                    if (getCloser( zapAngle )){
                        spend( 1 / speed() );
                        return moveSprite( oldPos, pos );
                    }else{
                        return super.act(enemyInFOV, justAlerted);
                    }
                }
            }

            if (zapAngle != -1){
                int oldPos = pos;
                if (getCloser( zapAngle )){
                    spend( 1 / speed() );
                    return moveSprite( oldPos, pos );
                }else{
                    return super.act(enemyInFOV, justAlerted);
                }
            }

            // If enemy left FOV, find an angle to the cell it just moved
            if(enemyWasInFov) {
                enemyWasInFov = false;

                // We check if last and current pos are adjacent to avoid targeting a teleported char
                // FIXME This also affects quick moving chars but i can't find a way to avoid that (A buff with less priority then enemy could work)
                if (Dungeon.level.distance(enemy.pos, enemyLastPos) > 1) {
                    target = -1;
                    enemyLastPos = -1;
                    return super.act(enemyInFOV, justAlerted);
                }else{
                    zapAngle = findZapAngle(enemy.pos);
                    if (zapAngle != -1){
                        int oldPos = pos;
                        if (getCloser( zapAngle )){
                            spend( 1 / speed() );
                            return moveSprite( oldPos,  pos );
                        }else{
                            return super.act(enemyInFOV, justAlerted);
                        }
                    }
                }
            }

            return super.act(enemyInFOV, justAlerted);

        }
    }


    /*

    public class Hunting extends Mob.Hunting{

            @Override
            public boolean act(boolean enemyInFOV, boolean justAlerted) {
                enemySeen = enemyInFOV;

                // If normal DM100 attack behavior is possible, do that.
                if (enemySeen && new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos){
                    return super.act(enemyInFOV, justAlerted);
                }

                // Has enemy but can't zap or attack, try to find an angle to zap

                if (enemyInFOV || enemyWasInFov) {
                    zapTarget = enemy.pos;
                    enemyWasInFov = enemyInFOV;
                }

                if (zapTarget != -1){
                    if (fieldOfView[zapTarget] && Char.findChar(zapTarget) != enemy){
                        zapTarget = -1;
                        return super.act(enemyInFOV, justAlerted);
                    }
                }else{
                    return super.act(enemyInFOV, justAlerted);
                }

                ArrayList<Integer> candidates = new ArrayList<>();

                for (int n : PathFinder.NEIGHBOURS24){
                    int cell = pos + n;
                    if (!Dungeon.level.passable[cell]) continue;
                    if (new Ballistica( cell, zapTarget, Ballistica.MAGIC_BOLT).collisionPos == zapTarget &&
                            Dungeon.level.distance(cell, zapTarget) <= viewDistance &&
                            targetVisibleFrom(cell, zapTarget) &&
                            !Dungeon.level.adjacent(cell, zapTarget)){
                        candidates.add(cell);
                    }
                }

                int bestCell = -1;
                int bestDist = -1;
                int distToTarget = Dungeon.level.distance(pos, zapTarget);

                for (int cell : candidates){
                    int dist = Dungeon.level.distance(cell, zapTarget);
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

                // If everything fails
                return super.act(enemyInFOV, justAlerted);
            }
        }

     */


    public int findZapAngle(int target){
        // We want to find a cell from where this char can zap.
        // It has to be not too close to target and require just a few movement to get there.
        boolean[] passable = Dungeon.findPassable(this, Dungeon.level.passable, fieldOfView, true);

        for (int n : PathFinder.NEIGHBOURS9){
            passable[target + n] = false;
        }

        PathFinder.buildDistanceMap(pos, passable);
        int bestCell = -1;
        int bestDist = Integer.MAX_VALUE;

        for (int cell = 0; cell < fieldOfView.length; cell++){
            if (!Dungeon.level.passable[cell] || Char.findChar(cell) != null) continue;
//!fieldOfView[cell] ||
            Ballistica zap = new Ballistica( cell, target, Ballistica.MAGIC_BOLT);

            if (zap.collisionPos == target && targetVisibleFrom(cell, target)){
                int distToCell = PathFinder.distance[cell];
                if (distToCell < bestDist && !Dungeon.level.adjacent(cell, target)) {
                    bestCell = cell;
                    bestDist = distToCell;
                }
            }
        }

        return bestCell;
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
