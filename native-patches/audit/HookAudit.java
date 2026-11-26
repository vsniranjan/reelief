// SPDX-License-Identifier: GPL-3.0-only
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction;
import com.android.tools.smali.dexlib2.iface.reference.FieldReference;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Static candidate discovery, not a patch and not evidence that blocking works.
 * Reads DEX instructions using dexlib; never searches unaligned opcode bytes.
 * Only fixed hook markers and method identities are included in the report.
 */
public final class HookAudit {
    private static final String VIEW = "Landroid/view/View;";
    private static final String GROUP = "Landroid/view/ViewGroup;";
    private static final String CONFIG = "Lcom/instagram/clips/intf/ClipsViewerConfig;";
    private static final String STORIES = "Linstagram/features/stories/fragment/ReelViewerFragment;";
    private static final String CREATE = "ClipsViewerFragment.onCreate";
    private static final String CREATE_VIEW = "ClipsViewerFragment.onCreateView";
    private static final String TAB_CREATE = "ClipsTabFragment.onCreate";
    private static final Set<String> LAUNCHES = Set.of(
            "launchClipsViewer", "launchClipsViewerModal", "launchClipsViewerForResult");
    private static final Set<String> LIFECYCLE = Set.of(
            "onAttach", "onCreate", "onCreateView", "onViewCreated", "onResume",
            "onPause", "onStop", "onDestroyView", "onDestroy");

    public static final class Report {
        public final int schema = 1;
        public final String status = "static_candidates_only";
        public final boolean playback_gate_proven = false;
        public final boolean device_gate_passed = false;
        public final Map<String, List<Map<String, Object>>> candidates = new LinkedHashMap<>();
        public final List<String> errors = new ArrayList<>();
        public int broad_tab_constructor_matches;
        public boolean stories_class_present;

        Report() {
            candidates.put("tab_bar_binder", new ArrayList<>());
            candidates.put("clips_viewer", new ArrayList<>());
            candidates.put("clips_tab_container", new ArrayList<>());
            candidates.put("launchClipsViewer", new ArrayList<>());
            candidates.put("launchClipsViewerModal", new ArrayList<>());
            candidates.put("launchClipsViewerForResult_fragment", new ArrayList<>());
            candidates.put("launchClipsViewerForResult_activity", new ArrayList<>());
        }

        void finish() {
            for (var entry : candidates.entrySet()) {
                if (entry.getValue().size() != 1) {
                    errors.add(entry.getKey() + ": expected exactly 1 candidate, found "
                            + entry.getValue().size());
                }
            }
            var viewers = candidates.get("clips_viewer");
            if (viewers.stream().anyMatch(v -> STORIES.equals(v.get("class")))) {
                errors.add("Stories viewer must never be a clips-viewer candidate");
            }
        }
    }

    private record MethodScan(Set<String> strings, Set<String> storedTypes,
                              boolean hasTabBarId) {}

    private static MethodScan scan(Method method, int tabBarId) {
        var strings = new LinkedHashSet<String>();
        var stored = new LinkedHashSet<String>();
        boolean hasTabBarId = false;
        if (method.getImplementation() != null) {
            for (var instruction : method.getImplementation().getInstructions()) {
                if (instruction instanceof ReferenceInstruction ref) {
                    if (ref.getReference() instanceof StringReference value) {
                        strings.add(value.getString());
                    }
                    if (instruction.getOpcode() == Opcode.IPUT_OBJECT
                            && ref.getReference() instanceof FieldReference field) {
                        stored.add(field.getType());
                    }
                }
                if (instruction instanceof WideLiteralInstruction literal
                        && literal.getWideLiteral() == tabBarId) {
                    hasTabBarId = true;
                }
            }
        }
        return new MethodScan(strings, stored, hasTabBarId);
    }

    private static String signature(Method method) {
        var builder = new StringBuilder(method.getDefiningClass()).append("->")
                .append(method.getName()).append('(');
        method.getParameterTypes().forEach(builder::append);
        return builder.append(')').append(method.getReturnType()).toString();
    }

