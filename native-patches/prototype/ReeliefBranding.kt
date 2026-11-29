// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import org.w3c.dom.Element
import org.w3c.dom.Node

private val reeliefBrandingText = bytecodePatch {
    compatibleWith(target)
    dependsOn(reelEntryPrototype)
    execute {
        for (owner in listOf("LX/0XUW;", "LX/0XUt;")) {
            val type = mutableClassDefBy(owner)
            if (type.superclass != "Landroid/content/res/Resources;")
                throw PatchException("Expected the native resource-template wrapper: $owner")
            for ((name, result, helper) in listOf(
                Triple("getString", "Ljava/lang/String;", "Ldev/niranjan/reelblocker/prototype/BrandingLabels;->label"),
                Triple("getText", "Ljava/lang/CharSequence;", "Ldev/niranjan/reelblocker/prototype/BrandingText;->text"),
            )) {
                val method = type.methods.singleOrNull {
                    it.name == name && it.returnType == result && it.parameterTypes.map(CharSequence::toString) == listOf("I")
                } ?: throw PatchException("Expected one $owner->$name(I) template lookup")
                val instructions = method.implementation?.instructions ?: throw PatchException("Missing template body")
                val exits = instructions.withIndex().filter { it.value.opcode == Opcode.RETURN_OBJECT }
                if (exits.isEmpty()) throw PatchException("No resource-template return")
                for ((index, instruction) in exits.asReversed()) {
                    val register = (instruction as OneRegisterInstruction).registerA
                    method.replaceInstruction(index, "invoke-static/range {v$register .. v$register}, $helper($result)$result")
                    method.addInstructions(index + 1, "move-result-object v$register\nreturn-object v$register")
                }
            }
            val format = type.methods.singleOrNull {
                it.name == "getString" && it.returnType == "Ljava/lang/String;"
                    && it.parameterTypes.map(CharSequence::toString) == listOf("I", "[Ljava/lang/Object;")
            } ?: throw PatchException("Expected one native formatted-string wrapper")
            if (format.implementation!!.registerCount - 3 < 1) throw PatchException("No formatter result register")
            format.addInstructions(0, """
                invoke-static/range {p0 .. p2}, Ldev/niranjan/reelblocker/prototype/BrandingText;->format(Landroid/content/res/Resources;I[Ljava/lang/Object;)Ljava/lang/String;
                move-result-object v0
                return-object v0
            """.trimIndent())
        }
    }
}


