package com.shatteredpixel.shatteredpixeldungeon.expanded.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SwarmPoison extends Buff implements Hero.Doom{

    private int left = 0;

    {
        announced = true;
        type = buffType.NEGATIVE;
    }

    @Override
    public boolean act() {
        int stage = stage();

        // Starting from fever immune system stops working
        if (stage <= STAGE_2) { left -= 1; }
        if (target == Dungeon.hero && Dungeon.hero.resting && stage != STAGE_4) { left -= 1; }

        if (left <= 0) {
            detach();
            return true;
        }

        // Death sentence in stage 4, antidote obligatory
        if (stage == STAGE_4){
            target.damage(5,this);
        }

        // STAGE_3 acts as a FlavourBuff, see this.speedFactor() and Char.spend()

        // STAGE_2 Random chance to get Vertigo, gets more common in every stage
        if (stage >= STAGE_2){
            int vertigoChance;
            if      (stage == STAGE_2) { vertigoChance = 25; }
            else if (stage == STAGE_3) { vertigoChance = 15; }
            else         /* STAGE_4 */ { vertigoChance = 5;  }

            if (target.isAlive() && Random.Int(vertigoChance) == 0){
                Buff.prolong(target, Vertigo.class, stage);
                if (target == Dungeon.hero) { Dungeon.hero.interrupt(); }
            }
        }

        // STAGE_1 dose nothing

        spend( TICK );
        return true;
    }

    public void processFood(Food food){
        // Stage 4 can only be survived with an antidote
        if (stage() != STAGE_4){
            extend( -(int) (food.energy / 3) );
        }
    }

    public float speedFactor(){
        int stage = stage();
        if (stage == STAGE_3){
            return 0.67f;
        } else if (stage == STAGE_4) {
            return 0.5f;
        }
        return 1f;
    }

    public void extend(int amount) {
        int lastStage = stage();
        left = Math.max(0,left + amount);

        if (stage() > lastStage){
            if (target.isAlive() && target.sprite != null && target.sprite.visible){
                target.sprite.showStatus(CharSprite.WARNING, Messages.titleCase(name()));
            }
        }
        
        if (left == 0) {detach();}
    }

    public static final int STAGE_1 = 1; // Itch
    public static final int STAGE_2 = 2; // Irritation
    public static final int STAGE_3 = 3; // Fever
    public static final int STAGE_4 = 4; // Delirium

    public static final int ITCH = 0;
    public static final int IRRITATION = 150;
    public static final int FEVER = 300;
    public static final int DELIRIUM = 500;

    public int stage() {
        if (left >= DELIRIUM){return STAGE_4;}
        if (left >= FEVER){return STAGE_3;}
        if (left >= IRRITATION){return STAGE_2;}
        return STAGE_1;
    }

    @Override
    public int icon() {
        switch (stage()){
            case STAGE_4: return BuffIndicator.SWARM_POISON_4;
            case STAGE_3: return BuffIndicator.SWARM_POISON_3;
            case STAGE_2: return BuffIndicator.SWARM_POISON_2;
            case STAGE_1: default: return BuffIndicator.SWARM_POISON_1;
        }
    }

    @Override
    public String name() {
        return Messages.get(this, "name_" + stage());
    }

    @Override
    public String desc() {
        if (stage() == STAGE_4){
            return Messages.get(this, "desc_" + stage());
        }
        return Messages.get(this, "desc_" + stage(), left);
    }

    @Override
    public String iconTextDisplay() {
        if (stage() != STAGE_4) {
            return Integer.toString(left);
        }
        return "";
    }

    private static final String LEFT = "left";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put( LEFT, left );
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        left = bundle.getInt( LEFT );
    }

    @Override
    public void onDeath() {
        Dungeon.fail(Swarm.class); // We assume swarm is the killer
        GLog.n( Messages.get(SwarmPoison.class, "ondeath") );
    }

}