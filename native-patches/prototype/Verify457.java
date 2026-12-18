// SPDX-License-Identifier: GPL-3.0-only
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Verifies the generated DEX, independently of the Morphe success receipt. */
class Verify457 {
    private static final String UI = "Ldev/niranjan/reelblocker/prototype/PrototypeUi;";
    private static final String PANEL = "Ldev/niranjan/reelblocker/prototype/BlockedFragment457;";
    private static final String IG_FRAGMENT = "LX/08Fy;";
    private static final String BUNDLE = "Landroid/os/Bundle;";
    private static final String ACTIVITY = "Landroidx/fragment/app/FragmentActivity;";
    private static final String FRAGMENT = "Landroidx/fragment/app/Fragment;";
    private static final String CONFIG = "Lcom/instagram/clips/intf/ClipsViewerConfig;";
    private static final String SESSION = "Lcom/instagram/common/session/UserSession;";
    private static final String LIST = "Ljava/util/List;";
    private static final String VIEW = "Landroid/view/View;";
    private static final String HOME = "LX/0c0v;";
    private static final String BRIDGE = "Ldev/niranjan/reelblocker/prototype/ReeliefBridge457;";
    private static final String PREFERENCES = "Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;";
    private static final String ADS = "Ldev/niranjan/reelblocker/prototype/HomeAdFilter457;";
    private static final String REELS_ADS = "Ldev/niranjan/reelblocker/prototype/ReelsAdFilter457;";
    private static final String CLIP = "LX/075A;";
    private static final String STORY_ADS = "Ldev/niranjan/reelblocker/prototype/StoryAdFilter457;";
    private static final String MENU = "Ldev/niranjan/reelblocker/prototype/ReeliefMenu;";
    private static final String PAUSE = "Ldev/niranjan/reelblocker/prototype/ReelPause;";
    private static final String CLIPS_INPUT = "Ldev/niranjan/reelblocker/prototype/ClipsInput457;";
    private static final String FEED_ITEM = "LX/02AP;";
    private static final String SEEN_BRIDGE = "Ldev/niranjan/reelblocker/prototype/SeenPosts457;";
    private static final String SEEN = "Ldev/niranjan/reelblocker/prototype/SeenPosts;";
    private static final String HISTORY = "Ldev/niranjan/reelblocker/prototype/SeenPostHistory;";
    private static final String MEDIA = "Lcom/instagram/feed/media/Media;";
    private static final String MODULE = "LX/0Kel;";
    private static final String TEXT = "Ljava/lang/String;";
    private static final String FOLLOWING = "LX/03cv;->A0E:LX/03cv;";

    private final Map<String, ClassDef> classes = new HashMap<>();

    Verify457(File apk) throws Exception {
        var archive = DexFileFactory.loadDexContainer(apk, Opcodes.getDefault());
        Set<String> checked = Set.of("LX/04Ue;", "LX/0XUW;", "LX/0XUt;", "Ldev/niranjan/reelblocker/prototype/BrandingLabels;", "Ldev/niranjan/reelblocker/prototype/BrandingText;", "LX/08Lb;", SEEN_BRIDGE, SEEN, HISTORY, "LX/00u4;", "LX/06pO;", UI, PANEL, ADS, BRIDGE, PREFERENCES, FEED_ITEM, "LX/03di;", "LX/01Za;", "LX/02yd;", "LX/0Spy;",
                "LX/0AHC;", "LX/00zJ;", "LX/00zK;", "LX/01yW;", "LX/0AHG;", "LX/0CBZ;", "LX/01AI;",
                "LX/06Fz;", HOME, "LX/0E24;", STORY_ADS, "LX/04ot;", "LX/0GRN;", "LX/071v;", "LX/0GTN;",
                "LX/06E4;", "LX/0Bsj;", "Lcom/instagram/feed/media/MediaCache;", REELS_ADS, CLIP, "LX/0AO2;", "LX/0BwL;", MENU, PAUSE, CLIPS_INPUT, "LX/0C9m;", "LX/0Btu;");
        for (String dex : archive.getDexEntryNames()) {
            for (ClassDef clazz : archive.getEntry(dex).getDexFile().getClasses()) {
                if (checked.contains(clazz.getType()) && classes.put(clazz.getType(), clazz) != null)
                    throw new IllegalStateException("Duplicate class " + clazz.getType());
            }
        }
    }

