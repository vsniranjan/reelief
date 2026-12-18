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
internal val target = Compatibility(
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
            val controls = document.createElement("activity")
            controls.setAttribute("android:name", "dev.niranjan.reelblocker.prototype.ReeliefMenu")
            controls.setAttribute("android:theme", "@android:style/Theme.Material.NoActionBar")
            controls.setAttribute("android:exported", "false")
            app.appendChild(controls)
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

        val controller = exactMethod("LX/00zJ;", "<init>", "V", "Landroid/content/Intent;",
            bundle, activity, session, "LX/03I0;", "LX/00qF;", "LX/08oT;")
        val controllerExit = controller.implementation!!.instructions.indices.single {
            controller.implementation!!.instructions[it].opcode == Opcode.RETURN_VOID
        }
        controller.addInstructions(controllerExit, """
            invoke-static/range {p3 .. p3}, Ldev/niranjan/reelblocker/prototype/ReelPause;->trackNavigation(Landroid/app/Activity;)V
        """.trimIndent())

        // Tab selection is also reachable through the native horizontal pager.
        // Guard both the controller's direct requests and the pager's destination callback.
        for ((name, destination, args) in listOf(
            Triple("A0a", "p1", arrayOf("LX/03ec;", "Ljava/lang/String;", "Z")),
            Triple("A0Z", "p2", arrayOf("LX/03ec;", "LX/03ec;", "Ljava/lang/Integer;")),
        )) {
            val select = exactMethod("LX/00zJ;", name, "V", *args)
            val start = select.implementation!!.instructions.first()
            select.addInstructionsWithLabels(0, """
                invoke-static/range {$destination .. $destination}, $extension->blocksTab(Ljava/lang/Enum;)Z
                move-result v0
                if-eqz v0, :original
                return-void
            """.trimIndent(), ExternalLabel("original", start))
        }

        val binder = method("LX/01yW;", "<init>", view)
        val code = binder.implementation ?: throw PatchException("Navbar binder has no implementation")
        if (code.instructions.none { it is WideLiteralInstruction && it.wideLiteral == 0x7f0b4099L })
            throw PatchException("Navbar binder resource anchor changed")
        val exit = code.instructions.indices.filter { code.instructions[it].opcode == Opcode.RETURN_VOID }
            .singleOrNull() ?: throw PatchException("Expected one navbar constructor exit")
        binder.addInstructions(exit, "invoke-static/range {p1 .. p1}, $extension->hideTab($view)V")

        // This shared gate selects the native floating tab bar at startup and
        // adjusts its content inset. Override just the experiment result, so
        // native device eligibility and temporary screen-specific styles remain intact.
        val floatingGate = exactMethod("LX/01AI;", "A01", "Z", session)
        val floatingCode = floatingGate.implementation!!.instructions
        val floatingQuery = floatingCode.indices.singleOrNull {
            (floatingCode[it] as? ReferenceInstruction)?.reference.toString() ==
                "Lcom/facebook/mobileconfig/factory/MobileConfigUnsafeContext;->BNi(J)Z"
        } ?: throw PatchException("Expected one native floating tab bar experiment query")
        if (floatingCode.take(floatingQuery).none {
                it is WideLiteralInstruction && it.wideLiteral == 0x81138d000c6d0fL
            }) throw PatchException("Floating tab bar experiment identifier changed")
        val floatingResult = floatingCode.getOrNull(floatingQuery + 1) as? OneRegisterInstruction
        if (floatingResult?.opcode != Opcode.MOVE_RESULT)
            throw PatchException("Floating tab bar experiment result changed")
        val floatingRegister = floatingResult.registerA
        floatingGate.addInstructions(floatingQuery + 2, """
            invoke-static/range {v$floatingRegister .. v$floatingRegister}, $preferences->floatingNavigation(Z)Z
            move-result v$floatingRegister
        """.trimIndent())

        // The modern profile toolbar identifies its own menu with a dedicated
        // model. On the older toolbar, reuse the profile-only debug long press.
        val bindMenu = "Ldev/niranjan/reelblocker/prototype/ReeliefMenu;->bindProfileMenu($view)V"
        val image = "Lcom/instagram/common/ui/base/IgLinearLayout;"
        val profileBar = method("LX/0C9m;", "A03", "Landroid/app/Activity;", "Landroid/content/Context;",
            session, image, image, "LX/0CEz;", list, "Lkotlin/jvm/functions/Function1;")
        val profile = profileBar.implementation!!.instructions
        val menuType = profile.indices.singleOrNull {
            profile[it].opcode == Opcode.INSTANCE_OF &&
                (profile[it] as ReferenceInstruction).reference.toString() == "LX/0CFx;"
        } ?: throw PatchException("Expected one native profile menu model")
        val menuImage = profile[menuType + 4] as? OneRegisterInstruction
        if (menuImage?.opcode != Opcode.MOVE_RESULT_OBJECT ||
            (profile[menuType + 3] as? ReferenceInstruction)?.reference.toString() !=
            "LX/0C9m;->A00(Landroid/content/Context;${session}LX/0CEz;LX/0Lj1;)Landroid/widget/ImageView;")
            throw PatchException("Profile menu image binding changed")
        profileBar.addInstructions(menuType + 5, "invoke-static {v${menuImage.registerA}}, $bindMenu")

        val legacyBar = method("LX/0Btu;", "Ahx", "LX/01pF;")
        val legacy = legacyBar.implementation!!.instructions
        val direct = legacy.indices.singleOrNull {
            legacy[it].opcode == Opcode.IPUT_OBJECT &&
                (legacy[it] as ReferenceInstruction).reference.toString() == "LX/0Btu;->A02:$view"
        } ?: throw PatchException("Expected one legacy profile menu image")
        val alternate = legacy.indices.singleOrNull {
            legacy[it].opcode == Opcode.CHECK_CAST &&
                (legacy[it] as ReferenceInstruction).reference.toString() ==
                "Lcom/instagram/profile/ui/fadeinfollowbutton/FadeInFollowButton;" &&
                (legacy.getOrNull(it - 1) as? ReferenceInstruction)?.reference.toString() ==
                "LX/01pF;->A0f(${view}LX/0H7W;LX/01pF;Z)V"
        } ?: throw PatchException("Expected one alternate legacy profile menu image")
        val directImage = legacy[direct - 1] as? OneRegisterInstruction
        if (directImage?.opcode != Opcode.MOVE_RESULT_OBJECT ||
            directImage.registerA != (legacy[direct] as TwoRegisterInstruction).registerA)
            throw PatchException("Legacy profile menu binding changed")
        val legacyHooks = listOf(direct to directImage.registerA,
            alternate to (legacy[alternate] as OneRegisterInstruction).registerA)
        for ((index, register) in legacyHooks.sortedByDescending { it.first }) {
            legacyBar.addInstructions(index, "invoke-static {v$register}, $bindMenu")
        }

        // Both generations of the native peek controller receive the complete
        // touch stream here, before a long-press timer or popup is created.
        for ((owner, sessionField) in listOf("LX/06E4;" to "A0T", "LX/0Bsj;" to "A0U")) {
            val peek = exactMethod(owner, "Gam", "Z", "Landroid/view/MotionEvent;", view,
                "LX/0C1q;", "Ljava/lang/String;", "I")
            val start = peek.implementation!!.instructions.first()
            peek.addInstructionsWithLabels(0, """
                iget-object v0, p0, $owner->$sessionField:$session
                move-object/from16 v1, p4
                invoke-static {v0, v1}, $bridge->blockReelPeek(${session}Ljava/lang/String;)Z
                move-result v0
                if-eqz v0, :original
                const/4 v0, 0x0
                return v0
            """.trimIndent(), ExternalLabel("original", start))
        }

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
        val updatePager = method(clipsPager, "A01", clipsPager)
        updatePager.whenReelsLimited("""
            iget-object v2, p0, $clipsPager->A0H:$pager
            if-eqz v2, :done
            const/4 v0, 0x0
            invoke-virtual {v2, v0}, $pager->setUserInputEnabled(Z)V
            :done
            return-void
        """.trimIndent())
        // Track visibility even when limiting is already on (e.g. a shared
        // reel opened while the previous tab rebuild is still pending).
        updatePager.addInstructions(0, """
            iget-object v2, p0, $clipsPager->A0H:$pager
            invoke-static {v2}, Ldev/niranjan/reelblocker/prototype/ClipsInput457;->track($pager)V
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

val reelsAds = bytecodePatch(name = "Reels ads 457") {
    compatibleWith(target)
    dependsOn(reelEntryPrototype)
    execute {
        val item = "LX/075A;"
        val filter = "Ldev/niranjan/reelblocker/prototype/ReelsAdFilter457;"
        val nativeAd = exactMethod(item, "EiT", "Z").implementation!!.instructions
        if (nativeAd.size != 2 || (nativeAd.first() as? ReferenceInstruction)?.reference.toString()
                != "$item->A19:Z") throw PatchException("Reels sponsored flag changed")
        val metadata = exactMethod(item, "A0K", "LX/05vO;").implementation!!.instructions
        if (metadata.none { (it as? ReferenceInstruction)?.reference.toString() ==
                "Lcom/instagram/feed/media/Media;->A38()LX/05vO;" })
            throw PatchException("Reels sponsorship metadata changed")

        fun filterList(owner: String, name: String, returns: String, parameter: Int, vararg args: String) {
            exactMethod(owner, name, returns, *args).addInstructions(0, """
                invoke-static/range {p$parameter .. p$parameter}, $filter->filter($list)$list
                move-result-object p$parameter
            """.trimIndent())
        }
        // Filter whole batches before IDs, positions and notification counts are computed.
        filterList("LX/0AO2;", "A0Z", "V", 1, list)
        filterList("LX/0AO2;", "A0a", "V", 1, list)
        filterList("LX/0AO2;", "A0c", "Z", 2, "I", list)

        filterList("LX/0BwL;", "A0T", "V", 1, list, "I")
        filterList("LX/0BwL;", "A0U", "V", 1, list, list, "Z")
        filterList("LX/0BwL;", "A0U", "V", 2, list, list, "Z")
        filterList("LX/0BwL;", "A0V", "V", 1, list, "Z")
        filterList("LX/0BwL;", "A0W", "V", 1, list, "Z")

        fun rejectItem(owner: String, name: String, returns: String, parameter: Int, vararg args: String) {
            val method = exactMethod(owner, name, returns, *args)
            val implementation = method.implementation!!
            val parameterWords = args.sumOf { if (it == "J" || it == "D") 2 else 1 } +
                if ((method.accessFlags and 0x8) == 0) 1 else 0
            if (implementation.registerCount <= parameterWords)
                throw PatchException("No scratch register for Reels ad guard: $owner->$name")
            val rejection = if (returns == "V") "return-void" else "const/4 v0, 0x0\nreturn v0"
            method.addInstructionsWithLabels(0, """
                invoke-static/range {p$parameter .. p$parameter}, $filter->shouldHide($item)Z
                move-result v0
                if-eqz v0, :organic_reel
                $rejection
            """.trimIndent(), ExternalLabel("organic_reel", implementation.instructions.first()))
        }
        // Single insertion, capability insertion, and replacement routes.
        rejectItem("LX/0BwL;", "A0b", "Z", 1, item, "I")
        rejectItem("LX/0BwL;", "A0c", "Z", 1, item, "I")
        rejectItem("LX/0BwL;", "ENk", "Z", 1, item, "LX/0JpN;", "LX/00zD;", "Ljava/lang/String;", "I", "Z")
        rejectItem("LX/0AO2;", "A0B", "V", 0, item, "LX/0AO2;", "Z")
        rejectItem("LX/0AO2;", "A0e", "Z", 2, item, item)
        rejectItem("LX/0AO2;", "A0f", "Z", 2, item, item)
        rejectItem("LX/0AO2;", "A0i", "Z", 1, item, "Ljava/lang/String;", "I")
    }
}

val storyAds = bytecodePatch(name = "Stories ads 457") {
    compatibleWith(target)
    dependsOn(reelEntryPrototype)
    execute {
        val reel = "LX/04ot;"
        val story = "LX/01bQ;"
        val storyReel = "$story->A0b:$reel"
        val hide = "Ldev/niranjan/reelblocker/prototype/StoryAdFilter457;->shouldHide($reel)Z"
        val adType = exactMethod(reel, "EiT", "Z").implementation!!.instructions
        if (adType.none { it.opcode == Opcode.SGET_OBJECT &&
                (it as? ReferenceInstruction)?.reference.toString() == "LX/04oy;->A04:LX/04oy;" })
            throw PatchException("Missing Stories ADS_REEL type check")

        // Decline paid pool entries through the native rejection path before
        // the inserter changes indexes, records delivery, or notifies the adapter.
        val inserter = exactMethod("LX/0GRN;", "ENj", "Ljava/lang/Integer;", "LX/0fKI;", "LX/04Ib;", "LX/05a3;", "I")
        val insertion = inserter.implementation!!.instructions
        val gate = insertion.indices.singleOrNull {
            (insertion[it] as? ReferenceInstruction)?.reference.toString() == "LX/06jI;->A05(${session}Z)Z"
        } ?: throw PatchException("Expected one Stories pool insertion gate")
        val rejection = insertion[gate + 3]
        val reelLoad = insertion.take(gate).filterIsInstance<TwoRegisterInstruction>().singleOrNull {
            it.opcode == Opcode.IGET_OBJECT && (it as? ReferenceInstruction)?.reference.toString() == storyReel
        }
        if (reelLoad?.registerA != 6 || insertion[gate - 1].opcode != Opcode.IGET_BOOLEAN ||
            (insertion[gate - 1] as TwoRegisterInstruction).registerA != 0 ||
            (rejection as? ReferenceInstruction)?.reference.toString() != "LX/0007;->A03:Ljava/lang/Integer;" ||
            insertion[gate + 4].opcode != Opcode.RETURN_OBJECT)
            throw PatchException("Stories pool insertion rejection path changed")
        inserter.addInstructionsWithLabels(gate - 1, """
            invoke-static {v6}, $hide
            move-result v0
            if-nez v0, :reject_ad
        """.trimIndent(), ExternalLabel("reject_ad", rejection))

        // Other viewer routes can add models directly to the backing list.
        val append = exactMethod("LX/071v;", "A01", "V", story, "I")
        val backing = append.implementation!!
        if (backing.registerCount != 11 || (backing.instructions.first() as? ReferenceInstruction)
                ?.reference.toString() != "LX/071v;->A04:Ljava/util/concurrent/ConcurrentHashMap;")
            throw PatchException("Stories backing list insertion changed")
        append.addInstructionsWithLabels(0, """
            iget-object v0, p1, $storyReel
            invoke-static {v0}, $hide
            move-result v0
            if-eqz v0, :append_story
            return-void
        """.trimIndent(), ExternalLabel("append_story", backing.instructions.first()))

        // The projection has its own list and ID maps. Skip the candidate at
        // the iterator so all of those structures use the same set of stories.
        val project = method("LX/0GTN;", "A00")
        val projection = project.implementation!!.instructions
        val readReel = projection.indices.singleOrNull {
            (projection[it] as? ReferenceInstruction)?.reference.toString() == storyReel
        } ?: throw PatchException("Expected one Stories pool projection model read")
        val loop = projection[readReel - 10]
        if (loop.opcode != Opcode.INVOKE_INTERFACE_RANGE ||
            (loop as? ReferenceInstruction)?.reference.toString() != "Ljava/util/Iterator;->hasNext()Z" ||
            (projection[readReel] as? TwoRegisterInstruction)?.registerA != 3 ||
            (projection[readReel + 1] as? ReferenceInstruction)?.reference.toString() != "LX/04ot;->A0o:LX/01MJ;")
            throw PatchException("Stories pool projection iterator changed")
        project.addInstructionsWithLabels(readReel + 1, """
            invoke-static {v3}, $hide
            move-result v0
            if-nez v0, :next_story
        """.trimIndent(), ExternalLabel("next_story", loop))
    }
}

val hideSeenFollowingPosts = bytecodePatch(name = "Hide seen Following posts 457") {
    compatibleWith(target)
    dependsOn(reelEntryPrototype)
    execute {
        val seenBridge = "Ldev/niranjan/reelblocker/prototype/SeenPosts457;"
        val media = "Lcom/instagram/feed/media/Media;"
        val module = "LX/0Kel;"
        val text = "Ljava/lang/String;"
        val logger = "LX/06pO;"
        val loader = "LX/00u4;"
        fun requireField(owner: String, name: String, type: String) {
            val matches = mutableClassDefBy(owner).fields.count { it.name == name && it.type == type }
            if (matches != 1) throw PatchException("Expected one $owner->$name:$type for seen posts")
        }
        requireField("LX/04GQ;", "A0C", text)
        requireField("LX/04GQ;", "A0F", text)
        requireField("LX/04GQ;", "A0G", text)
        requireField("LX/05A8;", "A0I", "LX/05A8;")
        method("LX/08Cl;", "<init>", text)
        method("LX/0041;", "<init>", "LX/04GQ;", "LX/05A8;")
        method("LX/02AP;", "<init>", "LX/09sq;", "LX/05A8;", text)
        requireField(loader, "A03", session)
        requireField(loader, "A05", module)
        requireField(logger, "A00", session)
        requireField(session, "userId", text)
        requireField(media, "A0C", text)
        requireField("LX/02AP;", "A0y", media)
        exactMethod(media, "A6x", text)
        val published = exactMethod(media, "A6e", "Ljava/lang/Long;")
        if (published.implementation?.instructions?.none {
                (it as? ReferenceInstruction)?.reference.toString() == "taken_at"
            } != false) throw PatchException("Post publication timestamp anchor changed")

        val deliver = exactMethod(loader, "A08", "Z", "LX/02Y9;", "LX/049i;", "LX/00uD;",
            "LX/03dA;", "LX/03jf;", "LX/06b8;", "Ljava/lang/Boolean;", "Ljava/lang/Boolean;",
            "Ljava/lang/Integer;", "Ljava/lang/Integer;", "Ljava/lang/Integer;", text, text, text,
            list, "Lkotlin/jvm/functions/Function1;", "J", "Z", "Z")
        val deliveryCode = deliver.implementation ?: throw PatchException("Missing Home delivery body")
        if (deliveryCode.registerCount - 21 < 2 || deliveryCode.instructions.none {
                (it as? ReferenceInstruction)?.reference.toString() == "FeedLoader.loadFeedItems"
            }) throw PatchException("Home delivery signature or resource anchor changed")
        // p15 is the incoming page, not the adapter's currently visible list.
        // Original locals are uninitialized at entry; use low registers for the
        // non-contiguous high-register parameters, then replace only the page.
        deliver.addInstructions(0, """
            move-object/from16 v0, p0
            move-object/from16 v1, p15
            invoke-static {v0, v1}, $seenBridge->filter($loader$list)$list
            move-result-object v0
            move-object/16 p15, v0
        """.trimIndent())

        requireField("LX/06eT;", "A00", "LX/0jtN;")
        requireField("LX/06eT;", "A02", "LX/0jtN;")
        requireField("LX/06bG;", "A0d", module)
        exactMethod("LX/06fC;", "A1G", list)
        exactMethod("LX/02AP;", "A0D", text)
        val footer = exactMethod("LX/04Ue;", "A01", "Z", "LX/1ABn;")
        if (footer.implementation!!.registerCount != 3 || footer.implementation!!.instructions.none {
                (it as? ReferenceInstruction)?.reference.toString() == "LX/1ABn;->isLoading()Z"
            }) throw PatchException("Load-more visibility anchor changed")
        footer.addInstructionsWithLabels(0, """
            invoke-static {p0}, $seenBridge->suppressFooter(Ljava/lang/Object;)Z
            move-result v0
            if-eqz v0, :native_footer
            const/4 v0, 0x0
            return v0
        """.trimIndent(), ExternalLabel("native_footer", footer.implementation!!.instructions.first()))

        requireField("LX/014f;", "A00", session)
        requireField("LX/014f;", "A01", module)
        val carouselViewed = method("LX/08Lb;", "A02", "Ljava/lang/Object;", "J", "Ljava/lang/Object;")
        if (carouselViewed.implementation?.instructions?.none {
                (it as? ReferenceInstruction)?.reference.toString() == "instagram_organic_carousel_viewed_impression"
            } != false) throw PatchException("Carousel viewed-impression anchor changed")
        carouselViewed.addInstructions(0,
            "invoke-static/range {p0 .. p1}, $seenBridge->viewedCarousel(LX/08Lb;Ljava/lang/Object;)V")

        for ((name, anchor) in listOf("A0C" to "A07", "A0D" to "A01")) {
            val viewed = exactMethod(logger, name, "LX/08pN;", media, module, text, "I", "I")
            if (viewed.implementation?.instructions?.none {
                    val call = (it as? ReferenceInstruction)?.reference as? MethodReference
                    call?.definingClass == "LX/03p9;" && call.name == anchor
                } != false) throw PatchException("Viewed-impression builder changed: $name")
            viewed.addInstructions(0,
                "invoke-static/range {p0 .. p3}, $seenBridge->viewed($logger$media$module$text)V")
        }
    }
}
