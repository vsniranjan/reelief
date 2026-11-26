// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import org.w3c.dom.Element

private const val original = "com.instagram.android"
private const val clone = "com.instagram.android.reelsblocker"
private const val extension = "Ldev/niranjan/reelblocker/prototype/PrototypeUi;"
private const val preferences = "Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;"
private const val bridge = "Ldev/niranjan/reelblocker/prototype/ReeliefBridge457;"
private const val bundle = "Landroid/os/Bundle;"
private const val view = "Landroid/view/View;"
private const val fragment = "Landroidx/fragment/app/Fragment;"
private const val activity = "Landroidx/fragment/app/FragmentActivity;"
private const val config = "Lcom/instagram/clips/intf/ClipsViewerConfig;"
private const val session = "Lcom/instagram/common/session/UserSession;"
private const val igFragment = "LX/08Fy;"
private const val blockedFragment = "Ldev/niranjan/reelblocker/prototype/BlockedFragment457;"
private const val list = "Ljava/util/List;"
private const val pager = "Landroidx/viewpager2/widget/ViewPager2;"
private const val clipsPager = "LX/0CBZ;"
private val target = Compatibility(
    name = "Instagram", packageName = original, targets = listOf(AppTarget(version = "457.0.0.55.73")),
)

// Based on FeurStagram's ClonePatch at revision 14e8973b5224fcfc10590485ff99087f4d547f6e.
val personalClone = resourcePatch(name = "Reel Blocker clone") {
    compatibleWith(target)
    var dex: BytecodePatchContext? = null
    dependsOn(bytecodePatch { execute { dex = this } })
    execute {
        val replacements = linkedMapOf(original to clone)
        document("AndroidManifest.xml").use { document ->
            val manifest = document.documentElement
            if (manifest.getAttribute("package") != original) throw PatchException("Unexpected input package")
            manifest.setAttribute("package", clone)

            fun elements(tag: String): List<Element> {
                val nodes = manifest.getElementsByTagName(tag)
                return (0 until nodes.length).map { nodes.item(it) as Element }
            }
            val declaredPermissions = elements("permission").mapNotNull { element ->
                val name = element.getAttribute("android:name")
                if (!name.startsWith("$original.")) return@mapNotNull null
                val renamed = clone + name.removePrefix(original)
                element.setAttribute("android:name", renamed)
                replacements[name] = renamed
                name
            }.toSet()
            elements("uses-permission").forEach { element ->
                val name = element.getAttribute("android:name")
                if (name in declaredPermissions) element.setAttribute("android:name", replacements.getValue(name))
            }
            elements("provider").forEach { element ->
                val authorities = element.getAttribute("android:authorities")
                if (authorities.isBlank()) return@forEach
                val renamed = authorities.split(';').joinToString(";") { authority ->
                    val value = if (authority.startsWith("$original.")) clone + authority.removePrefix(original)
                                else "${clone}_$authority"
                    replacements[authority] = value
                    value
                }
                element.setAttribute("android:authorities", renamed)
            }
            // WaitingForStringsActivity reads ApplicationInfo.labelRes on first
            // launch. A literal application label makes that resource ID zero.
            // Brand the launcher alias and preserve the original application label.
            val launcher = elements("activity-alias").singleOrNull {
                it.getAttribute("android:name") == "$original.activity.MainTabActivity"
            } ?: throw PatchException("Expected the original launcher alias")
            launcher.setAttribute("android:label", "Reelief")

            val app = elements("application").singleOrNull()
                ?: throw PatchException("Expected one application to host Reelief preferences")
            val settings = document.createElement("provider")
            settings.setAttribute("android:name", "dev.niranjan.reelblocker.prototype.ReeliefPreferences")
            settings.setAttribute("android:authorities", "$clone.reelief.preferences")
            settings.setAttribute("android:exported", "false")
            app.appendChild(settings)
        }
        val context = dex ?: throw PatchException("Missing bytecode context for clone")
        context.classDefForEach { clazz ->
            val mutableClass by lazy { context.mutableClassDefBy(clazz) }
            clazz.methods.forEach { method ->
                val mutable by lazy { mutableClass.methods.single { it == method } }
                method.implementation?.instructions?.forEachIndexed instructions@{ index, instruction ->
                    val value = ((instruction as? ReferenceInstruction)?.reference as? StringReference)
                        ?.string ?: return@instructions
                    val renamed = replacements[value] ?: return@instructions
                    mutable.replaceInstruction(index, BuilderInstruction31c(
                        Opcode.CONST_STRING_JUMBO, (instruction as OneRegisterInstruction).registerA,
                        ImmutableStringReference(renamed),
                    ))
                }
            }
        }
        dex = null
    }
}