    private static Map<String, Object> candidate(String dex, ClassDef cls, Method method) {
        var item = new LinkedHashMap<String, Object>();
        item.put("dex", dex);
        item.put("class", cls.getType());
        item.put("superclass", cls.getSuperclass());
        if (method != null) {
            item.put("method", signature(method));
            item.put("registers", method.getImplementation().getRegisterCount());
        } else {
            var lifecycle = new ArrayList<String>();
            for (var m : cls.getMethods()) {
                if (LIFECYCLE.contains(m.getName())) lifecycle.add(signature(m));
            }
            lifecycle.sort(String::compareTo);
            item.put("lifecycle_methods", lifecycle);
        }
        return item;
    }

    static void inspectClass(Report report, String dex, ClassDef cls, int tabBarId) {
        var markers = new LinkedHashSet<String>();
        report.stories_class_present |= STORIES.equals(cls.getType());
        for (var method : cls.getMethods()) {
            var info = scan(method, tabBarId);
            var parameters = method.getParameterTypes().stream().map(CharSequence::toString).toList();
            // Match lifecycle markers in their corresponding lifecycle methods,
            // not a shared string table or unrelated logger.
            if ("onCreate".equals(method.getName()) && info.strings.contains(CREATE)) {
                markers.add(CREATE);
            }
            if ("onCreateView".equals(method.getName()) && info.strings.contains(CREATE_VIEW)) {
                markers.add(CREATE_VIEW);
            }
            if ("onCreate".equals(method.getName()) && info.strings.contains(TAB_CREATE)) {
                markers.add(TAB_CREATE);
            }
            boolean binder = cls.getType().startsWith("LX/")
                    && "<init>".equals(method.getName())
                    && parameters.equals(List.of(VIEW))
                    && info.storedTypes.containsAll(Set.of(VIEW, GROUP));
            if (binder) {
                report.broad_tab_constructor_matches++;
                if (info.hasTabBarId) {
                    report.candidates.get("tab_bar_binder").add(candidate(dex, cls, method));
                }
            }
            if ("V".equals(method.getReturnType())
                    && parameters.contains(CONFIG)) {
                for (String name : LAUNCHES) {
                    if (info.strings.contains(name)) {
                        String key = name;
                        if (name.equals("launchClipsViewerForResult")) {
                            String first = parameters.getFirst();
                            if (first.equals("Landroidx/fragment/app/Fragment;")) {
                                key += "_fragment";
                            } else if (first.equals("Landroidx/fragment/app/FragmentActivity;")) {
                                key += "_activity";
                            } else {
                                report.errors.add("Unrecognized result launcher signature: " + signature(method));
                                continue;
                            }
                        }
                        report.candidates.get(key).add(candidate(dex, cls, method));
                    }
                }
            }
        }
        if (markers.containsAll(Set.of(CREATE, CREATE_VIEW))) {
            report.candidates.get("clips_viewer").add(candidate(dex, cls, null));
        }
        if (markers.contains(TAB_CREATE)) {
            report.candidates.get("clips_tab_container").add(candidate(dex, cls, null));
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException("usage: HookAudit input.apk tab_bar_resource_id");
        }
        int tabBarId = Integer.decode(args[1]);
        if (tabBarId == 0) throw new IllegalArgumentException("tab_bar resource ID must be nonzero");
        var report = new Report();
        var container = DexFileFactory.loadDexContainer(new File(args[0]), Opcodes.getDefault());
        for (String name : container.getDexEntryNames().stream().sorted().toList()) {
            var dex = container.getEntry(name).getDexFile();
            for (var cls : dex.getClasses()) inspectClass(report, name, cls, tabBarId);
        }
        report.finish();
        System.out.println(new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(report));
        if (!report.errors.isEmpty()) System.exit(2);
    }
}