    private ClassDef type(String name) {
        ClassDef clazz = classes.get(name);
        require(clazz != null, "Missing class " + name);
        return clazz;
    }

    private List<Instruction> code(String owner, String name, String returns, String... parameters) {
        for (Method method : type(owner).getMethods()) {
            if (method.getName().equals(name) && method.getReturnType().equals(returns)
                    && method.getParameterTypes().stream().map(CharSequence::toString).toList()
                        .equals(List.of(parameters))) {
                require(method.getImplementation() != null, "Missing implementation " + owner + name);
                List<Instruction> result = new ArrayList<>();
                method.getImplementation().getInstructions().forEach(result::add);
                return result;
            }
        }
        throw new IllegalStateException("Missing method " + owner + "->" + name);
    }

    private static void require(boolean result, String message) {
        if (!result) throw new IllegalStateException(message);
    }

    private static boolean calls(Instruction instruction, String owner, String name) {
        return instruction instanceof ReferenceInstruction ref
                && ref.getReference() instanceof MethodReference method
                && method.getDefiningClass().equals(owner) && method.getName().equals(name);
    }

    private void launcher(String owner, String name, int guardOffset, String... params) {
        List<Instruction> instructions = code(owner, name, "V", params);
        verifyAllowBranch(instructions);
        require(calls(instructions.get(guardOffset), UI, "showBlocked")
                        && instructions.get(guardOffset + 1).getOpcode() == Opcode.RETURN_VOID,
                "Reel launcher can reach its original body: " + owner + name);
        if (guardOffset == 5) {
            require(calls(instructions.get(3), FRAGMENT, "getActivity")
                        && instructions.get(4).getOpcode() == Opcode.MOVE_RESULT_OBJECT,
                    "Fragment-result launcher lost its activity lookup before the guard");
        }
    }

    private void verifyAllowBranch(List<Instruction> code) {
        require((calls(code.get(0), PANEL, "allowsSingle") || calls(code.get(0), PANEL, "allowsSingleFromBundle"))
                    && code.get(1).getOpcode() == Opcode.MOVE_RESULT
                    && code.get(2).getOpcode() == Opcode.IF_NEZ,
                "Missing conditional single-reel allow branch");
    }

    private void factory(String name, int guardOffset, String... params) {
        List<Instruction> instructions = code("LX/0AHC;", name, IG_FRAGMENT, params);
        require(calls(instructions.get(guardOffset), PANEL, "create")
                        && instructions.get(guardOffset + 1).getOpcode() == Opcode.MOVE_RESULT_OBJECT
                        && instructions.get(guardOffset + 2).getOpcode() == Opcode.RETURN_OBJECT,
                "Reel factory can reach its original body: " + name);
        if (guardOffset == 3) verifyAllowBranch(instructions);
        if (guardOffset == 5) {
            verifyFlag(instructions, 0, "limitReels");
            require(instructions.get(3).getOpcode() == Opcode.CONST_4
                        && instructions.get(4).getOpcode() == Opcode.MOVE_OBJECT_FROM16,
                    "Tab factory lost its argument setup before the guard");
        }
    }

    private static boolean references(Instruction instruction, Opcode opcode, String target) {
        return instruction.getOpcode() == opcode && instruction instanceof ReferenceInstruction reference
                && reference.getReference().toString().equals(target);
    }

    private void verifyFollowingHome() {
        var factory = code("LX/06Fz;", "A00", FRAGMENT, "LX/06Fz;");
        verifyFlag(factory, 2, "followingOnly");
        require(references(factory.get(5), Opcode.SGET_OBJECT, "LX/0cs3;->A02:LX/0cs3;")
                        && factory.get(6).getOpcode() == Opcode.GOTO,
                "Home factory does not select the native one-page mode");
        int remaining = ((OffsetInstruction) factory.get(6)).getCodeOffset();
        int target = 6;
        while (remaining > 0 && target < factory.size()) {
            remaining -= factory.get(target).getCodeUnits();
            target++;
        }
        require(remaining == 0 && target < factory.size()
                        && references(factory.get(target), Opcode.NEW_INSTANCE, HOME),
                "Home factory does not branch to the native switcher constructor");

        var home = code(HOME, "onCreate", "V", BUNDLE);
        for (String field : List.of("A04", "A05")) {
            long selectionStores = 0;
            for (int i = 1; i < home.size(); i++) {
                if (!references(home.get(i), Opcode.IPUT_OBJECT, HOME + "->" + field + ":LX/03cv;")) continue;
                require(i >= 2 && calls(home.get(i - 2), BRIDGE, "selectFeed")
                                && home.get(i - 1).getOpcode() == Opcode.MOVE_RESULT_OBJECT,
                        "One-page startup can select a non-Following feed: " + field);
                selectionStores++;
            }
            require(selectionStores == 1, "Expected one first-selection store: " + field);
        }
        var adapterPages = code("LX/0E24;", "invoke", "Ljava/lang/Object;");
        var chooseFeed = code(BRIDGE, "selectFeed", "LX/03cv;", "LX/03cv;");
        verifyFlag(chooseFeed, 0, "followingOnly");
        require(adapterPages.stream().filter(i -> calls(i, BRIDGE, "selectFeed")).count() == 1
                        && references(chooseFeed.get(3), Opcode.SGET_OBJECT, FOLLOWING),
                "The one-page adapter does not select Following");
    }

