// SPDX-License-Identifier: GPL-3.0-only
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.instruction.*;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import java.util.*;

/** Synthetic bytecode exercises false matches and ambiguous matches. */
public final class HookAuditTest {
    static final int TAB = 0x7f0b40b8;
    static final String VIEW = "Landroid/view/View;";
    static final String CONFIG = "Lcom/instagram/clips/intf/ClipsViewerConfig;";
    static int checks;

    static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    static ImmutableMethod method(String owner, String name, String returns,
                                  List<String> params, List<ImmutableInstruction> instructions) {
        var parameters = params.stream().map(p -> new ImmutableMethodParameter(p, Set.of(), null)).toList();
        return new ImmutableMethod(owner, name, parameters, returns, 1, Set.of(), Set.of(),
                new ImmutableMethodImplementation(4, instructions, List.of(), List.of()));
    }

    static ImmutableClassDef cls(String owner, ImmutableMethod... methods) {
        return new ImmutableClassDef(owner, 1, "Ljava/lang/Object;", List.of(), null,
                Set.of(), List.of(), List.of(methods));
    }

    static ImmutableInstruction string(String value) {
        return new ImmutableInstruction21c(Opcode.CONST_STRING, 0, new ImmutableStringReference(value));
    }

    static ImmutableClassDef binder(String owner, int resource) {
        return cls(owner, method(owner, "<init>", "V", List.of(VIEW), List.of(
                new ImmutableInstruction31i(Opcode.CONST, 0, resource),
                new ImmutableInstruction22c(Opcode.IPUT_OBJECT, 0, 1,
                        new ImmutableFieldReference(owner, "view", VIEW)),
                new ImmutableInstruction22c(Opcode.IPUT_OBJECT, 0, 1,
                        new ImmutableFieldReference(owner, "group", "Landroid/view/ViewGroup;")))));
    }

    static ImmutableClassDef viewer(String owner) {
        return cls(owner,
                method(owner, "onCreate", "V", List.of("Landroid/os/Bundle;"),
                        List.of(string("ClipsViewerFragment.onCreate"))),
                method(owner, "onCreateView", VIEW, List.of(),
                        List.of(string("ClipsViewerFragment.onCreateView"))));
    }

    static void inspect(HookAudit.Report report, ImmutableClassDef cls) {
        HookAudit.inspectClass(report, "fixture.dex", cls, TAB);
    }

    static HookAudit.Report complete() {
        var report = new HookAudit.Report();
        inspect(report, binder("LX/Binder;", TAB));
        inspect(report, viewer("LX/Viewer;"));
        inspect(report, cls("LX/Tab;", method("LX/Tab;", "onCreate", "V", List.of(),
                List.of(string("ClipsTabFragment.onCreate")))));
        var launchers = new ArrayList<ImmutableMethod>();
        for (String name : List.of("launchClipsViewer", "launchClipsViewerModal")) {
            launchers.add(method("LX/Launcher;", name, "V", List.of(CONFIG), List.of(string(name))));
        }
        for (String first : List.of("Landroidx/fragment/app/Fragment;",
                "Landroidx/fragment/app/FragmentActivity;")) {
            launchers.add(method("LX/Launcher;", "result", "V", List.of(first, CONFIG),
                    List.of(string("launchClipsViewerForResult"))));
        }
        inspect(report, cls("LX/Launcher;", launchers.toArray(ImmutableMethod[]::new)));
        return report;
    }

    public static void main(String[] args) {
        var report = complete();
        report.finish();
        check(report.errors.isEmpty(), "Complete unique candidates should pass static discovery: " + report.errors);
        check(!report.device_gate_passed && !report.playback_gate_proven,
                "Static candidates must never count as device/playback validation");

        report = complete();
        inspect(report, binder("LX/Unrelated;", TAB + 1));
        report.finish();
        check(report.errors.isEmpty(), "Broad constructor match without tab_bar must be excluded");
        check(report.broad_tab_constructor_matches == 2, "Track broad constructor ambiguity");

        report = complete();
        inspect(report, binder("LX/AnotherBinder;", TAB));
        report.finish();
        check(report.errors.stream().anyMatch(e -> e.startsWith("tab_bar_binder:")),
                "Ambiguous tab binders must fail discovery");

        report = new HookAudit.Report();
        inspect(report, cls("LX/StringTable;", method("LX/StringTable;", "lookup", "V", List.of(),
                List.of(string("ClipsViewerFragment.onCreate"), string("ClipsViewerFragment.onCreateView")))));
        check(report.candidates.get("clips_viewer").isEmpty(), "String tables are not lifecycle hooks");
        inspect(report, cls("LX/HalfOne;", method("LX/HalfOne;", "onCreate", "V", List.of(),
                List.of(string("ClipsViewerFragment.onCreate")))));
        inspect(report, cls("LX/HalfTwo;", method("LX/HalfTwo;", "onCreateView", VIEW, List.of(),
                List.of(string("ClipsViewerFragment.onCreateView")))));
        check(report.candidates.get("clips_viewer").isEmpty(), "Markers must identify the same class");

        report = complete();
        inspect(report, viewer("LX/OtherViewer;"));
        report.finish();
        check(report.errors.stream().anyMatch(e -> e.startsWith("clips_viewer:")),
                "Multiple viewer classes must fail discovery");

        report = new HookAudit.Report();
        inspect(report, viewer("Linstagram/features/stories/fragment/ReelViewerFragment;"));
        report.finish();
        check(report.stories_class_present, "Record Stories separately");
        check(report.errors.stream().anyMatch(e -> e.contains("Stories viewer")),
                "Stories must not be accepted as a clips hook even if marker names match");

        report = new HookAudit.Report();
        inspect(report, cls("LX/Logger;", method("LX/Logger;", "log", "V", List.of(),
                List.of(string("launchClipsViewer")))));
        check(report.candidates.get("launchClipsViewer").isEmpty(), "Logging marker alone is insufficient");

        report = complete();
        inspect(report, cls("LX/NewLauncher;", method("LX/NewLauncher;", "launch", "V", List.of(CONFIG),
                List.of(string("launchClipsViewerForResult")))));
        check(!report.errors.isEmpty(), "Unknown result-launcher signature must fail discovery");
        System.out.println("HookAudit: " + checks + " checks passed");
    }
}
