package io.github.sgrishchenko.karakum.extension.plugins

import io.github.sgrishchenko.karakum.configuration.NamespaceStrategy
import io.github.sgrishchenko.karakum.configuration.`package`
import io.github.sgrishchenko.karakum.extension.createPlugin
import io.github.sgrishchenko.karakum.extension.ifPresent
import js.numbers.contains
import js.reflect.invoke
import typescript.ast.NodeFlags
import typescript.ast.`is`.isVariableDeclaration

val convertVariableDeclaration = createPlugin plugin@{ node, context, render ->
    if (!isVariableDeclaration(node)) return@plugin null

    val checkCoverageService = context.lookupService(checkCoverageServiceKey)
    checkCoverageService?.cover(node)

    // skip initializer
    node.initializer?.let { checkCoverageService?.cover(it) }

    val commentService = context.lookupService(commentServiceKey)
    val typeScriptService = context.lookupService(typeScriptServiceKey)
    val namespaceInfoService = context.lookupService(namespaceInfoServiceKey)
    val mutabilityModifierService = context.lookupService(mutabilityModifierServiceKey)

    val name = render(node.name)
    val namespace = typeScriptService?.findClosestNamespace(node)

    val externalModifier = namespaceInfoService?.resolveExternalModifier(namespace) ?: "external"
    val mutabilityModifier = mutabilityModifierService?.resolveMutabilityModifier(node, context)
    val modifier = mutabilityModifier
        ?: when {
            NodeFlags.Const in node.parent!!.flags -> "val"
            // TODO: check if `@JsModule` used
            externalModifier.isNotEmpty() -> "val /* var */"
            else -> "var"
        }

    var leadingComment = ""

    if (
        namespace == null
        || namespaceInfoService?.resolveNamespaceStrategy(namespace) == NamespaceStrategy.`package`
    ) {
        leadingComment = commentService?.renderLeadingComments(node.parent!!) ?: ""
    }

    val type = node.type
        ?.let { render(it) }
        ?: "Any? /* should be inferred */" // TODO: infer types

    "${leadingComment}${ifPresent(externalModifier) { "$it " }}${modifier} ${name}: $type"
}