private fun BytecodePatchContext.method(owner: String, name: String, vararg parameters: String) =
    exactMethod(owner, name, "V", *parameters)

private fun BytecodePatchContext.exactMethod(
    owner: String,
    name: String,
    result: String,
    vararg parameters: String,
) =
    mutableClassDefBy(owner).methods.singleOrNull {
        it.name == name && it.returnType == result && it.parameterTypes.map(CharSequence::toString) == parameters.toList()
    } ?: throw PatchException("Expected one $owner->$name match in the exact 457 input")

private fun MutableMethod.guardSingle(argument: String, argumentType: String, blocked: String) {
    val originalStart = implementation?.instructions?.firstOrNull()
        ?: throw PatchException("Missing original instructions for $name")
    val allow = if (argumentType == bundle) "allowsSingleFromBundle" else "allowsSingle"
    val guard = """
        invoke-static/range {$argument .. $argument}, $blockedFragment->$allow($argumentType)Z
        move-result v0
        if-nez v0, :original
        ${blocked.trimIndent()}
    """.trimIndent()
    addInstructionsWithLabels(0, guard, ExternalLabel("original", originalStart))
}

private fun MutableMethod.blockLaunch(activityParameter: String, configParameter: String, configType: String = config) =
    guardSingle(configParameter, configType, """
        invoke-static/range {$activityParameter .. $activityParameter}, $extension->showBlocked(Landroid/app/Activity;)V
        return-void
    """)

private fun MutableMethod.whenReelsLimited(instructions: String) {
    val originalStart = implementation?.instructions?.firstOrNull()
        ?: throw PatchException("Missing original instructions for $name")
    addInstructionsWithLabels(0, """
        invoke-static {}, $preferences->limitReels()Z
        move-result v0
        if-eqz v0, :original
        ${instructions.trimIndent()}
    """.trimIndent(), ExternalLabel("original", originalStart))
}