    private void verifyFlag(List<Instruction> instructions, int offset, String name) {
        require(calls(instructions.get(offset), PREFERENCES, name)
                        && instructions.get(offset + 1).getOpcode() == Opcode.MOVE_RESULT
                        && instructions.get(offset + 2).getOpcode() == Opcode.IF_EQZ,
                "Missing Reelief toggle guard: " + name);
    }

    private void verifyHomeAds() {
        var reader = code("LX/03di;", "unsafeParseFromJson", "Ljava/lang/Object;", "LX/088A;");
        int matches = 0;
        for (int i = 2; i < reader.size() - 3; i++) {
            if (!calls(reader.get(i), ADS, "keepOrganic")) continue;
            require(calls(reader.get(i - 2), FEED_ITEM, "A02")
                            && reader.get(i - 1).getOpcode() == Opcode.MOVE_RESULT_OBJECT
                            && reader.get(i + 1).getOpcode() == Opcode.MOVE_RESULT_OBJECT
                            && reader.get(i + 2).getOpcode() == Opcode.IF_EQZ
                            && calls(reader.get(i + 3), "Ljava/util/AbstractCollection;", "add"),
                    "Home ad filter must run before the native null guard and list insertion");
            int item = ((OneRegisterInstruction) reader.get(i - 1)).getRegisterA();
            require(((OneRegisterInstruction) reader.get(i + 1)).getRegisterA() == item
                            && ((OneRegisterInstruction) reader.get(i + 2)).getRegisterA() == item,
                    "The Home feed null guard must check the filtered item");
            matches++;
        }
        require(matches == 1, "Expected one Home ad filter call");

        var filter = code(ADS, "keepOrganic", FEED_ITEM, FEED_ITEM);
        verifyFlag(filter, 0, "hideAds");
        var adFields = Map.of("A13", "Lcom/instagram/model/reels/netego/Ad4adDictImpl;",
                "A0p", "LX/0OgQ;", "A10", "Lcom/instagram/feed/media/Media;");
        for (var entry : adFields.entrySet()) {
            String field = FEED_ITEM + "->" + entry.getKey() + ":" + entry.getValue();
            require(filter.stream().anyMatch(i -> references(i, Opcode.IGET_OBJECT, field)),
                    "Missing dedicated ad-unit check " + field);
            boolean exists = false;
            for (var modelField : type(FEED_ITEM).getInstanceFields())
                exists |= modelField.toString().equals(field);
            require(exists, "Missing dedicated ad-unit model field " + field);
        }
        require(filter.stream().anyMatch(i -> references(i, Opcode.INVOKE_VIRTUAL,
                        "Lcom/instagram/feed/media/Media;->A38()LX/05vO;")),
                "Missing native sponsorship metadata check");
    }

    private static int branchTarget(List<Instruction> code, int branch) {
        int address = 0;
        for (int i = 0; i < branch; i++) address += code.get(i).getCodeUnits();
        int target = address + ((OffsetInstruction) code.get(branch)).getCodeOffset();
        address = 0;
        for (int i = 0; i < code.size(); i++) {
            if (address == target) return i;
            address += code.get(i).getCodeUnits();
        }
        throw new IllegalStateException("Invalid Stories branch target");
    }

