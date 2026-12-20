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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Shadows;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EyeOfNewt;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class StrongDM100 extends DM100 {

	{
        HUNTING = new Hunting();
	}

    int zapAngle = -1;

    public static final String ZAP_ANGLE = "zap_angle";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ZAP_ANGLE, zapAngle);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        zapAngle = bundle.getInt(ZAP_ANGLE);
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    public class Hunting extends Mob.Hunting{
        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            if (enemy == null) {
                return super.act(enemyInFOV, justAlerted);
            }

            enemySeen = enemyInFOV;

            if (enemyInFOV && !isCharmedBy( enemy ) && canAttack( enemy )) {
                Buff.append(enemy, MovementDetector.class).dm100ID = id();
                recentlyAttackedBy.clear();
                target = enemy.pos;
                return doAttack(enemy);
            }

            if (enemyInFOV) {
                Buff.affect(enemy, MovementDetector.class).dm100ID = id();
                target = enemy.pos;
            }

            // If we have a target and can't attack it, we try to create a zapAngle.
            // A zapAngle is a position from where we can see and zap our target.
            if (target != -1){
                 zapAngle = findZapAngle(target);
            }

            if (zapAngle != -1){
                int oldPos = pos;
                if (getCloserToAngle(zapAngle)){
                    if (!enemyInFOV && pos == zapAngle) { target = -1; }
                    spend( 1 / speed() );
                    return moveSprite( oldPos, pos );
                }else{
                    return super.act(enemyInFOV, justAlerted);
                }
            }
            return super.act(enemyInFOV, justAlerted);
        }
    }

    // We use getCloserToAngle() to avoid Mob.getCloser() to override path
    // Our path has custom rules, and we do not want a shorter path, with different criteria, to overwrite it.
    protected boolean getCloserToAngle(int anglePos){
        if (rooted || anglePos == pos || !Dungeon.level.insideMap(anglePos)) {
            return false;
        }

        int step = -1;

        if (Dungeon.level.adjacent( pos, anglePos )) {

            path = null;

            if (cellIsPathable(anglePos)) {
                step = anglePos;
            }

        } else {

            boolean newPath = false;

            //scrap the current path if it's empty, no longer connects to the current location
            if (path == null || path.isEmpty() || !Dungeon.level.adjacent(pos, path.getFirst()) || path.getLast() != anglePos){
                newPath = true;
            }

            //checks if the next cell along the current path can be stepped into
            if (!newPath && !cellIsPathable( path.getFirst() )) {
                newPath = true;
            }

            //generate a new path
            if (newPath) {
                boolean[] passable = Dungeon.findPassable(this, Dungeon.level.passable, fieldOfView, true);

                // We cant zap a target if we are adjacent to it
                for (int n : PathFinder.NEIGHBOURS8){
                    passable[this.target + n] = false;
                }

                // We can zap from our own position
                passable[pos] = true;

                path = PathFinder.find(pos, anglePos, passable);
            }

            if (path != null && !path.isEmpty()) {
                step = path.removeFirst();
            } else {
                return false;
            }
        }
        if (step != -1) {
            move( step );
            return true;
        } else {
            return false;
        }
    }

    // Why is this func private and not protected?! Evaaaaan!
    protected boolean cellIsPathable( int cell ){
        if (!Dungeon.level.passable[cell]){
            if (flying || buff(Amok.class) != null){
                if (!Dungeon.level.avoid[cell]){
                    return false;
                }
            } else {
                return false;
            }
        }
        if (Char.hasProp(this, Char.Property.LARGE) && !Dungeon.level.openSpace[cell]){
            return false;
        }
        if (Actor.findChar(cell) != null){
            return false;
        }

        return true;
    }

    public void detect(Char ch) {
        this.target = ch.pos;
    }

    // Acts just after the character it is attached. Used to warn the DM100 about where the enemy has moved.
    // We do not use TargetActTriggerBuff because it triggers before the char act, we need it to trigger after.
    public static class MovementDetector extends Buff {

        {
            actPriority = HERO_PRIO - 1;
        }

        public int dm100ID = -1;
        private int targetAttachPos = -1;

        @Override
        public boolean attachTo(Char target) {
            targetAttachPos = target.pos;
            spend(target.cooldown());
            return super.attachTo(target);
        }

        @Override
        public boolean act() {
            Actor ac = findById(dm100ID);
            if ( !(ac instanceof StrongDM100) || !((StrongDM100) ac).isAlive() ) {
                detach();
                return true;
            }

            StrongDM100 dm = (StrongDM100) ac;

            // If it is not adjacent the char has been teleported. Do not detect.
            if (Dungeon.level.adjacent(targetAttachPos, target.pos)){
                dm.detect(target);
            }

            detach();
            return true;
        }

        public static final String DM100_ID = "dm100_id";
        public static final String TARGET_ATTACH_POS = "target_attach_pos";

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            dm100ID = bundle.getInt(DM100_ID);
            targetAttachPos = bundle.getInt(TARGET_ATTACH_POS);
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(DM100_ID, dm100ID);
            bundle.put(TARGET_ATTACH_POS, targetAttachPos);
        }
    }

    public int findZapAngle(int target){
        // We want to find a cell from where this char can zap.
        // It has to be not too close to target and require just a few movement to get there.
        boolean[] passable = Dungeon.findPassable(this, Dungeon.level.passable, fieldOfView, true);

        for (int n : PathFinder.NEIGHBOURS8){
            passable[target + n] = false;
        }
        passable[pos] = true;

        PathFinder.buildDistanceMap(pos, passable);

        int bestCell = -1;
        int bestDistToCell = Integer.MAX_VALUE;  // As close as possible
        int bestDistToTarg = 0; // As far as possible

        for (int cell = 0; cell < Dungeon.level.length(); cell++){
            if ( !Dungeon.level.passable[cell] || Char.findChar(cell) != null ) continue; // Passable
            if ( Dungeon.level.adjacent(cell, target) ) continue;                         // Not adjacent to target

            /*
            * Custom logic is necessary for many reasons
            * 1: Target is not actually enemies pos, it is the pos this char thinks the enemy is, so we stop the projectile at target assuming it hit a char.
            * 2: We don't want this char to stop the projectile, bruh...
            * 3: If a char in trajectory has same alignment or neutral (Mimics), stop projectile. (it's your allay, should not be a problem for you)
            * 4: If a char in trajectory has different alignment, stop projectile only if it is visible. (Two steps ahead, hero...)
            * 5: If this is above a door and the trajectory goes above it, stop it because the door will be closed after moving (Prevents infinite loops)
            * I am 99.99% sure this will create more problems so there will be more rules added here soon.
            */
            boolean collidedTarget = false;
            Ballistica trajectory = new Ballistica( cell, target, Ballistica.STOP_TARGET );
            for (int c : trajectory.subPath(0, trajectory.dist)){
                if ( Dungeon.level.solid[c] ) break;

                if (c == target) {
                    // Can hit target, does not matter if there is a char or not there
                    collidedTarget = true;
                    break;
                }

                if (pos == c && Dungeon.level.map[pos] == Terrain.OPEN_DOOR){
                    break;
                }

                Char ch = Char.findChar(c);
                if ( ch == null ) continue;
                if ( ch == this ) continue; // Bro... this bug took hours to catch, and it is stupid as hell...
                if ( ch.alignment == this.alignment || ch.alignment == Alignment.NEUTRAL ) break;
                if ( fieldOfView[ch.pos] ) break;
            }

            if ( !collidedTarget ) continue;                           // This char "thinks" he can zap target from cell
            if ( !targetVisibleFrom(this, cell, target) ) continue; // Target will be visible from cell

            int distToCell = PathFinder.distance[cell];
            int distToTarg = Dungeon.level.distance(cell, target);
            if (distToCell <= bestDistToCell && distToTarg > bestDistToTarg) {
                bestCell       = cell;
                bestDistToTarg = distToTarg;
                bestDistToCell = distToCell;
            }

        }

        return bestCell;
    }

    private static boolean[] modifiableBlocking;

    public static boolean targetVisibleFrom(Char c,  int cell, int target){
        // Checks whether the target is visible from a different position

        int width = Dungeon.level.width();
        int cx = cell % width;
        int cy = cell / width;
        boolean[] fieldOfView = new boolean[Dungeon.level.length()];
        boolean[] blocking = null;
        float viewDist = 0;

        boolean sighted = c.buff( Blindness.class ) == null && c.buff( Shadows.class ) == null && c.isAlive();

        if (sighted) {
            if (modifiableBlocking == null || modifiableBlocking.length != Dungeon.level.losBlocking.length) {
                modifiableBlocking = new boolean[Dungeon.level.losBlocking.length];
            }

            //grass is see-through by some specific entities, but not during the fungi quest
            if (!(Dungeon.level instanceof MiningLevel) || Blacksmith.Quest.Type() != Blacksmith.Quest.FUNGI) {
                if ((c instanceof Hero && ((Hero) c).subClass == HeroSubClass.WARDEN) ||
                        c instanceof YogFist.SoiledFist ||
                        c instanceof GnollGeomancer ||
                        c instanceof StrongSnake) {

                    System.arraycopy(Dungeon.level.losBlocking, 0, modifiableBlocking, 0, modifiableBlocking.length);
                    blocking = modifiableBlocking;

                    for (int i = 0; i < blocking.length; i++) {
                        if (blocking[i] && (Dungeon.level.map[i] == Terrain.HIGH_GRASS || Dungeon.level.map[i] == Terrain.FURROWED_GRASS)) {
                            blocking[i] = false;
                        }
                    }
                }
            }

            //allies and specific enemies can see through shrouding fog
            if ((c.alignment != Char.Alignment.ALLY && !(c instanceof GnollGeomancer))
                    && Dungeon.level.blobs.containsKey(SmokeScreen.class)
                    && Dungeon.level.blobs.get(SmokeScreen.class).volume > 0) {
                if (blocking == null) {
                    System.arraycopy(Dungeon.level.losBlocking, 0, modifiableBlocking, 0, modifiableBlocking.length);
                    blocking = modifiableBlocking;
                }
                Blob s = Dungeon.level.blobs.get(SmokeScreen.class);
                for (int i = 0; i < blocking.length; i++) {
                    if (!blocking[i] && s.cur[i] > 0) {
                        blocking[i] = true;
                    }
                }
            }

            if (blocking == null) {
                blocking = Dungeon.level.losBlocking;
            }

            viewDist = c.viewDistance;
            if (c instanceof Hero) {
                viewDist *= 1f + 0.25f * ((Hero) c).pointsInTalent(Talent.FARSIGHT);
                viewDist *= EyeOfNewt.visionRangeMultiplier();
            }
        }

        ShadowCaster.castShadow( cx, cy, width, fieldOfView, blocking, Math.round(viewDist) );
        return fieldOfView[target];
    }

}
