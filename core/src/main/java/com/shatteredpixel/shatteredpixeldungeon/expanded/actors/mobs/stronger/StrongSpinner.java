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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.expanded.sprites.StrongSpinnerSprite;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

public class StrongSpinner extends Spinner {

	{
		spriteClass = StrongSpinnerSprite.class;
		HUNTING = new StrongSpinner.Hunting();
	}

    protected int leapCooldown = 0;
    protected int leapTarget = -1;
    protected int leapStart = -1;

    private static final String LEAP_COOLDOWN = "leap_cooldown";
    private static final String LEAP_TARGET   = "leap_target";
    private static final String LEAP_START   = "leap_start";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(LEAP_COOLDOWN, leapCooldown);
        bundle.put(LEAP_TARGET, leapTarget);
        bundle.put(LEAP_START, leapStart);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        leapCooldown = bundle.getInt(LEAP_COOLDOWN);
        leapTarget = bundle.getInt(LEAP_TARGET);
        leapStart = bundle.getInt(LEAP_START);
    }

    @Override
    protected boolean act() {
        if (state == HUNTING || state == FLEEING){
            leapCooldown--;
        }else {
            leapTarget = -1;
        }

        return super.act();
    }

    private int calcLeapPos(int target){
        Ballistica traj = new Ballistica(pos, target, Ballistica.STOP_TARGET);
        if (traj.collisionPos != target || traj.path.size() <= 2) return -1;

        int leapPos = traj.path.get(traj.dist - 1);
        if ( canOccupyCell(leapPos) ){
            return leapPos;
        }else{
            return -1;
        }
    }

    private boolean canOccupyCell(int cell){
        return Dungeon.level.passable[cell] && Char.findChar(cell) == null && (!hasProp(this, Property.LARGE) || Dungeon.level.openSpace[cell]);
    }

    private void occupyCell(int cell){
        if (Dungeon.level.map[pos] == Terrain.OPEN_DOOR) { Door.leave( pos ); }
        pos = cell;
        Dungeon.level.occupyCell(this);
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    private class Hunting extends Spinner.Hunting {
        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            // Always prioritize web throwing
            if (enemyInFOV && webCoolDown > 0 && !isCharmedBy(enemy)){

                if (leapTarget == -1 && leapCooldown <= 0 && Dungeon.level.distance(pos, enemy.pos) == 3){
                    leapTarget = calcLeapPos(enemy.pos);
                    if (leapTarget != -1){
                        leapStart = pos;
                        leapCooldown = 10;
                        spend(TICK);

                        if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[leapTarget]){
                            GLog.w(Messages.get(StrongSpinner.this, "leap"));
                            GameScene.targetedCell(leapTarget, TICK);
                            ((StrongSpinnerSprite)sprite).leapPrep( leapTarget );
                            Dungeon.hero.interrupt();
                        }

                        return true;
                    }
                }

                if (leapTarget != -1){

                    // We want the player to be able to interrupt the leap by pushing the spinner
                    if (rooted || leapStart != pos){
                        leapTarget = -1;
                        leapStart = -1;
                        return super.act(enemyInFOV, justAlerted);
                    }

                    // If a Char is present in leap target find an adjacent free space to move after.
                    Char leapTargetChar = Char.findChar(leapTarget);
                    int validNeighbour = -1;

                    if (leapTargetChar != null) {
                        // Leap does not cost time, but, if a Char is present in leap target, we attack it immediately after, so spend an action here.
                        spend(TICK);

                        for (int n : PathFinder.NEIGHBOURS8) {
                            int nPos = leapTarget + n;
                            if (canOccupyCell(nPos)){
                                validNeighbour = nPos;
                                break;
                            }
                        }

                        // Can't leap.
                        if (validNeighbour == -1){
                            leapTarget = -1;
                            leapStart = -1;
                            return super.act(enemyInFOV, justAlerted);
                        }
                    }

                    final int cellToOccupy = leapTargetChar != null ? validNeighbour : leapTarget;
                    if (enemy == Dungeon.hero &&
                            (Dungeon.level.heroFOV[leapTarget] ||
                            Dungeon.level.heroFOV[validNeighbour] ||
                            Dungeon.level.heroFOV[pos])){
                        Dungeon.hero.interrupt();
                    }

                    if (sprite.visible || Dungeon.hero.fieldOfView[leapTarget]){
                        Sample.INSTANCE.play(Assets.Sounds.MISS);
                        sprite.jump(pos, leapTarget, 5, 0.3f, new Callback() {
                            @Override
                            public void call() {
                                if ( leapTargetChar != null ) {
                                    attack(leapTargetChar, 1, 0, 1);
                                    Actor.add(new Pushing(StrongSpinner.this, leapTarget, cellToOccupy));
                                }
                                occupyCell(cellToOccupy);
                                leapTarget = -1;
                                leapStart = -1;
                                next();
                            }
                        });
                        return false;

                    } else {
                        if ( leapTargetChar != null ) {
                            attack(leapTargetChar, 1, 0, 1);
                        }
                        occupyCell(cellToOccupy);
                        leapTarget = -1;
                        leapStart = -1;
                        return true;
                    }

                }
            }
            leapTarget = -1;
            return super.act(enemyInFOV, justAlerted);
        }
    }

}