    private int storyGuard(List<Instruction> code, Opcode branchOpcode) {
        int guard = -1;
        for (int i = 0; i < code.size(); i++) {
            if (!references(code.get(i), Opcode.INVOKE_STATIC, STORY_ADS + "->shouldHide(LX/04ot;)Z")) continue;
            require(guard == -1 && code.get(i + 1).getOpcode() == Opcode.MOVE_RESULT
                            && code.get(i + 2).getOpcode() == branchOpcode
                            && ((OneRegisterInstruction) code.get(i + 1)).getRegisterA()
                               == ((OneRegisterInstruction) code.get(i + 2)).getRegisterA(),
                    "Invalid Stories ad guard");
            guard = i;
        }
        require(guard >= 0, "Missing Stories ad guard");
        return guard;
    }

    private void verifyReelsList(String owner, String name, String returns, String... args) {
        var instructions = code(owner, name, returns, args);
        require(references(instructions.get(0), Opcode.INVOKE_STATIC_RANGE,
                        REELS_ADS + "->filter(" + LIST + ")" + LIST)
                        && instructions.get(1).getOpcode() == Opcode.MOVE_RESULT_OBJECT,
                "Reels batch must be filtered before native bookkeeping: " + name);
    }

    private void verifyReelsItem(String owner, String name, String returns, String... args) {
        var instructions = code(owner, name, returns, args);
        require(references(instructions.get(0), Opcode.INVOKE_STATIC_RANGE,
                        REELS_ADS + "->shouldHide(" + CLIP + ")Z")
                        && instructions.get(1).getOpcode() == Opcode.MOVE_RESULT
                        && instructions.get(2).getOpcode() == Opcode.IF_EQZ
                        && branchTarget(instructions, 2) == (returns.equals("V") ? 4 : 5)
                        && instructions.get(returns.equals("V") ? 3 : 4).getOpcode()
                            == (returns.equals("V") ? Opcode.RETURN_VOID : Opcode.RETURN),
                "Reels ad insertion must reject before side effects: " + name);
    }

    private void verifyReelsAds() {
        var classifier = code(REELS_ADS, "shouldHide", "Z", CLIP);
        verifyFlag(classifier, 0, "hideReelsAds");
        require(calls(classifier.get(4), CLIP, "EiT") && calls(classifier.get(7), CLIP, "A0K")
                        && branchTarget(classifier, 2) == 10 && branchTarget(classifier, 3) == 10,
                "Reels classifier must preserve null/disabled items and check native sponsorship");
        require(references(code(CLIP, "EiT", "Z").get(0), Opcode.IGET_BOOLEAN, CLIP + "->A19:Z")
                        && code(CLIP, "A0K", "LX/05vO;").stream().anyMatch(i -> calls(i, MEDIA, "A38")),
                "Reels native sponsorship model changed");
        var batch = code(REELS_ADS, "filter", LIST, LIST);
        verifyFlag(batch, 0, "hideReelsAds");
        require(batch.stream().noneMatch(i -> calls(i, LIST, "remove") || calls(i, LIST, "clear"))
                        && batch.stream().anyMatch(i -> calls(i, REELS_ADS, "shouldHide"))
                        && classifier.stream().noneMatch(i -> calls(i, PREFERENCES, "limitReels")),
                "Reels ad filtering must preserve input lists and be independent of reel blocking");
        verifyReelsList("LX/0AO2;", "A0Z", "V", LIST);
        verifyReelsList("LX/0AO2;", "A0a", "V", LIST);
        verifyReelsList("LX/0AO2;", "A0c", "Z", "I", LIST);
        verifyReelsList("LX/0BwL;", "A0T", "V", LIST, "I");
        verifyReelsList("LX/0BwL;", "A0U", "V", LIST, LIST, "Z");
        verifyReelsList("LX/0BwL;", "A0V", "V", LIST, "Z");
        verifyReelsList("LX/0BwL;", "A0W", "V", LIST, "Z");
        verifyReelsItem("LX/0BwL;", "A0b", "Z", CLIP, "I");
        verifyReelsItem("LX/0BwL;", "A0c", "Z", CLIP, "I");
        verifyReelsItem("LX/0BwL;", "ENk", "Z", CLIP, "LX/0JpN;", "LX/00zD;", TEXT, "I", "Z");
        verifyReelsItem("LX/0AO2;", "A0B", "V", CLIP, "LX/0AO2;", "Z");
        verifyReelsItem("LX/0AO2;", "A0e", "Z", CLIP, CLIP);
        verifyReelsItem("LX/0AO2;", "A0f", "Z", CLIP, CLIP);
        verifyReelsItem("LX/0AO2;", "A0i", "Z", CLIP, TEXT, "I");
    }

