package client.ashido.impl.modules.player;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.modules.combat.KillAura;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.PacketEvent;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StringUtils;
import net.minecraft.util.ChatComponentText;
import java.util.*;
import java.io.File;
import net.minecraft.nbt.CompressedStreamTools;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiInventory;
import java.util.regex.*;

/** Book collection for a permitted server or private test environment. */
public class AutoSet extends BaseModule {
    private static final int BUY_BATCH = 16, BUY_FREE_SLOTS = 3;
    private static final int OPEN_FREE_SLOTS = 1;
    private static final int VAULT_WORKSPACE = 18;
    private boolean processingBatch;
    
    private int purchaseBefore;
    private long purchaseSent;
    private static final long TRANSACTION_XP_AGE = 30000L;
    private static final Pattern EXCHANGE_COST = Pattern.compile("(?i)\\bCOST\\s*[:=-]?\\s*([0-9][0-9,]*)\\s*(?:EXP|XP)\\b");
    private static final Pattern DESTROY = Pattern.compile("(?i)(\\d{1,3})\\s*%\\s*Destroy Rate");
    private String transactionDetail = "";
    private void trace(String message) { mc.thePlayer.addChatMessage(new ChatComponentText("[AutoSet] "+message)); }
    private boolean transactionXP(long now) { return exactXP>=0 && !xpPending && now-xpReceived<=TRANSACTION_XP_AGE; }
    private int destroyRate(ItemStack item) { Matcher m=DESTROY.matcher(lore(item));return m.find()?Integer.parseInt(m.group(1)):-1; }
    private boolean sameBook(ItemStack a,ItemStack b) {
        return a!=null && b!=null && a.stackSize==b.stackSize && name(a).equalsIgnoreCase(name(b))
            && success(a)>=0 && success(a)==success(b) && destroyRate(a)==destroyRate(b);
    }
    private int matchingCount(ItemStack expected) {
        int count=0; for(ItemStack item:mc.thePlayer.inventory.mainInventory)if(sameBook(item,expected))count+=item.stackSize;return count;
    }
    private ItemStack exchangeOutput;
    private int exchangeBefore, exchangeCost;
    private int openBefore;
    private Tier openTier;
    private enum Tier {
        SIMPLE(400), UNIQUE(800), ELITE(2500), ULTIMATE(5000), LEGENDARY(25000);
        final int cost;
        Tier(int cost) { this.cost = cost; }
        int batchCost() { return cost * BUY_BATCH; }
    }
    private static class Need {
        final String name; final int level, count; final Tier tier;
        Need(String name, int level, int count, Tier tier) {
            this.name=name; this.level=level; this.count=count; this.tier=tier;
        }
    }
    private static final Need[] NEEDS = {
        n("Drunk",4,1,Tier.LEGENDARY), n("Implants",3,1,Tier.ULTIMATE),
        n("Death God",3,1,Tier.LEGENDARY), n("Clarity",3,1,Tier.LEGENDARY),
        n("Valor",5,4,Tier.ULTIMATE), n("Angelic",5,4,Tier.ULTIMATE),
        n("Tank",4,4,Tier.ULTIMATE), n("Armored",4,4,Tier.LEGENDARY),
        n("Overload",3,1,Tier.LEGENDARY), n("Deathbringer",3,1,Tier.LEGENDARY),
        n("Enlighted",3,1,Tier.LEGENDARY), n("Blood Lust",6,1,Tier.LEGENDARY),
        n("Diminish",6,1,Tier.LEGENDARY), n("Plague Carrier",8,1,Tier.UNIQUE),
        n("Obsidianshield",1,1,Tier.ULTIMATE), n("Exterminator",3,1,Tier.LEGENDARY),
        n("Cactus",2,1,Tier.ELITE), n("Gears",3,1,Tier.LEGENDARY),
        n("Metaphysical",4,1,Tier.ULTIMATE), n("Ender Walker",5,1,Tier.ULTIMATE),
        n("Dodge",5,1,Tier.ULTIMATE), n("Rocket Escape",3,1,Tier.ELITE),
        n("Rage",6,1,Tier.LEGENDARY), n("Silence",4,1,Tier.LEGENDARY),
        n("Double Strike",3,1,Tier.LEGENDARY), n("Lifesteal",5,1,Tier.LEGENDARY),
        n("Enrage",3,1,Tier.ULTIMATE), n("Solitude",3,1,Tier.ELITE),
        n("Paralyze",4,1,Tier.ELITE), n("Execute",7,1,Tier.ELITE),
        n("Insomnia",7,1,Tier.SIMPLE)
    };
    private static Need n(String s,int l,int c,Tier t){return new Need(s,l,c,t);}
    private static final Pattern SUCCESS = Pattern.compile("(?i)(\\d{1,3})\\s*%\\s*success(?:\\s+rate)?|success(?:\\s+rate)?\\s*:?\\s*(\\d{1,3})\\s*%");
    private long nextAction, deadline;
    private boolean waitingMenu, waitingPurchase, waitingOpen;
    private String before;
    private Tier selected;
    private static final int FIRST_VAULT = 1, LAST_VAULT = 15;
    private static final Pattern VAULT_TITLE = Pattern.compile("(?i)^(?:player\\s+vault|private\\s+vault|vault|pv)\\s*#?\\s*(\\d+)\\s*$");
    private final Map<Integer, ItemStack[]> vaultBooks = new TreeMap<Integer, ItemStack[]>();
    private int vaultNumber, transferSlot = -1, transferCount;
    private boolean scanningVaults, waitingVault, depositing, waitingTransfer;
    private long vaultReady;
    private String vaultBefore;
    private boolean vaultsScanned;
    private boolean retrieving;
    private int retrieveIndex;
    private ItemStack retrieveExpected;
    private int dustPhase, dustSource, dustTarget, dustWindow;
    private ItemStack dustExpected, bookExpected;
    private int booksOpened, xpSpent;
    private static final Pattern XP_REPLY = Pattern.compile("(?i)\\b([A-Za-z0-9_]{1,16})\\s+has\\s+([0-9][0-9,]*)\\s+(?:exp|xp)\\s*\\(\\s*level\\s+[0-9][0-9,]*\\s*\\)");
    private volatile int exactXP = -1;
    private volatile boolean xpPending;
    private volatile long xpReceived;
    private long xpRequested;
    private int xpAttempts;
    private volatile String lastXPLine = "";
    private static final long XP_TIMEOUT = 12000L;
    private static final int XP_MAX_ATTEMPTS = 3;

    @EventImpl public void onXPReply(PacketEvent e) {
        if (!e.isIncoming() || !(e.packet instanceof S02PacketChat) || !xpPending || mc.thePlayer == null) return;
        S02PacketChat packet = (S02PacketChat)e.packet;
        String line = clean(packet.getChatComponent().getUnformattedText()).replace('\u00a0',' ').replace('\u202f',' ');
        if (!parseXPReply(line)) parseXPReply(clean(packet.getChatComponent().getFormattedText()).replace('\u00a0',' ').replace('\u202f',' '));
    }
    private boolean parseXPReply(String line) {
        if (!xpPending || mc.thePlayer == null) return false;
        Matcher m = XP_REPLY.matcher(line);
        if (!m.find() || !m.group(1).equalsIgnoreCase(mc.thePlayer.getName())) {
            if(line.toLowerCase(Locale.ROOT).contains(" exp") || line.toLowerCase(Locale.ROOT).contains(" xp")) lastXPLine = line;
            return false;
        }
        try {
            exactXP = Integer.parseInt(m.group(2).replace(",", ""));
            xpReceived = System.currentTimeMillis();
            xpPending = false;
            return true;
        } catch (NumberFormatException ignored) { lastXPLine = line; return false; }
    }
    private void invalidateXP() { exactXP = -1; xpReceived = 0; xpPending = false; xpAttempts = 0; lastXPLine = ""; }
    private void requestXP(long now) {
        exactXP = -1; xpRequested = now; xpPending = true; xpAttempts++;
        status = "Checking /xp ("+xpAttempts+"/"+XP_MAX_ATTEMPTS+")";
        mc.thePlayer.sendChatMessage("/xp");
    }
    private boolean ensureXP(long now) {
        if (exactXP >= 0 && !xpPending && now - xpReceived <= 4000L) return true;
        if (xpPending) {
            if (now - xpRequested > XP_TIMEOUT) {
                if (xpAttempts < XP_MAX_ATTEMPTS) {
                    trace("/xp response not recognized; retrying ("+(xpAttempts+1)+"/"+XP_MAX_ATTEMPTS+").");
                    requestXP(now);
                } else {
                    if(!lastXPLine.isEmpty()) trace("Last XP-like response: "+lastXPLine);
                    stop("/xp response timed out after 3 attempts; no XP spent on pending action.");
                }
            }
            return false;
        }
        xpAttempts = 0; lastXPLine = "";
        requestXP(now);
        return false;
    }
    private String status = "Starting";
    private File cacheFile;
    private boolean cacheLoaded;
    private String cacheKey;
    private void loadCache() {
        String server = mc.getCurrentServerData() == null ? "local" : mc.getCurrentServerData().serverIP;
        cacheKey = server + "|" + mc.thePlayer.getUniqueID();
        cacheFile = new File(mc.mcDataDir, "autoset-" + UUID.nameUUIDFromBytes(cacheKey.getBytes(java.nio.charset.StandardCharsets.UTF_8)) + ".nbt");
        try {
            NBTTagCompound root = CompressedStreamTools.read(cacheFile);
            if(root != null && cacheKey.equals(root.getString("account"))) {
                for(int v=1;v<=15;v++) {
                    if(!root.hasKey("vault"+v))continue;
                    NBTTagList list=root.getTagList("vault"+v,10);
                    ItemStack[] items=new ItemStack[54];
                    for(int i=0;i<list.tagCount();i++) {
                        NBTTagCompound tag=list.getCompoundTagAt(i);
                        int slot=tag.getInteger("slot");
                        if(slot>=0 && slot<54)items[slot]=ItemStack.loadItemStackFromNBT(tag);
                    }
                    vaultBooks.put(v,items);
                }
            }
        } catch(Exception ex) { System.err.println("[AutoSet] Cache read: "+ex); }
        // Disk data is for reference only; a fresh scan is required before transactions.
        cacheLoaded=true;
    }
    private void saveCache() {
        if(cacheFile==null)return;
        NBTTagCompound root=new NBTTagCompound();root.setString("account",cacheKey);
        for(Map.Entry<Integer,ItemStack[]> e:vaultBooks.entrySet()) {
            NBTTagList list=new NBTTagList();
            for(int i=0;i<e.getValue().length;i++)if(e.getValue()[i]!=null){
                NBTTagCompound tag=new NBTTagCompound();e.getValue()[i].writeToNBT(tag);tag.setInteger("slot",i);list.appendTag(tag);
            }
            root.setTag("vault"+e.getKey(),list);
        }
        try { CompressedStreamTools.safeWrite(root,cacheFile); }
        catch(Exception ex){System.err.println("[AutoSet] Cache write: "+ex);}
    }
    @EventImpl public void onOverlay(RenderEvent.IngameOverlayEvent e) {
        if(!e.isPost() || mc.thePlayer==null || !cacheLoaded)return;
        int complete=0; for(Need n:NEEDS)complete+=Math.min(goal(n),owned(n));
        int x=8,y=70; Gui.drawRect(x,y,x+162,y+57,0xB0181224);
        Gui.drawRect(x+5,y+19,x+157,y+23,0xFF30283D);
        Gui.drawRect(x+5,y+19,x+5+152*complete/(43*targetSets),y+23,0xFFA45BE8);
        mc.fontRendererObj.drawStringWithShadow("AutoSet  "+complete+"/"+(43*targetSets)+(vaultsScanned?"":" (cached)"),x+5,y+5,0xFFE1C5FF);
        mc.fontRendererObj.drawStringWithShadow("Opened: "+booksOpened+"  Spent: "+xpSpent,x+5,y+27,0xFFFFFFFF);
        mc.fontRendererObj.drawStringWithShadow(status,x+5,y+40,0xFFCCCCCC);
    }

