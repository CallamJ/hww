package hww.checks;

import com.sun.source.tree.BlockTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.LambdaExpressionTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;

/**
 * Reports direct reads of {@code robot}, {@code hardware}, {@code display}, {@code gamepad1}, or
 * {@code gamepad2} during opmode construction. The SDK constructs the opmode before HWW initializes these
 * fields. Accessing them at that point can cause a {@code NullPointerException} before HWW starts.
 * <pre>{@code
 * public class MyTeleOp extends RobotTeleOp<MyRobot> {
 *     SmartMotor lift = hardware.motor("lift");
 * }</pre>
 * The compiler reports the access at the source line.
 * <pre>
 * MyTeleOp.java:2: error: hardware is null until INIT. Set lift in onInitialize().
 * </pre>
 * The check covers instance field initializers, instance initializer blocks, and constructors in
 * {@code OpModeCore} subclasses outside the HWW core package. It reports one error per field or per line in
 * an initializer block or constructor. Robot classes are outside its scope.
 * <p>
 * The scanner skips lambda bodies and bodies of local and anonymous classes. A bound method reference such
 * as {@code robot::getPose} evaluates its receiver immediately, so the scanner checks it. The scanner does
 * not follow calls into helper methods. See {@code docs/opmodes.md} for initialization order and
 * {@code docs/troubleshooting.md} for runtime failures.
 * <p>
 * {@code @SuppressWarnings("HwwUsedBeforeInit")} suppresses the check on a field, constructor, or class.
 * Keep {@link #MADE_AT_INIT}, detection rules, and diagnostics consistent with
 * {@code UsedBeforeInitDetector} in HwwLint.
 */
@SupportedAnnotationTypes("*")
public final class UsedBeforeInitCheck extends AbstractProcessor {
    /** Suppression ID shared with HwwLint. Use {@code @SuppressWarnings("HwwUsedBeforeInit")}. */
    private static final String ID = "HwwUsedBeforeInit";

    private static final String CORE_PACKAGE = "dev.cjomaa.hww.core";
    private static final String OPMODE_BASE = CORE_PACKAGE + ".OpModeCore";

    /** Fields of the opmode base classes in {@link #CORE_PACKAGE} that are null until INIT. */
    private static final Set<String> MADE_AT_INIT =
            new HashSet<>(Arrays.asList("robot", "hardware", "display", "gamepad1", "gamepad2"));