    private void verifyStoryAds() {
        var filter = code(STORY_ADS, "shouldHide", "Z", "LX/04ot;");
        verifyFlag(filter, 0, "hideStoryAds");
        require(references(filter.get(4), Opcode.INVOKE_VIRTUAL, "LX/04ot;->EiT()Z")
                        && filter.get(6).getOpcode() == Opcode.RETURN
                        && branchTarget(filter, 2) == 7 && branchTarget(filter, 3) == 7,
                "Stories ad filter must use the native ad type and preserve null input");
        require(code("LX/04ot;", "EiT", "Z").stream().anyMatch(i ->
                        references(i, Opcode.SGET_OBJECT, "LX/04oy;->A04:LX/04oy;")),
                "Native Stories ad type changed");

        var insertion = code("LX/0GRN;", "ENj", "Ljava/lang/Integer;", "LX/0fKI;", "LX/04Ib;", "LX/05a3;", "I");
        int pool = storyGuard(insertion, Opcode.IF_NEZ);
        int reject = branchTarget(insertion, pool + 2);
        require(references(insertion.get(pool + 4), Opcode.INVOKE_STATIC, "LX/06jI;->A05(" + SESSION + "Z)Z")
                        && references(insertion.get(reject), Opcode.SGET_OBJECT, "LX/0007;->A03:Ljava/lang/Integer;")
                        && insertion.get(reject + 1).getOpcode() == Opcode.RETURN_OBJECT,
                "Stories pool insertion must return the native rejection status");

        var backing = code("LX/071v;", "A01", "V", "LX/01bQ;", "I");
        require(storyGuard(backing, Opcode.IF_EQZ) == 1
                        && references(backing.get(0), Opcode.IGET_OBJECT, "LX/01bQ;->A0b:LX/04ot;")
                        && backing.get(4).getOpcode() == Opcode.RETURN_VOID && branchTarget(backing, 3) == 5,
                "Stories backing list must reject ads before changing the list");

        var projection = code("LX/0GTN;", "A00", "V");
        int projected = storyGuard(projection, Opcode.IF_NEZ);
        require(references(projection.get(projected - 1), Opcode.IGET_OBJECT, "LX/01bQ;->A0b:LX/04ot;")
                        && branchTarget(projection, projected + 2) == projected - 11
                        && references(projection.get(projected - 11), Opcode.INVOKE_INTERFACE_RANGE,
                                      "Ljava/util/Iterator;->hasNext()Z"),
                "Stories projection must skip the ad candidate and continue its iterator");
    }

