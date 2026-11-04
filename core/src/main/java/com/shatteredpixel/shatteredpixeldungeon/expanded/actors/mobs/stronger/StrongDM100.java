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

    public class Hunting extends Mob.Hunting{
        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            if (enemy == null) return super.act(enemyInFOV, justAlerted);

            if (canAttack(enemy)){
                Buff.append(enemy, MovementDetector.class).dm100ID = id();
                return super.act(enemyInFOV, justAlerted);
            }

            enemySeen = enemyInFOV;

            if (target != -1){
                zapAngle = findZapAngle(target);
                if (pos == zapAngle) zapAngle = -1;
                target = -1;
            }

            if (enemyInFOV) {
                Buff.affect(enemy, MovementDetector.class).dm100ID = id();
            }

            if (zapAngle != -1){
                int oldPos = pos;
                if (getCloser( zapAngle )){
                    spend( 1 / speed() );
                    return moveSprite( oldPos, pos );
                }else{
                    zapAngle = -1;
                    return super.act(enemyInFOV, justAlerted);
                }
            }

            return super.act(enemyInFOV, justAlerted);
        }
    }

    public void detect(Char ch) {
        this.target = ch.pos;
    }

    public static class MovementDetector extends Buff {
        // We want to detect enemies movement independently of his speed and avoid detecting teleports
        public int dm100ID = -1;
        private int targetAttachPos = -1;

        @Override
        public boolean attachTo(Char target) {
            targetAttachPos = target.pos;
            spend(target.cooldown());

            if (target instanceof Hero){
                actPriority = HERO_PRIO - 5;
            }else {
                actPriority = MOB_PRIO - 5;
            }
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
        int bestDist = Integer.MAX_VALUE;

        for (int cell = 0; cell < fieldOfView.length; cell++){
            if (!Dungeon.level.passable[cell] || Char.findChar(cell) != null) continue;

            Ballistica zap = new Ballistica( cell, target, Ballistica.MAGIC_BOLT);

            if (zap.collisionPos == target && targetVisibleFrom(this, cell, target)){
                int distToCell = PathFinder.distance[cell];
                if (distToCell < bestDist && !Dungeon.level.adjacent(cell, target)) {
                    bestCell = cell;
                    bestDist = distToCell;
                }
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
