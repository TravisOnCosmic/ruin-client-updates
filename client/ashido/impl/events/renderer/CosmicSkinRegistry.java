package client.ashido.impl.events.renderer;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
/** Models and attachment categories obtained from kp / pz bytecode in input.jar. */
public final class CosmicSkinRegistry {
    public static final class Skin {
        public final String id, slot, model;
        private Skin(String id,String slot,String model){this.id=id;this.slot=slot;this.model=model;}
    }
    private static final Map<String,Skin> INDEX;
    static {
        Map<String,Skin> m = new HashMap<String,Skin>();
        put(m,"REINDEER_ANTLERS","HELM","reindeer_antlers");
        put(m,"SANTA_HAT","HELM","santa_hat");
        put(m,"FLAMING_HALO","HELM","firehalo_2");
        put(m,"REINDEER_HIDE","CHEST","reindeer_hide");
        put(m,"KOALA","HELM","koala_head");
        put(m,"SEXY_AMULET","AMULET","custom/sexy_necklace");
        put(m,"SEXY_BELT","BELT","custom/sexy_belt");
        put(m,"SEXY_HELMET","HELM","custom/sexy_helmet");
        put(m,"SEXY_BOOTS","BOOTS","custom/sexy_boots");
        put(m,"CUPID_AMULET","AMULET","custom/cupid_necklace");
        put(m,"CUPID_BELT","BELT","custom/cupid_belt");
        put(m,"CUPID_HELMET","HELM","custom/cupid_helmet");
        put(m,"CUPID_BOOTS","BOOTS","custom/cupid_boots");
        put(m,"CORRUPT_HELMET","HELM","custom/corrupt/corrupt_cosmonaut_helmet");
        put(m,"CORRUPT_BOOTS","BOOTS","custom/corrupt/corrupt_cosmonaut_boots");
        put(m,"CORRUPT_AMULET_CORRUPTION","AMULET","custom/corrupt/corrupt_cosmonaut_amulet_corruption");
        put(m,"CORRUPT_AMULET_DESTRUCTION","AMULET","custom/corrupt/corrupt_cosmonaut_amulet_destruction");
        put(m,"CORRUPT_BELT_POWER","BELT","custom/corrupt/corrupt_cosmonaut_power_belt");
        put(m,"CORRUPT_BELT_UTILITY","BELT","custom/corrupt/corrupt_cosmonaut_utility_belt");
        put(m,"VIRUS_BELT","BELT","custom/springbreak/first_aid_fannypack");
        put(m,"VIRUS_BOOTS","BOOTS","custom/springbreak/hazmat_boots");
        put(m,"VIRUS_HELMET_N95","HELM","custom/springbreak/n95_mask");
        put(m,"VIRUS_HELMET_HAZMAT","HELM","custom/springbreak/hazmat_mask");
        put(m,"SPRING_2020_BOOTS","BOOTS","custom/springbreak/rainbow_slides");
        put(m,"SPRING_2020_AMULET","AMULET","custom/springbreak/staff_pass");
        put(m,"PEPE_HELMET","HELM","custom/pepe_mask");
        put(m,"EASTER_HELMET","HELM","custom/easter/bunny_ears");
        put(m,"EASTER_AMULET","AMULET","custom/easter/rabbitfoot_amulet");
        put(m,"EASTER_BELT","BELT","custom/easter/rainbow_belt");
        put(m,"MEDIEVAL_HELMET_KNIGHT","HELM","custom/medieval/knights_helmet");
        put(m,"MEDIEVAL_BOOTS_KNIGHT","BOOTS","custom/medieval/knights_boots");
        put(m,"MEDIEVAL_AMULET_KNIGHT","AMULET","custom/medieval/diamond_necklass");
        put(m,"MEDIEVAL_BELT_KNIGHT","BELT","custom/medieval/chain_belt");
        put(m,"MEDIEVAL_HELMET_KING","HELM","custom/medieval/royal_crown");
        put(m,"MEDIEVAL_BOOTS_KING","BOOTS","custom/medieval/jester_boots");
        put(m,"MEDIEVAL_AMULET_KING","AMULET","custom/medieval/amulet_of_kings");
        put(m,"MEDIEVAL_BELT_KING","BELT","custom/medieval/royal_belt");
        put(m,"COSMIC_CITIZEN_HELMET_DRINKING","HELM","custom/fourthofjuly/drinking_hat");
        put(m,"COSMIC_CITIZEN_HELMET_CG","HELM","custom/fourthofjuly/cosmic_games_hat");
        put(m,"COSMIC_CITIZEN_AMULET","AMULET","custom/fourthofjuly/star_quest_amulet");
        put(m,"COSMIC_CITIZEN_BELT","BELT","custom/fourthofjuly/space_belt");
        put(m,"COSMIC_CITIZEN_BOOTS","BOOTS","custom/fourthofjuly/moon_boots");
        put(m,"DOOMSDAY_BOOTS","BOOTS","custom/doomsday/camo_yeezy");
        put(m,"DOOMSDAY_HELMET","HELM","custom/doomsday/combat_helmet");
        put(m,"DOOMSDAY_BELT","BELT","custom/doomsday/tactical_belt");
        put(m,"DOOMSDAY_BACKPACK_BUGOUT","BACKPACK","custom/doomsday/bug_out_bag");
        put(m,"DOOMSDAY_BACKPACK_RAINBOW","BACKPACK","custom/doomsday/rainbow_backpack");
        put(m,"DEEP_SPACE_BACKPACK","BACKPACK","custom/deep_space/deep_space_backpack");
        put(m,"RUINS_HELMET","HELM","custom/leviathan_trophy");
        put(m,"RUINS_AMULET","AMULET","custom/lost_amulet");
        put(m,"HALLOWEEN_HELMET","HELM","custom/halloween2020/candy_collector");
        put(m,"HALLOWEEN_AMULET","AMULET","custom/halloween2020/silent_death");
        put(m,"HALLOWEEN_BACKPACK","BACKPACK","custom/halloween2020/cursed_wings");
        put(m,"HALLOWEEN_BELT","BELT","custom/halloween2020/candy_sorting_belt");
        put(m,"HALLOWEEN_BOOTS","BOOTS","custom/halloween2020/boots_of_retaliation");
        put(m,"THANKSGIVING_BELT","BELT","custom/thanksgiving2020/pumpkin_pie_belt");
        put(m,"THANKSGIVING_BOOTS","BOOTS","custom/thanksgiving2020/cowboy_boots");
        put(m,"THANKSGIVING_HELMET_WITCH","HELM","custom/thanksgiving2020/witch_hat");
        put(m,"THANKSGIVING_BACKPACK_PICNIC","BACKPACK","custom/thanksgiving2020/picnic_carry_case");
        put(m,"THANKSGIVING_AMULET_AUTUMN","AMULET","custom/thanksgiving2020/the_last_leaf");
        put(m,"CHRISTMAS_HELMET_STAR","HELM","custom/christmas2020/north_star");
        put(m,"CHRISTMAS_HELMET_ICE","HELM","custom/christmas2020/helm_of_crystalline_clarity");
        put(m,"CHRISTMAS_BOOTS_SANTA","BOOTS","custom/christmas2020/santa_boots");
        put(m,"CHRISTMAS_BOOTS_SLIPPERS","BOOTS","custom/christmas2020/snowflake_slippers");
        put(m,"CHRISTMAS_BACKPACK_GOODIES","BACKPACK","custom/christmas2020/sack_of_goodies");
        put(m,"CHRISTMAS_BACKPACK_REINDEER","BACKPACK","custom/christmas2020/baby_reindeer");
        put(m,"CHRISTMAS_AMULET_SANTA","AMULET","custom/christmas2020/secret_santa");
        put(m,"CHRISTMAS_AMULET_SNOWFLAKE","AMULET","custom/christmas2020/preserved_snowflake");
        put(m,"CHRISTMAS_BELT_CANDY","BELT","custom/christmas2020/candy_buckle");
        put(m,"CHRISTMAS_BELT_CRYSTALINE","BELT","custom/christmas2020/crystalline_band");
        put(m,"NYE_HELMET","HELM","custom/newyears2020/neon_emotions");
        put(m,"NYE_BACKPACK","BACKPACK","custom/newyears2020/power_core");
        put(m,"NYE_AMULET","AMULET","custom/newyears2020/radioactive_amulet");
        put(m,"VALENTINES_2021_HELMET","HELM","custom/valentines2021/heart_halo");
        put(m,"VALENTINES_2021_AMULET","AMULET","custom/valentines2021/rose_amulet");
        put(m,"VALENTINES_2021_BACKPACK","BACKPACK","custom/valentines2021/teddy_backpack");
        put(m,"VALENTINES_2021_BELT","BELT","custom/valentines2021/cupids_heart");
        put(m,"VALENTINES_2021_BOOTS","BOOTS","custom/valentines2021/teddy_slippers");
        put(m,"SPRING_2021_BELT","BELT","custom/spring_2021/spring_2021_belt");
        put(m,"SPRING_2021_HELMET","HELM","custom/spring_2021/spring_2021_helmet");
        put(m,"TRIALS_BELT","BELT","custom/trials_2021/trials_2021_belt");
        put(m,"TRIALS_BOOTS","BOOTS","custom/trials_2021/trials_2021_boots");
        put(m,"SUMMER_2021_HELMET","HELM","custom/summer_2021/summer_2021_helmet");
        put(m,"SUMMER_2021_AMULET","AMULET","custom/summer_2021/summer_2021_amulet");
        put(m,"SUMMER_2021_BACKPACK","BACKPACK","custom/summer_2021/summer_2021_backpack");
        put(m,"SUMMER_2021_BELT","BELT","custom/summer_2021/summer_2021_belt");
        put(m,"SUMMER_2021_BOOTS","BOOTS","custom/summer_2021/summer_2021_boots");
        INDEX=Collections.unmodifiableMap(m);
    }
    private CosmicSkinRegistry(){}
    private static void put(Map<String,Skin> m,String id,String slot,String model){m.put(id,new Skin(id,slot,model));}
    public static Skin get(String id){return INDEX.get(id);}
    public static Map<String,Skin> all(){return INDEX;}
}