    private void verifySeenPosts() {
        var delivery = code("LX/00u4;", "A08", "Z", "LX/02Y9;", "LX/049i;", "LX/00uD;",
                "LX/03dA;", "LX/03jf;", "LX/06b8;", "Ljava/lang/Boolean;", "Ljava/lang/Boolean;",
                "Ljava/lang/Integer;", "Ljava/lang/Integer;", "Ljava/lang/Integer;", TEXT, TEXT, TEXT,
                LIST, "Lkotlin/jvm/functions/Function1;", "J", "Z", "Z");
        require(delivery.get(0).getOpcode() == Opcode.MOVE_OBJECT_FROM16
                        && delivery.get(1).getOpcode() == Opcode.MOVE_OBJECT_FROM16
                        && calls(delivery.get(2), SEEN_BRIDGE, "filter")
                        && delivery.get(3).getOpcode() == Opcode.MOVE_RESULT_OBJECT
                        && delivery.get(4).getOpcode() == Opcode.MOVE_OBJECT_16,
                "Missing incoming Following-page filter");
        int parameterBase = ((com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction)
                delivery.get(0)).getRegisterB();
        var input = (com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction) delivery.get(1);
        var output = (com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction) delivery.get(4);
        require(input.getRegisterB() == parameterBase + 15 && output.getRegisterA() == parameterBase + 15,
                "Seen filter must replace only incoming page p15");
        for (String method : List.of("A0C", "A0D")) {
            var logger = code("LX/06pO;", method, "LX/08pN;", MEDIA, MODULE, TEXT, "I", "I");
            require(calls(logger.get(0), SEEN_BRIDGE, "viewed")
                            && logger.get(0).getOpcode() == Opcode.INVOKE_STATIC_RANGE,
                    "Missing unsampled viewed-impression hook: " + method);
        }
        require(code(PREFERENCES, "onCreate", "Z").stream().anyMatch(i -> calls(i, SEEN, "initialize")),
                "Seen history must initialize at provider startup");
        var filter = code(SEEN_BRIDGE, "filter", LIST, "LX/00u4;", LIST);
        require(filter.stream().anyMatch(i -> calls(i, SEEN, "isFollowing"))
                        && filter.stream().anyMatch(i -> calls(i, SEEN, "keep"))
                        && filter.stream().anyMatch(i -> calls(i, SEEN, "beginFollowing"))
                        && filter.stream().anyMatch(i -> calls(i, MEDIA, "A6e")),
                "Seen filter must be restricted to Following and consult history");
        require(filter.stream().anyMatch(i -> calls(i, SEEN_BRIDGE, "caughtUp")),
                "All-filtered pages must replace native initial shimmer with a demarcator");
        require(calls(code("LX/04Ue;", "A01", "Z", "LX/1ABn;").get(0),
                        SEEN_BRIDGE, "suppressFooter"), "Missing caught-up footer visibility guard");
        var footer = code(SEEN_BRIDGE, "suppressFooter", "Z", "Ljava/lang/Object;");
        require(footer.stream().anyMatch(i -> calls(i, SEEN, "isFollowing"))
                        && footer.stream().anyMatch(i -> calls(i, "LX/06fC;", "A1G"))
                        && footer.stream().anyMatch(i -> calls(i, "LX/02AP;", "A0D")),
                "Footer guard must inspect the current Following adapter's terminal item");
        var empty = code(SEEN_BRIDGE, "caughtUp", "LX/02AP;");
        require(empty.stream().anyMatch(i -> references(i, Opcode.NEW_INSTANCE, "LX/04GQ;"))
                        && empty.stream().anyMatch(i -> references(i, Opcode.SGET_OBJECT, "LX/05A8;->A0I:LX/05A8;"))
                        && empty.stream().anyMatch(i -> calls(i, "LX/0041;", "<init>")),
                "Caught-up content must use the native modern end-of-feed model");
        var viewed = code(SEEN_BRIDGE, "viewed", "V", "LX/06pO;", MEDIA, MODULE, TEXT);
        require(viewed.stream().anyMatch(i -> calls(i, SEEN, "isViewed"))
                        && viewed.stream().anyMatch(i -> calls(i, MEDIA, "A6x"))
                        && viewed.stream().anyMatch(i -> calls(i, SEEN, "markViewed")),
                "Seen marking must check viewed events and normalize carousel parents");
        require(calls(code("LX/08Lb;", "A02", "V", "Ljava/lang/Object;", "J", "Ljava/lang/Object;").get(0),
                        SEEN_BRIDGE, "viewedCarousel"), "Missing native carousel viewed-impression hook");
        require(code(SEEN_BRIDGE, "viewedCarousel", "V", "LX/08Lb;", "Ljava/lang/Object;").stream()
                        .anyMatch(i -> calls(i, SEEN, "markViewed")), "Missing carousel history recording");
        type(HISTORY);
    }

    private void verifyBranding() {
        for (String owner : List.of("LX/0XUW;", "LX/0XUt;")) {
            for (String name : List.of("getString", "getText")) {
                String result = name.equals("getString") ? TEXT : "Ljava/lang/CharSequence;";
                String helper = "Ldev/niranjan/reelblocker/prototype/"
                        + (name.equals("getString") ? "BrandingLabels;" : "BrandingText;");
                var instructions = code(owner, name, result, "I");
                int returns = 0;
                for (int index = 0; index < instructions.size(); index++) {
                    if (instructions.get(index).getOpcode() != Opcode.RETURN_OBJECT) continue;
                    require(index >= 2 && calls(instructions.get(index - 2), helper,
                                    name.equals("getString") ? "label" : "text"),
                            "Unbranded template return in " + owner + name);
                    returns++;
                }
                require(returns > 0, "Missing branded template return");
            }
            require(calls(code(owner, "getString", TEXT, "I", "[Ljava/lang/Object;").get(0),
                            "Ldev/niranjan/reelblocker/prototype/BrandingText;", "format"),
                    "Branding must happen before format arguments are inserted");
        }
    }

