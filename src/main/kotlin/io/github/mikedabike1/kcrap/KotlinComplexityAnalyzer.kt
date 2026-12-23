package io.github.mikedabike1.kcrap

import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.com.intellij.psi.PsiFileFactory
import org.jetbrains.kotlin.config.CommonConfigurationKeys
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.idea.KotlinFileType
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCatchClause
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtDoWhileExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtForExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtObjectDeclaration
import org.jetbrains.kotlin.psi.KtTreeVisitorVoid
import org.jetbrains.kotlin.psi.KtWhenEntry
import org.jetbrains.kotlin.psi.KtWhileExpression
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile

/**
 * Computes cyclomatic complexity for Kotlin functions using the official
 * Kotlin compiler PSI AST (`kotlin-compiler-embeddable`).
 */
object KotlinComplexityAnalyzer {
    fun analyzeDirectory(root: Path): List<MethodMetrics> {
        if (!Files.exists(root)) return emptyList()
        val files = if (root.isRegularFile()) {
            listOf(root)
        } else {
            Files.walk(root).use { stream ->
                stream
                    .filter { it.isRegularFile() && it.extension == "kt" }
                    .sorted()
                    .toList()
            }
        }
        if (files.isEmpty()) return emptyList()

        return withPsiFileFactory { factory ->
            files.flatMap { file ->
                val content = Files.readString(file)
                analyzeWithFactory(factory, file.toString(), content)
            }
        }
    }

    fun analyzeSource(fileLabel: String, source: String): List<MethodMetrics> =
        withPsiFileFactory { factory ->
            analyzeWithFactory(factory, fileLabel, source)
        }

    private fun <T> withPsiFileFactory(block: (PsiFileFactory) -> T): T {
        val disposable = Disposer.newDisposable()
        try {
            val configuration = CompilerConfiguration().apply {
                put(CommonConfigurationKeys.MESSAGE_COLLECTOR_KEY, MessageCollector.NONE)
            }
            val environment = KotlinCoreEnvironment.createForProduction(
                disposable,
                configuration,
                EnvironmentConfigFiles.JVM_CONFIG_FILES,
            )
            val factory = PsiFileFactory.getInstance(environment.project)
            return block(factory)
        } finally {
            Disposer.dispose(disposable)
        }
    }

    private fun analyzeWithFactory(
        factory: PsiFileFactory,
        fileLabel: String,
        source: String,
    ): List<MethodMetrics> {
        val fileName = fileLabel.substringAfterLast('/').ifEmpty { "Source.kt" }
        val ktFile = factory.createFileFromText(fileName, KotlinFileType.INSTANCE, source) as KtFile
        val packageName = ktFile.packageFqName.asString()
        val fileFacadeName = fileFacadeClassName(fileName)
        val results = mutableListOf<MethodMetrics>()

        ktFile.accept(object : KtTreeVisitorVoid() {
            override fun visitNamedFunction(function: KtNamedFunction) {
                val methodName = function.name
                if (methodName != null && function.hasBody()) {
                    val className = resolveJvmClassName(function, packageName, fileFacadeName)
                    val complexity = calculateCyclomaticComplexity(function.bodyExpression)
                    results.add(
                        MethodMetrics(
                            file = fileLabel,
                            className = className,
                            methodName = methodName,
                            cyclomaticComplexity = complexity,
                        ),
                    )
                }
                super.visitNamedFunction(function)
            }
        })

        return results
    }

    private fun calculateCyclomaticComplexity(body: PsiElement?): Int {
        if (body == null) return 1
        var complexity = 1

        body.accept(object : KtTreeVisitorVoid() {
            override fun visitNamedFunction(function: KtNamedFunction) {
                // Analyzed independently; do not fold local function branches into enclosing method.
            }

            override fun visitClassOrObject(classOrObject: KtClassOrObject) {
                // Local/anonymous classes are analyzed separately.
            }

            override fun visitIfExpression(expression: KtIfExpression) {
                complexity++
                super.visitIfExpression(expression)
            }

            override fun visitForExpression(expression: KtForExpression) {
                complexity++
                super.visitForExpression(expression)
            }

            override fun visitWhileExpression(expression: KtWhileExpression) {
                complexity++
                super.visitWhileExpression(expression)
            }

            override fun visitDoWhileExpression(expression: KtDoWhileExpression) {
                complexity++
                super.visitDoWhileExpression(expression)
            }

            override fun visitWhenEntry(entry: KtWhenEntry) {
                if (!entry.isElse) {
                    complexity++
                }
                super.visitWhenEntry(entry)
            }

            override fun visitCatchSection(catchClause: KtCatchClause) {
                complexity++
                super.visitCatchSection(catchClause)
            }

            override fun visitBinaryExpression(expression: KtBinaryExpression) {
                when (expression.operationToken) {
                    KtTokens.ANDAND, KtTokens.OROR, KtTokens.ELVIS -> complexity++
                }
                super.visitBinaryExpression(expression)
            }
        })

        return complexity
    }

    private fun resolveJvmClassName(
        element: PsiElement,
        packageName: String,
        fileFacadeName: String,
    ): String {
        val enclosingClasses = mutableListOf<String>()
        var current: PsiElement? = element.parent
        while (current != null) {
            when (current) {
                is KtObjectDeclaration -> {
                    if (current.isCompanion()) {
                        enclosingClasses.add(current.name ?: "Companion")
                    } else if (!current.isObjectLiteral()) {
                        enclosingClasses.add(current.name ?: "Object")
                    }
                }
                is KtClassOrObject -> {
                    current.name?.let { enclosingClasses.add(it) }
                }
            }
            current = current.parent
        }

        val simpleName = if (enclosingClasses.isEmpty()) {
            fileFacadeName
        } else {
            enclosingClasses.asReversed().joinToString("$")
        }

        return if (packageName.isNotEmpty()) "$packageName.$simpleName" else simpleName
    }

    private fun fileFacadeClassName(fileName: String): String {
        val base = fileName.removeSuffix(".kt")
        val capitalized = base.replaceFirstChar { it.uppercaseChar() }
        return "${capitalized}Kt"
    }
}