    private final OptionValue autoGrind = new OptionValue("Auto Grind", true);
    private final SliderValue grindXP = new SliderValue("Start Enchanting XP", 500000f, 25000f, 5000000f, 25000f);
    private final SliderValue xpInterval = new SliderValue("XP Check Seconds", 30f, 5f, 120f, 5f);
    private final OptionValue continuous = new OptionValue("Continuous Sets", false);
    private final OptionValue grindAfter = new OptionValue("Grind After Complete", true);
    private KillAura aura;
    private boolean auraWasEnabled, grinding, completeGrind, startingBatch = true;
    private boolean oldBlazes;
    private String oldMode;
    private float[] oldNumbers;
    private boolean[] oldOptions;
    private int targetSets = 1;
    private long nextGrindXP;
    private int resumeCost;
    private long consumedXP;
    private ItemStack recoveryA, recoveryB;
    private long recoveryDeadline;
    private final SliderValue[] auraNumbers = {KillAura.fov, KillAura.cps, KillAura.range, KillAura.swingRange};
    private final OptionValue[] auraOptions = {KillAura.silent, KillAura.rayTrace, KillAura.invisibles, KillAura.focus,
        KillAura.players, KillAura.mobs, KillAura.animals, KillAura.autoblock, KillAura.shiva, KillAura.dead};
    private void captureAura() {
        if (aura != null) return;
        aura = (KillAura)ModuleManager.getMod("KillAura");
        auraWasEnabled = aura.isEnabled(); oldMode = KillAura.mode.getMode(); oldBlazes = KillAura.autoSetBlazesOnly;
        oldNumbers = new float[auraNumbers.length]; oldOptions = new boolean[auraOptions.length];
        for(int i=0;i<oldNumbers.length;i++)oldNumbers[i]=auraNumbers[i].getValue();
        for(int i=0;i<oldOptions.length;i++)oldOptions[i]=auraOptions[i].getValue();
        auraOff();
    }
    private void auraOff(){if(aura!=null && aura.isEnabled())aura.setEnabled(false);}
    private void auraOn(){
        if(aura==null || mc.currentScreen!=null || mc.thePlayer.isDead || mc.thePlayer.inventory.getItemStack()!=null){auraOff();return;}
        KillAura.autoSetBlazesOnly=true; KillAura.mode.setMode("Cosmic");
        float[] numbers={60f,4f,5.6f,3.5f}; boolean[] options={false,true,false,false,false,true,false,false,false,false};
        for(int i=0;i<numbers.length;i++)auraNumbers[i].setValue(numbers[i]);
        for(int i=0;i<options.length;i++)auraOptions[i].setValue(options[i]);
        if(!aura.isEnabled())aura.setEnabled(true);
    }
    private void restoreAura(){
        if(aura==null)return;
        auraOff(); KillAura.mode.setMode(oldMode); KillAura.autoSetBlazesOnly=oldBlazes;
        for(int i=0;i<oldNumbers.length;i++)auraNumbers[i].setValue(oldNumbers[i]);
        for(int i=0;i<oldOptions.length;i++)auraOptions[i].setValue(oldOptions[i]);
        if(auraWasEnabled && mc.thePlayer!=null && mc.theWorld!=null && mc.currentScreen==null && !mc.thePlayer.isDead)aura.setEnabled(true);
        aura=null;
    }
    private int goal(Need n){return n.count*targetSets;}
    private int grindSwordPhase, grindSwordSource, grindSwordTarget;
    private long grindSwordDeadline;
    private ItemStack grindSwordExpected, grindSwordDisplaced;
    public static int rageLevel(ItemStack item) {
        if(item==null || !(item.getItem() instanceof net.minecraft.item.ItemSword))return 0;
        for(int level=6;level>=1;level--)
            for(String line:lore(item).split("\n"))
                if(line.equalsIgnoreCase("Rage "+roman(level)) || line.equalsIgnoreCase("Rage "+level))return level;
        return 0;
    }
    private boolean prepareGrindSword(long now){
        ItemStack[] inv=mc.thePlayer.inventory.mainInventory;
        if(grindSwordPhase!=0){
            auraOff();
            if(now>grindSwordDeadline || !(mc.currentScreen instanceof GuiInventory)
                    || mc.thePlayer.openContainer!=mc.thePlayer.inventoryContainer
                    || mc.thePlayer.inventory.getItemStack()!=null){
                stop("Rage sword swap interrupted; inspect inventory.");return false;
            }
            if(grindSwordPhase==1){
                if(protectedSlot(grindSwordSource)||protectedSlot(grindSwordTarget)
                        || !same(inv[grindSwordSource],grindSwordExpected)
                        || !sameOrEmpty(inv[grindSwordTarget],grindSwordDisplaced)){
                    stop("Rage sword swap inputs changed.");return false;
                }
                mc.playerController.windowClick(mc.thePlayer.inventoryContainer.windowId,
                        containerIndex(grindSwordSource),grindSwordTarget,2,mc.thePlayer);
                grindSwordPhase=2;return false;
            }
            if(!same(inv[grindSwordTarget],grindSwordExpected)
                    || !sameOrEmpty(inv[grindSwordSource],grindSwordDisplaced))return false;
            grindSwordPhase=0;
            mc.thePlayer.inventory.currentItem=grindSwordTarget;
            mc.thePlayer.closeScreen();
            return false; // allow the close and held-slot sync before enabling aura
        }
        if(mc.currentScreen!=null || mc.thePlayer.inventory.getItemStack()!=null){auraOff();return false;}
        int best=-1, level=0;
        for(int i=0;i<36;i++){
            int r=rageLevel(inv[i]);
            if(r>level){best=i;level=r;}
        }
        if(best<0){auraOff();status="Waiting for Rage sword";return false;}
        if(best<9){
            if(mc.thePlayer.inventory.currentItem!=best){
                auraOff();mc.thePlayer.inventory.currentItem=best;return false;
            }
            return true;
        }
        auraOff();
        int target=-1;
        for(int i=0;i<9;i++)if(!protectedSlot(i)&&inv[i]==null){target=i;break;}
        if(target<0)for(int i=0;i<9;i++)if(!protectedSlot(i)
                && !(inv[i].getItem() instanceof net.minecraft.item.ItemArmor)){target=i;break;}
        if(target<0){status="Waiting for safe sword slot";return false;}
        grindSwordSource=best;grindSwordTarget=target;
        grindSwordExpected=inv[best].copy();
        grindSwordDisplaced=inv[target]==null?null:inv[target].copy();
        grindSwordPhase=1;grindSwordDeadline=now+5000L;
        mc.displayGuiScreen(new GuiInventory(mc.thePlayer));
        status="Equipping Rage sword";return false;
    }
    private void beginGrind(int cost, boolean finished){
        if(!autoGrind.getValue()){stop(finished?"Collection complete.":"Insufficient XP.");return;}
        grinding=true; completeGrind=finished; resumeCost=cost; nextGrindXP=0; consumedXP=0; invalidateXP();
        status=finished?"Complete - grinding":"Grinding Blazes";
    }
    private void grindTick(long now){
        if(!autoGrind.getValue()){stop("Auto Grind disabled.");return;}
        if(!prepareGrindSword(now))return;
        auraOn();
        if(completeGrind){status="Complete - grinding";return;}
        if(exactXP>=0 && xpReceived!=consumedXP){
            consumedXP=xpReceived;
            if(exactXP>=Math.max(resumeCost,(int)grindXP.getValue())){
                auraOff(); grinding=false; startingBatch=false; status="Enchanting"; return;
            }
            nextGrindXP=now+(long)(xpInterval.getValue()*1000L);
        }
        if(!xpPending && now<nextGrindXP)return;
        if(!xpPending)invalidateXP();
        ensureXP(now);

    }
    public AutoSet(){setType(Type.COSMIC);addValue(autoGrind);addValue(grindXP);addValue(xpInterval);addValue(continuous);addValue(grindAfter);addValue(applyArmor);}
    @Override public void onEnable(){super.onEnable(); armorRejections.clear(); grindSwordPhase=0; hotbarPhase=0; queuedHotbar=-1; grinding=completeGrind=false; startingBatch=true; processingBatch=false; targetSets=1; recoveryA=recoveryB=null; aura=null; nextAction=0; waitingMenu=waitingPurchase=waitingOpen=false; selected=null; job=null; phase=0; vaultBooks.clear(); vaultsScanned=false; cacheLoaded=false; cacheFile=null; retrieving=false; armorPhase=0; Arrays.fill(armorSlots,-1); Arrays.fill(armorTracked,null); dustPhase=0; booksOpened=xpSpent=0; invalidateXP(); status="Scanning vaults"; scanningVaults=waitingVault=depositing=waitingTransfer=false;}
    @Override public void onDisable(){grindSwordPhase=0;hotbarPhase=0;queuedHotbar=-1;restoreAura();invalidateXP(); waitingMenu=waitingPurchase=waitingOpen=false; scanningVaults=waitingVault=depositing=waitingTransfer=false; if(cacheLoaded)saveCache(); super.onDisable();}
    private void stop(String why){mc.thePlayer.addChatMessage(new ChatComponentText("[AutoSet] "+why)); toggle();}
    private static String clean(String s){return StringUtils.stripControlCodes(s).trim();}
    private static String lore(ItemStack s){
        if(s==null || !s.hasTagCompound())return "";
        NBTTagCompound display=s.getTagCompound().getCompoundTag("display");
        NBTTagList list=display.getTagList("Lore",8);
        StringBuilder b=new StringBuilder();
        for(int i=0;i<list.tagCount();i++)b.append(clean(list.getStringTagAt(i))).append('\n');
        return b.toString();
    }
    private static String roman(int level){return new String[]{"","I","II","III","IV","V","VI","VII","VIII"}[level];}
    private int success(ItemStack s){Matcher m=SUCCESS.matcher(lore(s));return m.find()?Integer.parseInt(m.group(1)!=null?m.group(1):m.group(2)):-1;}
    // Compare enchantment names independently of spacing and formatting.
    private static String enchantKey(String raw) {
        return clean(raw).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "")
            .replace("obsisidianshield", "obsidianshield");
    }
    private boolean enchantLineMatches(String raw, Need need, int level) {
        String key=enchantKey(raw), base=enchantKey(need.name);
        return key.equals(base+roman(level).toLowerCase(Locale.ROOT)) || key.equals(base+level)
            || (level==1 && key.equals(base));
    }
    private boolean matches(ItemStack s, Need need, int level) {
        return s!=null && (s.getItem()==Items.book || s.getItem()==Items.enchanted_book)
            && enchantLineMatches(s.getDisplayName(),need,level);
    }
    // Fail closed: never recycle a recognized required enchantment, even if
    // its level or success lore cannot be parsed, or its requirement is complete.
    private boolean protectedBook(ItemStack s) {
        if(s==null || (s.getItem()!=Items.book && s.getItem()!=Items.enchanted_book))return false;
        String key=enchantKey(s.getDisplayName());
        for(Need n:NEEDS)if(key.startsWith(enchantKey(n.name)))return true;
        return false;
    }
    private boolean useful(ItemStack s){
        return protectedBook(s);
    }
    private int qualifying(ItemStack[] items, Need need){
        int count=0;
        for(ItemStack s:items)if(matches(s,need,need.level) && success(s)>=95)count+=s.stackSize;
        return count;
    }
    private int owned(Need need){
        int count=appliedCount(need)+qualifying(mc.thePlayer.inventory.mainInventory,need);
        for(ItemStack[] items:vaultBooks.values())count+=qualifying(items,need);
        return count;
    }
    // Armor part order: boots, leggings, chestplate, helmet. Targets are main inventory slots.
    private static final int[][] ARMOR_PLAN = {
        {17,18,19,20,21,4,5,6,7}, {4,5,6,7,13,14,15,16},
        {8,9,10,11,12,4,5,6,7}, {0,1,2,3,4,5,6,7}
    };
    private final OptionValue applyArmor = new OptionValue("Apply Armor", true);
    private int armorPhase, armorPart, armorSource, armorWindow;
    private Need armorNeed;
    private ItemStack armorExpected, armorBook;
    private final int[] armorSlots = {-1,-1,-1,-1};
    private final ItemStack[] armorTracked = new ItemStack[4];
    private boolean vanillaArmor(ItemStack item,int part){
        return correctArmor(item,part) && item.stackSize==1
            && net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(0,item)==4
            && net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(34,item)==3;
    }
    private final Set<String> armorRejections = new HashSet<String>();
    private boolean rejectArmor(ItemStack item,String reason){
        String message=name(item)+": "+reason;
        if(armorRejections.add(message))trace("Rejected inventory armor: "+message);
        return false;
    }
    private String armorLoreLine(String raw){
        return clean(raw).replace('\u00a0',' ').trim().replaceAll("\\s+"," ");
    }
    private boolean eligibleArmor(ItemStack item,int part){
        if(!correctArmor(item,part))return false;
        if(!vanillaArmor(item,part))return rejectArmor(item,"requires Protection IV and Unbreaking III");
        Set<String> seen=new HashSet<String>();
        for(String raw:lore(item).split("\n")){
            String line=armorLoreLine(raw);
            if(line.isEmpty() || line.equalsIgnoreCase("PROTECTED")
                || line.equalsIgnoreCase("Protection IV") || line.equalsIgnoreCase("Unbreaking III"))continue;
            Need matched=null;
            for(int index:ARMOR_PLAN[part]){
                Need n=NEEDS[index];
                for(int level=1;level<=n.level;level++){
                    if(enchantLineMatches(line,n,level))matched=n;
                }
            }
            // Unknown lore or duplicate enchantments are not safe targets.
            if(matched==null)return rejectArmor(item,"unrecognized or unwanted lore: "+line);
            if(!seen.add(matched.name))return rejectArmor(item,"duplicate enchantment: "+line);
        }
        return true;
    }
    private int armorProgress(ItemStack item,int part){
        int count=0;
        for(int index:ARMOR_PLAN[part])if(hasArmorEnchant(item,NEEDS[index]))count++;
        return count;
    }
    private ItemStack armorTarget(int part){
        int slot=armorSlots[part];
        return slot<0?null:mc.thePlayer.inventory.mainInventory[slot];
    }
    private boolean selectArmorTargets(){
        if(!applyArmor.getValue())return true;
        for(int part=0;part<4;part++){
            if(armorSlots[part]>=0){
                if(!same(armorTarget(part),armorTracked[part])){
                    stop("Tracked inventory armor moved or changed; stopped without applying another book.");return false;
                }
                continue;
            }
            int best=-1,bestScore=-1;
            for(int i=0;i<36;i++){
                ItemStack candidate=mc.thePlayer.inventory.mainInventory[i];
                if(!eligibleArmor(candidate,part))continue;
                int score=armorProgress(candidate,part);
                if(score>bestScore){best=i;bestScore=score;}
            }
            if(best>=0){
                armorSlots[part]=best;armorTracked[part]=mc.thePlayer.inventory.mainInventory[best].copy();
                trace("Selected inventory armor slot "+best+": "+name(armorTracked[part])+" ("+bestScore+" completed enchants)");
            }
        }
        return true;
    }
    private boolean armorApplied(){
        for(int part=0;part<4;part++){
            ItemStack item=armorTarget(part);
            if(!vanillaArmor(item,part)||!same(item,armorTracked[part]))return false;
            for(int index:ARMOR_PLAN[part])if(!hasArmorEnchant(item,NEEDS[index]))return false;
        }
        return true;
    }
    // Allow upgrades; never apply an equal or lower level book.
    private int armorEnchantLevel(ItemStack item, Need n){
        if(item==null)return 0;
        for(String raw:lore(item).split("\n")){
            String line=armorLoreLine(raw);
            for(int level=1;level<=8;level++){
                if(enchantLineMatches(line,n,level))return level;
            }
        }
        return 0;
    }
    private boolean hasArmorEnchant(ItemStack item, Need n){
        return armorEnchantLevel(item,n)==n.level;
    }
    private boolean blocksArmorUpgrade(ItemStack item, Need n){
        return armorEnchantLevel(item,n)>=n.level;
    }
    private boolean correctArmor(ItemStack item,int part){
        return item!=null && item.getItem() instanceof net.minecraft.item.ItemArmor
            && ((net.minecraft.item.ItemArmor)item.getItem()).armorType==3-part;
    }
    private int appliedCount(Need n){
        int count=0;
        for(int part=0;part<4;part++)for(int index:ARMOR_PLAN[part])
            if(NEEDS[index]==n && same(armorTarget(part),armorTracked[part])
                && hasArmorEnchant(armorTarget(part),n))count++;
        return count;
    }
    private boolean planArmor(long now){
        if(!applyArmor.getValue() || mc.thePlayer.inventory.getItemStack()!=null)return false;
        for(int part=3;part>=0;part--){
            ItemStack item=armorTarget(part);
            if(!vanillaArmor(item,part)||!same(item,armorTracked[part]))continue;
            for(int index:ARMOR_PLAN[part]){
                Need n=NEEDS[index];if(blocksArmorUpgrade(item,n))continue;
                for(int i=0;i<36;i++){
                    ItemStack book=mc.thePlayer.inventory.mainInventory[i];
                    if(!matches(book,n,n.level)||success(book)<95||book.stackSize!=1)continue;
                    armorPart=part;armorSource=i;armorNeed=n;armorExpected=item.copy();armorBook=book.copy();
                    mc.displayGuiScreen(new GuiInventory(mc.thePlayer));armorWindow=mc.thePlayer.inventoryContainer.windowId;
                    armorPhase=1;deadline=now+8000;status="Applying "+n.name;return true;
                }
                if(freeSlots()>1)for(Map.Entry<Integer,ItemStack[]> e:vaultBooks.entrySet())for(int k=0;k<e.getValue().length;k++){
                    ItemStack b=e.getValue()[k];if(matches(b,n,n.level)&&success(b)>=95&&b.stackSize==1)return retrieve(e.getKey(),k,b,now);
                }
            }
        }
        return false;
    }
    private void armorTick(long now){
        if(now>deadline || !(mc.currentScreen instanceof GuiInventory) || mc.thePlayer.openContainer.windowId!=armorWindow){stop("Armor application unconfirmed; inspect armor and cursor. No retry.");return;}
        ItemStack current=armorTarget(armorPart);
        ItemStack cursor=mc.thePlayer.inventory.getItemStack();
        int target=verifiedInventorySlot(armorSlots[armorPart],armorExpected);
        if(armorPhase==1){
            if(blocksArmorUpgrade(current,armorNeed)){stop("Equal or higher enchantment already present: "+armorNeed.name);return;}
            if(cursor!=null||!same(current,armorExpected)||!same(mc.thePlayer.inventory.mainInventory[armorSource],armorBook)){stop("Armor or book changed before application.");return;}
            int source=verifiedInventorySlot(armorSource,armorBook);
            if(source<0 || target<0 || source==target || !eligibleArmor(current,armorPart)){stop("Armor slot mapping mismatch; no click sent.");return;}
            click(source,0);armorPhase=2;return;
        }
        if(armorPhase==2){
            if(blocksArmorUpgrade(current,armorNeed)){stop("Equal or higher enchantment already present: "+armorNeed.name+"; inspect cursor.");return;}
            if(!same(current,armorExpected)){stop("Armor changed before application.");return;}
            if(!same(cursor,armorBook))return;
            if(target<0 || !eligibleArmor(current,armorPart) || !matches(cursor,armorNeed,armorNeed.level) || success(cursor)<95){stop("Armor target or cursor mismatch; inspect cursor.");return;}
            boolean allowed=false;
            for(int index:ARMOR_PLAN[armorPart])if(NEEDS[index]==armorNeed)allowed=true;
            if(!allowed){stop("Enchant does not belong on selected armor.");return;}
            trace("Applying "+armorNeed.name+" to "+name(current)+" (container slot "+target+")");
            click(target,0);armorPhase=3;return;
        }
        if(armorPhase==3 && cursor==null && eligibleArmor(current,armorPart) && current.getItem()==armorExpected.getItem() && hasArmorEnchant(current,armorNeed)){
            armorTracked[armorPart]=current.copy();
            trace("Applied "+armorNeed.name+" "+roman(armorNeed.level));armorPhase=0;mc.thePlayer.closeScreen();
        }
    }
    private ContainerChest vaultContainer(){
        if(!(mc.currentScreen instanceof GuiChest) || !(mc.thePlayer.openContainer instanceof ContainerChest))return null;
        ContainerChest c=(ContainerChest)mc.thePlayer.openContainer;
        Matcher m=VAULT_TITLE.matcher(clean(c.getLowerChestInventory().getDisplayName().getUnformattedText()));
        return m.matches() && Integer.parseInt(m.group(1))==vaultNumber ? c:null;
    }
    private ItemStack[] copyVault(ContainerChest c){
        ItemStack[] items=new ItemStack[c.getLowerChestInventory().getSizeInventory()];
        for(int i=0;i<items.length;i++){
            ItemStack item=c.getSlot(i).getStack();
            items[i]=item==null?null:item.copy();
        }
        return items;
    }
    private String vaultSnapshot(ContainerChest c){
        StringBuilder b=new StringBuilder();
        for(ItemStack item:copyVault(c))b.append(item==null?"-":item.toString()+item.getTagCompound()).append('|');
        return b.toString();
    }
    private void requestVault(int number,long now){
        vaultNumber=number; waitingVault=true; vaultReady=0; deadline=now+5000;
        mc.thePlayer.sendChatMessage("/pv "+number);
    }
    private int nextVaultWithSpace(int after){
        for(Map.Entry<Integer,ItemStack[]> entry:vaultBooks.entrySet()){
            if(entry.getKey()<=after)continue;
            for(ItemStack item:entry.getValue())if(item==null)return entry.getKey();
        }
        return -1;
    }
    // Prefer inactive resources. Do not move unidentified belongings or grinding equipment.
    private int depositPriority(ItemStack item, int index) {
        if(item==null || protectedSlot(index) || rageLevel(item)>0) return -1;
        if(secret(item) || failed(item) || unwanted(item)) return -1;
        for(Tier t:Tier.values()) if(mystery(item,t)) return -1;
        Need[] active=activeNeeds();
        if(useful(item)) {
            for(Need n:NEEDS)if(matches(item,n,n.level)&&success(item)>=0&&success(item)<MIN_DUST_SUCCESS)return 110;
            for(Need n:active) for(int level=1;level<=n.level;level++)
                if(matches(item,n,level)) return owned(n)>=goal(n)?90:20;
            return 100; // future phase books
        }
        Tier tier=dustTier(item);
        if(tier!=null) {
            for(Need n:active) if(n.tier==tier && owned(n)<goal(n)) return 30;
            return 95;
        }
        return -1;
    }
    private boolean hasDepositCandidate() {
        ItemStack[] inv=mc.thePlayer.inventory.mainInventory;
        for(int i=0;i<inv.length;i++) if(depositPriority(inv[i],i)>=0)return true;
        return false;
    }
    private void vaultTick(long now){
        ContainerChest c=vaultContainer();
        if(waitingVault){
            if(c==null){
                if(now>deadline)stop("Vault "+vaultNumber+" not recognized or unavailable; stopped without clicking.");
                return;
            }
            if(vaultReady==0){vaultReady=now+700;return;}
            if(now<vaultReady)return;
            waitingVault=false;
        }
        if(c==null){stop("Vault closed unexpectedly; rescan required.");return;}
        if(waitingTransfer){
            Slot source=c.getSlot(transferSlot);
            ItemStack left=source.getStack();
            if((left==null || left.stackSize<transferCount) && !vaultSnapshot(c).equals(vaultBefore)){
                waitingTransfer=false; vaultBooks.put(vaultNumber,copyVault(c));saveCache();
                if(retrieving){retrieving=false;mc.thePlayer.closeScreen();return;}
            }else{
                if(now>deadline)stop("Vault transfer not confirmed; stopped without retrying.");
                return;
            }
        }
        vaultBooks.put(vaultNumber,copyVault(c));saveCache();
        if(retrieving){
            if(retrieveIndex>=c.getLowerChestInventory().getSizeInventory() || !same(c.getSlot(retrieveIndex).getStack(),retrieveExpected)){stop("Vault item changed; restart to rescan.");return;}
            if(freeSlots()<1){stop("No inventory space for retrieval.");return;}
            transferSlot=retrieveIndex;transferCount=retrieveExpected.stackSize;vaultBefore=vaultSnapshot(c);waitingTransfer=true;deadline=now+4000;click(retrieveIndex,1);return;
        }
        if(scanningVaults){
            mc.thePlayer.closeScreen();
            if(vaultNumber<LAST_VAULT){requestVault(vaultNumber+1,now);return;}
            scanningVaults=false;vaultsScanned=true;return;
        }
        if(!depositing)return;
        if(freeSlots()>=VAULT_WORKSPACE || !hasDepositCandidate()){
            depositing=false;mc.thePlayer.closeScreen();
            if(freeSlots()<BUY_FREE_SLOTS)stop("Not enough workspace; protected or unrecognized items occupy inventory.");
            return;
        }
        int size=c.getLowerChestInventory().getSizeInventory();
        boolean space=false;
        for(ItemStack item:vaultBooks.get(vaultNumber))if(item==null){space=true;break;}
        if(!space){
            int next=nextVaultWithSpace(vaultNumber);
            mc.thePlayer.closeScreen();
            if(next<0){depositing=false;if(freeSlots()<BUY_FREE_SLOTS)stop("All scanned vaults are full.");return;}
            requestVault(next,now);return;
        }
        int best=-1, priority=-1;
        for(int index=0;index<36;index++){
            int i=playerSlot(c,index);if(i<0)continue;
            int p=depositPriority(c.getSlot(i).getStack(),index);
            if(p>priority){priority=p;best=i;}
        }
        if(best>=0){
            ItemStack item=c.getSlot(best).getStack();
            transferSlot=best;transferCount=item.stackSize;vaultBefore=vaultSnapshot(c);
            waitingTransfer=true;deadline=now+4000;
            mc.playerController.windowClick(c.windowId,best,0,1,mc.thePlayer);return;
        }
        depositing=false;mc.thePlayer.closeScreen();
        if(freeSlots()<BUY_FREE_SLOTS)stop("No safe items to deposit; clear inventory space.");
    }

    private boolean retrieve(int vault,int slot,ItemStack item,long now){
        if(freeSlots()<1)return false;
        retrieving=true;retrieveIndex=slot;retrieveExpected=item.copy();status="Retrieving PV "+vault;requestVault(vault,now);return true;
    }
    private Tier dustTier(ItemStack item){
        if(dust(item)<=0)return null;
        for(Tier t:Tier.values())if(name(item).startsWith(tierName(t)+" "))return t;
        return null;
    }
    private int bestDust(ItemStack[] inv,Tier tier,int deficit){
        int best=-1;
        for(int i=0;i<inv.length;i++)if(dustTier(inv[i])==tier){
            int d=dust(inv[i]), b=best<0?0:dust(inv[best]);
            if(best<0 || (d>=deficit && (b<deficit || d<b)) || (d<deficit && b<deficit && d>b))best=i;
        }
        return best;
    }
    private int containerIndex(int index){return index<9?36+index:index;}
    private int verifiedInventorySlot(int index, ItemStack expected){
        if(index<0 || index>=36 || mc.thePlayer.openContainer!=mc.thePlayer.inventoryContainer)return -1;
        // Player inventory container: hotbar 36-44, main inventory 9-35.
        int mapped=containerIndex(index);
        Slot slot=mc.thePlayer.openContainer.getSlot(mapped);
        if(slot!=null && slot.inventory==mc.thePlayer.inventory
            && slot.slotNumber==mapped && same(slot.getStack(),expected)
            && same(mc.thePlayer.inventory.mainInventory[index],expected))return mapped;
        return -1;
    }
    private static final int MIN_DUST_SUCCESS=60;
    private boolean startDust(int book,int powder,long now){
        if(mc.thePlayer.inventory.getItemStack()!=null || success(mc.thePlayer.inventory.mainInventory[book])<MIN_DUST_SUCCESS)return false;
        dustTarget=book;dustSource=powder;bookExpected=mc.thePlayer.inventory.mainInventory[book].copy();dustExpected=mc.thePlayer.inventory.mainInventory[powder].copy();
        mc.displayGuiScreen(new GuiInventory(mc.thePlayer));dustWindow=mc.thePlayer.inventoryContainer.windowId;dustPhase=1;deadline=now+5000;status="Applying dust";return true;
    }
    private void dustTick(long now){
        if(now>deadline || !(mc.currentScreen instanceof GuiInventory) || mc.thePlayer.openContainer.windowId!=dustWindow){stop("Dust transaction interrupted; inspect cursor and book.");return;}
        ItemStack[] inv=mc.thePlayer.inventory.mainInventory;ItemStack cursor=mc.thePlayer.inventory.getItemStack();
        if(dustPhase==1){
            if(cursor!=null || !same(inv[dustSource],dustExpected)||!same(inv[dustTarget],bookExpected)){stop("Dust source changed.");return;}
            // Split a single unit from a larger stack before application.
            if(dustExpected.stackSize>1){
                mc.playerController.windowClick(dustWindow,containerIndex(dustSource),0,0,mc.thePlayer);dustPhase=2;return;
            }
            click(containerIndex(dustSource),0);dustPhase=4;return;
        }
        if(dustPhase==2){
            if(!same(cursor,dustExpected))return;
            // Put one dust in a verified empty inventory slot, then return the remainder.
            int empty=-1;for(int i=0;i<36;i++)if(inv[i]==null && i!=dustSource){empty=i;break;}
            if(empty<0){stop("Need an empty slot to split dust.");return;}
            splitSlot=empty;mc.playerController.windowClick(dustWindow,containerIndex(empty),1,0,mc.thePlayer);dustPhase=3;return;
        }
        if(dustPhase==3){
            if(inv[splitSlot]==null || inv[splitSlot].stackSize!=1 || cursor==null)return;
            click(containerIndex(dustSource),0);dustSource=splitSlot;dustExpected=inv[splitSlot].copy();dustPhase=1;return;
        }
        if(dustPhase==4){
            if(!same(cursor,dustExpected)||!same(inv[dustTarget],bookExpected))return;
            if(success(inv[dustTarget])<MIN_DUST_SUCCESS){stop("Dust target below minimum success; inspect cursor.");return;}
            int target=verifiedInventorySlot(dustTarget,bookExpected);
            if(target<0){stop("Dust target slot mismatch; inspect cursor.");return;}
            click(target,0);dustPhase=5;return;
        }
        if(dustPhase==5){
            ItemStack result=inv[dustTarget];
            if(cursor==null && result!=null && name(result).equals(name(bookExpected)) && success(result)>success(bookExpected)){
                dustPhase=0;mc.thePlayer.closeScreen();return;
            }
            // Never retry an ambiguous click or drop cursor contents.
        }
    }
    private int lowerBookLevel(ItemStack b, Need n) {
        if(b==null || b.stackSize!=1 || success(b)<0)return 0;
        for(int level=1;level<n.level;level++)if(matches(b,n,level))return level;
        return 0;
    }
    private int pairScore(ItemStack a, ItemStack b, Need n) {
        int x=lowerBookLevel(a,n), y=lowerBookLevel(b,n);
        if(x==0 || y==0)return -1;
        int sum=x+y;
        return Math.min(sum,n.level)*10000-Math.max(0,sum-n.level)*1000
            +Math.min(100,success(a)+success(b));
    }
    private int splitSlot;
    private boolean planStoredWork(long now){
        ItemStack[] inv=mc.thePlayer.inventory.mainInventory;
        for(Need n:activeNeeds())if(owned(n)<goal(n)){
            for(int i=0;i<36;i++)if(matches(inv[i],n,n.level)&&success(inv[i])>=MIN_DUST_SUCCESS&&success(inv[i])<95){
                int d=bestDust(inv,n.tier,95-success(inv[i]));
                if(d>=0)return startDust(i,d,now);
                for(Map.Entry<Integer,ItemStack[]> e:vaultBooks.entrySet()){
                    int k=bestDust(e.getValue(),n.tier,95-success(inv[i]));if(k>=0)return retrieve(e.getKey(),k,e.getValue()[k],now);
                }
            }
            boolean hasDust=bestDust(inv,n.tier,95)>=0;
            for(ItemStack[] a:vaultBooks.values())hasDust|=bestDust(a,n.tier,95)>=0;
            if(hasDust)for(Map.Entry<Integer,ItemStack[]> e:vaultBooks.entrySet())for(int k=0;k<e.getValue().length;k++){
                ItemStack b=e.getValue()[k];if(matches(b,n,n.level)&&success(b)>=MIN_DUST_SUCCESS&&success(b)<95)return retrieve(e.getKey(),k,b,now);
            }
            // Find a mixed-level pair across inventory and vaults. Retrieve only one
            // book per transaction; the next planning pass sees the refreshed cache.
            List<ItemStack> candidates=new ArrayList<ItemStack>();
            List<Integer> vaults=new ArrayList<Integer>(), slots=new ArrayList<Integer>();
            for(ItemStack book:inv)if(lowerBookLevel(book,n)>0){candidates.add(book);vaults.add(0);slots.add(-1);}
            for(Map.Entry<Integer,ItemStack[]> e:vaultBooks.entrySet())for(int k=0;k<e.getValue().length;k++){
                ItemStack book=e.getValue()[k];if(lowerBookLevel(book,n)>0){candidates.add(book);vaults.add(e.getKey());slots.add(k);}
            }
            int best=-1, bestScore=-1;
            for(int i=0;i<candidates.size();i++)for(int j=i+1;j<candidates.size();j++){
                int stored=vaults.get(i)!=0?i:vaults.get(j)!=0?j:-1;
                if(stored<0)continue;
                int score=pairScore(candidates.get(i),candidates.get(j),n);
                if(score>bestScore){bestScore=score;best=stored;}
            }
            if(best>=0)return retrieve(vaults.get(best),slots.get(best),candidates.get(best),now);
        }
        return false;
    }
    // NEEDS is ordered with armor first and sword requirements last.
    private static final int ARMOR_NEED_COUNT = 22;
    private boolean armorComplete(){
        for(int i=0;i<ARMOR_NEED_COUNT;i++){
            Need n=NEEDS[i];
            if(owned(n)<goal(n))return false;
        }
        return true;
    }
    private Need[] activeNeeds(){
        return armorComplete() && (!applyArmor.getValue() || armorApplied())?NEEDS:Arrays.copyOf(NEEDS,ARMOR_NEED_COUNT);
    }
    private Tier missingTier(){
        Tier best=null;
        for(Need need:activeNeeds())if(owned(need)<goal(need) && (best==null || need.tier.cost<best.cost))best=need.tier;
        return best;
    }
    private int freeSlots(){int n=0;for(ItemStack s:mc.thePlayer.inventory.mainInventory)if(s==null)n++;return n;}
    private String snapshot(){StringBuilder b=new StringBuilder();for(ItemStack s:mc.thePlayer.inventory.mainInventory)b.append(s==null?"-":s.toString()+s.getTagCompound()).append('|');return b.toString();}
    private String name(ItemStack s){return s==null?"":clean(s.getDisplayName());}
    private String tierName(Tier t){String n=t.name().toLowerCase(Locale.ROOT);return Character.toUpperCase(n.charAt(0))+n.substring(1);}
    private int unopenedCount(Tier t){int count=0;for(ItemStack s:mc.thePlayer.inventory.mainInventory)if(mystery(s,t))count+=s.stackSize;return count;}
    private boolean mystery(ItemStack s,Tier t){return s!=null && s.getItem()==Items.book && name(s).equalsIgnoreCase(tierName(t)+" Enchantment Book (Right Click)");}
    private int openCount(Tier t){ if(t!=null)return unopenedCount(t); int n=0; for(ItemStack s:mc.thePlayer.inventory.mainInventory)if(secret(s))n+=s.stackSize; return n; }
    private boolean secret(ItemStack s){for(Tier t:Tier.values())if(name(s).equalsIgnoreCase(tierName(t)+" Secret Dust (Right Click)"))return true;return false;}
    private boolean failed(ItemStack s){return s!=null && s.getItem()==Items.gunpowder && name(s).equalsIgnoreCase("Mystery Dust") && lore(s).contains("failed bi-product");}
    private int dust(ItemStack s){
        if(s==null || (s.getItem()!=Items.sugar && s.getItem()!=Items.glowstone_dust))return -1;
        if(!name(s).matches("(?i)(Simple|Unique|Elite|Ultimate|Legendary) (Magic|Primal) Dust"))return -1;
        Matcher m=Pattern.compile("(?im)^\\+(\\d{1,3})% Success$").matcher(lore(s));
        return m.find()?Integer.parseInt(m.group(1)):-1;
    }
    private String title(){return mc.currentScreen instanceof GuiChest && mc.thePlayer.openContainer instanceof ContainerChest ? clean(((ContainerChest)mc.thePlayer.openContainer).getLowerChestInventory().getDisplayName().getUnformattedText()):"";}
    private boolean enchanter(){return title().equals("Cosmic Enchanter");}
    private int menuSlot(Tier t){
        ContainerChest c=(ContainerChest)mc.thePlayer.openContainer;
        int found=-1;
        for(int i=0;i<c.getLowerChestInventory().getSizeInventory();i++){
            ItemStack st=c.getSlot(i).getStack();
            if(!name(st).equalsIgnoreCase(tierName(t)+" Enchantment (Right Click)"))continue;
            String description=lore(st).toLowerCase(Locale.ROOT);
            if(!description.contains("16x") || !description.contains("shift"))continue;
            if(found!=-1)return -1;
            found=i;
        }
        return found;
    }
    private String job; private int phase, jobIndex, jobSecond; private ItemStack jobItem, secondItem;
    private boolean unwanted(ItemStack s){return s!=null && (s.getItem()==Items.book || s.getItem()==Items.enchanted_book) && success(s)>=0 && !useful(s) && lore(s).contains("Enchantment");}
    private int playerSlot(ContainerChest c,int index){int i=c.getLowerChestInventory().getSizeInventory()+(index<9?27+index:index-9);return i<c.inventorySlots.size() && c.getSlot(i).inventory==mc.thePlayer.inventory?i:-1;}
    private void click(int slot,int mode){mc.playerController.windowClick(mc.thePlayer.openContainer.windowId,slot,0,mode,mc.thePlayer);}
    private void startJob(String j,int index,int second,long now){job=j;phase=0;jobIndex=index;jobSecond=second;jobItem=mc.thePlayer.inventory.mainInventory[index].copy();secondItem=second<0?null:mc.thePlayer.inventory.mainInventory[second].copy();transactionDetail="opening GUI";deadline=now+12000;mc.thePlayer.sendChatMessage(j.equals("trash")?"/trash":j.equals("tinker")?"/tinkerer":"/alchemist");}
    private boolean same(ItemStack a,ItemStack b){return a!=null && b!=null && ItemStack.areItemStacksEqual(a,b);}
    private final List<ItemStack> tinkerInputs = new ArrayList<ItemStack>();
    private int tinkerSource = -1, tinkerRewardBefore, tinkerRewardExpected;
    private ItemStack tinkerPending;
    private boolean tinkerInputsMatch(ContainerChest c, List<ItemStack> expected) {
        List<ItemStack> remaining = new ArrayList<ItemStack>(expected);
        int size=c.getLowerChestInventory().getSizeInventory();
        for(int i=1;i<size;i++) if(i%9<4) {
            ItemStack st=c.getSlot(i).getStack(); if(st==null)continue;
            int match=-1;
            for(int k=0;k<remaining.size();k++)if(same(st,remaining.get(k))){match=k;break;}
            if(match<0)return false;
            remaining.remove(match);
        }
        return remaining.isEmpty();
    }
    private void tinkerTick(long now) {
        if(phase==9){
            if(openCount(null)-tinkerRewardBefore<tinkerRewardExpected)return;
            if(title().contains("Cosmic Tinkerer") && !tinkerInputsMatch((ContainerChest)mc.thePlayer.openContainer,Collections.<ItemStack>emptyList()))return;
            trace("Tinkerer confirmed: "+tinkerInputs.size()+" book slots recycled");
            job=null;if(mc.currentScreen instanceof GuiChest)mc.thePlayer.closeScreen();return;
        }
        if(!title().contains("Cosmic Tinkerer"))return;
        ContainerChest c=(ContainerChest)mc.thePlayer.openContainer;
        int size=c.getLowerChestInventory().getSizeInventory();
        if(mc.thePlayer.inventory.getItemStack()!=null){stop("Tinkerer cursor is not empty.");return;}
        if(phase==0){
            tinkerInputs.clear();tinkerPending=null;tinkerSource=-1;
            if(!tinkerInputsMatch(c,tinkerInputs)){stop("Tinkerer already contains items.");return;}
            phase=1;
        }
        if(tinkerPending!=null){
            List<ItemStack> expected=new ArrayList<ItemStack>(tinkerInputs);expected.add(tinkerPending);
            if(mc.thePlayer.inventory.mainInventory[tinkerSource]!=null || !tinkerInputsMatch(c,expected))return;
            tinkerInputs.add(tinkerPending);tinkerPending=null;tinkerSource=-1;deadline=now+12000;
        }
        if(!tinkerInputsMatch(c,tinkerInputs)){stop("Unexpected Tinkerer input contents.");return;}
        int free=0;
        for(int i=1;i<size;i++)if(i%9<4 && !c.getSlot(i).getHasStack())free++;
        if(free>0)for(int i=0;i<36;i++){
            ItemStack st=mc.thePlayer.inventory.mainInventory[i];
            if(!unwanted(st)||st.stackSize!=1)continue;
            int slot=playerSlot(c,i);
            if(slot<0||!same(c.getSlot(slot).getStack(),st)){stop("Tinkerer source changed.");return;}
            tinkerPending=st.copy();tinkerSource=i;deadline=now+12000;
            transactionDetail="loading Tinkerer book "+(tinkerInputs.size()+1);trace("Recycling "+name(st)+" ("+success(st)+"% success)");click(slot,1);return;
        }
        if(tinkerInputs.isEmpty()){stop("No safe single-book Tinkerer inputs.");return;}
        for(ItemStack st:tinkerInputs)if(protectedBook(st)||!unwanted(st)){
            stop("Protected or unrecognized book in Tinkerer: "+name(st)+"; trade not accepted.");return;
        }
        for(int i=1;i<size;i++)if(i%9<4 && protectedBook(c.getSlot(i).getStack())){
            stop("Required book detected in Tinkerer; trade not accepted.");return;
        }
        int rewards=0;
        for(int i=0;i<size;i++)if(i%9>4){ItemStack st=c.getSlot(i).getStack();if(secret(st))rewards+=st.stackSize;}
        if(rewards<tinkerInputs.size() || !name(c.getSlot(0).getStack()).equalsIgnoreCase("Click to ACCEPT Trade")){
            transactionDetail="waiting for all Secret Dust rewards and accept button";return;
        }
        tinkerRewardBefore=openCount(null);tinkerRewardExpected=rewards;
        trace("Accepting Tinkerer batch: "+tinkerInputs.size()+" books, "+rewards+" dust");
        phase=9;deadline=now+12000;transactionDetail="waiting for batch rewards";click(0,0);
    }
    private int trashSource, trashBefore, trashMoved;
    private ItemStack trashPending;
    private int trashCount(ContainerChest c) {
        int count=0;
        for(int i=0;i<c.getLowerChestInventory().getSizeInventory();i++) {
            ItemStack st=c.getSlot(i).getStack();
            if(st==null)continue;
            if(!failed(st))return -1;
            count+=st.stackSize;
        }
        return count;
    }
    private void trashTick(long now) {
        if(!title().equals("Disposal")) {
            if(phase!=0)stop("Disposal GUI closed unexpectedly; inspect inventory.");
            return;
        }
        ContainerChest c=(ContainerChest)mc.thePlayer.openContainer;
        if(mc.thePlayer.inventory.getItemStack()!=null){stop("Disposal cursor is not empty.");return;}
        int count=trashCount(c);
        if(count<0){stop("Unexpected non-Mystery Dust in Disposal; inspect GUI.");return;}
        if(phase==0) {
            if(count!=0){stop("Disposal already contains items; inspect GUI.");return;}
            trashPending=null;trashMoved=0;phase=1;
        }
        if(trashPending!=null) {
            ItemStack remaining=mc.thePlayer.inventory.mainInventory[trashSource];
            int removed=trashPending.stackSize;
            if(remaining!=null) {
                ItemStack expected=trashPending.copy();expected.stackSize=remaining.stackSize;
                if(!same(expected,remaining)||remaining.stackSize>trashPending.stackSize){stop("Disposal source changed unexpectedly.");return;}
                removed-=remaining.stackSize;
            }
            if(removed<=0||count!=trashBefore+removed)return;
            trashMoved+=removed;trashPending=null;deadline=now+12000;
        }
        if(count!=trashMoved){stop("Disposal contents changed unexpectedly.");return;}
        boolean free=false;
        for(int i=0;i<c.getLowerChestInventory().getSizeInventory();i++)if(!c.getSlot(i).getHasStack()){free=true;break;}
        if(free)for(int i=0;i<36;i++) {
            ItemStack st=mc.thePlayer.inventory.mainInventory[i];
            if(!failed(st))continue;
            int slot=playerSlot(c,i);
            if(slot<0||!same(c.getSlot(slot).getStack(),st)){stop("Disposal source changed.");return;}
            trashPending=st.copy();trashSource=i;trashBefore=count;
            deadline=now+12000;transactionDetail="loading Mystery Dust batch";click(slot,1);return;
        }
        if(trashMoved==0){stop("No verified Mystery Dust to dispose of.");return;}
        trace("Disposing batch: "+trashMoved+" Mystery Dust");
        mc.thePlayer.closeScreen();job=null;trashPending=null;
    }
    private void jobTick(long now){
        if(now>deadline){stop("Timed out in "+job+" phase "+phase+": "+transactionDetail+"; inspect GUI before restarting.");return;}
        if(job.equals("tinker")){tinkerTick(now);return;}
        if(job.equals("trash")){trashTick(now);return;}
        if(phase==9){
            if(job.equals("alchemy")) {
                if(matchingCount(exchangeOutput)<=exchangeBefore)return;
                if(title().equals("Cosmic Alchemist")) {
                    ContainerChest open=(ContainerChest)mc.thePlayer.openContainer;
                    if(sameBook(open.getSlot(3).getStack(),jobItem)||sameBook(open.getSlot(5).getStack(),secondItem))return;
                }
                xpSpent+=exchangeCost; trace("Alchemist confirmed: "+name(exchangeOutput));
            } else if(snapshot().equals(before))return;
            job=null; if(mc.currentScreen instanceof GuiChest)mc.thePlayer.closeScreen();return;
        }
        String t=title(); boolean expected=job.equals("trash")?t.equals("Disposal"):job.equals("tinker")?t.contains("Cosmic Tinkerer"):t.equals("Cosmic Alchemist");
        if(!expected){transactionDetail="waiting for GUI; current title="+t;return;}
        ContainerChest c=(ContainerChest)mc.thePlayer.openContainer;int size=c.getLowerChestInventory().getSizeInventory();
        if(phase==0){
            // Do not operate on an existing trade or exchange.
            if(job.equals("alchemy") && (c.getSlot(3).getHasStack()||c.getSlot(5).getHasStack())){stop("Alchemist already contains items.");return;}
            int slot=playerSlot(c,jobIndex);if(slot<0||!same(c.getSlot(slot).getStack(),jobItem)){stop("Source changed.");return;}
            click(slot,1);phase=1;deadline=now+10000;transactionDetail="waiting for first input";return;
        }
        if(phase==1){
            if(same(mc.thePlayer.inventory.mainInventory[jobIndex],jobItem))return;
            if(!sameBook(c.getSlot(3).getStack(),jobItem)){transactionDetail="first input not verified: "+name(c.getSlot(3).getStack());return;}
            int slot=playerSlot(c,jobSecond);if(slot<0||!same(c.getSlot(slot).getStack(),secondItem)){stop("Second book changed.");return;}click(slot,1);phase=2;deadline=now+10000;return;
        }
        if(phase==2){
            if(!sameBook(c.getSlot(3).getStack(),jobItem)||!sameBook(c.getSlot(5).getStack(),secondItem)){transactionDetail="input mismatch: "+name(c.getSlot(3).getStack())+" / "+name(c.getSlot(5).getStack());return;}
            ItemStack output=c.getSlot(13).getStack(); boolean valid=false;
            for(Need n:NEEDS){
                int a=lowerBookLevel(jobItem,n), b=lowerBookLevel(secondItem,n);
                // The server preview is authoritative; require a genuine upgrade.
                if(a>0 && b>0 && success(output)>=0)
                    for(int lev=Math.max(a,b)+1;lev<=Math.min(n.level,a+b);lev++)
                        if(matches(output,n,lev))valid=true;
            }
            ItemStack confirm=c.getSlot(22).getStack();
            String confirmation=name(confirm)+"\n"+lore(confirm);
            Matcher cost=EXCHANGE_COST.matcher(confirmation);
            if(!valid){transactionDetail="invalid output: "+name(output);return;}
            if(!confirmation.toUpperCase(Locale.ROOT).contains("CLICK TO EXCHANGE")){transactionDetail="missing exchange button: "+name(confirm);return;}
            if(!cost.find()){transactionDetail="unrecognized exchange cost: "+confirmation.replace('\n',' ');return;}
            int price=Integer.parseInt(cost.group(1).replace(",",""));
            if(!transactionXP(now)){transactionDetail="waiting for exact XP";if(!ensureXP(now))return;}
            if(exactXP<price){
                if(!autoGrind.getValue()){stop("Not enough XP for exchange.");return;}
                resumeCost=price; recoveryA=jobItem.copy(); recoveryB=secondItem.copy(); recoveryDeadline=now+6000;
                job=null;mc.thePlayer.closeScreen();return;
            }
            if(mc.thePlayer.inventory.getItemStack()!=null){stop("Alchemist cursor is not empty.");return;}
            exchangeOutput=output.copy();exchangeBefore=matchingCount(exchangeOutput);exchangeCost=price;
            before=snapshot();invalidateXP();phase=9;deadline=now+10000;transactionDetail="waiting for upgraded book "+name(output);
            trace("Confirming Alchemist slot 22: "+name(output)+" for "+price+" XP");click(22,0);
        }
    }
    private boolean openingBook;
    private int hotbarPhase, hotbarSource, hotbarTarget;
    private boolean stagingSecret;
    private int stagedCount;
    private long hotbarDeadline;
    private ItemStack hotbarExpected, hotbarDisplaced;
    private boolean sameOrEmpty(ItemStack a, ItemStack b) {
        return a == null ? b == null : same(a,b);
    }
    private boolean stageable(ItemStack item, boolean dust) {
        if(dust)return secret(item);
        for(Tier t:Tier.values())if(mystery(item,t))return true;
        return false;
    }
    private boolean protectedSlot(int slot) {
        for(int k:armorSlots)if(k==slot)return true;
        return false;
    }
    private int stagingTarget() {
        ItemStack[] inv=mc.thePlayer.inventory.mainInventory;
        // Prefer occupied slots: preserve empty inventory space for book results.
        for(int j=0;j<9;j++)if(!protectedSlot(j) && inv[j]!=null
                && (unwanted(inv[j]) || failed(inv[j]) || success(inv[j])>=0)
                && !stageable(inv[j],false) && !stageable(inv[j],true))return j;
        for(int j=0;j<9;j++)if(!protectedSlot(j)&&inv[j]==null)return j;
        return -1;
    }
    private void prepareSwap(int source,int target,long now) {
        ItemStack[] inv=mc.thePlayer.inventory.mainInventory;
        hotbarSource=source;hotbarTarget=target;hotbarExpected=inv[source].copy();
        hotbarDisplaced=inv[target]==null?null:inv[target].copy();
        hotbarPhase=1;hotbarDeadline=now+5000L;
    }
    private void hotbarTick(long now) {
        if(now > hotbarDeadline || !(mc.currentScreen instanceof GuiInventory)
                || mc.thePlayer.openContainer != mc.thePlayer.inventoryContainer
                || mc.thePlayer.inventory.getItemStack()!=null) {
            stop("Hotbar swap interrupted; inspect inventory. No retry.");return;
        }
        ItemStack[] inv=mc.thePlayer.inventory.mainInventory;
        if(hotbarPhase==1){
            if(protectedSlot(hotbarSource)||protectedSlot(hotbarTarget)
                    || !same(inv[hotbarSource],hotbarExpected) || !sameOrEmpty(inv[hotbarTarget],hotbarDisplaced)) {
                stop("Hotbar swap inputs changed; no swap sent.");return;
            }
            mc.playerController.windowClick(mc.thePlayer.inventoryContainer.windowId,
                    containerIndex(hotbarSource),hotbarTarget,2,mc.thePlayer);
            hotbarPhase=2;return;
        }
        if(!same(inv[hotbarTarget],hotbarExpected) || !sameOrEmpty(inv[hotbarSource],hotbarDisplaced))return;
        stagedCount++;
        int source=-1;
        for(int i=9;i<36;i++)if(!protectedSlot(i)&&stageable(inv[i],stagingSecret)){source=i;break;}
        int target=stagingTarget();
        if(source>=0 && target>=0 && stagedCount<9){
            prepareSwap(source,target,now);
            status="Staging "+stagedCount+" stacks in hotbar";
            return;
        }
        int lastTarget=hotbarTarget;
        hotbarPhase=0;
        mc.thePlayer.closeScreen();
        queuedHotbar=lastTarget;
    }
    private int queuedHotbar=-1;
    private boolean openItem(int i,long now){
        ItemStack s=mc.thePlayer.inventory.mainInventory[i];
        if(i>=9){
            if(mc.currentScreen!=null || mc.thePlayer.inventory.getItemStack()!=null || s==null || protectedSlot(i)){
                stop("Inventory unavailable for hotbar swap.");return false;}
            stagingSecret=secret(s);stagedCount=0;
            int hot=stagingTarget();
            // If every safe slot holds the other kind of unopened item, swap one
            // to make progress; subsequent staging never displaces unopened items.
            if(hot<0)for(int j=0;j<9;j++)if(!protectedSlot(j)&&stageable(mc.thePlayer.inventory.mainInventory[j],!stagingSecret)){hot=j;break;}
            if(hot<0)for(int j=0;j<9;j++)if(!protectedSlot(j) && j!=mc.thePlayer.inventory.currentItem && mc.thePlayer.inventory.mainInventory[j]!=null && !(mc.thePlayer.inventory.mainInventory[j].getItem() instanceof net.minecraft.item.ItemArmor) && !stageable(mc.thePlayer.inventory.mainInventory[j],stagingSecret)){hot=j;break;}
            if(hot<0){stop("No safe hotbar slot for opening.");return false;}
            prepareSwap(i,hot,now);
            mc.displayGuiScreen(new GuiInventory(mc.thePlayer));
            status="Opening inventory to stage stacks";return true;
        }
        openTier=null;for(Tier t:Tier.values())if(mystery(s,t))openTier=t;
        openingBook=openTier!=null;openBefore=openCount(openTier);
        before=snapshot();waitingOpen=true;deadline=now+4000;mc.thePlayer.inventory.currentItem=i;mc.playerController.sendUseItem(mc.thePlayer,mc.theWorld,s);return true;
    }
    @EventImpl public void onGameTick(GameTickEvent event){
        if(mc.thePlayer==null || mc.theWorld==null)return;
        long now=System.currentTimeMillis(); if(now<nextAction)return;
        nextAction=now+350;
        if(aura==null)captureAura();
        if(mc.thePlayer.isDead){auraOff();stop("Player died.");return;}
        if(!cacheLoaded)loadCache();
        if(recoveryA!=null){
            auraOff();
            boolean a=false,b=false; int first=-1;
            ItemStack[] items=mc.thePlayer.inventory.mainInventory;
            for(int i=0;i<items.length;i++)if(same(items[i],recoveryA)){a=true;first=i;break;}
            for(int i=0;i<items.length;i++)if(i!=first && same(items[i],recoveryB)){b=true;break;}
            if(a&&b&&mc.currentScreen==null){recoveryA=recoveryB=null;beginGrind(resumeCost,false);}
            else if(now>recoveryDeadline)stop("Alchemist inputs not returned; inspect inventory.");
            return;
        }
        if(grinding){grindTick(now);return;}
        auraOff();
        if(hotbarPhase!=0){hotbarTick(now);return;}
        if(queuedHotbar>=0){
            if(mc.currentScreen!=null)return;
            int target=queuedHotbar;queuedHotbar=-1;
            if(!same(mc.thePlayer.inventory.mainInventory[target],hotbarExpected) || mc.thePlayer.inventory.getItemStack()!=null){stop("Hotbar item changed before use.");return;}
            openItem(target,now);return;
        }
        if(armorPhase!=0){armorTick(now);return;}
        if(dustPhase!=0){dustTick(now);return;}
        if(job!=null){status=job;jobTick(now);return;}
        if(scanningVaults || depositing || retrieving){vaultTick(now);return;}
        if(!vaultsScanned){
            if(mc.currentScreen!=null)return;
            scanningVaults=true;requestVault(FIRST_VAULT,now);return;
        }
        if(waitingOpen || waitingPurchase){
            if(!waitingPurchase && snapshot().equals(before)){if(now>deadline)stop("No inventory confirmation; stopped to avoid repeated purchases. Check GUI and server chat.");return;}
            if(waitingPurchase){
                int received=unopenedCount(selected)-purchaseBefore;
                if(now-purchaseSent<1000L)return;
                if(received!=BUY_BATCH){if(now>deadline)stop("Bulk purchase: expected 16, received "+received+". No retry; check server chat and manual shift-click.");return;}
                trace("Bulk purchase confirmed: 16x "+selected);
                xpSpent+=selected.batchCost();
            }
            if(waitingOpen){
                int consumed=openBefore-openCount(openTier);
                if(consumed<=0){if(now>deadline)stop("Opening did not consume a book or dust; inspect inventory.");return;}
                if(openingBook)booksOpened+=consumed;
            }
            waitingOpen=waitingPurchase=false;
            if(enchanter())mc.thePlayer.closeScreen();
            return;
        }
        if(waitingMenu){
            if(!enchanter()){if(now>deadline)stop("Enchanter menu not recognized.");return;}
            if(!transactionXP(now)){if(!ensureXP(now))return;}
            waitingMenu=false;
            int slot=menuSlot(selected);
            if(slot<0){stop("Cannot uniquely identify "+selected+" purchase slot.");return;}
            if(freeSlots()<BUY_FREE_SLOTS){mc.thePlayer.closeScreen();return;}
            if(exactXP<selected.batchCost()){mc.thePlayer.closeScreen();beginGrind(selected.batchCost(),false);return;}
            if(mc.thePlayer.inventory.getItemStack()!=null){stop("Enchanter cursor is not empty.");return;}
            purchaseBefore=unopenedCount(selected); before=snapshot(); invalidateXP(); waitingPurchase=true; purchaseSent=now;deadline=now+10000;
            // Vanilla 1.8.9 QUICK_MOVE: left button (0), shift-click mode (1).
            status="Shift-buying 16x "+selected+" (slot "+slot+")";
            trace("Bulk click: window="+mc.thePlayer.openContainer.windowId+" slot="+slot+" button=0 mode=1 tier="+selected+" cost="+selected.batchCost());
            mc.playerController.windowClick(mc.thePlayer.openContainer.windowId,slot,0,1,mc.thePlayer);
            return;
        }
        if(mc.currentScreen!=null)return;
        ItemStack[] inv=mc.thePlayer.inventory.mainInventory;
        if(!selectArmorTargets())return;
        // Fill first; defer maintenance until space runs low, targets are met,
        // or the next purchase cannot be afforded.
        selected=missingTier();
        int unopened=-1;
        for(int i=0;i<36 && unopened<0;i++)for(Tier t:Tier.values())
            if(mystery(inv[i],t)){unopened=i;break;}
        if(!processingBatch){
            if(unopened>=0 && freeSlots()>=OPEN_FREE_SLOTS){
                status="Opening books ("+freeSlots()+" free)";openItem(unopened,now);return;
            }
            if(unopened>=0 || freeSlots()<BUY_FREE_SLOTS || selected==null){
                processingBatch=true;
            }else{
                if(!ensureXP(now))return;
                if(exactXP<selected.batchCost())processingBatch=true;
            }
        }
        if(processingBatch){
            status="Processing full batch";
            // Finish opening every Secret Dust stack before bulk disposal.
            int pendingSecret=-1;
            for(int i=0;i<36;i++)if(secret(inv[i])){pendingSecret=i;break;}
            if(pendingSecret>=0 && freeSlots()>=OPEN_FREE_SLOTS){
                status="Opening all Secret Dust ("+openCount(null)+" remaining)";
                openItem(pendingSecret,now);return;
            }
            // Recycle all unwanted books before disposal so their rewards join the batch.
            for(int i=0;i<36;i++)if(unwanted(inv[i])){startJob("tinker",i,-1,now);return;}
            if(pendingSecret<0)for(int i=0;i<36;i++)if(failed(inv[i])){startJob("trash",i,-1,now);return;}
            int first=-1, second=-1, bestPair=-1;
            for(Need n:activeNeeds())if(owned(n)<goal(n))for(int i=0;i<36;i++){
                if(lowerBookLevel(inv[i],n)==0)continue;
                for(int j=i+1;j<36;j++){
                    int score=pairScore(inv[i],inv[j],n);
                    if(score>bestPair){bestPair=score;first=i;second=j;}
                }
            }
            if(first>=0){if(!ensureXP(now))return;startJob("alchemy",first,second,now);return;}
            if(pendingSecret>=0){
                // No opening space: store useful books/dust rather than trash early.
                int next=nextVaultWithSpace(0);
                if(next<0){stop("No space to open remaining Secret Dust; clear inventory or vault space.");return;}
                depositing=true;requestVault(next,now);return;
            }
            if(planArmor(now))return;
            if(freeSlots()>=3 && planStoredWork(now))return;
            // Only use vaults after local recycling/combining/application.
            if(freeSlots()<BUY_FREE_SLOTS){
                int next=nextVaultWithSpace(0);
                if(next<0){stop("All scanned vaults are full.");return;}
                depositing=true;requestVault(next,now);return;
            }
            processingBatch=false;
            if(unopened>=0 && freeSlots()>=OPEN_FREE_SLOTS){status="Opening remaining books";openItem(unopened,now);return;}
        }
        selected=missingTier();
        if(selected==null){
            if(applyArmor.getValue() && !armorApplied()){
            stop("Armor books collected; missing eligible Protection IV / Unbreaking III inventory targets, or application is pending.");return;}
            if(continuous.getValue() && !applyArmor.getValue()){targetSets++;selected=missingTier();}
            else if(grindAfter.getValue() && autoGrind.getValue()){beginGrind(0,true);return;}
            else{stop("All qualifying books collected.");return;}
        }
        if(freeSlots()<BUY_FREE_SLOTS){
            int next=nextVaultWithSpace(0);
            if(next<0){stop("All scanned vaults are full.");return;}
            depositing=true;requestVault(next,now);return;
        }
        if(!ensureXP(now))return;
        if(startingBatch && autoGrind.getValue() && exactXP<(int)grindXP.getValue()){beginGrind(selected.batchCost(),false);return;}
        startingBatch=false;
        if(exactXP<selected.batchCost()){beginGrind(selected.batchCost(),false);return;}
        status=(armorComplete()?"Sword: ":"Armor: ")+"buying 16x "+selected;waitingMenu=true;deadline=now+4000;mc.thePlayer.sendChatMessage("/enchanter");
    }
}