val reelEntryPrototype = bytecodePatch(name = "Reels 457 entry prototype") {
    compatibleWith(target)
    extendWith("extensions/prototype.mpe")
    execute {
        // A05 supplies both the initial tab list and its refresh after changes.
        // Filter at that shared source so the pager and controller agree on indexes.
        val tabList = exactMethod("LX/00zK;", "A05", list, session, "Z")
        val tabCode = tabList.implementation ?: throw PatchException("Main tab source has no implementation")
        val tabReturns = tabCode.instructions.mapIndexedNotNull { index, instruction ->
            if (instruction.opcode == Opcode.RETURN_OBJECT) index to (instruction as OneRegisterInstruction).registerA
            else null
        }
        if (tabReturns.isEmpty()) throw PatchException("Main tab source has no list return")
        for ((index, register) in tabReturns.asReversed()) {
            tabList.replaceInstruction(index, "invoke-static/range {v$register .. v$register}, $extension->withoutReelsTab($list)$list")
            tabList.addInstructions(index + 1, "move-result-object v$register\nreturn-object v$register")
        }

        val binder = method("LX/01yW;", "<init>", view)
        val code = binder.implementation ?: throw PatchException("Navbar binder has no implementation")
        if (code.instructions.none { it is WideLiteralInstruction && it.wideLiteral == 0x7f0b4099L })
            throw PatchException("Navbar binder resource anchor changed")
        val exit = code.instructions.indices.filter { code.instructions[it].opcode == Opcode.RETURN_VOID }
            .singleOrNull() ?: throw PatchException("Expected one navbar constructor exit")
        binder.addInstructions(exit, "invoke-static/range {p1 .. p1}, $extension->hideTab($view)V")

        method("LX/01Za;", "A0E", view, activity, config, session, "Z", "Z", "Z").blockLaunch("p1", "p2")
        method("LX/02yd;", "A0t", activity, config, session).blockLaunch("p0", "p1")
        method("LX/02yd;", "A0s", activity, config, session).blockLaunch("p0", "p1")
        method("LX/02yd;", "A0v", activity, config, session, "I").blockLaunch("p0", "p1")
        // Direct deep-link dispatcher bypasses the usual ClipsViewerConfig launchers.
        method("LX/0Spy;", "A02", bundle, activity, session).blockLaunch("p1", "p0", bundle)
        method("LX/01Za;", "A0K", fragment, config, session, "I", "Z").guardSingle("p2", config, """
            invoke-virtual/range {p1 .. p1}, $fragment->getActivity()$activity
            move-result-object v0
            invoke-static {v0}, $extension->showBlocked(Landroid/app/Activity;)V
            return-void
        """)
        // Some routes hand a clips fragment directly to the navigator. Substitute
        // a normal IgFragment before either original viewer initializes a player.
        exactMethod("LX/0AHC;", "A04", igFragment, bundle, session).guardSingle("p1", bundle, """
            invoke-static/range {p1 .. p2}, $blockedFragment->create($bundle$session)$igFragment
            move-result-object v0
            return-object v0
        """)
        exactMethod("LX/0AHC;", "A06", igFragment, session).whenReelsLimited("""
            const/4 v0, 0x0
            move-object/from16 v1, p1
            invoke-static {v0, v1}, $blockedFragment->create($bundle$session)$igFragment
            move-result-object v0
            return-object v0
        """.trimIndent())

        // Clip navigation is native, so disable the pager's input as it binds and
        // keep it disabled when Instagram later requests a change in scroll state.
        val bind = method("LX/0AHG;", "A0k", "Landroid/os/BaseBundle;", view, "LX/00ky;",
            "LX/0AHG;", "LX/0Nta;", "LX/0Diu;", "LX/0AL1;")
        val binding = bind.implementation!!.instructions.withIndex().singleOrNull { entry ->
            if (entry.value.opcode != Opcode.IPUT_OBJECT) return@singleOrNull false
            val field = (entry.value as ReferenceInstruction).reference as? FieldReference
            field?.definingClass == clipsPager && field.name == "A0H" && field.type == pager
        } ?: throw PatchException("Expected one clips pager assignment")
        val wrapper = (binding.value as TwoRegisterInstruction).registerB
        bind.addInstructions(binding.index + 1, "invoke-static/range {v$wrapper .. v$wrapper}, $clipsPager->A01($clipsPager)V")
        method(clipsPager, "A01", clipsPager).whenReelsLimited("""
            iget-object v2, p0, $clipsPager->A0H:$pager
            if-eqz v2, :done
            const/4 v0, 0x0
            invoke-virtual {v2, v0}, $pager->setUserInputEnabled(Z)V
            :done
            return-void
        """.trimIndent())
        // Preserve the initial seed selection. Suppress only explicit next/previous
        // commands and the native auto-advance preview path.
        method(clipsPager, "HBe", "Z").whenReelsLimited("return-void")
        method(clipsPager, "HBj").whenReelsLimited("return-void")
        method(clipsPager, "HoZ").whenReelsLimited("return-void")
    }
}

private const val feedMode = "LX/0cs3;"
private const val feedType = "LX/03cv;"
private const val homeSwitcher = "LX/0c0v;"

private fun MutableMethod.findFieldInstruction(opcode: Opcode, owner: String, name: String, type: String): Int {
    val instructions = implementation?.instructions ?: throw PatchException("Missing implementation for ${this.name}")
    return instructions.indices.singleOrNull { index ->
        val instruction = instructions[index]
        val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
        instruction.opcode == opcode && field?.definingClass == owner && field.name == name && field.type == type
    } ?: throw PatchException("Expected one $opcode for $owner->$name in ${this.name}")
}

private fun MutableMethod.loadFollowingInsteadOfForYou() {
    val index = findFieldInstruction(Opcode.SGET_OBJECT, feedType, "A0A", feedType)
    val register = (implementation!!.instructions[index] as OneRegisterInstruction).registerA
    addInstructions(index + 1, """
        invoke-static/range {v$register .. v$register}, $bridge->selectFeed($feedType)$feedType
        move-result-object v$register
    """.trimIndent())
}

