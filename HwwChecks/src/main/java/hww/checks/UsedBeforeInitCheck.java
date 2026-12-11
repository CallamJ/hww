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
 * Stops the build when an opmode uses {@code robot}, {@code hardware}, {@code display} or a gamepad
 * while the opmode object is being created: in a field's starting value, an initializer block or a
 * constructor.
 * <pre>{@code
 * public class MyTeleOp extends RobotTeleOp<Chip> {
 *     SmartMotor lift = hardware.motor("lift");
 * }</pre>
 * The build stops there with:
 * <pre>
 * MyTeleOp.java:2: error: hardware is null until INIT. Set lift in onInitialize().
 * </pre>
 * The message says what's wrong and where the code goes, and no more; why is in
 * {@code docs/opmodes.md} and in the lint rule's description.
 * A field is reported once, however many times it uses one of them, and so is a line of a
 * constructor or an initializer block.
 * The SDK creates the opmode object when INIT is pressed, then resets every device, and only then
 * runs HWW, which makes those members. So at that point they're all null, and using one ends the
 * opmode before it starts with a {@code NullPointerException} the Driver Station reports as a
 * "System exception", leaving the robot needing a restart. HWW isn't running yet, so it can't
 * catch that or explain it; this check reports it at the line instead.
 *
 * <p>What it looks at, in every class that extends {@code OpModeCore} outside HWW's own
 * {@code core} package: the starting values of fields that aren't static, initializer blocks that
 * aren't static, and constructors. Code inside a lambda or inside the body of an anonymous or
 * local class runs later, so it's left alone; {@code robot::getPose} isn't, because Java reads
 * {@code robot} straight away to make it. Robot classes aren't checked, because a robot is built
 * at INIT with everything ready.
 *
 * <p>What it can't see: a field whose value comes from a method that uses one of these members.
 * That still fails on the robot the old way; {@code docs/troubleshooting.md} has the message.
 *
 * <p>{@code @SuppressWarnings("HwwUsedBeforeInit")} on the field, the constructor or the class
 * turns the check off there. It's the way out if the check is ever wrong about some code; it isn't
 * in the error message, because the fix is almost always to move the code.
 *
 * <p>HwwLint's {@code UsedBeforeInitDetector} is the same rule for Android Studio to underline.
 * Keep the two the same: if a framework class gains another member that's only made at INIT, add
 * its name to {@link #MADE_AT_INIT} in both, and change the messages in both.
 */
@SupportedAnnotationTypes("*")
public final class UsedBeforeInitCheck extends AbstractProcessor {
    /** The name that turns this check off: {@code @SuppressWarnings("HwwUsedBeforeInit")}. HwwLint's rule has the same id. */
    private static final String ID = "HwwUsedBeforeInit";

    private static final String CORE_PACKAGE = "org.firstinspires.ftc.teamcode.core";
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

    /** Finds opmode classes and hands the code that runs while one is created to {@link SetupCode}. */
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

    /** Reports the {@link #MADE_AT_INIT} members used in code that runs straight away. */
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
