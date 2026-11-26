// SPDX-License-Identifier: GPL-3.0-only
import com.android.tools.smali.smali.Smali;
import com.android.tools.smali.smali.SmaliOptions;
import java.util.Arrays;

/** Assembles the version-specific bridge against the CLI's bundled smali library. */
class AssembleExtension {
    public static void main(String[] args) throws Exception {
        SmaliOptions options = new SmaliOptions();
        options.apiLevel = 28;
        options.outputDexFile = args[0];
        options.jobs = 1;
        if (!Smali.assemble(options, Arrays.asList(args).subList(1, args.length))) {
            throw new IllegalStateException("Could not assemble the 457 extension bridges");
        }
    }
}