val followingHome = bytecodePatch(name = "Following-only Home 457") {
    compatibleWith(target)
    execute {
        // Use the one-page variant of Instagram's own Home switcher. Keep its
        // native factory and argument setup, with the feed choice fixed before
        // the adapter creates a page.
        val factory = exactMethod("LX/06Fz;", "A00", fragment, "LX/06Fz;")
        val code = factory.implementation?.instructions ?: throw PatchException("Missing Home factory")
        val create = code.indices.singleOrNull { index ->
            val instruction = code[index]
            instruction.opcode == Opcode.NEW_INSTANCE &&
                (instruction as ReferenceInstruction).reference.toString() == homeSwitcher
        } ?: throw PatchException("Expected one native Home switcher allocation")
        if (code.getOrNull(1)?.opcode != Opcode.INVOKE_STATIC ||
            (code[1] as? ReferenceInstruction)?.reference.toString() != "LX/01ph;->A01(I)Ljava/lang/Object;" ||
            (code.getOrNull(create - 1) as? ReferenceInstruction)?.reference.toString() != "$feedMode->A02:$feedMode"
        ) throw PatchException("Home factory initialization changed")
        factory.addInstructionsWithLabels(2, """
            invoke-static {}, $preferences->followingOnly()Z
            move-result v0
            if-eqz v0, :native
            sget-object v0, $feedMode->A02:$feedMode
            goto :create
        """.trimIndent(), ExternalLabel("create", code[create]), ExternalLabel("native", code[2]))

        // The one-page variant uses the same enum field for the selected page
        // and the adapter's sole page. Change both, and replace a saved
        // Favorites selection before it can populate the Following page host.
        val createHome = method(homeSwitcher, "onCreate", bundle)
        createHome.loadFollowingInsteadOfForYou()
        val selection = createHome.findFieldInstruction(Opcode.IPUT_OBJECT, homeSwitcher, "A04", feedType)
        val store = createHome.implementation!!.instructions[selection] as TwoRegisterInstruction
        val value = store.registerA
        val receiver = store.registerB
        createHome.replaceInstruction(selection,
            "invoke-static/range {v$value .. v$value}, $bridge->selectFeed($feedType)$feedType")
        createHome.addInstructions(selection + 1, """
            move-result-object v$value
            iput-object v$value, v$receiver, $homeSwitcher->A04:$feedType
        """.trimIndent())
        exactMethod("LX/0E24;", "invoke", "Ljava/lang/Object;").loadFollowingInsteadOfForYou()
    }
}

val homeFeedAds = bytecodePatch(name = "Home feed ads 457") {
    compatibleWith(target)
    dependsOn(reelEntryPrototype)
    execute {
        val reader = exactMethod("LX/03di;", "unsafeParseFromJson", "Ljava/lang/Object;", "LX/088A;")
        val code = reader.implementation?.instructions ?: throw PatchException("Missing Home response parser")
        val parse = code.indices.singleOrNull { index ->
            val instruction = code[index]
            val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            instruction.opcode == Opcode.INVOKE_STATIC &&
                reference?.toString() == "LX/02AP;->A02(LX/08rs;)LX/02AP;"
        } ?: throw PatchException("Expected one Home feed item parse")
        val parsed = code.getOrNull(parse + 1) as? OneRegisterInstruction
        val skip = code.getOrNull(parse + 2) as? OneRegisterInstruction
        val append = (code.getOrNull(parse + 3) as? ReferenceInstruction)?.reference as? MethodReference
        if (parsed?.opcode != Opcode.MOVE_RESULT_OBJECT || skip?.opcode != Opcode.IF_EQZ ||
            skip.registerA != parsed.registerA ||
            append?.toString() != "Ljava/util/AbstractCollection;->add(Ljava/lang/Object;)Z"
        ) throw PatchException("Home feed parser no longer skips null items before insertion")
        val register = parsed.registerA
        reader.addInstructions(parse + 2, """
            invoke-static/range {v$register .. v$register}, Ldev/niranjan/reelblocker/prototype/HomeAdFilter457;->keepOrganic(LX/02AP;)LX/02AP;
            move-result-object v$register
        """.trimIndent())
    }
}