/** Rebrand app-owned resources; never rewrite account content or service identifiers. */
val reeliefBranding = resourcePatch(name = "Reelief branding 457") {
    compatibleWith(target)
    dependsOn(personalClone, reeliefBrandingText)
    execute {
        fun asset(name: String) = object {}.javaClass.classLoader
            .getResourceAsStream("branding/$name")?.use { it.readBytes() }
            ?: throw PatchException("Missing branding asset: $name")
        fun write(path: String, bytes: ByteArray) {
            val file = get(path)
            file.parentFile.mkdirs()
            file.writeBytes(bytes)
        }
        fun writeText(path: String, text: String) = write(path, text.toByteArray(Charsets.UTF_8))

        val resources = get("res")
        val files = resources.walkTopDown().filter { it.isFile }.toList()
        var wordmarks = 0
        for (file in files) {
            val relative = "res/" + file.relativeTo(resources).invariantSeparatorsPath
            if (file.nameWithoutExtension == "instagram_wordmark_ig_wordmark_r3_finalize_v1"
                    || file.nameWithoutExtension == "ig_logo") {
                val dark = file.parentFile.name.contains("night")
                file.delete()
                write("${relative.substringBeforeLast('.')}.xml", asset(if (dark) "wordmark-night.xml" else "wordmark.xml"))
                wordmarks++
            }
        }
        if (wordmarks < 2) throw PatchException("Expected both native Instagram wordmark variants")

        val symbolNames = setOf("instagram", "instagram_icon", "basel_icons_svg_instagram_logo_thick_small")
        val notificationNames = setOf("notification_icon", "direct_notification_icon")
        val replacedNotifications = mutableSetOf<String>()
        for (file in files) {
            val relative = "res/" + file.relativeTo(resources).invariantSeparatorsPath
            val directory = file.parentFile.name
            val name = file.nameWithoutExtension
            when {
                directory.startsWith("drawable") && name in notificationNames -> {
                    // Preserve the IDs selected by both defaultNotificationIcon
                    // and directNotificationIcon, replacing every density/theme.
                    file.delete()
                    write("${relative.substringBeforeLast('.')}.xml", asset("notification.xml"))
                    replacedNotifications.add(name)
                }
                directory.startsWith("mipmap") && name == "ig_launcher_foreground" -> {
                    file.delete()
                    write("${relative.substringBeforeLast('.')}.xml", asset("launcher-foreground.xml"))
                }
                directory.startsWith("mipmap") && name == "ig_launcher_background" -> {
                    file.delete()
                    writeText("${relative.substringBeforeLast('.')}.xml", "<shape xmlns:android=\"http://schemas.android.com/apk/res/android\"><solid android:color=\"#FF000000\"/></shape>")
                }
                directory.startsWith("mipmap") && name == "icon" -> {
                    file.delete()
                    write("${relative.substringBeforeLast('.')}.xml", asset("launcher.xml"))
                }
                name == "ig_launcher_monochrome" -> write(relative, asset("launcher-monochrome.xml"))
                directory.startsWith("drawable") && name in symbolNames -> {
                    file.delete()
                    write("${relative.substringBeforeLast('.')}.xml", asset(if (directory.contains("night")) "symbol-night.xml" else "symbol.xml"))
                }
            }
        }
        if (replacedNotifications != notificationNames)
            throw PatchException("Expected both native notification icon resources")

        // Add dark configurations to existing resource entries, preserving their IDs.
        write("res/drawable-night/instagram.xml", asset("symbol-night.xml"))
        write("res/drawable-night/ig_logo.xml", asset("wordmark-night.xml"))

        // Keep a resource-backed ApplicationInfo.labelRes for first-run strings startup.
        document("AndroidManifest.xml").use { document ->
            val app = document.getElementsByTagName("application").item(0) as Element
            app.setAttribute("android:icon", "@mipmap/icon")
            app.setAttribute("android:roundIcon", "@mipmap/icon")
            val aliases = document.getElementsByTagName("activity-alias")
            for (index in 0 until aliases.length) {
                val alias = aliases.item(index) as Element
                alias.setAttribute("android:label", "Reelief")
                if (alias.hasAttribute("android:icon")) alias.setAttribute("android:icon", "@mipmap/icon")
                if (alias.hasAttribute("android:roundIcon")) alias.setAttribute("android:roundIcon", "@mipmap/icon")
            }
        }

        // Localized resource templates are app chrome. Preserve URLs, policy titles,
        // resource keys, format arguments, and machine identifiers verbatim.
        val brand = Regex("\\bInstagram\\b")
        val protectedTokens = Regex("https?://\\S+|[A-Za-z0-9_.+-]+@[A-Za-z0-9.-]+|[A-Za-z0-9_.-]+\\.(?:com|net|org)\\S*")
        fun label(value: String): String {
            val result = StringBuilder()
            var start = 0
            for (token in protectedTokens.findAll(value)) {
                result.append(brand.replace(value.substring(start, token.range.first), "Reelief"))
                result.append(token.value)
                start = token.range.last + 1
            }
            result.append(brand.replace(value.substring(start), "Reelief"))
            return result.toString()
        }
        for (file in files.filter { it.name == "strings.xml" && it.parentFile.name.startsWith("values") }) {
            val relative = "res/" + file.relativeTo(resources).invariantSeparatorsPath
            document(relative).use { document ->
                val strings = document.getElementsByTagName("string")
                for (index in 0 until strings.length) {
                    val entry = strings.item(index) as Element
                    val name = entry.getAttribute("name")
                    if (name.contains("terms") || name.contains("privacy_policy") || name.contains("copyright")) continue
                    fun replaceText(node: Node) {
                        if (node.nodeType == Node.TEXT_NODE || node.nodeType == Node.CDATA_SECTION_NODE) {
                            node.nodeValue = label(node.nodeValue)
                        } else for (child in 0 until node.childNodes.length) replaceText(node.childNodes.item(child))
                    }
                    replaceText(entry)
                }
            }
        }

        // Reuse the existing splash-only resource ID; the header wordmark is independent.
        for (file in files.filter { it.nameWithoutExtension == "from_meta_gradient_padded" }) {
            file.delete()
        }
        write("res/drawable-v31/from_meta_gradient_padded.xml", asset("splash-wordmark.xml"))
        write("res/drawable-night-v31/from_meta_gradient_padded.xml", asset("splash-wordmark-night.xml"))

        // Use the native splash structure with Reelief assets in every configuration.
        // This keeps the existing background and system insets while replacing logos.
        for (file in files.filter { it.name == "styles.xml" && it.parentFile.name.startsWith("values") }) {
            val relative = "res/" + file.relativeTo(resources).invariantSeparatorsPath
            document(relative).use { document ->
                val items = document.getElementsByTagName("item")
                for (index in 0 until items.length) {
                    val item = items.item(index) as Element
                    when (item.getAttribute("name")) {
                        "android:windowSplashScreenAnimatedIcon" -> {
                            if (item.textContent.contains("instagram")) item.textContent = "@drawable/instagram"
                        }
                        "android:windowSplashScreenBrandingImage" -> {
                            item.textContent = "@drawable/from_meta_gradient_padded"
                        }
                    }
                }
            }
        }
        for (file in files.filter { it.name == "instagram_splash_screen.xml" }) {
            val relative = "res/" + file.relativeTo(resources).invariantSeparatorsPath
            writeText(relative, """
                <layer-list xmlns:android="http://schemas.android.com/apk/res/android" android:opacity="opaque">
                    <item android:drawable="@color/ig_splash_screen_background"/>
                    <item android:gravity="center" android:width="96dp" android:height="96dp" android:drawable="@drawable/instagram"/>
                    <item android:gravity="bottom|center_horizontal" android:bottom="48dp" android:width="63dp" android:height="20dp" android:drawable="@drawable/instagram_wordmark_ig_wordmark_r3_finalize_v1"/>
                </layer-list>
            """.trimIndent())
        }
    }
}