    private Trees trees;
    private boolean warnedAboutFailure;

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public synchronized void init(ProcessingEnvironment environment) {
        super.init(environment);
        try {
            trees = Trees.instance(environment);
        } catch (RuntimeException | LinkageError e) {
            // Not javac, or javac behind a wrapper. A check must never be the reason a build fails.
            environment.getMessager().printMessage(Diagnostic.Kind.NOTE,
                    "HWW's build checks are off for this build, because the compiler's source trees aren't available: " + e);
        }
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
        if (trees == null) {
            return false;
        }
        for (Element root : round.getRootElements()) {
            try {
                TreePath path = trees.getPath(root);
                if (path != null) {
                    new OpModeFinder(path.getCompilationUnit()).scan(path, null);
                }
            } catch (RuntimeException e) {
                if (!warnedAboutFailure) {
                    warnedAboutFailure = true;
                    processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING,
                            "HWW's build check couldn't read " + root + " and skipped it: " + e);
                }
            }
        }
        return false;   // claims no annotations
    }

    /** Locates opmode subclasses and scans their construction code with {@link SetupCode}. */
    private final class OpModeFinder extends TreePathScanner<Void, Void> {
        private final CompilationUnitTree file;

        OpModeFinder(CompilationUnitTree file) {
            this.file = file;
        }

        @Override
        public Void visitClass(ClassTree node, Void unused) {
            Element element = trees.getElement(getCurrentPath());
            if (element instanceof TypeElement && isTeamOpMode((TypeElement) element)) {
                for (Tree member : node.getMembers()) {
                    TreePath memberPath = new TreePath(getCurrentPath(), member);
                    if (member instanceof VariableTree) {
                        VariableTree field = (VariableTree) member;
                        if (field.getInitializer() != null && !field.getModifiers().getFlags().contains(Modifier.STATIC)) {
                            new SetupCode(file, NULL_UNTIL_INIT + " Set " + field.getName() + " in onInitialize().", true)
                                    .scan(new TreePath(memberPath, field.getInitializer()), null);
                        }
                    } else if (member instanceof BlockTree) {
                        if (!((BlockTree) member).isStatic()) {
                            new SetupCode(file, NULL_UNTIL_INIT + MOVE_IT, false).scan(memberPath, null);
                        }
                    } else if (member instanceof MethodTree) {
                        MethodTree method = (MethodTree) member;
                        if (method.getName().contentEquals("<init>") && method.getBody() != null) {
                            new SetupCode(file, NULL_UNTIL_INIT + MOVE_IT, false)
                                    .scan(new TreePath(memberPath, method.getBody()), null);
                        }
                    }
                }
            }
            return super.visitClass(node, unused);   // classes nested in this one get their own turn
        }
    }

    // The message follows the member's name. HwwLint's rule says the same.
    private static final String NULL_UNTIL_INIT = " is null until INIT.";
    private static final String MOVE_IT = " Move this into onInitialize().";

    /** Reports direct reads of {@link #MADE_AT_INIT} fields during opmode construction. */
    private final class SetupCode extends TreePathScanner<Void, Void> {
        private final CompilationUnitTree file;
        private final String problem;   // follows the member's name
        private final boolean oneReport;   // a field's whole value gets one report; other code, one a line
        private final Set<Long> reportedLines = new HashSet<>();

        SetupCode(CompilationUnitTree file, String problem, boolean oneReport) {
            this.file = file;
            this.problem = problem;
            this.oneReport = oneReport;
        }

        @Override
        public Void visitLambdaExpression(LambdaExpressionTree node, Void unused) {
            return null;   // runs later
        }

        @Override
        public Void visitClass(ClassTree node, Void unused) {
            return null;   // a local class's body runs later
        }

        @Override
        public Void visitNewClass(NewClassTree node, Void unused) {
            scan(node.getEnclosingExpression(), null);
            scan(node.getArguments(), null);
            return null;   // and so does an anonymous class's, but its arguments are read now
        }

        @Override
        public Void visitIdentifier(IdentifierTree node, Void unused) {
            check(node, node.getName().toString());
            return null;
        }

        @Override
        public Void visitMemberSelect(MemberSelectTree node, Void unused) {
            String owner = node.getExpression().toString();
            if (owner.equals("this") || owner.equals("super")) {
                check(node, node.getIdentifier().toString());
                return null;
            }
            return super.visitMemberSelect(node, unused);
        }

        private void check(Tree node, String name) {
            if (!MADE_AT_INIT.contains(name)) {
                return;
            }
            Element element = trees.getElement(getCurrentPath());
            if (element == null || element.getKind() != ElementKind.FIELD || !isInCorePackage(element.getEnclosingElement())) {
                return;   // a local variable or the team's own field that happens to share the name
            }
            if (isSuppressed(getCurrentPath())) {
                return;
            }
            long line = oneReport ? 0 : file.getLineMap().getLineNumber(trees.getSourcePositions().getStartPosition(file, node));
            if (!reportedLines.add(line)) {
                return;   // already said, and the fix is the same
            }
            trees.printMessage(Diagnostic.Kind.ERROR, name + problem, node, file);
        }
    }

    /** @return whether the field, constructor or class around {@code path} is marked {@code @SuppressWarnings("HwwUsedBeforeInit")}. */
    private boolean isSuppressed(TreePath path) {
        for (TreePath at = path; at != null; at = at.getParentPath()) {
            Tree tree = at.getLeaf();
            if (tree instanceof VariableTree || tree instanceof MethodTree || tree instanceof ClassTree) {
                Element element = trees.getElement(at);
                SuppressWarnings suppressed = element == null ? null : element.getAnnotation(SuppressWarnings.class);
                if (suppressed != null && Arrays.asList(suppressed.value()).contains(ID)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isTeamOpMode(TypeElement type) {
        if (isInCorePackage(type)) {
            return false;   // HWW's own base classes are what make these members
        }
        TypeMirror parent = type.getSuperclass();
        while (parent.getKind() == TypeKind.DECLARED) {
            TypeElement parentType = (TypeElement) ((DeclaredType) parent).asElement();
            if (parentType.getQualifiedName().contentEquals(OPMODE_BASE)) {
                return true;
            }
            parent = parentType.getSuperclass();
        }
        return false;
    }

    private static boolean isInCorePackage(Element element) {
        Element owner = element;
        while (owner != null && !(owner instanceof PackageElement)) {
            owner = owner.getEnclosingElement();
        }
        return owner != null && ((PackageElement) owner).getQualifiedName().contentEquals(CORE_PACKAGE);
    }
}