    private void verify() {
        verifyBranding();
        verifySeenPosts();
        verifyFollowingHome();
        verifyHomeAds();
        verifyStoryAds();
        verifyReelsAds();
        verifySettings();
        for (String owner : List.of("LX/06E4;", "LX/0Bsj;")) {
            var peek = code(owner, "Gam", "Z", "Landroid/view/MotionEvent;", VIEW,
                    "LX/0C1q;", TEXT, "I");
            require(calls(peek.get(2), BRIDGE, "blockReelPeek")
                    && peek.get(4).getOpcode() == Opcode.IF_EQZ
                    && branchTarget(peek, 4) == 7
                    && peek.get(6).getOpcode() == Opcode.RETURN,
                    "Native long-press preview is not guarded: " + owner);
        }
        var peekPolicy = code(BRIDGE, "blockReelPeek", "Z", SESSION, TEXT);
        verifyFlag(peekPolicy, 0, "limitReels");
        require(peekPolicy.stream().anyMatch(i -> calls(i, MEDIA, "A7r")),
                "Peek policy must inspect the media product type");
        launcher("LX/01Za;", "A0E", 3, VIEW, ACTIVITY, CONFIG, SESSION, "Z", "Z", "Z");
        launcher("LX/02yd;", "A0t", 3, ACTIVITY, CONFIG, SESSION);
        launcher("LX/02yd;", "A0s", 3, ACTIVITY, CONFIG, SESSION);
        launcher("LX/02yd;", "A0v", 3, ACTIVITY, CONFIG, SESSION, "I");
        launcher("LX/0Spy;", "A02", 3, BUNDLE, ACTIVITY, SESSION);
        launcher("LX/01Za;", "A0K", 5, FRAGMENT, CONFIG, SESSION, "I", "Z");
        factory("A04", 3, BUNDLE, SESSION);
        factory("A06", 5, SESSION);
        verifyFlag(code(PANEL, "allowsSingle", "Z", CONFIG), 0, "limitReels");
        verifyFlag(code(PANEL, "allowsSingleFromBundle", "Z", BUNDLE), 0, "limitReels");
        var lock = code("LX/0CBZ;", "A01", "V", "LX/0CBZ;");
        require(calls(lock.get(1), CLIPS_INPUT, "track"),
                "Clips pager visibility must be tracked before the limiting guard");
        verifyFlag(lock, 2, "limitReels");
        require(calls(lock.get(8), "Landroidx/viewpager2/widget/ViewPager2;", "setUserInputEnabled")
                        && lock.get(9).getOpcode() == Opcode.RETURN_VOID,
                "Clips pager input can be re-enabled while limited");
        require(code("LX/0AHG;", "A0k", "V", "Landroid/os/BaseBundle;", VIEW, "LX/00ky;",
                        "LX/0AHG;", "LX/0Nta;", "LX/0Diu;", "LX/0AL1;").stream()
                        .anyMatch(instruction -> calls(instruction, "LX/0CBZ;", "A01")),
                "Clips pager lock not attached at binding");
        for (String name : List.of("HBe", "HBj", "HoZ")) {
            String[] parameters = name.equals("HBe") ? new String[] {"Z"} : new String[0];
            var navigation = code("LX/0CBZ;", name, "V", parameters);
            verifyFlag(navigation, 0, "limitReels");
            require(navigation.get(3).getOpcode() == Opcode.RETURN_VOID,
                    "Unblocked programmatic reel navigation: " + name);
        }
        require(IG_FRAGMENT.equals(type(PANEL).getSuperclass()), "Blocked fragment has the wrong base class");
        require(code(PANEL, "onCreateView", VIEW, "Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", BUNDLE)
                        .stream().anyMatch(instruction -> calls(instruction, UI, "createBlockedView")),
                "Blocked fragment does not create the blocked screen");
        var tabs = code("LX/00zK;", "A05", LIST, SESSION, "Z");
        int filteredReturns = 0;
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).getOpcode() != Opcode.RETURN_OBJECT) continue;
            require(i >= 2 && calls(tabs.get(i - 2), UI, "withoutReelsTab")
                            && tabs.get(i - 1).getOpcode() == Opcode.MOVE_RESULT_OBJECT,
                    "Tab list has an unfiltered return");
            filteredReturns++;
        }
        require(filteredReturns > 0, "Tab list has no verified return");
        var binder = code("LX/01yW;", "<init>", "V", VIEW);
        require(binder.stream().anyMatch(instruction -> calls(instruction, UI, "hideTab")),
                "Navbar constructor has no view guard");
        System.out.println("Verified Reelief settings, reel pause, template branding, seen-post delivery/view hooks, Following Home, Home, Reels and Stories ad filters, six launch guards, two factory guards, blocked view, and "
                + filteredReturns + " tab-list returns in the APK DEX");
    }

    private void verifySettings() {
        var floatingGate = code("LX/01AI;", "A01", "Z", SESSION);
        int floatingOverrides = 0;
        for (int i = 2; i + 1 < floatingGate.size(); i++) {
            if (!calls(floatingGate.get(i), PREFERENCES, "floatingNavigation")) continue;
            require(calls(floatingGate.get(i - 2), "Lcom/facebook/mobileconfig/factory/MobileConfigUnsafeContext;", "BNi")
                            && floatingGate.get(i - 1).getOpcode() == Opcode.MOVE_RESULT
                            && floatingGate.get(i + 1).getOpcode() == Opcode.MOVE_RESULT
                            && ((OneRegisterInstruction) floatingGate.get(i - 1)).getRegisterA()
                                == ((OneRegisterInstruction) floatingGate.get(i + 1)).getRegisterA(),
                    "Floating navbar must override only the native experiment result");
            floatingOverrides++;
        }
        require(floatingOverrides == 1, "Missing or duplicate floating navbar override");
        String group = "Lcom/instagram/common/ui/base/IgLinearLayout;";
        long modern = code("LX/0C9m;", "A03", "V", "Landroid/app/Activity;", "Landroid/content/Context;",
                SESSION, group, group, "LX/0CEz;", LIST, "Lkotlin/jvm/functions/Function1;")
                .stream().filter(i -> calls(i, MENU, "bindProfileMenu")).count();
        long legacy = code("LX/0Btu;", "Ahx", "V", "LX/01pF;")
                .stream().filter(i -> calls(i, MENU, "bindProfileMenu")).count();
        require(modern == 1 && legacy == 2, "Missing the profile menu long-press routes");
        require("Landroid/app/Activity;".equals(type(MENU).getSuperclass()), "Settings must be an Activity");
        require(code(PREFERENCES, "limitReels", "Z").stream().anyMatch(i -> calls(i, PAUSE, "remainingMillis"))
                        && code(PAUSE, "remainingMillis", "J").stream()
                            .anyMatch(i -> calls(i, "Landroid/os/SystemClock;", "elapsedRealtime")),
                "Blocking must use the monotonic pause deadline");
        require(code(PREFERENCES, "hideTab", "Z").stream().anyMatch(i -> calls(i, PREFERENCES, "limitReels"))
                        && code("LX/00zJ;", "<init>", "V", "Landroid/content/Intent;", BUNDLE, ACTIVITY,
                                SESSION, "LX/03I0;", "LX/00qF;", "LX/08oT;").stream()
                            .anyMatch(i -> calls(i, PAUSE, "trackNavigation"))
                        && code(PAUSE, "checkExpiry", "V").stream()
                            .anyMatch(i -> calls(i, PAUSE, "refreshNavigation"))
                        && code(PAUSE, "refreshNavigation", "Z").stream()
                            .anyMatch(i -> calls(i, "Landroid/app/Activity;", "startActivity"))
                        && code(PAUSE, "refreshNavigation", "Z").stream()
                            .anyMatch(i -> calls(i, PAUSE, "hasVisibleReel")),
                "Pause transitions must restore and rebuild native Reels tab navigation");
        require(calls(code("LX/00zJ;", "A0a", "V", "LX/03ec;", TEXT, "Z").get(0), UI, "blocksTab")
                        && calls(code("LX/00zJ;", "A0Z", "V", "LX/03ec;", "LX/03ec;",
                            "Ljava/lang/Integer;").get(0), UI, "blocksTab"),
                "Direct selection and swipe destinations must reject blocked Reels");
        require(code(CLIPS_INPUT, "run", "V").stream()
                        .anyMatch(i -> calls(i, "Landroidx/viewpager2/widget/ViewPager2;", "setUserInputEnabled")),
                "Missing pager lock on pause expiry");
    }

    public static void main(String[] args) throws Exception {
        new Verify457(new File(args[0])).verify();
    }
}
